package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.ui.gui.ReplayViewerScreen;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.video.FfmpegHelper;
import dev.pupsvisuals.util.video.VideoClipRecorder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;

/**
 * Постоянный фоновый буфер записи последних N секунд (Instant Replay) вплоть до Full HD 60 FPS без блокировки рендера.
 */
public class InstantReplayModule extends Module {
	public final NumberSetting durationSeconds = addSetting(new NumberSetting("Длина клипа", "Сколько последних секунд сохранять", 30.0, 10.0, 45.0, 5.0, "с"));
	public final NumberSetting recordFps = addSetting(new NumberSetting("FPS записи", "Частота кадров клипа (до 60 FPS)", 60.0, 15.0, 60.0, 5.0));
	public final ModeSetting resolution = addSetting(new ModeSetting("Качество", "Разрешение клипа", "1080p Full HD", "540p", "720p", "1080p Full HD", "Native"));
	public final ModeSetting encodeQuality = addSetting(new ModeSetting("Сжатие", "Баланс чёткости и нагрузки на CPU", "High", "Fast", "Balanced", "High", "Max"));
	public final BindSetting saveClipKey = addSetting(new BindSetting("Клавиша сохранения", "Горячая клавиша сохранения последних секунд", GLFW.GLFW_KEY_F9));
	public final BindSetting openViewerKey = addSetting(new BindSetting("Открыть плеер реплеев", "Клавиша просмотра клипов прямо в игре", GLFW.GLFW_KEY_F10));
	public final BooleanSetting autoSaveOnKill = addSetting(new BooleanSetting("Авто при убийстве", "Сохранять клип автоматически через паузу после килла", true));
	public final NumberSetting postKillDelay = addSetting(new NumberSetting("Задержка после килла", "Сколько доснять после фрага", 2.0, 0.5, 5.0, 0.5, "с"));

	private final VideoClipRecorder recorder = new VideoClipRecorder();
	private long pendingAutoSaveAtMs = 0L;

	public InstantReplayModule() {
		super("InstantReplay", "Запись откатов до Full HD 60 FPS в MP4 + встроенный плеер реплеев", Category.PLAYER, false);
		postKillDelay.visibleWhen(autoSaveOnKill::isEnabled);
	}

	@Override
	protected void onEnable() {
		pendingAutoSaveAtMs = 0L;
		String fmt = FfmpegHelper.isAvailable() ? "MP4 (H.264)" : "AVI";
		PupsVisuals.get().getNotificationManager().push(
			"InstantReplay",
			dev.pupsvisuals.util.i18n.Lang.t("Запись ", "Recording ") + fmt + " (" + resolution.getValue() + ", " + recordFps.getInt() + " FPS)",
			NotificationManager.Type.ENABLE,
			1900L
		);
	}

	@Override
	protected void onDisable() {
		pendingAutoSaveAtMs = 0L;
		recorder.clearAndRelease();
	}

	public void onKillEvent() {
		if (!isEnabled() || !autoSaveOnKill.isEnabled()) return;
		long delayMs = Math.round(postKillDelay.getValue() * 1000.0);
		pendingAutoSaveAtMs = System.currentTimeMillis() + delayMs;
	}

	public void onFrameEnd() {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null && mc.world == null) return;

		int targetH = switch (resolution.getValue()) {
			case "540p" -> 540;
			case "720p" -> 720;
			case "Native", "Full" -> 0;
			default -> 1080; // "1080p Full HD"
		};
		float jpegQuality = switch (encodeQuality.getValue()) {
			case "Fast" -> 0.72f;
			case "Balanced" -> 0.80f;
			case "Max" -> 0.92f;
			default -> 0.86f; // High
		};
		recorder.captureIfDue(recordFps.getInt(), targetH, durationSeconds.getInt(), jpegQuality);

		if (pendingAutoSaveAtMs > 0L && System.currentTimeMillis() >= pendingAutoSaveAtMs) {
			pendingAutoSaveAtMs = 0L;
			saveNow(dev.pupsvisuals.util.i18n.Lang.t("Убийство", "Kill"));
		}
	}

	public void handleKey(int keyCode) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (keyCode >= 0 && keyCode == openViewerKey.getKey() && mc.currentScreen == null) {
			mc.setScreen(new ReplayViewerScreen(null));
			return;
		}
		if (!isEnabled()) return;
		if (keyCode >= 0 && keyCode == saveClipKey.getKey()) {
			saveNow(dev.pupsvisuals.util.i18n.Lang.t("Ручной клип", "Manual clip"));
		}
	}

	public void saveNow(String reason) {
		if (!isEnabled()) {
			PupsVisuals.get().getNotificationManager().push("InstantReplay", dev.pupsvisuals.util.i18n.Lang.t("Сначала включите InstantReplay", "Enable InstantReplay first"), NotificationManager.Type.DISABLE, 1800L);
			return;
		}
		Path clipsDir = FabricLoader.getInstance().getGameDir().resolve("clips");
		PupsVisuals.get().getNotificationManager().push("InstantReplay", dev.pupsvisuals.util.i18n.Lang.t("Сохранение клипа (" + reason + ")...", "Saving clip (" + reason + ")..."), NotificationManager.Type.INFO, 1500L);
		recorder.saveClipAsync(
			clipsDir,
			savedPath -> PupsVisuals.get().getNotificationManager().push(dev.pupsvisuals.util.i18n.Lang.t("Клип сохранён", "Clip saved"), "clips/" + savedPath.getFileName(), NotificationManager.Type.SUCCESS, 2600L),
			err -> PupsVisuals.get().getNotificationManager().push("InstantReplay", err, NotificationManager.Type.DISABLE, 2200L)
		);
	}
}
