package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.video.VideoClipRecorder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;

/**
 * Постоянный фоновый буфер записи последних N секунд (Instant Replay) без блокировки рендера.
 */
public class InstantReplayModule extends Module {
	public final NumberSetting durationSeconds = addSetting(new NumberSetting("Длина клипа", "Сколько последних секунд сохранять", 30.0, 10.0, 45.0, 5.0, "с"));
	public final NumberSetting recordFps = addSetting(new NumberSetting("FPS записи", "Частота кадров клипа", 20.0, 15.0, 30.0, 5.0));
	public final ModeSetting resolution = addSetting(new ModeSetting("Качество", "Разрешение клипа", "540p", "540p", "720p", "Full"));
	public final BindSetting saveClipKey = addSetting(new BindSetting("Клавиша сохранения", "Горячая клавиша сохранения последних секунд", GLFW.GLFW_KEY_F9));
	public final BooleanSetting autoSaveOnKill = addSetting(new BooleanSetting("Авто при убийстве", "Сохранять клип автоматически через 2с после килла", true));
	public final NumberSetting postKillDelay = addSetting(new NumberSetting("Задержка после килла", "Сколько доснять после фрага", 2.0, 0.5, 5.0, 0.5, "с"));

	private final VideoClipRecorder recorder = new VideoClipRecorder();
	private long pendingAutoSaveAtMs = 0L;

	public InstantReplayModule() {
		super("InstantReplay", "Буфер записи последних 30 секунд игры (clips/*.avi)", Category.PLAYER, false);
		postKillDelay.visibleWhen(autoSaveOnKill::isEnabled);
	}

	@Override
	protected void onEnable() {
		pendingAutoSaveAtMs = 0L;
		PupsVisuals.get().getNotificationManager().push("InstantReplay", "Буфер записи 30с запущен", NotificationManager.Type.ENABLE, 1800L);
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
			case "720p" -> 720;
			case "Full" -> 0;
			default -> 540;
		};
		recorder.captureIfDue(recordFps.getInt(), targetH, durationSeconds.getInt());

		if (pendingAutoSaveAtMs > 0L && System.currentTimeMillis() >= pendingAutoSaveAtMs) {
			pendingAutoSaveAtMs = 0L;
			saveNow("Kill");
		}
	}

	public void handleKey(int keyCode) {
		if (!isEnabled()) return;
		if (keyCode >= 0 && keyCode == saveClipKey.getKey()) {
			saveNow("Ручной клип");
		}
	}

	public void saveNow(String reason) {
		if (!isEnabled()) {
			PupsVisuals.get().getNotificationManager().push("InstantReplay", "Сначала включите InstantReplay", NotificationManager.Type.DISABLE, 1800L);
			return;
		}
		Path clipsDir = FabricLoader.getInstance().getGameDir().resolve("clips");
		PupsVisuals.get().getNotificationManager().push("InstantReplay", "Сохранение клипа (" + reason + ")...", NotificationManager.Type.INFO, 1500L);
		recorder.saveClipAsync(
			clipsDir,
			savedPath -> PupsVisuals.get().getNotificationManager().push("Клип сохранён", "clips/" + savedPath.getFileName(), NotificationManager.Type.SUCCESS, 2600L),
			err -> PupsVisuals.get().getNotificationManager().push("InstantReplay", err, NotificationManager.Type.DISABLE, 2200L)
		);
	}
}
