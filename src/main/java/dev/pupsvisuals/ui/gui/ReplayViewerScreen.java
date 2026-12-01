package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.i18n.Lang;
import dev.pupsvisuals.util.video.FfmpegHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class ReplayViewerScreen extends Screen {
	private static final Identifier VIDEO_TEX_ID = Identifier.of(PupsVisuals.MOD_ID, "dynamic/replay_frame");
	private static final Pattern DUR_PATTERN = Pattern.compile("Duration:\\s*(\\d+):(\\d+):(\\d+(?:\\.\\d+)?)");
	private static final Pattern RES_PATTERN = Pattern.compile(",\\s*(\\d{2,4})x(\\d{2,4})(?:\\s|\\[|,)");
	private static final Pattern FPS_PATTERN = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(?:fps|tbr)");

	private record ClipEntry(Path path, String name, boolean mp4, long modifiedMs, long sizeKb) {}

	private record AviIndex(int width, int height, double fps, long[] offsets, int[] sizes) {}

	private record RectHit(float x, float y, float w, float h) {
		boolean contains(double mx, double my) {
			return mx >= x && mx <= x + w && my >= y && my <= y + h;
		}
	}

	private final Screen parent;
	private final Path clipsDir;
	private final List<ClipEntry> entries = new ArrayList<>();
	private int selectedIndex = -1;
	private float listScroll = 0.0f;
	private float maxListScroll = 0.0f;

	private volatile boolean playing = true;
	private volatile double playbackSpeed = 1.0;
	private volatile double durationSec = 0.0;
	private volatile double currentSec = 0.0;
	private volatile int sourceWidth = 0;
	private volatile int sourceHeight = 0;
	private volatile double sourceFps = 30.0;
	private volatile String statusText = "";

	private int texWidth = 0;
	private int texHeight = 0;
	private NativeImageBackedTexture videoTexture;
	private final AtomicReference<byte[]> pendingRgbaFrame = new AtomicReference<>(null);
	private final AtomicLong streamEpoch = new AtomicLong(0);
	private Thread decoderThread;
	private volatile Process activeFfmpegDecode;

	private boolean scrubbing = false;
	private RectHit timelineHit = new RectHit(0, 0, 0, 0);
	private RectHit canvasHit = new RectHit(0, 0, 0, 0);
	private RectHit closeHit = new RectHit(0, 0, 0, 0);
	private RectHit refreshHit = new RectHit(0, 0, 0, 0);
	private RectHit playPauseHit = new RectHit(0, 0, 0, 0);
	private RectHit back5Hit = new RectHit(0, 0, 0, 0);
	private RectHit fwd5Hit = new RectHit(0, 0, 0, 0);
	private RectHit speedHit = new RectHit(0, 0, 0, 0);
	private RectHit convertHit = new RectHit(0, 0, 0, 0);
	private RectHit folderHit = new RectHit(0, 0, 0, 0);
	private RectHit deleteHit = new RectHit(0, 0, 0, 0);

	public ReplayViewerScreen(Screen parent) {
		super(Text.literal("Плеер реплеев"));
		this.parent = parent;
		this.clipsDir = FabricLoader.getInstance().getGameDir().resolve("clips");
	}

	@Override
	protected void init() {
		refreshFiles();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
	}

	private void refreshFiles() {
		Path prevSelected = (selectedIndex >= 0 && selectedIndex < entries.size()) ? entries.get(selectedIndex).path() : null;
		entries.clear();
		if (Files.isDirectory(clipsDir)) {
			try (Stream<Path> s = Files.list(clipsDir)) {
				s.filter(Files::isRegularFile)
					.filter(p -> {
						String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
						return n.endsWith(".mp4") || n.endsWith(".avi");
					})
					.forEach(p -> {
						try {
							String name = p.getFileName().toString();
							long mod = Files.getLastModifiedTime(p).toMillis();
							long kb = Math.max(1L, Files.size(p) / 1024L);
							entries.add(new ClipEntry(p, name, name.toLowerCase(Locale.ROOT).endsWith(".mp4"), mod, kb));
						} catch (IOException ignored) {}
					});
			} catch (IOException ignored) {}
		}
		entries.sort(Comparator.comparingLong(ClipEntry::modifiedMs).reversed());

		if (entries.isEmpty()) {
			stopPlayback();
			selectedIndex = -1;
			statusText = "";
			return;
		}
		int match = 0;
		if (prevSelected != null) {
			for (int i = 0; i < entries.size(); i++) {
				if (entries.get(i).path().equals(prevSelected)) {
					match = i;
					break;
				}
			}
		}
		selectIndex(match);
	}

	private void selectIndex(int idx) {
		if (idx < 0 || idx >= entries.size()) return;
		stopPlayback();
		selectedIndex = idx;
		playing = true;
		currentSec = 0.0;
		durationSec = 0.0;
		statusText = Lang.t("Загрузка клипа...", "Loading clip...");
		startStreamFrom(entries.get(idx), 0.0);
	}

	private void seekTo(double targetSec) {
		if (selectedIndex < 0 || selectedIndex >= entries.size()) return;
		double maxT = Math.max(0.0, durationSec - 0.15);
		double clamped = MathHelper.clamp(targetSec, 0.0, maxT);
		stopDecoderThreadOnly();
		currentSec = clamped;
		startStreamFrom(entries.get(selectedIndex), clamped);
	}

	private void startStreamFrom(ClipEntry entry, double startSec) {
		long epoch = streamEpoch.incrementAndGet();
		decoderThread = new Thread(() -> {
			if (entry.mp4()) {
				streamMp4(entry.path(), startSec, epoch);
			} else {
				streamAvi(entry.path(), startSec, epoch);
			}
		}, "PupsVisuals-ReplayPlayer");
		decoderThread.setDaemon(true);
		decoderThread.start();
	}

	private void streamMp4(Path mp4Path, double startSec, long epoch) {
		Path ff = FfmpegHelper.findFfmpeg();
		if (ff == null) {
			statusText = Lang.t("Нужен FFmpeg для MP4 (есть в CapCut или config/pupsvisuals/ffmpeg.exe)", "FFmpeg required for MP4 (CapCut or config/pupsvisuals/ffmpeg.exe)");
			return;
		}
		probeMp4Metadata(ff, mp4Path);
		if (streamEpoch.get() != epoch) return;

		int sw = sourceWidth > 0 ? sourceWidth : 1280;
		int sh = sourceHeight > 0 ? sourceHeight : 720;
		double scale = Math.min(1.0, Math.min(854.0 / sw, 480.0 / sh));
		int pw = Math.max(2, ((int) Math.round(sw * scale)) & ~1);
		int ph = Math.max(2, ((int) Math.round(sh * scale)) & ~1);
		double fps = sourceFps > 1.0 ? sourceFps : 30.0;

		double sec = startSec;
		while (streamEpoch.get() == epoch) {
			ProcessBuilder pb = new ProcessBuilder(
				ff.toString(), "-hide_banner", "-loglevel", "error",
				"-ss", String.format(Locale.US, "%.2f", sec),
				"-i", mp4Path.toAbsolutePath().toString(),
				"-vf", "scale=" + pw + ":" + ph + ":flags=bilinear",
				"-f", "rawvideo", "-pix_fmt", "rgba",
				"pipe:1"
			);
			pb.redirectError(ProcessBuilder.Redirect.DISCARD);
			Process p = null;
			try {
				p = pb.start();
				activeFfmpegDecode = p;
				statusText = "";

				int frameBytes = pw * ph * 4;
				byte[] frameBuf = new byte[frameBytes];
				InputStream is = p.getInputStream();
				double baseSec = sec;
				long frameIndex = 0;
				long lastTimeNs = System.nanoTime();
				double clockAcc = 0.0;

				while (streamEpoch.get() == epoch) {
					if (frameIndex > 0 && !playing) {
						LockSupport.parkNanos(15_000_000L);
						lastTimeNs = System.nanoTime();
						continue;
					}

					int read = readExact(is, frameBuf, frameBytes);
					if (read < frameBytes) {
						break; // EOF -> loop cleanly back to 0.0s
					}

					byte[] packet = packHeaderFrame(pw, ph, frameBuf);
					pendingRgbaFrame.set(packet);

					frameIndex++;
					currentSec = Math.min(Math.max(0.1, durationSec), baseSec + frameIndex / fps);

					double stepSec = 1.0 / (fps * Math.max(0.25, playbackSpeed));
					clockAcc += stepSec;
					long elapsedNs = System.nanoTime() - lastTimeNs;
					long targetNs = Math.round(clockAcc * 1_000_000_000.0);
					if (targetNs > elapsedNs + 500_000L) {
						LockSupport.parkNanos(targetNs - elapsedNs);
					}
					if (elapsedNs > targetNs + 250_000_000L) {
						lastTimeNs = System.nanoTime();
						clockAcc = 0.0;
					}
				}
			} catch (Exception e) {
				if (streamEpoch.get() == epoch) {
					statusText = Lang.t("Ошибка чтения MP4: ", "MP4 read error: ") + e.getMessage();
				}
				break;
			} finally {
				if (p != null && p.isAlive()) p.destroyForcibly();
				if (activeFfmpegDecode == p) activeFfmpegDecode = null;
			}

			if (streamEpoch.get() != epoch) break;
			sec = 0.0; // seamless loop replay
			currentSec = 0.0;
		}
	}

	private void streamAvi(Path aviPath, double startSec, long epoch) {
		try {
			AviIndex index = parseAviIndex(aviPath);
			if (index == null || index.offsets.length == 0) {
				statusText = Lang.t("Повреждённый или пустой AVI клип", "Corrupt or empty AVI clip");
				return;
			}
			sourceWidth = index.width;
			sourceHeight = index.height;
			sourceFps = index.fps;
			durationSec = index.offsets.length / Math.max(1.0, index.fps);
			statusText = "";

			int frameIdx = MathHelper.clamp((int) Math.floor(startSec * index.fps), 0, index.offsets.length - 1);
			boolean showedSeekFrame = false;
			try (RandomAccessFile raf = new RandomAccessFile(aviPath.toFile(), "r")) {
				long lastTimeNs = System.nanoTime();
				double clockAcc = 0.0;

				while (streamEpoch.get() == epoch) {
					if (showedSeekFrame && !playing) {
						LockSupport.parkNanos(15_000_000L);
						lastTimeNs = System.nanoTime();
						continue;
					}

					raf.seek(index.offsets[frameIdx]);
					byte[] jpg = new byte[index.sizes[frameIdx]];
					raf.readFully(jpg);

					BufferedImage img = ImageIO.read(new ByteArrayInputStream(jpg));
					if (img != null) {
						int pw = img.getWidth();
						int ph = img.getHeight();
						byte[] rgba = new byte[8 + pw * ph * 4];
						putIntBE(rgba, 0, pw);
						putIntBE(rgba, 4, ph);
						int ptr = 8;
						for (int y = 0; y < ph; y++) {
							for (int x = 0; x < pw; x++) {
								int rgb = img.getRGB(x, y);
								rgba[ptr++] = (byte) ((rgb >>> 16) & 0xFF);
								rgba[ptr++] = (byte) ((rgb >>> 8) & 0xFF);
								rgba[ptr++] = (byte) (rgb & 0xFF);
								rgba[ptr++] = (byte) 0xFF;
							}
						}
						pendingRgbaFrame.set(rgba);
					}

					currentSec = frameIdx / Math.max(1.0, index.fps);
					showedSeekFrame = true;
					frameIdx++;
					if (frameIdx >= index.offsets.length) {
						frameIdx = 0;
						currentSec = 0.0;
					}

					double stepSec = 1.0 / (index.fps * Math.max(0.25, playbackSpeed));
					clockAcc += stepSec;
					long elapsedNs = System.nanoTime() - lastTimeNs;
					long targetNs = Math.round(clockAcc * 1_000_000_000.0);
					if (targetNs > elapsedNs + 500_000L) {
						LockSupport.parkNanos(targetNs - elapsedNs);
					}
					if (elapsedNs > targetNs + 250_000_000L) {
						lastTimeNs = System.nanoTime();
						clockAcc = 0.0;
					}
				}
			}
		} catch (Exception e) {
			if (streamEpoch.get() == epoch) {
				statusText = Lang.t("Ошибка AVI: ", "AVI error: ") + e.getMessage();
			}
		}
	}

	private void probeMp4Metadata(Path ff, Path mp4) {
		try {
			ProcessBuilder pb = new ProcessBuilder(ff.toString(), "-hide_banner", "-i", mp4.toAbsolutePath().toString());
			pb.redirectErrorStream(true);
			Process p = pb.start();
			String out = new String(p.getInputStream().readAllBytes());
			p.waitFor(3, TimeUnit.SECONDS);

			Matcher dm = DUR_PATTERN.matcher(out);
			if (dm.find()) {
				int hh = Integer.parseInt(dm.group(1));
				int mm = Integer.parseInt(dm.group(2));
				double ss = Double.parseDouble(dm.group(3));
				durationSec = hh * 3600.0 + mm * 60.0 + ss;
			}
			Matcher rm = RES_PATTERN.matcher(out);
			if (rm.find()) {
				sourceWidth = Integer.parseInt(rm.group(1));
				sourceHeight = Integer.parseInt(rm.group(2));
			}
			Matcher fm = FPS_PATTERN.matcher(out);
			if (fm.find()) {
				sourceFps = Double.parseDouble(fm.group(1));
			}
		} catch (Exception ignored) {}
	}

	private void applyPendingVideoFrame() {
		byte[] packet = pendingRgbaFrame.getAndSet(null);
		if (packet == null || packet.length < 8) return;

		int w = getIntBE(packet, 0);
		int h = getIntBE(packet, 4);
		if (w <= 0 || h <= 0 || packet.length < 8 + w * h * 4) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		if (videoTexture == null || texWidth != w || texHeight != h) {
			clearVideoTexture();
			videoTexture = new NativeImageBackedTexture(() -> "pupsvisuals_replay_frame", w, h, false);
			mc.getTextureManager().registerTexture(VIDEO_TEX_ID, videoTexture);
			texWidth = w;
			texHeight = h;
		}

		NativeImage img = videoTexture.getImage();
		if (img == null) return;
		int ptr = 8;
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				int r = packet[ptr++] & 0xFF;
				int g = packet[ptr++] & 0xFF;
				int b = packet[ptr++] & 0xFF;
				ptr++; // alpha ignored -> solid frame
				img.setColorArgb(x, y, (0xFF << 24) | (r << 16) | (g << 8) | b);
			}
		}
		videoTexture.upload();
	}

	private void stopDecoderThreadOnly() {
		streamEpoch.incrementAndGet();
		Process p = activeFfmpegDecode;
		if (p != null && p.isAlive()) {
			p.destroyForcibly();
		}
		activeFfmpegDecode = null;
		Thread t = decoderThread;
		if (t != null) {
			t.interrupt();
			decoderThread = null;
		}
		pendingRgbaFrame.set(null);
	}

	private void stopPlayback() {
		stopDecoderThreadOnly();
		clearVideoTexture();
	}

	private void clearVideoTexture() {
		texWidth = 0;
		texHeight = 0;
		if (videoTexture != null) {
			MinecraftClient.getInstance().getTextureManager().destroyTexture(VIDEO_TEX_ID);
			videoTexture = null;
		}
	}

	@Override
	public void close() {
		stopPlayback();
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public void removed() {
		stopPlayback();
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		applyPendingVideoFrame();

		Render2D.roundedRect(ctx, 0, 0, width, height, 0.0f, ColorUtils.rgba(6, 7, 11, 168));
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(16);

		float winW = Math.min(586.0f, Math.max(450.0f, width - 28.0f));
		float winH = Math.min(352.0f, Math.max(258.0f, height - 28.0f));
		float winX = Math.round((width - winW) * 0.5f);
		float winY = Math.round((height - winH) * 0.5f);

		Render2D.glow(ctx, winX - 2.0f, winY - 2.0f, winW + 4.0f, winH + 4.0f, 13.0f, 12.0f, 0x70000000);
		Render2D.roundedRect(ctx, winX, winY, winW, winH, 11.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 244));
		Render2D.roundedOutline(ctx, winX, winY, winW, winH, 11.0f, 1.0f, 0x16FFFFFF);

		// Header
		Render2D.drawLogo(ctx, winX + 14.0f, winY + 10.0f, 16.0f, c1);
		FontRenderer2D.drawScaled(ctx, Lang.t("Реплеи и клипы", "Replays & Clips"), winX + 36.0f, winY + 13.5f, theme.getTextPrimary(), 0.88f, FontRenderer2D.Weight.BOLD);

		ClipEntry activeClip = (selectedIndex >= 0 && selectedIndex < entries.size()) ? entries.get(selectedIndex) : null;
		if (activeClip != null && sourceWidth > 0) {
			String meta = String.format(Locale.US, "%dx%d • %.0f FPS • %.1f MB",
				sourceWidth, sourceHeight, sourceFps, activeClip.sizeKb() / 1024.0);
			FontRenderer2D.drawScaled(ctx, meta, winX + 136.0f, winY + 14.5f, 0xFF7B8098, 0.72f, FontRenderer2D.Weight.MEDIUM);
		}

		closeHit = new RectHit(winX + winW - 72.0f, winY + 9.0f, 58.0f, 19.0f);
		refreshHit = new RectHit(winX + winW - 140.0f, winY + 9.0f, 62.0f, 19.0f);
		drawActionBtn(ctx, mouseX, mouseY, refreshHit, Lang.t("Обновить", "Refresh"), false, c1);
		drawActionBtn(ctx, mouseX, mouseY, closeHit, Lang.t("Закрыть", "Close"), false, c1);
		Render2D.roundedRect(ctx, winX + 12.0f, winY + 35.0f, winW - 24.0f, 1.0f, 0.0f, 0x10FFFFFF);

		// Left list
		float listX = winX + 12.0f;
		float listY = winY + 42.0f;
		float listW = 160.0f;
		float listH = winH - 54.0f;
		Render2D.roundedRect(ctx, listX, listY, listW, listH, 7.5f, 0xFF12131C);
		Render2D.roundedOutline(ctx, listX, listY, listW, listH, 7.5f, 1.0f, 0x10FFFFFF);

		float rowH = 29.0f;
		maxListScroll = Math.max(0.0f, entries.size() * rowH - (listH - 8.0f));
		listScroll = MathHelper.clamp(listScroll, 0.0f, maxListScroll);

		if (entries.isEmpty()) {
			FontRenderer2D.drawCenteredScaled(ctx, Lang.t("Нет клипов в clips/", "No clips in clips/"), listX + listW * 0.5f, listY + listH * 0.48f,
				0xFF70748B, 0.74f, FontRenderer2D.Weight.MEDIUM);
		} else {
			ctx.enableScissor(Math.round(listX), Math.round(listY + 2.0f), Math.round(listX + listW), Math.round(listY + listH - 2.0f));
			SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm");
			for (int i = 0; i < entries.size(); i++) {
				ClipEntry ce = entries.get(i);
				float ry = listY + 4.0f + i * rowH - listScroll;
				if (ry + rowH < listY || ry > listY + listH) continue;

				boolean sel = i == selectedIndex;
				boolean hov = mxIn(mouseX, mouseY, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f);
				Render2D.roundedRect(ctx, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f, 5.5f,
					sel ? ColorUtils.withAlpha(c1, 48) : (hov ? 0xFF1E202E : 0xFF171822));
				Render2D.roundedOutline(ctx, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f, 5.5f, 1.0f,
					sel ? c1 : 0x0EFFFFFF);

				// Format badge MP4 / AVI
				String ext = ce.mp4 ? "MP4" : "AVI";
				int extCol = ce.mp4 ? c1 : 0xFF38BDF8;
				Render2D.roundedRect(ctx, listX + 9.0f, ry + 5.0f, 22.0f, 10.5f, 3.0f, ColorUtils.withAlpha(extCol, 45));
				FontRenderer2D.drawCenteredScaled(ctx, ext, listX + 20.0f, ry + 6.8f, ColorUtils.brighten(extCol, 0.35f), 0.58f, FontRenderer2D.Weight.BOLD);

				String cleanName = ce.name.replace("clip_", "").replace(".mp4", "").replace(".avi", "");
				FontRenderer2D.drawScaled(ctx, trim(cleanName, listW - 44.0f, 0.72f), listX + 35.0f, ry + 5.5f,
					sel ? 0xFFFFFFFF : 0xFFC5C9DB, 0.72f, FontRenderer2D.Weight.SEMIBOLD);

				String sub = fmt.format(new Date(ce.modifiedMs)) + String.format(Locale.US, " • %.1f MB", ce.sizeKb / 1024.0);
				FontRenderer2D.drawScaled(ctx, sub, listX + 9.0f, ry + 16.5f, 0xFF70748B, 0.64f, FontRenderer2D.Weight.MEDIUM);
			}
			ctx.disableScissor();
		}

		// Right video canvas
		float vidX = listX + listW + 10.0f;
		float vidY = listY;
		float vidW = winX + winW - 12.0f - vidX;
		float vidH = listH - 48.0f;
		canvasHit = new RectHit(vidX, vidY, vidW, vidH);

		Render2D.roundedRect(ctx, vidX, vidY, vidW, vidH, 7.5f, 0xFF0B0C12);
		Render2D.roundedOutline(ctx, vidX, vidY, vidW, vidH, 7.5f, 1.0f, 0x14FFFFFF);

		if (videoTexture != null && texWidth > 0 && texHeight > 0) {
			float availW = vidW - 8.0f;
			float availH = vidH - 8.0f;
			float aspect = texWidth / (float) texHeight;
			float drawW = availW;
			float drawH = drawW / aspect;
			if (drawH > availH) {
				drawH = availH;
				drawW = drawH * aspect;
			}
			float dx = vidX + (vidW - drawW) * 0.5f;
			float dy = vidY + (vidH - drawH) * 0.5f;

			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(dx, dy);
			ctx.getMatrices().scale(drawW / texWidth, drawH / texHeight);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, VIDEO_TEX_ID, 0, 0, 0.0f, 0.0f, texWidth, texHeight, texWidth, texHeight, 0xFFFFFFFF);
			ctx.getMatrices().popMatrix();

			if (!playing) {
				Render2D.circle(ctx, vidX + vidW * 0.5f, vidY + vidH * 0.5f, 18.0f, 0xB8101016);
				Render2D.ring(ctx, vidX + vidW * 0.5f, vidY + vidH * 0.5f, 18.0f, 1.2f, c1);
				FontRenderer2D.drawCenteredScaled(ctx, Lang.t("ПАУЗА", "PAUSED"), vidX + vidW * 0.5f, vidY + vidH * 0.5f - 3.5f,
					0xFFFFFFFF, 0.72f, FontRenderer2D.Weight.BOLD);
			}
		} else {
			String msg = !statusText.isEmpty() ? statusText : (activeClip == null ? Lang.t("Выберите клип слева", "Select a clip on the left") : Lang.t("Загрузка...", "Loading..."));
			FontRenderer2D.drawCenteredScaled(ctx, trim(msg, vidW - 24.0f, 0.78f),
				vidX + vidW * 0.5f, vidY + vidH * 0.5f - 4.0f, 0xFF8C90A6, 0.78f, FontRenderer2D.Weight.MEDIUM);
		}

		// Timeline scrubber bar
		float timeY = vidY + vidH + 6.0f;
		float trackW = vidW - 76.0f;
		timelineHit = new RectHit(vidX, timeY - 3.0f, trackW, 14.0f);
		Render2D.roundedRect(ctx, vidX, timeY + 2.0f, trackW, 4.0f, 2.0f, 0xFF232534);
		double total = Math.max(0.1, durationSec);
		float frac = (float) MathHelper.clamp(currentSec / total, 0.0, 1.0);
		if (frac > 0.005f) {
			Render2D.roundedRectHorizontal(ctx, vidX, timeY + 2.0f, Math.max(4.0f, trackW * frac), 4.0f, 2.0f, c1, c2);
		}
		Render2D.circle(ctx, vidX + trackW * frac, timeY + 4.0f, 4.5f, 0xFFFFFFFF);

		String timeTxt = formatSec(currentSec) + " / " + formatSec(durationSec);
		FontRenderer2D.drawScaled(ctx, timeTxt, vidX + trackW + 8.0f, timeY + 0.5f, 0xFFC5C9DB, 0.68f, FontRenderer2D.Weight.SEMIBOLD);

		// Bottom transport buttons
		float barY = timeY + 18.0f;
		float bx = vidX;
		playPauseHit = new RectHit(bx, barY, 54.0f, 21.0f);
		drawActionBtn(ctx, mouseX, mouseY, playPauseHit, playing ? Lang.t("Пауза", "Pause") : Lang.t("Играть", "Play"), true, c1);
		bx += 58.0f;

		back5Hit = new RectHit(bx, barY, 34.0f, 21.0f);
		drawActionBtn(ctx, mouseX, mouseY, back5Hit, Lang.t("-5с", "-5s"), false, c1);
		bx += 38.0f;

		fwd5Hit = new RectHit(bx, barY, 34.0f, 21.0f);
		drawActionBtn(ctx, mouseX, mouseY, fwd5Hit, Lang.t("+5с", "+5s"), false, c1);
		bx += 38.0f;

		speedHit = new RectHit(bx, barY, 36.0f, 21.0f);
		String spdStr = playbackSpeed == 0.5 ? "0.5x" : (playbackSpeed == 2.0 ? "2x" : "1x");
		drawActionBtn(ctx, mouseX, mouseY, speedHit, spdStr, false, c1);
		bx += 40.0f;

		if (activeClip != null && !activeClip.mp4 && FfmpegHelper.isAvailable()) {
			convertHit = new RectHit(bx, barY, 56.0f, 21.0f);
			drawActionBtn(ctx, mouseX, mouseY, convertHit, Lang.t("В MP4", "To MP4"), false, c1);
		} else {
			convertHit = new RectHit(0, 0, 0, 0);
		}

		deleteHit = new RectHit(vidX + vidW - 56.0f, barY, 56.0f, 21.0f);
		folderHit = new RectHit(deleteHit.x - 56.0f, barY, 52.0f, 21.0f);
		drawActionBtn(ctx, mouseX, mouseY, folderHit, Lang.t("Папка", "Folder"), false, c1);
		drawActionBtn(ctx, mouseX, mouseY, deleteHit, Lang.t("Удалить", "Delete"), false, 0xFFE11D48);
	}

	private void drawActionBtn(DrawContext ctx, int mx, int my, RectHit r, String label, boolean accent, int c1) {
		boolean hov = r.contains(mx, my);
		int bg = accent ? ColorUtils.withAlpha(c1, hov ? 225 : 190) : (hov ? 0xFF252738 : 0xFF1A1B27);
		Render2D.roundedRect(ctx, r.x, r.y, r.w, r.h, 5.5f, bg);
		Render2D.roundedOutline(ctx, r.x, r.y, r.w, r.h, 5.5f, 1.0f, accent ? ColorUtils.brighten(c1, 0.2f) : 0x18FFFFFF);
		FontRenderer2D.drawCenteredScaled(ctx, label, r.x + r.w * 0.5f, r.y + (r.h - 7.5f) * 0.5f,
			accent || hov ? 0xFFFFFFFF : 0xFFC5C9DB, 0.70f, FontRenderer2D.Weight.SEMIBOLD);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
		listScroll = MathHelper.clamp(listScroll - (float) vAmount * 18.0f, 0.0f, maxListScroll);
		return true;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return super.mouseClicked(click, doubled);
		double mx = click.x();
		double my = click.y();

		if (closeHit.contains(mx, my)) {
			close();
			return true;
		}
		if (refreshHit.contains(mx, my)) {
			refreshFiles();
			return true;
		}
		if (timelineHit.contains(mx, my) && durationSec > 0.1) {
			scrubbing = true;
			double frac = MathHelper.clamp((mx - timelineHit.x) / Math.max(1.0f, timelineHit.w), 0.0, 1.0);
			seekTo(frac * durationSec);
			return true;
		}
		if (canvasHit.contains(mx, my) || playPauseHit.contains(mx, my)) {
			playing = !playing;
			return true;
		}
		if (back5Hit.contains(mx, my)) {
			seekTo(currentSec - 5.0);
			return true;
		}
		if (fwd5Hit.contains(mx, my)) {
			seekTo(currentSec + 5.0);
			return true;
		}
		if (speedHit.contains(mx, my)) {
			playbackSpeed = playbackSpeed == 1.0 ? 0.5 : (playbackSpeed == 0.5 ? 2.0 : 1.0);
			return true;
		}
		if (folderHit.contains(mx, my)) {
			try {
				Files.createDirectories(clipsDir);
				Util.getOperatingSystem().open(clipsDir);
			} catch (IOException ignored) {}
			return true;
		}
		if (convertHit.contains(mx, my) && selectedIndex >= 0 && selectedIndex < entries.size()) {
			convertSelectedAviToMp4(entries.get(selectedIndex));
			return true;
		}
		if (deleteHit.contains(mx, my) && selectedIndex >= 0 && selectedIndex < entries.size()) {
			Path target = entries.get(selectedIndex).path();
			stopPlayback();
			try {
				Files.deleteIfExists(target);
				PupsVisuals.get().getNotificationManager().push(Lang.t("Реплеи", "Replays"), Lang.t("Клип удалён", "Clip deleted"), NotificationManager.Type.INFO, 1600L);
			} catch (IOException ignored) {}
			refreshFiles();
			return true;
		}

		// Clip list selection
		float winW = Math.min(586.0f, Math.max(450.0f, width - 28.0f));
		float winH = Math.min(352.0f, Math.max(258.0f, height - 28.0f));
		float winX = Math.round((width - winW) * 0.5f);
		float winY = Math.round((height - winH) * 0.5f);
		float listX = winX + 12.0f;
		float listY = winY + 42.0f;
		float listW = 160.0f;
		float listH = winH - 54.0f;
		float rowH = 29.0f;

		if (mxIn(mx, my, listX, listY, listW, listH)) {
			for (int i = 0; i < entries.size(); i++) {
				float ry = listY + 4.0f + i * rowH - listScroll;
				if (mxIn(mx, my, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f)) {
					selectIndex(i);
					return true;
				}
			}
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double deltaX, double deltaY) {
		if (scrubbing && click.button() == 0 && durationSec > 0.1) {
			double frac = MathHelper.clamp((click.x() - timelineHit.x) / Math.max(1.0f, timelineHit.w), 0.0, 1.0);
			seekTo(frac * durationSec);
			return true;
		}
		return super.mouseDragged(click, deltaX, deltaY);
	}

	@Override
	public boolean mouseReleased(Click click) {
		scrubbing = false;
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();
		if (key == GLFW.GLFW_KEY_ESCAPE) {
			close();
			return true;
		}
		if (key == GLFW.GLFW_KEY_SPACE) {
			playing = !playing;
			return true;
		}
		if (key == GLFW.GLFW_KEY_LEFT) {
			seekTo(currentSec - 3.0);
			return true;
		}
		if (key == GLFW.GLFW_KEY_RIGHT) {
			seekTo(currentSec + 3.0);
			return true;
		}
		return super.keyPressed(input);
	}

	private void convertSelectedAviToMp4(ClipEntry ce) {
		Path ff = FfmpegHelper.findFfmpeg();
		if (ff == null || ce == null || ce.mp4) return;
		Path outMp4 = ce.path.resolveSibling(ce.name.replaceAll("\\.[aA][vV][iI]$", ".mp4"));
		PupsVisuals.get().getNotificationManager().push(Lang.t("Реплеи", "Replays"), Lang.t("Конвертация AVI -> MP4...", "Converting AVI -> MP4..."), NotificationManager.Type.INFO, 1800L);
		Thread t = new Thread(() -> {
			try {
				String enc = FfmpegHelper.getBestH264Encoder();
				List<String> cmd = new ArrayList<>();
				cmd.add(ff.toString());
				cmd.add("-y"); cmd.add("-hide_banner"); cmd.add("-loglevel"); cmd.add("error");
				cmd.add("-i"); cmd.add(ce.path.toAbsolutePath().toString());
				cmd.addAll(FfmpegHelper.buildEncoderArgs(enc, 30));
				cmd.add("-movflags"); cmd.add("+faststart");
				cmd.add(outMp4.toAbsolutePath().toString());
				ProcessBuilder pb = new ProcessBuilder(cmd);
				pb.redirectErrorStream(true);
				Process p = pb.start();
				p.getInputStream().readAllBytes();
				boolean ok = p.waitFor(20, TimeUnit.SECONDS) && p.exitValue() == 0 && Files.exists(outMp4);
				MinecraftClient.getInstance().execute(() -> {
					if (ok) {
						PupsVisuals.get().getNotificationManager().push(Lang.t("Реплеи", "Replays"), Lang.t("Создан ", "Created ") + outMp4.getFileName(), NotificationManager.Type.SUCCESS, 2000L);
						refreshFiles();
					} else {
						PupsVisuals.get().getNotificationManager().push(Lang.t("Реплеи", "Replays"), Lang.t("Ошибка конвертации AVI", "AVI conversion error"), NotificationManager.Type.DISABLE, 2000L);
					}
				});
			} catch (Exception ignored) {}
		}, "PupsVisuals-AviConvert");
		t.setDaemon(true);
		t.start();
	}

	private static AviIndex parseAviIndex(Path aviPath) {
		try (RandomAccessFile raf = new RandomAccessFile(aviPath.toFile(), "r")) {
			long len = raf.length();
			if (len < 256) return null;
			byte[] hdr = new byte[(int) Math.min(len, 4096)];
			raf.readFully(hdr);
			ByteBuffer bb = ByteBuffer.wrap(hdr).order(ByteOrder.LITTLE_ENDIAN);

			int width = 0, height = 0;
			double fps = 30.0;
			int avihOff = findTag(hdr, "avih", 0, hdr.length);
			if (avihOff >= 0 && avihOff + 40 < hdr.length) {
				int usec = bb.getInt(avihOff + 8);
				if (usec > 0) fps = Math.max(5.0, Math.min(60.0, 1_000_000.0 / usec));
				width = bb.getInt(avihOff + 40);
				height = bb.getInt(avihOff + 44);
			}

			long pos = 12;
			long moviDataStart = -1;
			List<Long> offs = new ArrayList<>();
			List<Integer> szs = new ArrayList<>();
			byte[] fourcc = new byte[4];
			byte[] intBuf = new byte[4];

			while (pos + 8 <= len) {
				raf.seek(pos);
				raf.readFully(fourcc);
				raf.readFully(intBuf);
				String id = new String(fourcc);
				int size = ByteBuffer.wrap(intBuf).order(ByteOrder.LITTLE_ENDIAN).getInt();
				if (size < 0 || pos + 8L + size > len) break;

				if ("LIST".equals(id)) {
					raf.readFully(fourcc);
					String listType = new String(fourcc);
					if ("movi".equals(listType)) {
						moviDataStart = pos + 12;
						long chunkPos = pos + 12;
						long listEnd = pos + 8L + size;
						while (chunkPos + 8 <= listEnd) {
							raf.seek(chunkPos);
							raf.readFully(fourcc);
							raf.readFully(intBuf);
							String cid = new String(fourcc);
							int csz = ByteBuffer.wrap(intBuf).order(ByteOrder.LITTLE_ENDIAN).getInt();
							if (csz < 0 || chunkPos + 8L + csz > listEnd) break;
							if ("00dc".equals(cid) && csz > 16) {
								offs.add(chunkPos + 8);
								szs.add(csz);
							}
							chunkPos += 8L + ((csz + 1L) & ~1L);
						}
					}
					pos += 8L + ((size + 1L) & ~1L);
				} else {
					pos += 8L + ((size + 1L) & ~1L);
				}
			}

			if (moviDataStart < 0 || offs.isEmpty()) return null;
			long[] oArr = new long[offs.size()];
			int[] sArr = new int[szs.size()];
			for (int i = 0; i < offs.size(); i++) {
				oArr[i] = offs.get(i);
				sArr[i] = szs.get(i);
			}
			return new AviIndex(width > 0 ? width : 1280, height > 0 ? height : 720, fps, oArr, sArr);
		} catch (Exception e) {
			return null;
		}
	}

	private static int findTag(byte[] buf, String tag, int start, int end) {
		byte b0 = (byte) tag.charAt(0), b1 = (byte) tag.charAt(1), b2 = (byte) tag.charAt(2), b3 = (byte) tag.charAt(3);
		for (int i = start; i <= end - 4; i++) {
			if (buf[i] == b0 && buf[i + 1] == b1 && buf[i + 2] == b2 && buf[i + 3] == b3) return i;
		}
		return -1;
	}

	private static int readExact(InputStream is, byte[] dst, int len) throws IOException {
		int total = 0;
		while (total < len) {
			int r = is.read(dst, total, len - total);
			if (r < 0) break;
			total += r;
		}
		return total;
	}

	private static byte[] packHeaderFrame(int w, int h, byte[] rgba) {
		byte[] packet = new byte[8 + rgba.length];
		putIntBE(packet, 0, w);
		putIntBE(packet, 4, h);
		System.arraycopy(rgba, 0, packet, 8, rgba.length);
		return packet;
	}

	private static void putIntBE(byte[] b, int off, int v) {
		b[off] = (byte) (v >>> 24);
		b[off + 1] = (byte) (v >>> 16);
		b[off + 2] = (byte) (v >>> 8);
		b[off + 3] = (byte) v;
	}

	private static int getIntBE(byte[] b, int off) {
		return ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16) | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
	}

	private static String formatSec(double sec) {
		int s = Math.max(0, (int) Math.floor(sec));
		return String.format(Locale.US, "%02d:%02d", s / 60, s % 60);
	}

	private static boolean mxIn(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	private static String trim(String text, float maxWidth, float scale) {
		if (text == null || text.isEmpty()) return "";
		if (FontRenderer2D.widthScaled(text, scale, FontRenderer2D.Weight.MEDIUM) <= maxWidth) return text;
		String s = text;
		while (s.length() > 1 && FontRenderer2D.widthScaled(s + "..", scale, FontRenderer2D.Weight.MEDIUM) > maxWidth) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "..";
	}
}
