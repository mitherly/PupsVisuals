package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class TotemPopModule extends Module {
	public final BooleanSetting notify = addSetting(new BooleanSetting("Уведомление", "Показывать тост-сообщение с числом попов", true));
	public final BooleanSetting shockwave = addSetting(new BooleanSetting("Волна и искры", "3D взрыв частиц и кольца вокруг игрока", true));

	private static class PopBurst {
		final double x, y, z;
		final long startMs;
		final List<Spark> sparks = new ArrayList<>(24);

		PopBurst(double x, double y, double z) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.startMs = System.currentTimeMillis();
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			for (int i = 0; i < 24; i++) {
				double a = rng.nextDouble(0, Math.PI * 2.0);
				double spd = rng.nextDouble(2.0, 5.2);
				sparks.add(new Spark(
					x, y + 1.0, z,
					Math.cos(a) * spd, rng.nextDouble(1.0, 4.5), Math.sin(a) * spd,
					rng.nextBoolean() ? 0xFFFACC15 : 0xFF22C55E
				));
			}
		}
	}

	private static class Spark {
		double x, y, z, vx, vy, vz;
		final int col;

		Spark(double x, double y, double z, double vx, double vy, double vz, int col) {
			this.x = x; this.y = y; this.z = z;
			this.vx = vx; this.vy = vy; this.vz = vz;
			this.col = col;
		}
	}

	private final Map<UUID, Integer> popCounts = new HashMap<>();
	private final List<PopBurst> bursts = new ArrayList<>();
	private long lastNanos = System.nanoTime();

	public TotemPopModule() {
		super("TotemPop", "Эффектный 3D взрыв и счётчик сработавших тотемов", Category.COMBAT, true);
	}

	public void onTotemPop(Entity entity) {
		if (!isEnabled() || entity == null) return;
		int count = 1;
		if (entity instanceof PlayerEntity p) {
			count = popCounts.getOrDefault(p.getUuid(), 0) + 1;
			popCounts.put(p.getUuid(), count);
		}
		if (notify.isEnabled()) {
			PupsVisuals.get().getNotificationManager().push(
				"Totem Pop",
				entity.getName().getString() + dev.pupsvisuals.util.i18n.Lang.t(" сжёг тотем (#", " popped totem (#") + count + ")",
				NotificationManager.Type.INFO,
				2400L
			);
		}
		if (shockwave.isEnabled()) {
			bursts.add(new PopBurst(entity.getX(), entity.getY(), entity.getZ()));
		}
	}

	public void onEntityDeath(Entity entity) {
		if (entity instanceof PlayerEntity p) {
			popCounts.remove(p.getUuid());
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || bursts.isEmpty()) {
			lastNanos = System.nanoTime();
			return;
		}
		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastNanos) / 1_000_000_000.0, 0.05);
		lastNanos = nowNanos;
		long now = System.currentTimeMillis();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		for (int i = bursts.size() - 1; i >= 0; i--) {
			PopBurst b = bursts.get(i);
			long age = now - b.startMs;
			if (age >= 1100L) {
				bursts.remove(i);
				continue;
			}
			double t = age / 1100.0;
			float eased = (float) Easing.EASE_OUT_CUBIC.apply(t);
			float alpha = 1.0f - (float) t;

			float r = 0.25f + 2.4f * eased;
			Render3D.drawHorizontalGlowRing(
				matrices, consumers, camPos, b.x, b.y + 0.12 + eased * 0.4, b.z,
				Math.max(0.05f, r - 0.35f), r,
				ColorUtils.withAlpha(0xFFFACC15, 0),
				ColorUtils.withAlpha(theme.getPrimary(), Math.round(220 * alpha)),
				36, false
			);

			for (Spark s : b.sparks) {
				s.vy -= 7.5 * dt;
				s.x += s.vx * dt;
				s.y += s.vy * dt;
				s.z += s.vz * dt;
				Render3D.drawBillboardDiamond(
					matrices, consumers, camPos, camRot, s.x, s.y, s.z,
					0.12f * alpha, (float) (t * 6.0),
					ColorUtils.withAlpha(s.col, Math.round(240 * alpha)),
					ColorUtils.withAlpha(s.col, 0)
				);
			}
		}
	}
}
