package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public class TrailsModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting("Стиль", "Вид шлейфа за игроком", "Ribbon", "Ribbon", "Orbs"));
	public final NumberSetting lifetime = addSetting(new NumberSetting("Длина", "Время исчезновения шлейфа", 0.75, 0.25, 2.0, 0.05, "с"));
	public final NumberSetting height = addSetting(new NumberSetting("Высота ленты", "Высота градиентной ленты", 0.70, 0.25, 1.5, 0.05));
	public final BooleanSetting firstPerson = addSetting(new BooleanSetting("От 1-го лица", "Показывать след даже от 1-го лица", false));

	private static class Point {
		final double x, y, z;
		final long timeMs;

		Point(double x, double y, double z) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.timeMs = System.currentTimeMillis();
		}
	}

	private final List<Point> points = new ArrayList<>();

	public TrailsModule() {
		super("Trails", "Красивый светящийся шлейф за игроком при движении", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		points.clear();
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, float tickDelta) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		if (!firstPerson.isEnabled() && mc.options.getPerspective().isFirstPerson()) {
			points.clear();
			return;
		}

		Vec3d pos = mc.player.getLerpedPos(tickDelta);
		if (points.isEmpty()) {
			points.add(new Point(pos.x, pos.y + 0.15, pos.z));
		} else {
			Point last = points.get(points.size() - 1);
			double distSq = (pos.x - last.x) * (pos.x - last.x)
				+ (pos.y + 0.15 - last.y) * (pos.y + 0.15 - last.y)
				+ (pos.z - last.z) * (pos.z - last.z);
			if (distSq > 0.004) {
				points.add(new Point(pos.x, pos.y + 0.15, pos.z));
			}
		}

		long now = System.currentTimeMillis();
		long maxAge = Math.round(lifetime.getValue() * 1000.0);
		while (!points.isEmpty() && now - points.get(0).timeMs > maxAge) {
			points.remove(0);
		}

		if (points.size() < 2) return;
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		if (mode.is("Orbs")) {
			for (int i = 0; i < points.size(); i++) {
				Point p = points.get(i);
				float frac = i / (float) (points.size() - 1);
				float ageAlpha = 1.0f - Math.min(1.0f, (now - p.timeMs) / (float) maxAge);
				int col = ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), frac);
				Render3D.drawBillboardDiamond(
					matrices, consumers, camPos, camRot,
					p.x, p.y + 0.35, p.z,
					0.08f * ageAlpha, frac * 3.14f,
					ColorUtils.withAlpha(col, Math.round(210 * ageAlpha)),
					ColorUtils.withAlpha(col, 0)
				);
			}
			return;
		}

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		float h = height.getFloat();

		for (int i = 0; i < points.size() - 1; i++) {
			Point p0 = points.get(i);
			Point p1 = points.get(i + 1);

			float f0 = i / (float) (points.size() - 1);
			float f1 = (i + 1) / (float) (points.size() - 1);
			float a0 = 1.0f - Math.min(1.0f, (now - p0.timeMs) / (float) maxAge);
			float a1 = 1.0f - Math.min(1.0f, (now - p1.timeMs) / (float) maxAge);

			int col0 = ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), f0);
			int col1 = ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), f1);

			int c0Bot = ColorUtils.withAlpha(col0, Math.round(165 * a0));
			int c0Top = ColorUtils.withAlpha(col0, Math.round(15 * a0));
			int c1Bot = ColorUtils.withAlpha(col1, Math.round(165 * a1));
			int c1Top = ColorUtils.withAlpha(col1, Math.round(15 * a1));

			float x0 = (float) (p0.x - camPos.x);
			float y0 = (float) (p0.y - camPos.y);
			float z0 = (float) (p0.z - camPos.z);
			float x1 = (float) (p1.x - camPos.x);
			float y1 = (float) (p1.y - camPos.y);
			float z1 = (float) (p1.z - camPos.z);

			vc.vertex(mat, x0, y0, z0).color(c0Bot);
			vc.vertex(mat, x0, y0 + h, z0).color(c0Top);
			vc.vertex(mat, x1, y1 + h, z1).color(c1Top);
			vc.vertex(mat, x1, y1, z1).color(c1Bot);
		}
	}
}
