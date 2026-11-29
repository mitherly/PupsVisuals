package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.hud.TargetHudModule;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

public class TargetEspModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting("Режим", "Вид подсветки цели", "Ghosts", "Ghosts", "Pulse Ring", "Dual Helix", "Orbit Runes", "3D Box"));
	public final NumberSetting speed = addSetting(new NumberSetting("Скорость", "Скорость анимации", 1.2, 0.3, 3.0, 0.1));
	public final NumberSetting scale = addSetting(new NumberSetting("Размер", "Масштаб частиц/кольца", 1.0, 0.5, 1.8, 0.05));

	public TargetEspModule() {
		super("TargetESP", "Красивая 3D подсветка боевой цели в мире", Category.COMBAT, true);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, float tickDelta) {
		if (!isEnabled()) return;
		TargetHudModule targetHud = PupsVisuals.get().getModuleManager().get(TargetHudModule.class);
		if (targetHud == null) return;

		LivingEntity target = targetHud.getActiveTarget();
		if (target == null || !target.isAlive()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (target == mc.player && mc.options.getPerspective().isFirstPerson()) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		Vec3d pos = target.getLerpedPos(tickDelta);
		double w = target.getWidth();
		double h = target.getHeight();
		double time = (System.currentTimeMillis() % 100000L) * 0.001 * speed.getValue();

		int c1 = theme.getPrimary();
		int c2 = theme.getSecondary();
		boolean wall = false;

		switch (mode.getValue()) {
			case "Ghosts" -> {
				double baseR = w * 0.85 * scale.getValue();
				for (int o = 0; o < 3; o++) {
					double phase = o * (Math.PI * 2.0 / 3.0);
					for (int s = 0; s < 8; s++) {
						double t = time * 2.6 - s * 0.09 + phase;
						double gx = pos.x + Math.cos(t) * baseR;
						double gz = pos.z + Math.sin(t) * baseR;
						double gy = pos.y + h * 0.52 + Math.sin(t * 1.7 + phase) * (h * 0.34);

						float frac = 1.0f - (s / 8.0f);
						float orbSize = (0.11f * scale.getFloat()) * (0.4f + 0.6f * frac);
						int col = ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(t)));
						Render3D.drawBillboardDiamond(
							matrices, consumers, camPos, camRot, gx, gy, gz, orbSize, (float) (t * 2.0),
							ColorUtils.withAlpha(col, Math.round(230 * frac)),
							ColorUtils.withAlpha(col, Math.round(25 * frac)),
							wall
						);
					}
				}
			}
			case "Pulse Ring" -> {
				float yFrac = (float) (0.5 + 0.5 * Math.sin(time * 2.4));
				double ringY = pos.y + 0.05 + yFrac * (h - 0.05);
				float r = (float) (w * 0.78 * scale.getValue());
				int col = ColorUtils.lerp(c1, c2, yFrac);
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, pos.x, ringY, pos.z, r * 0.75f, r, ColorUtils.withAlpha(col, 220), ColorUtils.withAlpha(col, 0), 36, wall);
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, pos.x, ringY, pos.z, r * 0.55f, r * 0.75f, ColorUtils.withAlpha(col, 0), ColorUtils.withAlpha(col, 180), 36, wall);
			}
			case "Dual Helix" -> {
				double baseR = w * 0.72 * scale.getValue();
				for (int strand = 0; strand < 2; strand++) {
					double offset = strand * Math.PI;
					for (int i = 0; i < 16; i++) {
						float frac = i / 15.0f;
						double a = time * 3.0 + offset + frac * Math.PI * 2.5;
						double gx = pos.x + Math.cos(a) * baseR;
						double gz = pos.z + Math.sin(a) * baseR;
						double gy = pos.y + 0.1 + frac * (h - 0.15);
						float sz = (0.06f + 0.04f * (float) Math.sin(frac * Math.PI)) * scale.getFloat();
						int col = ColorUtils.lerp(strand == 0 ? c1 : c2, strand == 0 ? c2 : c1, frac);
						Render3D.drawBillboardDiamond(
							matrices, consumers, camPos, camRot, gx, gy, gz, sz, (float) a,
							ColorUtils.withAlpha(col, 230), ColorUtils.withAlpha(col, 30), wall
						);
					}
				}
			}
			case "Orbit Runes" -> {
				float r = (float) (w * 0.92 * scale.getValue());
				double yBase = pos.y + 0.05;
				int col = ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(time * 2.0)));
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, pos.x, yBase, pos.z, r * 0.88f, r, ColorUtils.withAlpha(col, 0), ColorUtils.withAlpha(col, 210), 40, wall);
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, pos.x, yBase, pos.z, r * 0.58f, r * 0.66f, ColorUtils.withAlpha(c2, 190), ColorUtils.withAlpha(c2, 0), 32, wall);
				for (int i = 0; i < 4; i++) {
					double a = time * 2.2 + i * Math.PI * 0.5;
					Render3D.drawBillboardDiamond(
						matrices, consumers, camPos, camRot,
						pos.x + Math.cos(a) * r * 0.94, yBase + 0.08, pos.z + Math.sin(a) * r * 0.94,
						0.09f * scale.getFloat(), (float) -a,
						ColorUtils.withAlpha(c1, 240), ColorUtils.withAlpha(c1, 20), wall
					);
				}
			}
			default -> {
				Box box = target.getBoundingBox().offset(
					pos.x - target.getX(),
					pos.y - target.getY(),
					pos.z - target.getZ()
				);
				int col = target.hurtTime > 0 ? 0xFFF43F5E : theme.getAccent(0);
				Render3D.drawFilledBox(matrices, consumers, camPos, box, ColorUtils.withAlpha(col, 55), wall);
				Render3D.drawBoxOutline(matrices, consumers, camPos, box, ColorUtils.withAlpha(col, 220), 2.0f);
			}
		}
	}
}
