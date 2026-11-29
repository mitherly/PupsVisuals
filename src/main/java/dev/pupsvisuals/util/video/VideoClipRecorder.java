package dev.pupsvisuals.util.video;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.pupsvisuals.PupsVisuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Кольцевой буфер видеозаписи через асинхронный GpuBuffer readback и RIFF MJPEG (.avi) без фризов.
 */
public final class VideoClipRecorder {
	private record EncodedFrame(long timestampMs, int width, int height, byte[] jpeg) {}

	private static final int MAX_POOL = 2;

	private final Deque<EncodedFrame> ringBuffer = new ArrayDeque<>();
	private final AtomicBoolean encodingBusy = new AtomicBoolean(false);
	private final AtomicBoolean savingBusy = new AtomicBoolean(false);

	private final ExecutorService encoderExec = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "PupsVisuals-ReplayEncoder");
		t.setDaemon(true);
		return t;
	});
	private final ExecutorService ioExec = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "PupsVisuals-ReplayWriter");
		t.setDaemon(true);
		return t;
	});

	private GpuBuffer readGpuBuffer;
	private int bufSrcW = -1;
	private int bufSrcH = -1;
	private boolean copyInFlight = false;
	private long lastCaptureMs = 0L;

	private int[] scratchPixels;
	private BufferedImage reusableImage;
	private int imgW = -1, imgH = -1;

	public void captureIfDue(int targetFps, int maxTargetHeight, int bufferSeconds) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.getFramebuffer() == null) return;

		long now = System.currentTimeMillis();
		long intervalMs = Math.max(25L, 1000L / Math.max(10, targetFps));
		if (copyInFlight || encodingBusy.get() || now - lastCaptureMs < intervalMs) return;

		Framebuffer fb = mc.getFramebuffer();
		GpuTexture color = fb.getColorAttachment();
		int srcW = fb.textureWidth;
		int srcH = fb.textureHeight;
		if (color == null || srcW <= 8 || srcH <= 8) return;

		int step = maxTargetHeight > 0 ? Math.max(1, (int) Math.floor(srcH / (double) maxTargetHeight)) : 1;
		int outW = Math.max(2, (srcW / step) & ~1);
		int outH = Math.max(2, (srcH / step) & ~1);

		long neededBytes = (long) srcW * srcH * color.getFormat().pixelSize();
		if (readGpuBuffer == null || bufSrcW != srcW || bufSrcH != srcH) {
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

		if (scratchPixels == null || scratchPixels.length != outW * outH) {
			scratchPixels = new int[outW * outH];
		}

		lastCaptureMs = now;
		copyInFlight = true;
		final GpuBuffer targetBuf = readGpuBuffer;
		final int pixelBytes = color.getFormat().pixelSize();
		final CommandEncoder enc = RenderSystem.getDevice().createCommandEncoder();

		enc.copyTextureToBuffer(color, targetBuf, 0, () -> {
			try (GpuBuffer.MappedView mv = enc.mapBuffer(targetBuf, true, false)) {
				ByteBuffer data = mv.data();
				int[] dst = scratchPixels;
				if (dst != null && dst.length >= outW * outH) {
					for (int oy = 0; oy < outH; oy++) {
						int sy = srcH - 1 - oy * step;
						if (sy < 0) sy = 0;
						int rowBase = sy * srcW;
						int outRow = oy * outW;
						for (int ox = 0; ox < outW; ox++) {
							int sx = ox * step;
							int abgr = data.getInt((rowBase + sx) * pixelBytes);
							dst[outRow + ox] = abgr & 0x00FFFFFF;
						}
					}
					int[] frameCopy = dst.clone();
					submitEncode(frameCopy, outW, outH, System.currentTimeMillis(), bufferSeconds);
				}
			} catch (Exception ignored) {
			} finally {
				copyInFlight = false;
			}
		}, 0);
	}

	private void submitEncode(int[] pixels, int w, int h, long timestampMs, int bufferSeconds) {
		if (!encodingBusy.compareAndSet(false, true)) return;
		encoderExec.execute(() -> {
			try {
				if (reusableImage == null || imgW != w || imgH != h) {
					reusableImage = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
					imgW = w;
					imgH = h;
				}
				int[] imgBuf = ((DataBufferInt) reusableImage.getRaster().getDataBuffer()).getData();
				System.arraycopy(pixels, 0, imgBuf, 0, Math.min(pixels.length, imgBuf.length));

				byte[] jpeg = encodeJpeg(reusableImage, 0.80f);
				if (jpeg.length > 0) {
					long cutoff = timestampMs - Math.max(5, bufferSeconds) * 1000L;
					synchronized (ringBuffer) {
						ringBuffer.addLast(new EncodedFrame(timestampMs, w, h, jpeg));
						while (!ringBuffer.isEmpty() && ringBuffer.peekFirst().timestampMs() < cutoff) {
							ringBuffer.removeFirst();
						}
						int hardCap = Math.max(60, (bufferSeconds + 2) * 32);
						while (ringBuffer.size() > hardCap) {
							ringBuffer.removeFirst();
						}
					}
				}
			} catch (Exception ignored) {
			} finally {
				encodingBusy.set(false);
			}
		});
	}

	public int getBufferedFrameCount() {
		synchronized (ringBuffer) {
			return ringBuffer.size();
		}
	}

	public boolean isSaving() {
		return savingBusy.get();
	}

	public void saveClipAsync(Path clipsDir, Consumer<Path> onSaved, Consumer<String> onError) {
		if (!savingBusy.compareAndSet(false, true)) return;
		List<EncodedFrame> snapshot;
		synchronized (ringBuffer) {
			if (ringBuffer.isEmpty()) {
				savingBusy.set(false);
				if (onError != null) onError.accept("Буфер пуст — подождите пару секунд");
				return;
			}
			snapshot = new ArrayList<>(ringBuffer);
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
				if (onError != null) onError.accept("Ошибка сохранения: " + e.getMessage());
			} finally {
				savingBusy.set(false);
			}
		});
	}

	public void clearAndRelease() {
		synchronized (ringBuffer) {
			ringBuffer.clear();
		}
		releaseGpuBuffer();
		copyInFlight = false;
	}

	private void releaseGpuBuffer() {
		if (readGpuBuffer != null) {
			try {
				readGpuBuffer.close();
			} catch (Exception ignored) {
			}
			readGpuBuffer = null;
			bufSrcW = -1;
			bufSrcH = -1;
		}
	}

	private static byte[] encodeJpeg(BufferedImage image, float quality) throws IOException {
		ByteArrayOutputStream baos = new ByteArrayOutputStream(32768);
		Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
		if (!writers.hasNext()) {
			ImageIO.write(image, "jpeg", baos);
			return baos.toByteArray();
		}
		ImageWriter writer = writers.next();
		try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
			writer.setOutput(ios);
			ImageWriteParam param = writer.getDefaultWriteParam();
			if (param.canWriteCompressed()) {
				param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
				param.setCompressionQuality(quality);
			}
			writer.write(null, new IIOImage(image, null, null), param);
		} finally {
			writer.dispose();
		}
		return baos.toByteArray();
	}

	/**
	 * Пишет стандартный RIFF MJPEG AVI с индексом idx1 — проигрывается без внешних кодеков.
	 */
	private static void writeMjpegAvi(Path file, List<EncodedFrame> frames) throws IOException {
		int n = frames.size();
		EncodedFrame first = frames.get(0);
		int width = first.width();
		int height = first.height();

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

			// LIST hdrl
			writeTag(raf, "LIST");
			long hdrlSizePos = raf.getFilePointer();
			writeIntLE(raf, 0);
			writeTag(raf, "hdrl");

			// avih
			writeTag(raf, "avih");
			writeIntLE(raf, 56);
			writeIntLE(raf, usecPerFrame);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0);
			writeIntLE(raf, 0x10); // AVIF_HASINDEX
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

			// LIST strl
			writeTag(raf, "LIST");
			long strlSizePos = raf.getFilePointer();
			writeIntLE(raf, 0);
			writeTag(raf, "strl");

			// strh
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

			// strf (BITMAPINFOHEADER 40 bytes)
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

			// LIST movi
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

			// idx1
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
