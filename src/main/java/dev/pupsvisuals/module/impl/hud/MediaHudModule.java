package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Постоянный WinRT-воркер для музыки: без повторных запусков PowerShell (без фризов),
 * с получением обложки трека и мгновенным управлением (Prev / Play-Pause / Next).
 */
public class MediaHudModule extends Module {
	public static final Identifier ALBUM_ART_TEX = Identifier.of(PupsVisuals.MOD_ID, "dynamic/media_album_art");

	public final BooleanSetting showAlbumArt = addSetting(new BooleanSetting("Обложка трека", "Показывать обложку альбома", true));
	public final BooleanSetting showArtist = addSetting(new BooleanSetting("Исполнитель", "Показывать имя автора трека", true));
	public final BooleanSetting animatedBars = addSetting(new BooleanSetting("Эквалайзер", "Анимация полос под музыку", true));

	private static final String WINRT_DAEMON_SCRIPT = """
		$OutputEncoding = [System.Text.Encoding]::UTF8
		[Console]::InputEncoding = [System.Text.Encoding]::UTF8
		[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
		Add-Type -AssemblyName System.Runtime.WindowsRuntime
		$asTaskGeneric = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
		$asTaskAction = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
		function Await($WinRtTask, $ResultType) {
		    try {
		        $asTask = $asTaskGeneric.MakeGenericMethod($ResultType)
		        $netTask = $asTask.Invoke($null, @($WinRtTask))
		        $netTask.Wait(1500) | Out-Null
		        if ($netTask.IsCompleted) { return $netTask.Result }
		    } catch {}
		    return $null
		}
		[Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime] | Out-Null
		[Windows.Storage.Streams.IRandomAccessStreamWithContentType,Windows.Storage.Streams,ContentType=WindowsRuntime] | Out-Null
		$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
		$script:lastKey = ""
		while ($null -ne ($cmd = [Console]::In.ReadLine())) {
		    $cmd = $cmd.Trim()
		    if ($cmd -eq "QUIT") { break }
		    if (-not $mgr) {
		        $mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
		    }
		    if (-not $mgr) {
		        [Console]::Out.WriteLine("NONE")
		        [Console]::Out.Flush()
		        continue
		    }
		    $s = $mgr.GetCurrentSession()
		    if ($s -and $cmd -eq "PREV") {
		        $null = Await ($s.TrySkipPreviousAsync()) ([bool])
		        Start-Sleep -Milliseconds 110
		        $s = $mgr.GetCurrentSession()
		    } elseif ($s -and $cmd -eq "NEXT") {
		        $null = Await ($s.TrySkipNextAsync()) ([bool])
		        Start-Sleep -Milliseconds 110
		        $s = $mgr.GetCurrentSession()
		    } elseif ($s -and $cmd -eq "PLAYPAUSE") {
		        $null = Await ($s.TryTogglePlayPauseAsync()) ([bool])
		        Start-Sleep -Milliseconds 80
		        $s = $mgr.GetCurrentSession()
		    }
		    if (-not $s) {
		        $script:lastKey = ""
		        [Console]::Out.WriteLine("NONE")
		        [Console]::Out.Flush()
		        continue
		    }
		    $props = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
		    $pb = $s.GetPlaybackInfo()
		    if (-not $props) {
		        $script:lastKey = ""
		        [Console]::Out.WriteLine("NONE")
		        [Console]::Out.Flush()
		        continue
		    }
		    $tStr = if ($props.Title) { $props.Title } else { "" }
		    $aStr = if ($props.Artist) { $props.Artist } else { "" }
		    $status = if ($pb) { "$($pb.PlaybackStatus)" } else { "Closed" }
		    $key = "$tStr`n$aStr"
		    if ($key -ne $script:lastKey) {
		        $script:lastKey = $key
		        $tB64 = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes($tStr))
		        $aB64 = [Convert]::ToBase64String([System.Text.Encoding]::UTF8.GetBytes($aStr))
		        $artB64 = ""
		        if ($props.Thumbnail) {
		            try {
		                $stream = Await ($props.Thumbnail.OpenReadAsync()) ([Windows.Storage.Streams.IRandomAccessStreamWithContentType])
		                if ($stream) {
		                    $ns = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream)
		                    $ms = New-Object System.IO.MemoryStream
		                    $ns.CopyTo($ms)
		                    if ($ms.Length -gt 0 -and $ms.Length -lt 3145728) {
		                        $artB64 = [Convert]::ToBase64String($ms.ToArray())
		                    }
		                    $ms.Dispose()
		                    $ns.Dispose()
		                    $stream.Dispose()
		                }
		            } catch {}
		        }
		        [Console]::Out.WriteLine("TRACK|||$tB64|||$aB64|||$status|||$artB64")
		    } else {
		        [Console]::Out.WriteLine("SAME|||$status")
		    }
		    [Console]::Out.Flush()
		}
		""";

	private static final String ENCODED_DAEMON = Base64.getEncoder()
		.encodeToString(WINRT_DAEMON_SCRIPT.getBytes(StandardCharsets.UTF_16LE));

