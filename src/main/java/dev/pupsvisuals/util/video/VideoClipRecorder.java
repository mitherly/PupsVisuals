package dev.pupsvisuals.util.video;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.pupsvisuals.PupsVisuals;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Кольцевой буфер видеозаписи через bulk GpuBuffer readback:
 * 1) При наличии FFmpeg — аппаратное H.264 сжатие (NVENC / MF) в rolling .ts сегменты и мгновенная сборка в .mp4 без фризов.
 * 2) Резервный чистый Java MJPEG (.avi) с исправленной раскладкой каналов RGBA -> RGB.
 */
public final class VideoClipRecorder {
	private record EncodedFrame(long timestampMs, int width, int height, byte[] jpeg) {}

	private static final class RawSlot {
		byte[] bytes;
		int srcW, srcH, outW, outH;
		boolean littleEndian;
		long captureTimeMs;
	}

	private static final int RAW_POOL_SIZE = 4;
	private static final int SEGMENT_SECONDS = 2;

	private final ArrayBlockingQueue<RawSlot> freeRawPool = new ArrayBlockingQueue<>(RAW_POOL_SIZE);
	private final AtomicReference<RawSlot> latestRawSlot = new AtomicReference<>(null);
	private volatile int allocatedRawBytes = 0;

	// Pure-Java fallback ring buffer (used only when FFmpeg executable is unavailable)
	private final Deque<EncodedFrame> fallbackRing = new ArrayDeque<>();
	private final AtomicInteger pendingJavaEncodes = new AtomicInteger(0);
	private final ExecutorService javaEncoderExec = Executors.newFixedThreadPool(2, r -> {
		Thread t = new Thread(r, "PupsVisuals-FallbackEncoder");
		t.setDaemon(true);
		return t;
	});
	private static final ThreadLocal<BufferedImage> THREAD_IMAGE = new ThreadLocal<>();
	private static final ThreadLocal<ImageWriter> THREAD_WRITER = new ThreadLocal<>();
	private static final ThreadLocal<int[]> THREAD_SCRATCH = new ThreadLocal<>();

