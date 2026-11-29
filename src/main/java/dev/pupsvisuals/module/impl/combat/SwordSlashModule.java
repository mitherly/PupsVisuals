package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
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
import java.util.concurrent.ThreadLocalRandom;

public class SwordSlashModule extends Module {
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус дуги", "Размер неонового следа меча", 1.55, 0.8, 2.8, 0.05));
	public final NumberSetting thickness = addSetting(new NumberSetting("Ширина лезвия", "Толщина светового шлейфа", 0.34, 0.12, 0.65, 0.02));

	private static class Slash {
		final double x, y, z;
		final float yawRad, pitchRad, rollRad;
		final long startMs;

		Slash(double x, double y, double z, float yawRad, float pitchRad, float rollRad) {
			this.x = x; this.y = y; this.z = z;
			this.yawRad = yawRad; this.pitchRad = pitchRad; this.rollRad = rollRad;
			this.startMs = System.currentTimeMillis();
		}
	}

	private final List<Slash> slashes = new ArrayList<>();
	private long lastSlashMs = 0L;

	public SwordSlashModule() {
		super("SwordSlash", "Неоновый 3D серп-разрез в воздухе при каждом ударе мечом", Category.COMBAT, true);
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		if (mc.player.handSwinging && mc.player.handSwingTicks == 1) {
			triggerSlash();
		}
	}

	public void triggerSlash() {
		if (!isEnabled()) return;
		long now = System.currentTimeMillis();
		if (now - lastSlashMs < 90L) return;
		lastSlashMs = now;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		Vec3d eye = mc.player.getEyePos();
		Vec3d look = mc.player.getRotationVec(1.0f);
		Vec3d pos = eye.add(look.multiply(0.45)).add(0.0, -0.18, 0.0);

		float yaw = (float) Math.toRadians(-mc.player.getYaw());
		float pitch = (float) Math.toRadians(mc.player.getPitch());
		float roll = ThreadLocalRandom.current().nextBoolean() ? 0.38f : -0.38f;
		slashes.add(new Slash(pos.x, pos.y, pos.z, yaw, pitch, roll));
		if (slashes.size() > 8) slashes.remove(0);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled() || slashes.isEmpty()) return;

		long now = System.currentTimeMillis();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getPrimary();
		int c2 = theme.getSecondary();
		float rad = radius.getFloat();
		float bladeW = thickness.getFloat();

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);

		for (int i = slashes.size() - 1; i >= 0; i--) {
			Slash sl = slashes.get(i);
			long age = now - sl.startMs;
			if (age >= 240L) {
				slashes.remove(i);
				continue;
			}
			float t = age / 240.0f;
			float alpha = (float) Math.sin((1.0f - t) * Math.PI * 0.5f);
			float curRad = rad * (0.78f + 0.32f * t);

			matrices.push();
			matrices.translate((float) (sl.x - camPos.x), (float) (sl.y - camPos.y), (float) (sl.z - camPos.z));
			Quaternionf rot = new Quaternionf()
				.rotateY(sl.yawRad)
				.rotateX(sl.pitchRad)
				.rotateZ(sl.rollRad);
			matrices.multiply(rot);
			Matrix4f mat = matrices.peek().getPositionMatrix();

			int segs = 20;
			double startA = -1.15 + t * 0.35;
			double endA = 1.15;
			for (int j = 0; j < segs; j++) {
				float f0 = j / (float) segs;
				float f1 = (j + 1) / (float) segs;
				double a0 = startA + (endA - startA) * f0;
				double a1 = startA + (endA - startA) * f1;

				float taper0 = (float) Math.sin(f0 * Math.PI);
				float taper1 = (float) Math.sin(f1 * Math.PI);

				float rIn0 = curRad - bladeW * taper0;
				float rIn1 = curRad - bladeW * taper1;

				// Z forward in local frame is +sin/cos arc horizontally in XZ plane
				float ox0 = (float) Math.sin(a0) * curRad;
				float oz0 = (float) Math.cos(a0) * curRad;
				float ix0 = (float) Math.sin(a0) * rIn0;
				float iz0 = (float) Math.cos(a0) * rIn0;

				float ox1 = (float) Math.sin(a1) * curRad;
				float oz1 = (float) Math.cos(a1) * curRad;
				float ix1 = (float) Math.sin(a1) * rIn1;
				float iz1 = (float) Math.cos(a1) * rIn1;

				int edgeCol0 = ColorUtils.withAlpha(ColorUtils.lerp(c1, c2, f0), Math.round(230 * alpha * taper0));
				int edgeCol1 = ColorUtils.withAlpha(ColorUtils.lerp(c1, c2, f1), Math.round(230 * alpha * taper1));
				int inCol0 = ColorUtils.withAlpha(ColorUtils.lerp(c1, c2, f0), 0);
				int inCol1 = ColorUtils.withAlpha(ColorUtils.lerp(c1, c2, f1), 0);

				vc.vertex(mat, ix0, 0.0f, iz0).color(inCol0);
				vc.vertex(mat, ox0, 0.0f, oz0).color(edgeCol0);
				vc.vertex(mat, ox1, 0.0f, oz1).color(edgeCol1);
				vc.vertex(mat, ix1, 0.0f, iz1).color(inCol1);
			}
			matrices.pop();
		}
	}
}
