package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public class JumpCirclesModule extends Module {
	public final NumberSetting maxRadius = addSetting(new NumberSetting("Радиус", "Максимальный размер круга", 1.35, 0.6, 2.5, 0.05));
	public final NumberSetting duration = addSetting(new NumberSetting("Длительность", "Время анимации в секундах", 0.85, 0.3, 2.0, 0.05, "с"));
	public final BooleanSetting doubleRing = addSetting(new BooleanSetting("Двойное кольцо", "Добавляет внутреннее световое кольцо", true));

	private static class Circle {
		final double x, y, z;
		final long startMs;
		final long durationMs;
		final int c1, c2;

		Circle(double x, double y, double z, long durationMs, int c1, int c2) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.startMs = System.currentTimeMillis();
			this.durationMs = durationMs;
			this.c1 = c1;
			this.c2 = c2;
		}
	}

	private final List<Circle> circles = new ArrayList<>();
	private boolean wasOnGround = true;

	public JumpCirclesModule() {
		super("JumpCircles", "Светящиеся расходящиеся кольца под ногами при прыжке", Category.WORLD, true);
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		boolean onGround = mc.player.isOnGround();
		if (wasOnGround && !onGround && mc.player.getVelocity().y > 0.05) {
			ThemeManager theme = PupsVisuals.get().getThemeManager();
			Vec3d pos = mc.player.getEntityPos();
			circles.add(new Circle(
				pos.x, pos.y + 0.03, pos.z,
				Math.round(duration.getValue() * 1000.0),
				theme.getPrimary(), theme.getSecondary()
			));
		}
		wasOnGround = onGround;
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled() || circles.isEmpty()) return;

		long now = System.currentTimeMillis();
		float maxR = maxRadius.getFloat();

		for (int i = circles.size() - 1; i >= 0; i--) {
			Circle c = circles.get(i);
			long elapsed = now - c.startMs;
			if (elapsed >= c.durationMs) {
				circles.remove(i);
				continue;
			}

			double t = elapsed / (double) c.durationMs;
			float eased = (float) Easing.EASE_OUT_CUBIC.apply(t);
			float alpha = (float) Math.sin((1.0 - t) * Math.PI * 0.5);

			float outerR = 0.15f + maxR * eased;
			float thickness = Math.max(0.12f, 0.34f * (1.0f - (float) t * 0.4f));
			float innerR = Math.max(0.05f, outerR - thickness);

			int col = ColorUtils.lerp(c.c1, c.c2, eased);
			int edgeCol = ColorUtils.withAlpha(col, Math.round(215 * alpha));
			int fadeCol = ColorUtils.withAlpha(col, 0);

			Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, c.x, c.y, c.z, innerR, outerR, fadeCol, edgeCol, 48, false);
			Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, c.x, c.y, c.z, outerR, outerR + 0.12f, edgeCol, fadeCol, 48, false);

			if (doubleRing.isEnabled()) {
				float r2 = outerR * 0.58f;
				int col2 = ColorUtils.lerp(c.c2, c.c1, eased);
				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos, c.x, c.y + 0.005, c.z,
					Math.max(0.02f, r2 - 0.10f), r2,
					ColorUtils.withAlpha(col2, 0),
					ColorUtils.withAlpha(col2, Math.round(150 * alpha)),
					36, false
				);
			}
		}
	}
}