	private final ExecutorService ioExec = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "PupsVisuals-ReplayIO");
		t.setDaemon(true);
		return t;
	});
	private final AtomicBoolean savingBusy = new AtomicBoolean(false);

	// GPU readback buffer
	private GpuBuffer readGpuBuffer;
	private int bufSrcW = -1;
	private int bufSrcH = -1;
	private volatile boolean copyInFlight = false;
	private long lastCaptureNanos = 0L;

	// Live FFmpeg MP4 rolling segment daemon
	private volatile boolean mp4DaemonRunning = false;
	private volatile boolean mp4PauseForSave = false;
	private Thread mp4DaemonThread;
	private Process ffmpegProcess;
	private volatile int daemonSrcW = -1;
	private volatile int daemonSrcH = -1;
	private volatile int daemonOutW = -1;
	private volatile int daemonOutH = -1;
	private volatile int daemonFps = 60;
	private volatile int daemonBufferSec = 30;
	private Path segmentCacheDir;

	public VideoClipRecorder() {
		Runtime.getRuntime().addShutdownHook(new Thread(this::shutdownProcessOnly, "PupsVisuals-RecorderCleanup"));
	}

	public void captureIfDue(int targetFps, int maxTargetHeight, int bufferSeconds, float jpegQuality) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.getFramebuffer() == null) return;

		int clampedFps = Math.max(15, Math.min(60, targetFps));
		long intervalNs = 1_000_000_000L / clampedFps;
		long nowNanos = System.nanoTime();
		if (copyInFlight) return;
		if (lastCaptureNanos != 0L && (nowNanos - lastCaptureNanos) < intervalNs) return;

		Framebuffer fb = mc.getFramebuffer();
		GpuTexture color = fb.getColorAttachment();
		int srcW = fb.textureWidth;
		int srcH = fb.textureHeight;
		if (color == null || color.isClosed() || srcW < 16 || srcH < 16) return;

		int pixelBytes = color.getFormat().pixelSize();
		if (pixelBytes != 4) return;

		int outW;
		int outH;
		if (maxTargetHeight > 0 && srcH > maxTargetHeight) {
			double scale = maxTargetHeight / (double) srcH;
			outW = Math.max(2, ((int) Math.round(srcW * scale)) & ~1);
			outH = Math.max(2, maxTargetHeight & ~1);
		} else {
			outW = Math.max(2, srcW & ~1);
			outH = Math.max(2, srcH & ~1);
		}

		boolean useFfmpeg = FfmpegHelper.isAvailable();
		if (!useFfmpeg && pendingJavaEncodes.get() >= 3) {
			return;
		}

		ensureRawPool(srcW * srcH * pixelBytes);
		RawSlot slot = freeRawPool.poll();
		if (slot == null) {
			// Recycle unconsumed previous frame if worker fell behind by a frame
			slot = latestRawSlot.getAndSet(null);
			if (slot == null) return;
		}
		if (slot.bytes == null || slot.bytes.length != srcW * srcH * pixelBytes) {
			slot.bytes = new byte[srcW * srcH * pixelBytes];
		}

		long neededBytes = (long) srcW * srcH * pixelBytes;
		if (readGpuBuffer == null || readGpuBuffer.isClosed() || bufSrcW != srcW || bufSrcH != srcH) {
			releaseGpuBuffer();
			GpuDevice dev = RenderSystem.getDevice();
			readGpuBuffer = dev.createBuffer(
				() -> "PupsVisuals Replay Buffer",
				GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
				neededBytes
			);
			bufSrcW = srcW;
			bufSrcH = srcH;
		}

		if (lastCaptureNanos == 0L || (nowNanos - lastCaptureNanos) > intervalNs * 3L) {
			lastCaptureNanos = nowNanos;
		} else {
			lastCaptureNanos += intervalNs;
		}

		if (useFfmpeg) {
			ensureMp4Daemon(srcW, srcH, outW, outH, clampedFps, bufferSeconds);
		}

		copyInFlight = true;
		final GpuBuffer targetBuf = readGpuBuffer;
		final RawSlot captureSlot = slot;
		final CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();

		enc.copyTextureToBuffer(color, targetBuf, 0, () -> {
			boolean submitted = false;
			try (GpuBuffer.MappedView mv = enc.mapBuffer(targetBuf, true, false)) {
				ByteBuffer data = mv.data();
				int len = srcW * srcH * pixelBytes;
				if (data.remaining() >= len) {
					ByteBuffer view = data.duplicate();
					view.get(captureSlot.bytes, 0, len);
					captureSlot.srcW = srcW;
					captureSlot.srcH = srcH;
					captureSlot.outW = outW;
					captureSlot.outH = outH;
					captureSlot.littleEndian = data.order() == ByteOrder.LITTLE_ENDIAN;
					captureSlot.captureTimeMs = System.currentTimeMillis();

					if (useFfmpeg) {
						RawSlot old = latestRawSlot.getAndSet(captureSlot);
						if (old != null) freeRawPool.offer(old);
						submitted = true;
					} else {
						submitted = true;
						submitJavaFallbackEncode(captureSlot, bufferSeconds, clampedFps, jpegQuality);
					}
				}
			} catch (Exception ignored) {
			} finally {
				if (!submitted) {
					freeRawPool.offer(captureSlot);
				}
				copyInFlight = false;
			}
		}, 0);
	}

	private void ensureRawPool(int neededBytes) {
		if (allocatedRawBytes == neededBytes && !freeRawPool.isEmpty()) return;
		if (allocatedRawBytes != neededBytes) {
			allocatedRawBytes = neededBytes;
			RawSlot oldLatest = latestRawSlot.getAndSet(null);
			if (oldLatest != null) oldLatest.bytes = null;
			freeRawPool.clear();
			for (int i = 0; i < RAW_POOL_SIZE; i++) {
				RawSlot s = new RawSlot();
				s.bytes = new byte[neededBytes];
				freeRawPool.offer(s);
			}
		}
	}

	private synchronized void ensureMp4Daemon(int srcW, int srcH, int outW, int outH, int fps, int bufferSec) {
		if (mp4PauseForSave || savingBusy.get()) return;
		if (mp4DaemonRunning
			&& daemonSrcW == srcW && daemonSrcH == srcH
			&& daemonOutW == outW && daemonOutH == outH
			&& daemonFps == fps && daemonBufferSec == bufferSec
			&& ffmpegProcess != null && ffmpegProcess.isAlive()) {
			return;
		}
		// Detach/terminate previous process non-blocking so window resizes never freeze render thread
		mp4DaemonRunning = false;
		Process oldProc = ffmpegProcess;
		ffmpegProcess = null;
		if (oldProc != null && oldProc.isAlive()) {
			oldProc.destroyForcibly();
		}

		daemonSrcW = srcW;
		daemonSrcH = srcH;
		daemonOutW = outW;
		daemonOutH = outH;
		daemonFps = fps;
		daemonBufferSec = bufferSec;

		if (segmentCacheDir == null) {
			segmentCacheDir = FabricLoader.getInstance().getGameDir().resolve("clips").resolve(".cache");
		}
		try {
			Files.createDirectories(segmentCacheDir);
			cleanCacheDir();
		} catch (IOException ignored) {}

		mp4DaemonRunning = true;
		mp4DaemonThread = new Thread(() -> runMp4FeedLoop(srcW, srcH, outW, outH, fps, bufferSec), "PupsVisuals-Mp4Feeder");
		mp4DaemonThread.setDaemon(true);
		mp4DaemonThread.start();
	}

	private void runMp4FeedLoop(int srcW, int srcH, int outW, int outH, int fps, int bufferSec) {
		Path ff = FfmpegHelper.findFfmpeg();
		if (ff == null) {
			mp4DaemonRunning = false;
			return;
		}

		String enc = FfmpegHelper.getBestH264Encoder();
		int wrapCount = Math.max(4, (int) Math.ceil(bufferSec / (double) SEGMENT_SECONDS) + 2);

		StringBuilder vf = new StringBuilder("vflip");
		if (outW != srcW || outH != srcH) {
			vf.append(",scale=").append(outW).append(":").append(outH).append(":flags=bilinear");
		}
		vf.append(",format=yuv420p");

		List<String> cmd = new ArrayList<>();
		cmd.add(ff.toString());
		cmd.add("-y");
		cmd.add("-hide_banner");
		cmd.add("-loglevel"); cmd.add("error");
		cmd.add("-f"); cmd.add("rawvideo");
		cmd.add("-pixel_format"); cmd.add("rgba");
		cmd.add("-video_size"); cmd.add(srcW + "x" + srcH);
		cmd.add("-framerate"); cmd.add(String.valueOf(fps));
		cmd.add("-i"); cmd.add("pipe:0");
		cmd.add("-vf"); cmd.add(vf.toString());
		cmd.addAll(FfmpegHelper.buildEncoderArgs(enc, fps));
		cmd.add("-f"); cmd.add("segment");
		cmd.add("-segment_time"); cmd.add(String.valueOf(SEGMENT_SECONDS));
		cmd.add("-segment_wrap"); cmd.add(String.valueOf(wrapCount));
		cmd.add("-reset_timestamps"); cmd.add("1");
		cmd.add(segmentCacheDir.resolve("seg_%02d.ts").toString());

		byte[] lastWritten = null;
		int frameSize = srcW * srcH * 4;
		Process proc = null;

		try {
			ProcessBuilder pb = new ProcessBuilder(cmd);
			pb.redirectErrorStream(true);
			proc = pb.start();
			ffmpegProcess = proc;

			final Process drainTarget = proc;
			Thread logDrain = new Thread(() -> {
				try (var is = drainTarget.getInputStream()) {
					byte[] errBytes = is.readAllBytes();
					if (errBytes.length > 0 && drainTarget.exitValue() != 0) {
						String msg = new String(errBytes);
						PupsVisuals.LOGGER.warn("FFmpeg MP4 encoder ({}) message: {}", enc, msg.trim());
						if (msg.toLowerCase().contains("nvenc") || msg.toLowerCase().contains("cannot") || msg.toLowerCase().contains("failed")) {
							FfmpegHelper.invalidateEncoder(enc);
						}
					}
				} catch (Exception ignored) {}
			}, "PupsVisuals-FfmpegDrain");
			logDrain.setDaemon(true);
			logDrain.start();

			OutputStream stdin = new BufferedOutputStream(proc.getOutputStream(), 1048576);
			long intervalNs = 1_000_000_000L / fps;
			long nextTickNs = System.nanoTime();

			while (mp4DaemonRunning && proc.isAlive()) {
				RawSlot fresh = latestRawSlot.getAndSet(null);
				if (fresh != null && fresh.srcW == srcW && fresh.srcH == srcH && fresh.bytes != null && fresh.bytes.length >= frameSize) {
					if (lastWritten == null || lastWritten.length != frameSize) {
						lastWritten = new byte[frameSize];
					}
					System.arraycopy(fresh.bytes, 0, lastWritten, 0, frameSize);
					freeRawPool.offer(fresh);
				} else if (fresh != null) {
					freeRawPool.offer(fresh);
				}

				if (lastWritten != null) {
					stdin.write(lastWritten, 0, frameSize);
				}

				nextTickNs += intervalNs;
				long waitNs = nextTickNs - System.nanoTime();
				if (waitNs > 100_000L) {
					LockSupport.parkNanos(waitNs);
				} else if (waitNs < -intervalNs * 4L) {
					nextTickNs = System.nanoTime();
				}
			}

			try {
				stdin.flush();
				stdin.close();
			} catch (IOException ignored) {}
			proc.waitFor(2500, TimeUnit.MILLISECONDS);
		} catch (Exception e) {
			PupsVisuals.LOGGER.debug("MP4 daemon ended: {}", e.getMessage());
		} finally {
			if (proc != null && proc.isAlive()) {
				proc.destroyForcibly();
			}
			ffmpegProcess = null;
			mp4DaemonRunning = false;
		}
	}

	private synchronized void stopMp4Daemon(boolean preserveSegments) {
		mp4DaemonRunning = false;
		Thread t = mp4DaemonThread;
		if (t != null) {
			try { t.join(2200L); } catch (InterruptedException ignored) {}
			mp4DaemonThread = null;
		}
		Process p = ffmpegProcess;
		if (p != null && p.isAlive()) {
			p.destroyForcibly();
			ffmpegProcess = null;
		}
		if (!preserveSegments) {
			cleanCacheDir();
		}
	}

	private void shutdownProcessOnly() {
		mp4DaemonRunning = false;
		Process p = ffmpegProcess;
		if (p != null && p.isAlive()) {
			p.destroyForcibly();
		}
		cleanCacheDir();
	}

	private void cleanCacheDir() {
		if (segmentCacheDir == null || !Files.isDirectory(segmentCacheDir)) return;
		try (Stream<Path> s = Files.list(segmentCacheDir)) {
			s.filter(p -> p.getFileName().toString().endsWith(".ts"))
				.forEach(p -> {
					try { Files.deleteIfExists(p); } catch (IOException ignored) {}
				});
		} catch (IOException ignored) {}
	}

	private void submitJavaFallbackEncode(RawSlot slot, int bufferSeconds, int targetFps, float jpegQuality) {
		pendingJavaEncodes.incrementAndGet();
		javaEncoderExec.execute(() -> {
			try {
				int w = slot.outW;
				int h = slot.outH;
				int srcW = slot.srcW;
				int srcH = slot.srcH;
				int[] scratch = THREAD_SCRATCH.get();
				if (scratch == null || scratch.length != w * h) {
					scratch = new int[w * h];
					THREAD_SCRATCH.set(scratch);
				}

				byte[] raw = slot.bytes;
				for (int oy = 0; oy < h; oy++) {
					int sy = srcH - 1 - (oy * srcH) / h;
					if (sy < 0) sy = 0;
					int rowBase = sy * srcW;
					int outRow = oy * w;
					for (int ox = 0; ox < w; ox++) {
						int sx = (ox * srcW) / w;
						int idx = (rowBase + sx) * 4;
						// OpenGL RGBA8 byte order: [R, G, B, A] -> TYPE_INT_RGB: (R<<16)|(G<<8)|B
						int r = raw[idx] & 0xFF;
						int g = raw[idx + 1] & 0xFF;
						int b = raw[idx + 2] & 0xFF;
						scratch[outRow + ox] = (r << 16) | (g << 8) | b;
					}
				}

				BufferedImage img = THREAD_IMAGE.get();
				if (img == null || img.getWidth() != w || img.getHeight() != h) {
					img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
					THREAD_IMAGE.set(img);
				}
				int[] imgBuf = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();
				System.arraycopy(scratch, 0, imgBuf, 0, Math.min(scratch.length, imgBuf.length));

				byte[] jpeg = encodeJpeg(img, jpegQuality);
				if (jpeg.length > 0) {
					long cutoff = slot.captureTimeMs - Math.max(5, bufferSeconds) * 1000L;
					int hardCap = Math.max(120, (bufferSeconds + 3) * Math.max(32, targetFps + 4));
					synchronized (fallbackRing) {
						fallbackRing.addLast(new EncodedFrame(slot.captureTimeMs, w, h, jpeg));
						while (!fallbackRing.isEmpty() && fallbackRing.peekFirst().timestampMs() < cutoff) {
							fallbackRing.removeFirst();
						}
						while (fallbackRing.size() > hardCap) {
							fallbackRing.removeFirst();
						}
					}
				}
			} catch (Exception ignored) {
			} finally {
				freeRawPool.offer(slot);
				pendingJavaEncodes.decrementAndGet();
			}
		});
	}

	public int getBufferedFrameCount() {
		synchronized (fallbackRing) {
			return fallbackRing.size();
		}
	}

	public boolean isSaving() {
		return savingBusy.get();
	}

	public void saveClipAsync(Path clipsDir, Consumer<Path> onSaved, Consumer<String> onError) {
		if (!savingBusy.compareAndSet(false, true)) return;

		if (FfmpegHelper.isAvailable()) {
			ioExec.execute(() -> {
				mp4PauseForSave = true;
				try {
					stopMp4Daemon(true);
					Files.createDirectories(clipsDir);
					if (segmentCacheDir == null || !Files.isDirectory(segmentCacheDir)) {
						if (onError != null) onError.accept(dev.pupsvisuals.util.i18n.Lang.t("Буфер MP4 пуст — подождите 2-3 секунды", "MP4 buffer empty — wait 2-3 seconds"));
						return;
					}
					List<Path> segs;
					try (Stream<Path> s = Files.list(segmentCacheDir)) {
						segs = s.filter(p -> p.getFileName().toString().endsWith(".ts"))
							.filter(p -> {
								try { return Files.size(p) > 1024; } catch (IOException e) { return false; }
							})
							.sorted(Comparator.comparingLong(p -> {
								try { return Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0L; }
							}))
							.toList();
					}
					if (segs.isEmpty()) {
						if (onError != null) onError.accept(dev.pupsvisuals.util.i18n.Lang.t("Нет готовых сегментов — подождите пару секунд", "No ready segments — wait a few seconds"));
						return;
					}

					StringBuilder concatUri = new StringBuilder("concat:");
					for (int i = 0; i < segs.size(); i++) {
						if (i > 0) concatUri.append("|");
						concatUri.append(segs.get(i).toAbsolutePath());
					}

					String name = "clip_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date()) + ".mp4";
					Path outMp4 = clipsDir.resolve(name);
					Path ff = FfmpegHelper.findFfmpeg();
					ProcessBuilder pb = new ProcessBuilder(
						ff.toString(), "-y", "-hide_banner", "-loglevel", "error",
						"-i", concatUri.toString(),
						"-c", "copy", "-movflags", "+faststart",
						outMp4.toAbsolutePath().toString()
					);
					pb.redirectErrorStream(true);
					Process concatProc = pb.start();
					byte[] outLog = concatProc.getInputStream().readAllBytes();
					boolean ok = concatProc.waitFor(10, TimeUnit.SECONDS) && concatProc.exitValue() == 0
						&& Files.exists(outMp4) && Files.size(outMp4) > 1024;

					cleanCacheDir();
					if (ok) {
						if (onSaved != null) onSaved.accept(outMp4);
					} else {
						String err = outLog.length > 0 ? new String(outLog).trim() : dev.pupsvisuals.util.i18n.Lang.t("не удалось собрать MP4", "failed to mux MP4");
						if (onError != null) onError.accept(dev.pupsvisuals.util.i18n.Lang.t("Ошибка MP4: ", "MP4 error: ") + err);
					}
				} catch (Exception e) {
					PupsVisuals.LOGGER.error("Failed to export MP4 clip", e);
					if (onError != null) onError.accept(dev.pupsvisuals.util.i18n.Lang.t("Ошибка MP4: ", "MP4 error: ") + e.getMessage());
				} finally {
					mp4PauseForSave = false;
					savingBusy.set(false);
				}
			});
			return;
		}

		// Fallback pure-Java AVI
		List<EncodedFrame> snapshot;
		synchronized (fallbackRing) {
			if (fallbackRing.isEmpty()) {
				savingBusy.set(false);
				if (onError != null) onError.accept(dev.pupsvisuals.util.i18n.Lang.t("Буфер пуст — подождите пару секунд", "Buffer empty — wait a couple seconds"));
				return;
			}
			snapshot = new ArrayList<>(fallbackRing);
		}

		ioExec.execute(() -> {
			try {
				Files.createDirectories(clipsDir);
				String name = "clip_" + new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date()) + ".avi";
				Path outPath = clipsDir.resolve(name);
				writeMjpegAvi(outPath, snapshot);
				if (onSaved != null) onSaved.accept(outPath);
			} catch (Exception e) {
				PupsVisuals.LOGGER.error("Failed to save instant replay AVI", e);
				if (onError != null) onError.accept(dev.pupsvisuals.util.i18n.Lang.t("Ошибка сохранения: ", "Save error: ") + e.getMessage());
			} finally {
				savingBusy.set(false);
			}
		});
	}

	public void clearAndRelease() {
		stopMp4Daemon(false);
		synchronized (fallbackRing) {
			fallbackRing.clear();
		}
		RawSlot old = latestRawSlot.getAndSet(null);
		if (old != null) freeRawPool.offer(old);
		releaseGpuBuffer();
		copyInFlight = false;
	}

	private void releaseGpuBuffer() {
		if (readGpuBuffer != null) {
			try { readGpuBuffer.close(); } catch (Exception ignored) {}
			readGpuBuffer = null;
			bufSrcW = -1;
			bufSrcH = -1;
		}
	}

	private static byte[] encodeJpeg(BufferedImage image, float quality) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream(65536);
		ImageWriter writer = THREAD_WRITER.get();
		if (writer == null) {
			Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
			if (!writers.hasNext()) {
				ImageIO.write(image, "jpeg", baos);
				return baos.toByteArray();
			}
			writer = writers.next();
			THREAD_WRITER.set(writer);
		}
		try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
			writer.setOutput(ios);
			ImageWriteParam param = writer.getDefaultWriteParam();
			if (param.canWriteCompressed()) {
				param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
				param.setCompressionQuality(quality);
			}
			writer.write(null, new IIOImage(image, null, null), param);
		} finally {
			writer.reset();
		}
		return baos.toByteArray();
	}

	private static void writeMjpegAvi(Path file, List<EncodedFrame> frames) throws IOException {
		frames.sort(Comparator.comparingLong(EncodedFrame::timestampMs));
		int n = frames.size();
		EncodedFrame first = frames.get(0);
		int width = first.width();
		int height = first.height();

		frames.removeIf(f -> f.width() != width || f.height() != height);
		n = frames.size();
		if (n == 0) return;

		long spanMs = Math.max(1000L, frames.get(n - 1).timestampMs() - first.timestampMs());
		double avgFps = Math.max(5.0, Math.min(60.0, (n - 1) * 1000.0 / spanMs));
		int usecPerFrame = (int) Math.round(1_000_000.0 / avgFps);
		int rate = (int) Math.round(avgFps * 1000.0);
		int scale = 1000;

		try (RandomAccessFile raf = new RandomAccessFile(file.toFile(), "rw")) {
			raf.setLength(0);
			writeTag(raf, "RIFF");
			long riffSizePos = raf.getFilePointer();
			writeIntLE(raf, 0);
			writeTag(raf, "AVI ");

			writeTag(raf, "LIST");
			long hdrlSizePos = raf.getFilePointer();
			writeIntLE(raf, 0);
			writeTag(raf, "hdrl");

			writeTag(raf, "avih");
			writeIntLE(raf, 56);
			writeIntLE(raf, usecPerFrame);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0x10);
			writeIntLE(raf, n);
			writeIntLE(raf, 0);
			writeIntLE(raf, 1);
			writeIntLE(raf, 0x100000);
			writeIntLE(raf, width);
			writeIntLE(raf, height);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);

			writeTag(raf, "LIST");
			long strlSizePos = raf.getFilePointer();
			writeIntLE(raf, 0);
			writeTag(raf, "strl");

			writeTag(raf, "strh");
			writeIntLE(raf, 56);
			writeTag(raf, "vids");
			writeTag(raf, "MJPG");
			writeIntLE(raf, 0);
			writeShortLE(raf, 0);
			writeShortLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, scale);
			writeIntLE(raf, rate);
			writeIntLE(raf, 0);
			writeIntLE(raf, n);
			writeIntLE(raf, 0x100000);
			writeIntLE(raf, -1);
			writeIntLE(raf, 0);
			writeShortLE(raf, 0);
			writeShortLE(raf, 0);
			writeShortLE(raf, width);
			writeShortLE(raf, height);

			writeTag(raf, "strf");
			writeIntLE(raf, 40);
			writeIntLE(raf, 40);
			writeIntLE(raf, width);
			writeIntLE(raf, height);
			writeShortLE(raf, 1);
			writeShortLE(raf, 24);
			writeTag(raf, "MJPG");
			writeIntLE(raf, width * height * 3);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);

			long endStrl = raf.getFilePointer();
			patchSize(raf, strlSizePos, endStrl);
			patchSize(raf, hdrlSizePos, endStrl);

			writeTag(raf, "LIST");
			long moviSizePos = raf.getFilePointer();
			writeIntLE(raf, 0);
			long moviStart = raf.getFilePointer();
			writeTag(raf, "movi");

			int[] offsets = new int[n];
			int[] sizes = new int[n];
			for (int i = 0; i < n; i++) {
				byte[] jpg = frames.get(i).jpeg();
				offsets[i] = (int) (raf.getFilePointer() - moviStart);
				sizes[i] = jpg.length;
				writeTag(raf, "00dc");
				writeIntLE(raf, jpg.length);
				raf.write(jpg);
				if ((jpg.length & 1) == 1) {
					raf.write(0);
				}
			}

			long endMovi = raf.getFilePointer();
			patchSize(raf, moviSizePos, endMovi);

			writeTag(raf, "idx1");
			writeIntLE(raf, n * 16);
			for (int i = 0; i < n; i++) {
				writeTag(raf, "00dc");
				writeIntLE(raf, 0x10);
				writeIntLE(raf, offsets[i]);
				writeIntLE(raf, sizes[i]);
			}

			long endAll = raf.getFilePointer();
			patchSize(raf, riffSizePos, endAll);
		}
	}

	private static void patchSize(RandomAccessFile raf, long sizeFieldPos, long endPos) throws IOException {
		long cur = raf.getFilePointer();
		raf.seek(sizeFieldPos);
		writeIntLE(raf, (int) (endPos - sizeFieldPos - 4));
		raf.seek(cur);
	}

	private static void writeTag(RandomAccessFile raf, String tag) throws IOException {
		for (int i = 0; i < 4; i++) {
			raf.write(tag.charAt(i));
		}
	}

	private static void writeIntLE(RandomAccessFile raf, int v) throws IOException {
		byte[] b = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array();
		raf.write(b);
	}

	private static void writeShortLE(RandomAccessFile raf, int v) throws IOException {
		raf.write(v & 0xFF);
		raf.write((v >> 8) & 0xFF);
	}
}
