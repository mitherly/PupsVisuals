package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.entity.LivingEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public class AutoScreenshotModule extends Module {
	public final BooleanSetting onKillSetting = addSetting(new BooleanSetting("При убийстве", "Автоскриншот когда цель погибает", true));
	public final BooleanSetting onDeathSetting = addSetting(new BooleanSetting("При смерти", "Автоскриншот при гибели игрока", true));
	public final BooleanSetting onlyPlayers = addSetting(new BooleanSetting("Только игроки", "Скринить только PvP-убийства игроков", false));
	public final BooleanSetting showNotif = addSetting(new BooleanSetting("Уведомление", "Показывать тост об успешном скриншоте", true));
	public final NumberSetting delayMs = addSetting(new NumberSetting("Задержка", "Пауза перед снимком, чтобы сработал эффект", 120.0, 0.0, 600.0, 20.0, "мс"));

	private final Map<LivingEntity, Long> trackedTargets = new HashMap<>();
	private final Set<Integer> capturedEntityIds = new HashSet<>();
	private long pendingAtMs = 0L;
	private String pendingPrefix = null;
	private boolean wasDead = false;

	public AutoScreenshotModule() {
		super("AutoScreenshot", "Автоматически делает скриншот при убийстве цели или смерти", Category.HUD, false);
	}

	public void trackAttack(LivingEntity target) {
		if (!isEnabled() || !onKillSetting.isEnabled() || target == null) return;
		if (onlyPlayers.isEnabled() && !(target instanceof net.minecraft.entity.player.PlayerEntity)) return;
		trackedTargets.put(target, System.currentTimeMillis());
	}

	public void onKill(LivingEntity target) {
		if (!isEnabled() || !onKillSetting.isEnabled() || target == null) return;
		if (!capturedEntityIds.add(target.getId())) return;
		scheduleCapture("kill");
	}

	public void onPlayerDeath() {
		if (!isEnabled() || !onDeathSetting.isEnabled()) return;
		scheduleCapture("death");
	}

	private void scheduleCapture(String prefix) {
		this.pendingPrefix = prefix;
		this.pendingAtMs = System.currentTimeMillis() + Math.round(delayMs.getValue());
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) {
			trackedTargets.clear();
			wasDead = false;
			return;
		}

		boolean dead = mc.player.isDead();
		if (dead && !wasDead) {
			onPlayerDeath();
		}
		wasDead = dead;

		if (trackedTargets.isEmpty()) return;
		long now = System.currentTimeMillis();
		Iterator<Map.Entry<LivingEntity, Long>> it = trackedTargets.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<LivingEntity, Long> entry = it.next();
			LivingEntity entity = entry.getKey();
			if (!entity.isAlive()) {
				onKill(entity);
				it.remove();
			} else if (now - entry.getValue() > 6500L || entity.isRemoved()) {
				it.remove();
			}
		}
		if (capturedEntityIds.size() > 64) {
			capturedEntityIds.clear();
		}
	}

	public void captureOnRenderEnd() {
		if (!isEnabled() || pendingPrefix == null) return;
		if (System.currentTimeMillis() < pendingAtMs) return;

		String prefix = pendingPrefix;
		pendingPrefix = null;

		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || mc.getFramebuffer() == null || mc.runDirectory == null) return;

		String filename = "pups_" + prefix + "_" + System.currentTimeMillis() + ".png";
		ScreenshotRecorder.saveScreenshot(mc.runDirectory, filename, mc.getFramebuffer(), 1, msg -> {
			if (!showNotif.isEnabled()) return;
			mc.execute(() -> {
				PupsVisuals app = PupsVisuals.get();
				if (app != null) {
					String title = "kill".equals(prefix) ? "Kill Screenshot" : "Death Screenshot";
					app.getNotificationManager().push(title, filename, NotificationManager.Type.SUCCESS, 2600L);
				}
			});
		});
	}
}
