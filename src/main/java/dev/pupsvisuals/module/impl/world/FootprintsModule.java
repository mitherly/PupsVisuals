package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public class FootprintsModule extends Module {
	public final NumberSetting lifeTime = addSetting(new NumberSetting("Время жизни", "Через сколько секунд тают следы", 2.2, 0.6, 5.0, 0.2, "с"));

	private static class StepMark {
		double x, y, z;
		int color;
		long createdAt;
	}

	private final List<StepMark> steps = new ArrayList<>();
	private double lastX = Double.NaN;
	private double lastZ = Double.NaN;
	private int stepSide = 1;

	public FootprintsModule() {
		super("Footprints", "Светящиеся неоновые следы под ногами при беге и ходьбе", Category.WORLD, false);
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null || !mc.player.isOnGround()) return;

		double px = mc.player.getX();
		double pz = mc.player.getZ();
		if (Double.isNaN(lastX)) {
			lastX = px;
			lastZ = pz;
			return;
		}
		double dx = px - lastX;
		double dz = pz - lastZ;
		double moved = Math.hypot(dx, dz);
		if (moved >= 0.42) {
			double nx = -dz / moved;
			double nz = dx / moved;
			StepMark mark = new StepMark();
			mark.x = px + nx * 0.14 * stepSide;
			mark.y = mc.player.getY() + 0.025;
			mark.z = pz + nz * 0.14 * stepSide;
			ThemeManager theme = PupsVisuals.get().getThemeManager();
			mark.color = stepSide > 0 ? theme.getPrimary() : theme.getSecondary();
			mark.createdAt = System.currentTimeMillis();
			steps.add(mark);
			if (steps.size() > 140) {
				steps.remove(0);
			}
			stepSide = -stepSide;
			lastX = px;
			lastZ = pz;
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || steps.isEmpty()) return;
		long now = System.currentTimeMillis();
		long maxMs = (long) (lifeTime.getValue() * 1000.0);

		for (int i = steps.size() - 1; i >= 0; i--) {
			StepMark m = steps.get(i);
			long age = now - m.createdAt;
			if (age >= maxMs) {
				steps.remove(i);
				continue;
			}
			float life = 1.0f - (age / (float) maxMs);
			Render3D.drawHorizontalGlowRing(
				matrices, consumers, camPos,
				m.x, m.y, m.z,
				0.02f, 0.14f * (0.6f + 0.4f * life),
				ColorUtils.mulAlpha(m.color, life * 0.85f),
				ColorUtils.withAlpha(m.color, 0),
				12, false
			);
		}
	}
}
