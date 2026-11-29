package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class HitParticlesModule extends Module {
	public final ModeSetting shape = addSetting(new ModeSetting("Форма", "Форма 3D частиц", "Sparkles", "Sparkles", "Diamonds", "Sakura", "Hearts", "Triangles", "Cubes", "Bolts"));
	public final NumberSetting count = addSetting(new NumberSetting("Количество", "Частиц за удар", 18.0, 4.0, 40.0, 2.0));
	public final NumberSetting size = addSetting(new NumberSetting("Размер", "Размер частиц", 0.12, 0.04, 0.28, 0.01));
	public final NumberSetting lifetime = addSetting(new NumberSetting("Длительность", "Время жизни в секундах", 1.1, 0.4, 2.5, 0.1, "с"));
	public final BooleanSetting directional = addSetting(new BooleanSetting("По вектору удара", "Отлёт частиц в сторону нанесённого удара", true));
	public final BooleanSetting impactWave = addSetting(new BooleanSetting("Волна попадания", "Световое 3D кольцо при ударе", true));
	public final BooleanSetting physics = addSetting(new BooleanSetting("Физика и отскок", "Гравитация и отскок от блоков", true));

	private static class Particle {
		double x, y, z;
		double vx, vy, vz;
		float spin, spinSpeed;
		int color;
		long createdAt, maxAgeMs;
	}

	private static class Wave {
		final double x, y, z;
		final long createdAt;
		final int col;

		Wave(double x, double y, double z, int col) {
			this.x = x; this.y = y; this.z = z; this.col = col;
			this.createdAt = System.currentTimeMillis();
		}
	}

	private final List<Particle> particles = new ArrayList<>();
	private final List<Wave> waves = new ArrayList<>();
	private long lastUpdateNanos = System.nanoTime();

	public HitParticlesModule() {
		super("HitParticles", "Разнообразные 3D частицы (звёзды, сакура, сердца, кубы, молнии) и ударная волна", Category.COMBAT, true);
	}

	public void spawnForEntity(Entity target) {
		if (!isEnabled() || target == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		ThreadLocalRandom rng = ThreadLocalRandom.current();

		double cx = target.getX();
		double cy = target.getY() + target.getHeight() * 0.55;
		double cz = target.getZ();

		Vec3d push = Vec3d.ZERO;
		if (directional.isEnabled() && mc.player != null) {
			Vec3d diff = new Vec3d(cx - mc.player.getX(), 0.25, cz - mc.player.getZ());
			if (diff.lengthSquared() > 1e-4) {
				push = diff.normalize().multiply(2.1);
			}
		}

		if (impactWave.isEnabled()) {
			waves.add(new Wave(cx, target.getY() + target.getHeight() * 0.45, cz, theme.getAccent(target.getId())));
			if (waves.size() > 12) waves.remove(0);
		}

		int total = count.getInt();
		long maxMs = Math.round(lifetime.getValue() * 1000.0);
		long now = System.currentTimeMillis();
		boolean sakura = shape.is("Sakura");
		boolean hearts = shape.is("Hearts");

		for (int i = 0; i < total; i++) {
			Particle p = new Particle();
			p.x = cx + rng.nextDouble(-0.22, 0.22);
			p.y = cy + rng.nextDouble(-0.28, 0.28);
			p.z = cz + rng.nextDouble(-0.22, 0.22);
			double angle = rng.nextDouble(0, Math.PI * 2.0);
			double speedH = rng.nextDouble(1.2, 3.6);
			p.vx = Math.cos(angle) * speedH + push.x;
			p.vy = rng.nextDouble(1.1, 3.4) + push.y;
			p.vz = Math.sin(angle) * speedH + push.z;
			p.spin = rng.nextFloat() * 6.28f;
			p.spinSpeed = rng.nextFloat(-5.5f, 5.5f);
			if (sakura) {
				p.color = ColorUtils.lerp(0xFFF9A8D4, 0xFFF472B6, rng.nextFloat());
			} else if (hearts) {
				p.color = ColorUtils.lerp(0xFFF43F5E, 0xFFFB7185, rng.nextFloat());
			} else {
				p.color = ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), rng.nextFloat());
			}
			p.createdAt = now;
			p.maxAgeMs = maxMs + rng.nextLong(-150, 220);
			particles.add(p);
		}
		if (particles.size() > 360) {
			particles.subList(0, particles.size() - 360).clear();
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || (particles.isEmpty() && waves.isEmpty())) {
			lastUpdateNanos = System.nanoTime();
			return;
		}

		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastUpdateNanos) / 1_000_000_000.0, 0.05);
		lastUpdateNanos = nowNanos;
		MinecraftClient mc = MinecraftClient.getInstance();
		long nowMs = System.currentTimeMillis();

		// Impact ripple waves
		for (int i = waves.size() - 1; i >= 0; i--) {
			Wave w = waves.get(i);
			long age = nowMs - w.createdAt;
			if (age >= 380L) {
				waves.remove(i);
				continue;
			}
			float t = age / 380.0f;
			float r = 0.25f + t * 1.15f;
			float alpha = 1.0f - t;
			Render3D.drawHorizontalGlowRing(
				matrices, consumers, camPos, w.x, w.y, w.z,
				Math.max(0.05f, r - 0.16f), r,
				ColorUtils.withAlpha(w.col, 0),
				ColorUtils.withAlpha(w.col, Math.round(195 * alpha)),
				28, false
			);
		}

		float baseSize = size.getFloat();
		String mode = shape.getValue();
		boolean sakura = "Sakura".equals(mode);

		for (int i = particles.size() - 1; i >= 0; i--) {
			Particle p = particles.get(i);
			long age = nowMs - p.createdAt;
			if (age >= p.maxAgeMs) {
				particles.remove(i);
				continue;
			}

			if (physics.isEnabled()) {
				p.vy -= (sakura ? 2.4 : 7.8) * dt;
				p.vx *= Math.pow(sakura ? 0.12 : 0.25, dt);
				p.vz *= Math.pow(sakura ? 0.12 : 0.25, dt);
			}

			double nx = p.x + p.vx * dt;
			double ny = p.y + p.vy * dt;
			double nz = p.z + p.vz * dt;

			if (physics.isEnabled() && mc.world != null) {
				BlockPos bp = BlockPos.ofFloored(nx, ny, nz);
				if (!mc.world.getBlockState(bp).isAir()) {
					p.vy = Math.abs(p.vy) * 0.55;
					p.vx *= 0.7;
					p.vz *= 0.7;
					ny = p.y + p.vy * dt;
				}
			}

			p.x = nx;
			p.y = ny;
			p.z = nz;
			p.spin += p.spinSpeed * (float) dt;

			float lifeFrac = 1.0f - (age / (float) p.maxAgeMs);
			float alpha = (float) Math.pow(lifeFrac, 0.7);
			float s = baseSize * (0.45f + 0.55f * lifeFrac);
			int core = ColorUtils.withAlpha(p.color, Math.round(240 * alpha));
			int outer = ColorUtils.withAlpha(p.color, Math.round(28 * alpha));

			switch (mode) {
				case "Sparkles" -> Render3D.drawBillboardStar(matrices, consumers, camPos, camRot, p.x, p.y, p.z, s, p.spin, core, outer);
				case "Sakura" -> Render3D.drawBillboardPetal(matrices, consumers, camPos, camRot, p.x, p.y, p.z, s * 1.15f, p.spin, core, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(140 * alpha)));
				case "Hearts" -> Render3D.drawBillboardHeart(matrices, consumers, camPos, camRot, p.x, p.y, p.z, s * 1.1f, (float) Math.sin(p.spin) * 0.25f, core, outer);
				case "Triangles" -> Render3D.drawBillboardTriangle(matrices, consumers, camPos, camRot, p.x, p.y, p.z, s * 1.15f, p.spin, core, outer);
				case "Cubes" -> {
					Box b = new Box(p.x - s * 0.55, p.y - s * 0.55, p.z - s * 0.55, p.x + s * 0.55, p.y + s * 0.55, p.z + s * 0.55);
					Render3D.drawFilledBox(matrices, consumers, camPos, b, ColorUtils.withAlpha(p.color, Math.round(150 * alpha)), false);
					Render3D.drawBoxOutline(matrices, consumers, camPos, b, core, 1.4f);
				}
				case "Bolts" -> {
					VertexConsumer vc = consumers.getBuffer(RenderLayers.lines());
					Matrix4f mat = matrices.peek().getPositionMatrix();
					float rx = (float) (p.x - camPos.x);
					float ry = (float) (p.y - camPos.y);
					float rz = (float) (p.z - camPos.z);
					float l = s * 1.6f;
					Render3D.line(vc, mat, rx, ry + l, rz, rx + l * 0.35f, ry, rz + l * 0.2f, core, 2.2f);
					Render3D.line(vc, mat, rx + l * 0.35f, ry, rz + l * 0.2f, rx - l * 0.25f, ry - l, rz - l * 0.2f, core, 2.2f);
				}
				default -> Render3D.drawBillboardDiamond(matrices, consumers, camPos, camRot, p.x, p.y, p.z, s, p.spin, core, outer);
			}
		}
	}
}
