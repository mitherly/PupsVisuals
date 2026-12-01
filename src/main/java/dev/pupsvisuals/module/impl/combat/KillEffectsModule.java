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
import dev.pupsvisuals.util.audio.KillSoundPlayer;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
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
	public final ModeSetting effect = addSetting(new ModeSetting("Эффект", "Вид 3D эффекта при убийстве", "Soul Burst", "Soul Burst", "Valkyrie", "Energy Pillar", "Frost Nova", "Shockwave", "Drone Strike", "Gold Ingot"));
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер эффекта убийства", 1.0, 0.5, 1.8, 0.1));
	public final BooleanSetting deathSilhouette = addSetting(new BooleanSetting("Силуэт при смерти", "Восходящий полупрозрачный силуэт цели при убийстве", true));
	public final BooleanSetting soundFx = addSetting(new BooleanSetting("Звуки эффектов", "Реалистичный звук дрона, взрыва и золотого слитка", true));
	public final NumberSetting soundVolume = addSetting(new NumberSetting("Громкость эффектов", "Громкость звуковых эффектов убийства", 0.90, 0.1, 1.5, 0.05));

	private static class KillFx {
		final double x, y, z;
		final float width, height;
		final float startYawDeg;
		final double droneOriginX, droneOriginY, droneOriginZ;
		final float droneArriveYawDeg;
		final long startMs;
		boolean impactPlayed = false;
		final List<double[]> orbs = new ArrayList<>(28);
		final List<double[]> bolts = new ArrayList<>(8);

		KillFx(double x, double y, double z, float width, float height, float startYawDeg, float scale) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.width = width;
			this.height = height;
			this.startYawDeg = startYawDeg;
			this.startMs = System.currentTimeMillis();

			// Spawn drone behind the target's initial look direction so they turn around to see it
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			float approachYawDeg = startYawDeg + 180.0f + (float) rng.nextDouble(-24.0, 24.0);
			double rad = Math.toRadians(approachYawDeg);
			double dist = 10.5 * scale;
			this.droneOriginX = x - Math.sin(rad) * dist;
			this.droneOriginY = y + 5.6 * scale;
			this.droneOriginZ = z + Math.cos(rad) * dist;
			this.droneArriveYawDeg = approachYawDeg;

			for (int i = 0; i < 28; i++) {
				double a = rng.nextDouble(0, Math.PI * 2.0);
				double spd = rng.nextDouble(1.8, 5.2);
				orbs.add(new double[] { x, y + 0.55, z, Math.cos(a) * spd, rng.nextDouble(2.4, 6.2), Math.sin(a) * spd });
			}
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
		super("KillEffects", "3D эффект и звук при убийстве поражённой цели", Category.COMBAT, true);
		soundVolume.visibleWhen(soundFx::isEnabled);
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
		KillFx fx = new KillFx(target.getX(), target.getY(), target.getZ(), target.getWidth(), target.getHeight(), target.getYaw(), scale.getFloat());
		activeFx.add(fx);

		if (soundFx.isEnabled()) {
			float vol = soundVolume.getFloat();
			if (effect.is("Drone Strike")) {
				KillSoundPlayer.playFx("drone_approach", vol);
			} else if (effect.is("Gold Ingot")) {
				KillSoundPlayer.playFx("ingot_drop", vol);
			}
		}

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
			boolean isCinematics = effect.is("Drone Strike") || effect.is("Gold Ingot");
			long maxAge = isCinematics ? 1750L : 1350L;
			long age = now - fx.startMs;
			if (age >= maxAge) {
				activeFx.remove(i);
				continue;
			}
			double t = age / (double) maxAge;
			float eased = (float) Easing.EASE_OUT_CUBIC.apply(t);
			float alpha = 1.0f - (float) t;
			int c1 = theme.getPrimary();
			int c2 = theme.getSecondary();

			if (effect.is("Drone Strike")) {
				renderDroneStrike(matrices, consumers, camPos, camRot, fx, t, dt, s);
				continue;
			}
			if (effect.is("Gold Ingot")) {
				renderGoldIngotDrop(matrices, consumers, camPos, camRot, fx, t, dt, s);
				continue;
			}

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

	private void renderDroneStrike(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, KillFx fx, double t, double dt, float s) {
		double impactT = 0.56;
		if (t < impactT) {
			float ft = (float) (t / impactT);
			// Target turns 180 deg toward incoming drone and lifts head/arms in reaction
			float turnFrac = (float) Easing.EASE_OUT_CUBIC.apply(Math.min(1.0, ft * 1.45));
			float curYaw = fx.startYawDeg + MathHelper.wrapDegrees((fx.droneArriveYawDeg + 180.0f) - fx.startYawDeg) * turnFrac;
			float armRaise = 45.0f * turnFrac;
			float headPitch = -18.0f * turnFrac;
			renderArticulatedHumanoid(matrices, consumers, camPos, fx.x, fx.y, fx.z, curYaw, headPitch, armRaise, 1.0f, 0xFF94A3B8, 0xFFEF4444, Math.min(1.0f, (1.0f - ft * 0.1f)));

			// Parabolic FPV drone dive trajectory
			float dive = ft * ft * 0.65f + ft * 0.35f;
			double dx = MathHelper.lerp(dive, fx.droneOriginX, fx.x);
			double dz = MathHelper.lerp(dive, fx.droneOriginZ, fx.z);
			double dy = MathHelper.lerp(dive, fx.droneOriginY, fx.y + 1.05) + Math.sin(ft * Math.PI) * 1.15 * s;

			float pitchDeg = 18.0f + dive * 28.0f;
			matrices.push();
			matrices.translate(dx - camPos.x, dy - camPos.y, dz - camPos.z);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-fx.droneArriveYawDeg));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitchDeg));

			float ds = 0.65f * s;
			// Central FPV carbon frame + top LiPo battery + underside camera lens
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, new Box(-0.18 * ds, -0.05 * ds, -0.24 * ds, 0.18 * ds, 0.07 * ds, 0.24 * ds), 0xEE181A22, false);
			Render3D.drawBoxOutline(matrices, consumers, Vec3d.ZERO, new Box(-0.18 * ds, -0.05 * ds, -0.24 * ds, 0.18 * ds, 0.07 * ds, 0.24 * ds), 0xFF475569, 1.2f);
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, new Box(-0.10 * ds, 0.07 * ds, -0.14 * ds, 0.10 * ds, 0.15 * ds, 0.12 * ds), 0xFF272A38, false);
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, new Box(-0.07 * ds, -0.10 * ds, 0.12 * ds, 0.07 * ds, -0.02 * ds, 0.25 * ds), 0xFFDC2626, false);

			// 4 diagonal X-frame arms & spinning translucent rotor blur discs
			double[][] armEnds = {
				{-0.42 * ds, 0.02 * ds, -0.40 * ds},
				{ 0.42 * ds, 0.02 * ds, -0.40 * ds},
				{-0.42 * ds, 0.02 * ds,  0.40 * ds},
				{ 0.42 * ds, 0.02 * ds,  0.40 * ds}
			};
			VertexConsumer lineVc = consumers.getBuffer(RenderLayers.lines());
			Matrix4f mat = matrices.peek().getPositionMatrix();
			for (int a = 0; a < 4; a++) {
				double[] ep = armEnds[a];
				Render3D.line(lineVc, mat, 0.0f, 0.0f, 0.0f, (float) ep[0], (float) ep[1], (float) ep[2], 0xFF334155, 2.5f);
				Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO,
					new Box(ep[0] - 0.05 * ds, ep[1] - 0.04 * ds, ep[2] - 0.05 * ds, ep[0] + 0.05 * ds, ep[1] + 0.06 * ds, ep[2] + 0.05 * ds),
					0xFF0F172A, false);
				Render3D.drawHorizontalGlowRing(matrices, consumers, Vec3d.ZERO, ep[0], ep[1] + 0.06 * ds, ep[2],
					0.04f * ds, 0.24f * ds, 0x35FFFFFF, 0x99CBD5E1, 14, false);
				int ledCol = (a < 2) ? 0xFF22C55E : 0xFFEF4444;
				Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO,
					new Box(ep[0] - 0.02 * ds, ep[1] - 0.06 * ds, ep[2] - 0.02 * ds, ep[0] + 0.02 * ds, ep[1] - 0.03 * ds, ep[2] + 0.02 * ds),
					ledCol, false);
			}
			matrices.pop();

			// Smoke/exhaust trail puffs behind the incoming drone
			double trailBackX = dx - Math.sin(Math.toRadians(fx.droneArriveYawDeg)) * -0.9;
			double trailBackZ = dz + Math.cos(Math.toRadians(fx.droneArriveYawDeg)) * -0.9;
			Render3D.drawBillboardDiamond(matrices, consumers, camPos, camRot, trailBackX, dy + 0.15, trailBackZ,
				0.24f * s, (float) (t * 9.0), 0x99E2E8F0, 0x0094A3B8, false);
		} else {
			if (!fx.impactPlayed) {
				fx.impactPlayed = true;
				if (soundFx.isEnabled()) {
					KillSoundPlayer.playFx("drone_explosion", soundVolume.getFloat());
				}
			}

			float bt = (float) ((t - impactT) / (1.0 - impactT));
			float bEase = (float) Easing.EASE_OUT_CUBIC.apply(bt);
			float bAlpha = 1.0f - bt;

			// Ground & blast shockwave rings
			float r = (0.4f + 4.2f * bEase) * s;
			Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.12, fx.z,
				Math.max(0.05f, r - 0.65f), r, 0x00FF5722, ColorUtils.withAlpha(0xFFFF7A29, Math.round(230 * bAlpha)), 42, false);
			Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.25, fx.z,
				Math.max(0.05f, r * 0.6f - 0.35f), r * 0.6f, 0x00FFE082, ColorUtils.withAlpha(0xFFFFE082, Math.round(210 * bAlpha)), 32, false);

			// Expanding fireball core + billowing dark smoke clouds rising upward
			if (bt < 0.45f) {
				float coreT = bt / 0.45f;
				float fireR = (0.35f + 1.35f * (1.0f - coreT * 0.4f)) * s;
				Box fireCore = new Box(fx.x - fireR, fx.y + 0.1, fx.z - fireR, fx.x + fireR, fx.y + fireR * 1.65, fx.z + fireR);
				Render3D.drawFilledBox(matrices, consumers, camPos, fireCore, ColorUtils.withAlpha(0xFFFF9800, Math.round(180 * (1.0f - coreT))), false);
				Render3D.drawBillboardStar(matrices, consumers, camPos, camRot, fx.x, fx.y + 0.9, fx.z,
					1.9f * s * (1.0f - coreT), bt * 3.0f, ColorUtils.withAlpha(0xFFFFF3C4, Math.round(255 * (1.0f - coreT))), 0x00FF5722);
			}

			for (int p = 0; p < 6; p++) {
				double ang = p * (Math.PI / 3.0) + 0.4;
				double rad = (0.35 + bEase * 1.45) * s;
				double sx = fx.x + Math.cos(ang) * rad;
				double sy = fx.y + 0.5 + bEase * (2.2 + (p % 2) * 0.7) * s;
				double sz = fx.z + Math.sin(ang) * rad;
				float smokeR = (0.38f + 0.55f * bEase) * s;
				Box smoke = new Box(sx - smokeR, sy - smokeR, sz - smokeR, sx + smokeR, sy + smokeR, sz + smokeR);
				Render3D.drawFilledBox(matrices, consumers, camPos, smoke, ColorUtils.withAlpha(0xFF282A34, Math.round(135 * bAlpha)), false);
			}

			// Fiery sparks with ground bounce physics
			for (int j = 0; j < fx.orbs.size(); j++) {
				double[] o = fx.orbs.get(j);
				o[4] -= 9.5 * dt;
				o[0] += o[3] * dt * 1.55;
				o[1] += o[4] * dt * 1.25;
				o[2] += o[5] * dt * 1.55;
				if (o[1] < fx.y + 0.08 && o[4] < 0) {
					o[1] = fx.y + 0.08;
					o[4] = -o[4] * 0.40;
					o[3] *= 0.72;
					o[5] *= 0.72;
				}
				int col = (j % 3 == 0) ? 0xFFFF5722 : ((j % 3 == 1) ? 0xFFFFB300 : 0xFFFFF59D);
				Render3D.drawBillboardStar(matrices, consumers, camPos, camRot, o[0], o[1], o[2],
					0.16f * s * bAlpha, (float) (t * 8.0 + j), ColorUtils.withAlpha(col, Math.round(240 * bAlpha)), ColorUtils.withAlpha(col, 0));
			}
		}
	}

	private void renderGoldIngotDrop(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, KillFx fx, double t, double dt, float s) {
		double slamT = 0.48;
		float ft = (float) Math.min(1.0, t / slamT);
		float fall = (float) Math.pow(ft, 2.2);
		double ingotY = fx.y + 13.5 * s * (1.0 - fall) + 0.06 * s;

		if (t < slamT) {
			// Target tilts head sharply upward looking at falling golden bullion
			float lookFrac = (float) Easing.EASE_OUT_CUBIC.apply(Math.min(1.0, ft * 1.65));
			renderArticulatedHumanoid(matrices, consumers, camPos, fx.x, fx.y, fx.z, fx.startYawDeg, -68.0f * lookFrac, 28.0f * lookFrac, 1.0f, 0xFF94A3B8, 0xFFFACC15, 0.92f);
		} else {
			if (!fx.impactPlayed) {
				fx.impactPlayed = true;
				if (soundFx.isEnabled()) {
					KillSoundPlayer.playFx("ingot_impact", soundVolume.getFloat());
				}
			}
			float bt = (float) ((t - slamT) / (1.0 - slamT));
			if (bt < 0.25f) {
				float squash = Math.max(0.14f, 1.0f - (bt / 0.25f) * 0.86f);
				renderArticulatedHumanoid(matrices, consumers, camPos, fx.x, fx.y, fx.z, fx.startYawDeg, -68.0f, 20.0f, squash, 0xFFFDE047, 0xFFFFFFFF, 1.0f - bt / 0.25f);
			}
		}

		float fadeAfter = t < slamT ? 1.0f : Math.max(0.0f, 1.0f - (float) ((t - slamT) / (1.0 - slamT)));
		if (fadeAfter > 0.02f) {
			matrices.push();
			matrices.translate(fx.x - camPos.x, ingotY - camPos.y, fx.z - camPos.z);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(fx.startYawDeg + 22.0f));

			// Heavy stepped metallic gold bullion ingot
			float iw = 0.78f * s;
			float il = 1.38f * s;
			float ih = 0.56f * s;
			int goldCore = ColorUtils.withAlpha(0xFFEAB308, Math.round(235 * fadeAfter));
			int goldMid = ColorUtils.withAlpha(0xFFFACC15, Math.round(240 * fadeAfter));
			int goldTop = ColorUtils.withAlpha(0xFFFEF08A, Math.round(250 * fadeAfter));
			int goldEdge = ColorUtils.withAlpha(0xFFFFFFFF, Math.round(210 * fadeAfter));

			Box bot = new Box(-iw, 0.0, -il, iw, ih * 0.42, il);
			Box mid = new Box(-iw * 0.88, ih * 0.42, -il * 0.90, iw * 0.88, ih * 0.78, il * 0.90);
			Box top = new Box(-iw * 0.72, ih * 0.78, -il * 0.76, iw * 0.72, ih, il * 0.76);
			Box glint = new Box(-iw * 0.42, ih, -il * 0.52, iw * 0.42, ih + 0.03 * s, il * 0.52);

			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, bot, goldCore, false);
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, mid, goldMid, false);
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, top, goldTop, false);
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, glint, goldEdge, false);
			Render3D.drawBoxOutline(matrices, consumers, Vec3d.ZERO, bot, goldEdge, 1.4f);

			if (t < slamT && ft > 0.25f) {
				VertexConsumer lineVc = consumers.getBuffer(RenderLayers.lines());
				Matrix4f mat = matrices.peek().getPositionMatrix();
				int windCol = ColorUtils.withAlpha(0xFFFEF9C3, 185);
				float streakH = (1.6f + ft * 2.2f) * s;
				double[][] corners = {{-iw, -il}, {iw, -il}, {-iw, il}, {iw, il}};
				for (double[] c : corners) {
					Render3D.line(lineVc, mat, (float) c[0], ih, (float) c[1], (float) c[0], ih + streakH, (float) c[1], windCol, 1.8f);
				}
			}
			matrices.pop();
		}

		if (t >= slamT) {
			float bt = (float) ((t - slamT) / (1.0 - slamT));
			float bEase = (float) Easing.EASE_OUT_CUBIC.apply(bt);
			float bAlpha = 1.0f - bt;
			float r = (0.45f + 3.6f * bEase) * s;
			Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.1, fx.z,
				Math.max(0.05f, r - 0.55f), r, 0x00FACC15, ColorUtils.withAlpha(0xFFFDE047, Math.round(235 * bAlpha)), 42, false);
			Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, fx.x, fx.y + 0.22, fx.z,
				Math.max(0.04f, r * 0.55f - 0.28f), r * 0.55f, 0x00FFFFFF, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(180 * bAlpha)), 32, false);

			for (int j = 0; j < fx.orbs.size(); j++) {
				double[] o = fx.orbs.get(j);
				o[4] -= 8.8 * dt;
				o[0] += o[3] * dt * 1.15;
				o[1] += o[4] * dt * 1.1;
				o[2] += o[5] * dt * 1.15;
				if (o[1] < fx.y + 0.08 && o[4] < 0) {
					o[1] = fx.y + 0.08;
					o[4] = -o[4] * 0.45;
					o[3] *= 0.78;
					o[5] *= 0.78;
				}
				int col = (j % 2 == 0) ? 0xFFFEF08A : 0xFFF59E0B;
				Render3D.drawBillboardStar(matrices, consumers, camPos, camRot, o[0], o[1], o[2],
					0.15f * s * bAlpha, (float) (t * 7.0 + j), ColorUtils.withAlpha(col, Math.round(240 * bAlpha)), ColorUtils.withAlpha(col, 0));
			}
		}
	}

	private static void renderArticulatedHumanoid(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		double wx, double wy, double wz,
		float yawDeg, float headPitchDeg, float armRaiseDeg, float squashY,
		int bodyCol, int visorCol, float alpha
	) {
		if (!PupsVisuals.get().getModuleManager().get(KillEffectsModule.class).deathSilhouette.isEnabled()) return;
		int fill = ColorUtils.withAlpha(bodyCol, Math.round(150 * alpha));
		int edge = ColorUtils.withAlpha(visorCol, Math.round(205 * alpha));

		matrices.push();
		matrices.translate(wx - camPos.x, wy - camPos.y, wz - camPos.z);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yawDeg));
		matrices.scale(1.0f, squashY, 1.0f);

		// Left & Right Legs
		Box leftLeg = new Box(-0.22, 0.0, -0.10, -0.02, 0.72, 0.10);
		Box rightLeg = new Box(0.02, 0.0, -0.10, 0.22, 0.72, 0.10);
		Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, leftLeg, fill, false);
		Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, rightLeg, fill, false);

		// Torso
		Box torso = new Box(-0.23, 0.72, -0.11, 0.23, 1.40, 0.11);
		Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, torso, fill, false);
		Render3D.drawBoxOutline(matrices, consumers, Vec3d.ZERO, torso, edge, 1.0f);

		// Left & Right Arms hinged from shoulder (y = 1.36)
		for (int side : new int[] {-1, 1}) {
			matrices.push();
			matrices.translate(side * 0.31, 1.34, 0.0);
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-armRaiseDeg));
			Box arm = new Box(-0.08, -0.60, -0.08, 0.08, 0.04, 0.08);
			Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, arm, fill, false);
			matrices.pop();
		}

		// Articulated Head + glowing visor on front (+Z in local MC yaw coords) so turn & upward look read clearly
		matrices.push();
		matrices.translate(0.0, 1.40, 0.0);
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(headPitchDeg));
		Box head = new Box(-0.21, 0.0, -0.21, 0.21, 0.42, 0.21);
		Box visor = new Box(-0.16, 0.20, 0.205, 0.16, 0.28, 0.225);
		Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, head, fill, false);
		Render3D.drawBoxOutline(matrices, consumers, Vec3d.ZERO, head, edge, 1.15f);
		Render3D.drawFilledBox(matrices, consumers, Vec3d.ZERO, visor, ColorUtils.withAlpha(visorCol, Math.round(240 * alpha)), false);
		matrices.pop();

		matrices.pop();
	}
}
