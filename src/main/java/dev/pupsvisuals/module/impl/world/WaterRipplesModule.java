package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class WaterRipplesModule extends Module {
	public final BooleanSetting rainRipples = addSetting(new BooleanSetting("От дождя", "Небольшая рябь на поверхности воды во время дождя", true));
	public final NumberSetting maxRadius = addSetting(new NumberSetting("Радиус волны", "Максимальный размер круга на воде", 1.15, 0.5, 2.2, 0.05));

	private static class Ripple {
		double x, y, z;
		float targetR;
		long createdAt, lifeMs;
	}

	private final List<Ripple> ripples = new ArrayList<>();
	private long lastStepMs = 0L;

	public WaterRipplesModule() {
		super("WaterRipples", "Круги на воде при движении сущностей и во время дождя", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		ripples.clear();
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;
		long now = System.currentTimeMillis();

		if (now - lastStepMs >= 160L) {
			lastStepMs = now;
			Vec3d pPos = mc.player.getEntityPos();
			for (Entity e : mc.world.getEntities()) {
				if (e.squaredDistanceTo(pPos) > 400.0) continue;
				if (!e.isTouchingWater()) continue;
				if (e.getVelocity().horizontalLengthSquared() < 0.0015 && !mc.world.isRaining()) continue;

				double wy = findWaterSurfaceY(mc, e.getX(), e.getY(), e.getZ());
				if (!Double.isNaN(wy)) {
					spawnRipple(e.getX(), wy, e.getZ(), maxRadius.getFloat(), 780L);
				}
			}
		}

		if (rainRipples.isEnabled() && mc.world.isRaining()) {
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			for (int attempt = 0; attempt < 2; attempt++) {
				double rx = mc.player.getX() + rng.nextDouble(-11.0, 11.0);
				double rz = mc.player.getZ() + rng.nextDouble(-11.0, 11.0);
				double ry = mc.player.getY() + rng.nextDouble(-3.0, 2.5);
				BlockPos bp = BlockPos.ofFloored(rx, ry, rz);
				if (mc.world.getBlockState(bp).isOf(Blocks.WATER)
					&& mc.world.isAir(bp.up())
					&& mc.world.isSkyVisible(bp.up())) {
					spawnRipple(rx, bp.getY() + 0.9, rz, maxRadius.getFloat() * 0.48f, 560L);
				}
			}
		}
	}

	private double findWaterSurfaceY(MinecraftClient mc, double x, double y, double z) {
		for (int dy = 1; dy >= -1; dy--) {
			BlockPos bp = BlockPos.ofFloored(x, y + dy, z);
			if (mc.world.getBlockState(bp).isOf(Blocks.WATER) && !mc.world.getBlockState(bp.up()).isOf(Blocks.WATER)) {
				return bp.getY() + 0.9;
			}
		}
		return Double.NaN;
	}

	private void spawnRipple(double x, double y, double z, float radius, long life) {
		if (ripples.size() >= 64) ripples.remove(0);
		Ripple r = new Ripple();
		r.x = x;
		r.y = y;
		r.z = z;
		r.targetR = radius;
		r.createdAt = System.currentTimeMillis();
		r.lifeMs = life;
		ripples.add(r);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled() || ripples.isEmpty()) return;
		long now = System.currentTimeMillis();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int baseCol = ColorUtils.lerp(0xFF7DD3FC, theme.getPrimary(), 0.35f);

		for (int i = ripples.size() - 1; i >= 0; i--) {
			Ripple r = ripples.get(i);
			long age = now - r.createdAt;
			if (age >= r.lifeMs) {
				ripples.remove(i);
				continue;
			}
			float p = age / (float) r.lifeMs;
			float fade = (1.0f - p) * (1.0f - p);
			float outer = 0.08f + r.targetR * p;
			float inner = Math.max(0.02f, outer - 0.07f);
			Render3D.drawHorizontalGlowRing(
				matrices, consumers, camPos,
				r.x, r.y, r.z,
				inner, outer,
				ColorUtils.withAlpha(baseCol, Math.round(165 * fade)),
				ColorUtils.withAlpha(0xFFFFFFFF, Math.round(25 * fade)),
				22, false
			);
		}
	}
}
