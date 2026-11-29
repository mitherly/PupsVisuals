package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class LandDustModule extends Module {
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер пыли и брызг при приземлении", 1.0, 0.5, 2.0, 0.1));

	private static class DustSpec {
		double x, y, z, vx, vy, vz;
		int color;
		float size;
		long startMs, lifeMs;
	}

	private final List<DustSpec> motes = new ArrayList<>(64);
	private boolean wasInAir = false;
	private boolean wasInWater = false;
	private double peakFallSpeed = 0.0;
	private long lastNanos = System.nanoTime();

	public LandDustModule() {
		super("LandDust", "Кольцо пыли и водные брызги от ног при прыжке и приземлении", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		motes.clear();
		wasInAir = false;
		wasInWater = false;
		peakFallSpeed = 0.0;
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		double vy = mc.player.getVelocity().y;
		boolean onGround = mc.player.isOnGround();
		boolean inWater = mc.player.isTouchingWater();

		if (!onGround && !inWater) {
			wasInAir = true;
			if (vy < peakFallSpeed) peakFallSpeed = vy;
		} else {
			if (inWater && !wasInWater && peakFallSpeed < -0.18) {
				spawnSplash(mc, true, peakFallSpeed);
			} else if (wasInAir && onGround && peakFallSpeed < -0.22) {
				spawnSplash(mc, false, peakFallSpeed);
			}
			wasInAir = false;
			peakFallSpeed = 0.0;
		}
		wasInWater = inWater;
	}

	private void spawnSplash(MinecraftClient mc, boolean water, double impactVy) {
		Vec3d pos = mc.player.getEntityPos();
		int baseCol = 0xFFCBD5E1;
		if (water) {
			baseCol = 0xFF7DD3FC;
		} else {
			BlockPos below = mc.player.getBlockPos().down();
			BlockState st = mc.world.getBlockState(below);
			int mcCol = st.getMapColor(mc.world, below).color;
			if (mcCol != 0) baseCol = 0xFF000000 | mcCol;
		}

		float mul = scale.getFloat() * Math.min(1.8f, (float) (-impactVy * 1.4));
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		long now = System.currentTimeMillis();
		int n = water ? 18 : 14;
		for (int i = 0; i < n; i++) {
			if (motes.size() > 96) motes.remove(0);
			double a = (Math.PI * 2.0 * i / n) + rng.nextDouble(-0.25, 0.25);
			double spd = rng.nextDouble(1.1, 2.5) * Math.max(0.75, mul * 0.7);
			DustSpec m = new DustSpec();
			m.x = pos.x + Math.cos(a) * 0.22;
			m.y = pos.y + (water ? 0.14 : 0.08);
			m.z = pos.z + Math.sin(a) * 0.22;
			m.vx = Math.cos(a) * spd;
			m.vy = rng.nextDouble(water ? 1.4 : 0.5, water ? 2.8 : 1.4);
			m.vz = Math.sin(a) * spd;
			m.color = baseCol;
			m.size = (float) rng.nextDouble(0.055, 0.115) * scale.getFloat();
			m.startMs = now;
			m.lifeMs = rng.nextLong(360L, 620L);
			motes.add(m);
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || motes.isEmpty()) {
			lastNanos = System.nanoTime();
			return;
		}
		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastNanos) / 1_000_000_000.0, 0.05);
		lastNanos = nowNanos;
		long now = System.currentTimeMillis();

		for (int i = motes.size() - 1; i >= 0; i--) {
			DustSpec m = motes.get(i);
			long age = now - m.startMs;
			if (age >= m.lifeMs) {
				motes.remove(i);
				continue;
			}
			m.vy -= 5.2 * dt;
			m.x += m.vx * dt;
			m.y += m.vy * dt;
			m.z += m.vz * dt;
			float alpha = 1.0f - (age / (float) m.lifeMs);
			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				m.x, m.y, m.z,
				m.size * (0.5f + 0.5f * alpha),
				age * 0.005f,
				ColorUtils.withAlpha(m.color, Math.round(220 * alpha)),
				ColorUtils.withAlpha(m.color, Math.round(30 * alpha))
			);
		}
	}
}