	private static final Object WAKE_LOCK = new Object();
	private static final ConcurrentLinkedQueue<String> COMMAND_QUEUE = new ConcurrentLinkedQueue<>();
	private static final AtomicBoolean WORKER_STARTED = new AtomicBoolean(false);

	private static volatile String mediaTitle = "";
	private static volatile String mediaArtist = "";
	private static volatile boolean mediaPlaying = false;
	private static volatile boolean hasTrackInfo = false;
	private static volatile boolean albumArtReady = false;
	private static volatile long lastPollRequestMs = 0L;

	public MediaHudModule() {
		super("MediaHUD", "Виджет текущего трека с обложкой из Windows Media", Category.HUD, false);
	}

	public static void pollIfNeeded() {
		lastPollRequestMs = System.currentTimeMillis();
		if (WORKER_STARTED.compareAndSet(false, true)) {
			Thread t = new Thread(MediaHudModule::runPersistentWorker, "PupsVisuals-MediaWorker");
			t.setDaemon(true);
			t.start();
		}
	}

	public static void previousTrack() {
		enqueueCommand("PREV");
	}

	public static void togglePlayPause() {
		enqueueCommand("PLAYPAUSE");
	}

	public static void nextTrack() {
		enqueueCommand("NEXT");
	}

	private static void enqueueCommand(String cmd) {
		pollIfNeeded();
		COMMAND_QUEUE.add(cmd);
		synchronized (WAKE_LOCK) {
			WAKE_LOCK.notifyAll();
		}
	}

