package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.hud.KillBannerModule;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class KillEffectsModule extends Module {
	public final ModeSetting effect = addSetting(new ModeSetting("Эффект", "Вид 3D эффекта при убийстве", "Soul Burst", "Soul Burst", "Valkyrie", "Energy Pillar", "Frost Nova", "Shockwave"));
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер эффекта убийства", 1.0, 0.5, 1.8, 0.1));
	public final BooleanSetting deathSilhouette = addSetting(new BooleanSetting("Силуэт при смерти", "Восходящий полупрозрачный силуэт цели при убийстве", true));

	private static class KillFx {
		final double x, y, z;
		final float width, height;
		final long startMs;
		final List<double[]> orbs = new ArrayList<>(24);
		final List<double[]> bolts = new ArrayList<>(8);

		KillFx(double x, double y, double z, float width, float height) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.width = width;
			this.height = height;
			this.startMs = System.currentTimeMillis();
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			for (int i = 0; i < 24; i++) {
				double a = rng.nextDouble(0, Math.PI * 2.0);
				double spd = rng.nextDouble(1.4, 4.4);
				orbs.add(new double[] { x, y + 0.9, z, Math.cos(a) * spd, rng.nextDouble(2.0, 5.2), Math.sin(a) * spd });
			}
			// Lightning segments from sky (y+14 down to y)
			double lx = x, lz = z;
			for (int seg = 0; seg < 7; seg++) {
				double nx = x + rng.nextDouble(-0.55, 0.55);
				double nz = z + rng.nextDouble(-0.55, 0.55);
				double yTop = y + 14.0 - seg * 2.0;
				double yBot = y + 12.0 - seg * 2.0;
				bolts.add(new double[] { lx, yTop, lz, nx, yBot, nz });
				lx = nx;
				lz = nz;
			}
		}
	}

	private final Map<LivingEntity, Long> trackedTargets = new HashMap<>();
	private final Set<Integer> seenDeadIds = new HashSet<>();
	private final List<KillFx> activeFx = new ArrayList<>();
	private long lastNanos = System.nanoTime();

	public KillEffectsModule() {
		super("KillEffects", "3D эффект при убийстве поражённой цели", Category.COMBAT, true);
	}

	public void trackTarget(LivingEntity target) {
		if (!isEnabled() || target == null) return;
		trackedTargets.put(target, System.currentTimeMillis());
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) {
			trackedTargets.clear();
			return;
		}
		long now = System.currentTimeMillis();
		Iterator<Map.Entry<LivingEntity, Long>> it = trackedTargets.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<LivingEntity, Long> entry = it.next();
			LivingEntity e = entry.getKey();
			if (!e.isAlive() || e.getHealth() <= 0.0f) {
				if (seenDeadIds.add(e.getId())) {
					triggerKill(e);
				}
				it.remove();
			} else if (e.isRemoved() || now - entry.getValue() > 8000L) {
				it.remove();
			}
		}
		if (seenDeadIds.size() > 96) seenDeadIds.clear();
	}

	public void triggerKill(LivingEntity target) {
		if (!isEnabled() || target == null) return;
		activeFx.add(new KillFx(target.getX(), target.getY(), target.getZ(), target.getWidth(), target.getHeight()));
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			TotemPopModule tp = app.getModuleManager().get(TotemPopModule.class);
			if (tp != null) tp.onEntityDeath(target);
			KillBannerModule kb = app.getModuleManager().get(KillBannerModule.class);
			if (kb != null) kb.onKill(target.getName().getString());
			dev.pupsvisuals.module.impl.player.InstantReplayModule replay =
				app.getModuleManager().get(dev.pupsvisuals.module.impl.player.InstantReplayModule.class);
			if (replay != null) replay.onKillEvent();
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || activeFx.isEmpty()) {
			lastNanos = System.nanoTime();
			return;
		}
		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastNanos) / 1_000_000_000.0, 0.05);
		lastNanos = nowNanos;
		long now = System.currentTimeMillis();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float s = scale.getFloat();

		for (int i = activeFx.size() - 1; i >= 0; i--) {
			KillFx fx = activeFx.get(i);
			long age = now - fx.startMs;
			if (age >= 1350L) {
				activeFx.remove(i);
				continue;
			}
			double t = age / 1350.0;
			float eased = (float) Easing.EASE_OUT_CUBIC.apply(t);
			float alpha = 1.0f - (float) t;
			int c1 = theme.getPrimary();
			int c2 = theme.getSecondary();

			if (deathSilhouette.isEnabled()) {
				double rise = 1.65 * eased;
				float hw = Math.max(0.24f, fx.width * 0.42f) * (1.0f - 0.12f * eased);
				float bodyH = Math.max(0.95f, fx.height * 0.68f);
				float headS = hw * 0.78f;
				Box bodyBox = new Box(fx.x - hw, fx.y + rise, fx.z - hw, fx.x + hw, fx.y + rise + bodyH, fx.z + hw);
				Box headBox = new Box(fx.x - headS, fx.y + rise + bodyH + 0.04, fx.z - headS, fx.x + headS, fx.y + rise + bodyH + 0.04 + headS * 1.9, fx.z + headS);
				int ghostFill = ColorUtils.withAlpha(c1, Math.round(92 * alpha));
				int ghostEdge = ColorUtils.withAlpha(c2, Math.round(185 * alpha));
				Render3D.drawFilledBox(matrices, consumers, camPos, bodyBox, ghostFill, false);
				Render3D.drawBoxOutline(matrices, consumers, camPos, bodyBox, ghostEdge, 1.3f);
				Render3D.drawFilledBox(matrices, consumers, camPos, headBox, ghostFill, false);
				Render3D.drawBoxOutline(matrices, consumers, camPos, headBox, ghostEdge, 1.3f);
			}

			if (effect.is("Energy Pillar")) {
				float w = 0.28f * s * (1.0f - eased * 0.65f);
				Box beam = new Box(fx.x - w, fx.y, fx.z - w, fx.x + w, fx.y + 15.0 * eased, fx.z + w);
				Render3D.drawFilledBox(matrices, consumers, camPos, beam, ColorUtils.withAlpha(c1, Math.round(145 * alpha)), false);
				float r = (0.25f + 2.4f * eased) * s;
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.08, fx.z, Math.max(0.04f, r - 0.35f), r, ColorUtils.withAlpha(c2, 0), ColorUtils.withAlpha(c1, Math.round(220 * alpha)), 36, false);
			} else if (effect.is("Valkyrie")) {
				VertexConsumer vc = consumers.getBuffer(RenderLayers.lines());
				Matrix4f mat = matrices.peek().getPositionMatrix();
				int boltCol = ColorUtils.withAlpha(0xFF38BDF8, Math.round(255 * alpha));
				for (double[] b : fx.bolts) {
					Render3D.line(vc, mat,
						(float) (b[0] - camPos.x), (float) (b[1] - camPos.y), (float) (b[2] - camPos.z),
						(float) (b[3] - camPos.x), (float) (b[4] - camPos.y), (float) (b[5] - camPos.z),
						boltCol, 3.2f);
				}
				float r = (0.2f + 2.8f * eased) * s;
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.1, fx.z, Math.max(0.05f, r - 0.5f), r, ColorUtils.withAlpha(0xFFFFFFFF, 0), ColorUtils.withAlpha(0xFF38BDF8, Math.round(230 * alpha)), 40, false);
				Render3D.drawBillboardStar(matrices, consumers, camPos, camRot, fx.x, fx.y + 0.9, fx.z, 0.7f * s * alpha, (float) (t * 4.0), ColorUtils.withAlpha(0xFFFFFFFF, Math.round(245 * alpha)), ColorUtils.withAlpha(0xFF38BDF8, 0));
			} else if (effect.is("Frost Nova")) {
				float r = (0.25f + 2.6f * eased) * s;
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.12, fx.z, Math.max(0.05f, r - 0.4f), r, ColorUtils.withAlpha(0xFFBAE6FD, 0), ColorUtils.withAlpha(0xFF38BDF8, Math.round(225 * alpha)), 36, false);
				for (int j = 0; j < fx.orbs.size(); j++) {
					double[] o = fx.orbs.get(j);
					o[4] -= 5.2 * dt;
					o[0] += o[3] * dt;
					o[1] += o[4] * dt;
					o[2] += o[5] * dt;
					int col = j % 2 == 0 ? 0xFF7DD3FC : 0xFFE0F2FE;
					Render3D.drawBillboardStar(matrices, consumers, camPos, camRot, o[0], o[1], o[2], 0.15f * s * alpha, (float) (t * 6.0 + j), ColorUtils.withAlpha(col, Math.round(240 * alpha)), ColorUtils.withAlpha(col, 0));
				}
			} else if (effect.is("Shockwave")) {
				float r = (0.3f + 3.2f * eased) * s;
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.08, fx.z, Math.max(0.05f, r - 0.45f), r, ColorUtils.withAlpha(c1, 0), ColorUtils.withAlpha(c2, Math.round(230 * alpha)), 40, false);
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.16, fx.z, Math.max(0.05f, r * 0.55f - 0.25f), r * 0.55f, ColorUtils.withAlpha(c2, 0), ColorUtils.withAlpha(c1, Math.round(190 * alpha)), 32, false);
			} else {
				float r = (0.2f + 1.9f * eased) * s;
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.08, fx.z, Math.max(0.04f, r - 0.30f), r, ColorUtils.withAlpha(c1, 0), ColorUtils.withAlpha(c2, Math.round(180 * alpha)), 32, false);
				for (int j = 0; j < fx.orbs.size(); j++) {
					double[] o = fx.orbs.get(j);
					o[4] -= 6.5 * dt;
					o[0] += o[3] * dt;
					o[1] += o[4] * dt;
					o[2] += o[5] * dt;
					int col = ColorUtils.lerp(c1, c2, j / 24.0f);
					Render3D.drawBillboardStar(
						matrices, consumers, camPos, camRot, o[0], o[1], o[2],
						0.16f * s * alpha, (float) (t * 5.0 + j),
						ColorUtils.withAlpha(col, Math.round(240 * alpha)), ColorUtils.withAlpha(col, 0)
					);
				}
			}
		}
	}
}
