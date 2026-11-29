package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;

public class SpeedLinesModule extends Module {
	public final NumberSetting threshold = addSetting(new NumberSetting("Порог скорости", "Минимальная скорость для появления линий", 0.28, 0.16, 0.55, 0.02));
	public final NumberSetting opacity = addSetting(new NumberSetting("Прозрачность", "Яркость скоростных линий по краям", 0.65, 0.2, 1.0, 0.05));

	private float smoothIntensity = 0.0f;

	public SpeedLinesModule() {
		super("SpeedLines", "Аниме-линии скорости по краям экрана при быстром движении и полёте", Category.HUD, false);
	}

	@Override
	protected void onDisable() {
		smoothIntensity = 0.0f;
	}

	public void renderOverlay(DrawContext ctx, int screenWidth, int screenHeight) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		Vec3d vel = mc.player.getVelocity();
		double dx = mc.player.getX() - mc.player.lastX;
		double dy = mc.player.getY() - mc.player.lastY;
		double dz = mc.player.getZ() - mc.player.lastZ;
		double motionSpeed = mc.player.isGliding() ? Math.sqrt(dx * dx + dy * dy + dz * dz) : Math.hypot(dx, dz);
		double speed = Math.max(motionSpeed, mc.player.isGliding() ? vel.length() : vel.horizontalLength());

		double thr = threshold.getValue();
		float target = speed > thr ? Math.min(1.0f, (float) ((speed - thr) / 0.42)) : 0.0f;
		smoothIntensity += (target - smoothIntensity) * 0.14f;
		if (smoothIntensity < 0.03f) return;

		float cx = screenWidth * 0.5f;
		float cy = screenHeight * 0.5f;
		float outerR = (float) Math.hypot(cx, cy) * 1.08f;
		long now = System.currentTimeMillis();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getPrimary();
		float baseAlpha = smoothIntensity * opacity.getFloat();

		int count = 24;
		for (int i = 0; i < count; i++) {
			float angle = (float) ((i / (double) count) * Math.PI * 2.0 + Math.sin(i * 1.9) * 0.08);
			float anim = ((now * 0.011f + i * 7.3f) % 10.0f) / 10.0f;
			float innerR = outerR * (0.64f - 0.12f * smoothIntensity + (i % 3) * 0.05f - anim * 0.06f);
			float len = outerR - innerR + 18.0f;
			int lineCol = (i % 4 == 0)
				? ColorUtils.withAlpha(c1, Math.round(145 * baseAlpha))
				: ColorUtils.withAlpha(0xFFFFFFFF, Math.round(115 * baseAlpha));

			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(cx, cy);
			ctx.getMatrices().rotate(angle);
			Render2D.roundedRectHorizontal(
				ctx, innerR, -0.7f, len, 1.4f, 0.7f,
				ColorUtils.withAlpha(lineCol, 0),
				lineCol
			);
			ctx.getMatrices().popMatrix();
		}
	}
}