	private static void runPersistentWorker() {
		while (true) {
			Process proc = null;
			try {
				proc = new ProcessBuilder(
					"powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden",
					"-EncodedCommand", ENCODED_DAEMON
				).redirectErrorStream(false).start();

				BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(proc.getOutputStream(), StandardCharsets.UTF_8));
				BufferedReader reader = new BufferedReader(new InputStreamReader(proc.getInputStream(), StandardCharsets.UTF_8));

				long lastPollSent = 0L;
				while (proc.isAlive()) {
					long now = System.currentTimeMillis();
					boolean recentlyUsed = (now - lastPollRequestMs) < 10000L;
					String cmd = COMMAND_QUEUE.poll();

					if (cmd == null && recentlyUsed && (now - lastPollSent) >= 1200L) {
						cmd = "POLL";
					}

					if (cmd != null) {
						lastPollSent = now;
						writer.write(cmd);
						writer.newLine();
						writer.flush();

						String line = readCleanLine(reader);
						if (line == null) break;
						handleDaemonLine(line);
					} else {
						synchronized (WAKE_LOCK) {
							WAKE_LOCK.wait(350L);
						}
					}
				}
			} catch (InterruptedException ignored) {
				break;
			} catch (Exception ignored) {
				mediaPlaying = false;
			} finally {
				if (proc != null && proc.isAlive()) {
					proc.destroyForcibly();
				}
			}
			try {
				Thread.sleep(2000L);
			} catch (InterruptedException e) {
				break;
			}
		}
	}

	private static String readCleanLine(BufferedReader reader) throws Exception {
		String line;
		while ((line = reader.readLine()) != null) {
			String trimmed = line.trim();
			if (!trimmed.isEmpty() && !trimmed.startsWith("#<")) {
				return trimmed;
			}
		}
		return null;
	}

	private static void handleDaemonLine(String line) {
		if ("NONE".equals(line)) {
			mediaPlaying = false;
			hasTrackInfo = false;
			mediaTitle = "";
			mediaArtist = "";
			clearAlbumArt();
			return;
		}
		if (line.startsWith("SAME|||")) {
			String status = line.substring(7).trim();
			hasTrackInfo = !mediaTitle.isEmpty();
			mediaPlaying = hasTrackInfo && status.equalsIgnoreCase("Playing");
			return;
		}
		if (line.startsWith("TRACK|||")) {
			String[] parts = line.split("\\|\\|\\|", -1);
			String title = decodeUtf8B64(parts.length > 1 ? parts[1] : "");
			String artist = decodeUtf8B64(parts.length > 2 ? parts[2] : "");
			String status = parts.length > 3 ? parts[3].trim() : "";
			String artB64 = parts.length > 4 ? parts[4].trim() : "";

			mediaTitle = title;
			mediaArtist = artist;
			hasTrackInfo = !title.isEmpty();
			mediaPlaying = hasTrackInfo && status.equalsIgnoreCase("Playing");

			if (!artB64.isEmpty()) {
				updateAlbumArtAsync(artB64);
			} else {
				clearAlbumArt();
			}
		}
	}

	private static String decodeUtf8B64(String b64) {
		if (b64 == null || b64.isEmpty()) return "";
		try {
			return new String(Base64.getDecoder().decode(b64), StandardCharsets.UTF_8).trim();
		} catch (Exception e) {
			return "";
		}
	}

	private static void updateAlbumArtAsync(String artB64) {
		try {
			byte[] raw = Base64.getDecoder().decode(artB64);
			BufferedImage src = ImageIO.read(new ByteArrayInputStream(raw));
			if (src == null) {
				clearAlbumArt();
				return;
			}
			BufferedImage scaled = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = scaled.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.drawImage(src, 0, 0, 64, 64, null);
			g.dispose();

			ByteArrayOutputStream pngOut = new ByteArrayOutputStream(8192);
			ImageIO.write(scaled, "png", pngOut);
			byte[] pngBytes = pngOut.toByteArray();

			MinecraftClient mc = MinecraftClient.getInstance();
			mc.execute(() -> {
				try {
					NativeImage nativeImg = NativeImage.read(new ByteArrayInputStream(pngBytes));
					if (albumArtReady) {
						mc.getTextureManager().destroyTexture(ALBUM_ART_TEX);
						albumArtReady = false;
					}
					NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "pupsvisuals_album_art", nativeImg);
					mc.getTextureManager().registerTexture(ALBUM_ART_TEX, tex);
					albumArtReady = true;
				} catch (Exception ignored) {
					albumArtReady = false;
				}
			});
		} catch (Exception ignored) {
			clearAlbumArt();
		}
	}

	private static void clearAlbumArt() {
		if (!albumArtReady) return;
		albumArtReady = false;
		MinecraftClient mc = MinecraftClient.getInstance();
		mc.execute(() -> {
			try {
				mc.getTextureManager().destroyTexture(ALBUM_ART_TEX);
			} catch (Exception ignored) {
			}
		});
	}

	public static boolean hasActiveTrack() {
		return mediaPlaying && !mediaTitle.isEmpty();
	}

	public static boolean hasTrackMetadata() {
		return hasTrackInfo && !mediaTitle.isEmpty();
	}

	public static boolean isPlaying() {
		return mediaPlaying;
	}

	public static boolean hasAlbumArt() {
		return albumArtReady;
	}

	public static String getMediaTitle() {
		return mediaTitle;
	}

	public static String getMediaArtist() {
		return mediaArtist;
	}

	public static void drawAlbumArt(DrawContext ctx, float x, float y, float size, int tint) {
		if (!albumArtReady || size <= 1.0f) return;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		float s = size / 64.0f;
		ctx.getMatrices().scale(s, s);
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, ALBUM_ART_TEX, 0, 0, 0.0f, 0.0f, 64, 64, 64, 64, tint);
		ctx.getMatrices().popMatrix();
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		pollIfNeeded();

		boolean active = hasTrackMetadata();
		if (!active && !editorMode) {
			bounds.setWidth(156.0f);
			bounds.setHeight(32.0f);
			return;
		}

		String title = active ? mediaTitle : dev.pupsvisuals.util.i18n.Lang.tr("Now Playing");
		String artist = active ? (mediaArtist.isEmpty() ? "Windows Media" : mediaArtist) : dev.pupsvisuals.util.i18n.Lang.t("Включите трек в системе", "Play media on your PC");
		if (title.length() > 22) title = title.substring(0, 21) + "…";
		if (artist.length() > 26) artist = artist.substring(0, 25) + "…";

		float w1 = FontRenderer2D.widthScaled(title, 0.82f, FontRenderer2D.Weight.BOLD);
		float w2 = showArtist.isEnabled() ? FontRenderer2D.widthScaled(artist, 0.70f, FontRenderer2D.Weight.MEDIUM) : 0.0f;
		float leftPad = (showAlbumArt.isEnabled() && hasAlbumArt()) ? 34.0f : 28.0f;
		float width = Math.max(146.0f, Math.max(w1, w2) + leftPad + 12.0f);
		float height = showArtist.isEnabled() ? 32.0f : 22.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(10);

		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 95),
			ColorUtils.withAlpha(c1, Math.round(30 * theme.getGlowIntensity())),
			7.0f
		);

		if (showAlbumArt.isEnabled() && hasAlbumArt()) {
			float artSize = showArtist.isEnabled() ? 22.0f : 16.0f;
			float artY = y + (height - artSize) * 0.5f;
			drawAlbumArt(ctx, x + 6.0f, artY, artSize, 0xFFFFFFFF);
			Render2D.roundedOutline(ctx, x + 6.0f, artY, artSize, artSize, 3.0f, 0.8f, ColorUtils.withAlpha(theme.getBorder(), 140));
		} else {
			float eqX = x + 9.0f;
			float eqBaseY = y + height - 6.0f;
			double t = (System.currentTimeMillis() % 4000L) * 0.006;
			for (int i = 0; i < 4; i++) {
				float h = animatedBars.isEnabled() && mediaPlaying
					? 4.0f + 8.0f * (float) (0.5 + 0.5 * Math.sin(t * 2.2 + i * 1.4))
					: (4.0f + (i % 2) * 3.5f);
				Render2D.roundedRectVertical(ctx, eqX + i * 3.2f, eqBaseY - h, 2.0f, h, 1.0f, c1, c2);
			}
		}

		if (showArtist.isEnabled()) {
			FontRenderer2D.drawScaled(ctx, title, x + leftPad, y + 6.5f, 0.82f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
			FontRenderer2D.drawScaled(ctx, artist, x + leftPad, y + 17.5f, 0.70f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
		} else {
			FontRenderer2D.drawScaled(ctx, title, x + leftPad, y + 7.0f, 0.80f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
		}
	}
}
