package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public class HitRing3DModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting("Стиль", "Вид 3D-волны при попадании", "Shockwave+Runes", "Shockwave+Runes", "Rings Only", "Crystal Nova"));
	public final ModeSetting colorMode = addSetting(new ModeSetting("Цвет", "Палитра волны удара", "Theme Sync", "Theme Sync", "Crit Gold", "Crimson Burst"));
	public final BooleanSetting critOnly = addSetting(new BooleanSetting("Только криты", "Активировать только при критическом ударе", false));
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер ударной волны", 1.0, 0.5, 1.8, 0.1));

	private static class Wave {
		double x, y, z;
		boolean crit;
		int c1, c2;
		long bornMs, lifeMs;
	}

	private final List<Wave> waves = new ArrayList<>();

	public HitRing3DModule() {
		super("HitRing3D", "3D ударная волна и светящиеся кристаллы вокруг цели при ударе", Category.COMBAT, false);
	}

	public void onHit(LivingEntity target, boolean crit) {
		if (!isEnabled() || target == null) return;
		if (critOnly.isEnabled() && !crit) return;

		Wave w = new Wave();
		w.x = target.getX();
		w.y = target.getY() + target.getHeight() * 0.52;
		w.z = target.getZ();
		w.crit = crit;

		switch (colorMode.getValue()) {
			case "Crit Gold" -> { w.c1 = 0xFFFACC15; w.c2 = 0xFFFB923C; }
			case "Crimson Burst" -> { w.c1 = 0xFFF43F5E; w.c2 = 0xFFFF8A8A; }
			default -> {
				w.c1 = PupsVisuals.get().getThemeManager().getAccent(0);
				w.c2 = PupsVisuals.get().getThemeManager().getAccent(16);
			}
		}
		w.bornMs = System.currentTimeMillis();
		w.lifeMs = crit ? 620L : 460L;

		if (waves.size() > 16) waves.remove(0);
		waves.add(w);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || waves.isEmpty()) {
			if (!isEnabled()) waves.clear();
			return;
		}
		long now = System.currentTimeMillis();
		float sc = scale.getFloat();

		for (int i = waves.size() - 1; i >= 0; i--) {
			Wave w = waves.get(i);
			long age = now - w.bornMs;
			if (age >= w.lifeMs) {
				waves.remove(i);
				continue;
			}
			float t = age / (float) w.lifeMs;
			float easeOut = 1.0f - (float) Math.pow(1.0f - t, 3.0f);
			float fade = (1.0f - t);
			float sizeMul = sc * (w.crit ? 1.25f : 0.95f);

			if (!style.is("Crystal Nova")) {
				float rOuter = (0.35f + easeOut * 1.45f) * sizeMul;
				float rInner = Math.max(0.08f, rOuter - 0.16f * sizeMul * fade);
				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos,
					w.x, w.y, w.z,
					rInner, rOuter,
					ColorUtils.withAlpha(w.c1, Math.round(185 * fade)),
					ColorUtils.withAlpha(w.c2, 0),
					32, false
				);
			}

			if (!style.is("Rings Only")) {
				int shards = w.crit ? 6 : 4;
				float ringR = (0.28f + easeOut * 1.15f) * sizeMul;
				float rise = easeOut * 0.48f * (w.crit ? 1.2f : 0.8f);
				for (int s = 0; s < shards; s++) {
					double ang = (Math.PI * 2.0 * s / shards) + t * 2.2;
					double px = w.x + Math.cos(ang) * ringR;
					double py = w.y + rise + Math.sin(t * Math.PI + s) * 0.12;
					double pz = w.z + Math.sin(ang) * ringR;
					int col = (s & 1) == 0 ? w.c1 : w.c2;
					float crystalSize = 0.12f * sizeMul * MathHelper.clamp(fade * 1.3f, 0.0f, 1.0f);

					Render3D.drawBillboardDiamond(
						matrices, consumers, camPos, camRot,
						px, py, pz,
						crystalSize, (float) ang,
						ColorUtils.withAlpha(ColorUtils.brighten(col, 0.45f), Math.round(220 * fade)),
						ColorUtils.withAlpha(col, 0),
						false
					);
				}
			}
		}
	}
}
