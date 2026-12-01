package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class EmberFloatModule extends Module {
	public final NumberSetting count = addSetting(new NumberSetting("Искры", "Максимум парящих угольков", 32.0, 10.0, 56.0, 2.0));
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус", "Дальность костров, лавы и факелов", 16.0, 8.0, 24.0, 2.0));

	private record HeatSource(double x, double y, double z, boolean soul) {}

	private static class Ember {
		double x, y, z;
		double vx, vy, vz;
		float phase, size;
		int color;
		long bornMs, lifeMs;
	}

	private final List<HeatSource> sources = new ArrayList<>();
	private final List<Ember> embers = new ArrayList<>();
	private long lastScanMs = 0L;
	private long lastFrameNanos = System.nanoTime();

	public EmberFloatModule() {
		super("EmberFloat", "Парящие тёплые искры и угольки над кострами, лавой, печами и факелами", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) {
			sources.clear();
			embers.clear();
			lastFrameNanos = System.nanoTime();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		long nowNanos = System.nanoTime();
		float dt = Math.min(0.05f, (nowNanos - lastFrameNanos) / 1_000_000_000.0f);
		lastFrameNanos = nowNanos;
		long now = System.currentTimeMillis();

		int rad = radius.getInt();
		if (now - lastScanMs > 280L) {
			lastScanMs = now;
			sources.clear();
			BlockPos c = mc.player.getBlockPos();
			BlockPos.Mutable scan = new BlockPos.Mutable();
			int radSq = rad * rad;

			for (int dx = -rad; dx <= rad && sources.size() < 24; dx++) {
				for (int dy = -6; dy <= 7 && sources.size() < 24; dy++) {
					for (int dz = -rad; dz <= rad && sources.size() < 24; dz++) {
						if (dx * dx + dy * dy + dz * dz > radSq) continue;
						scan.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz);
						BlockState st = mc.world.getBlockState(scan);
						Block b = st.getBlock();
						boolean fire = b == Blocks.CAMPFIRE || b == Blocks.LAVA || b == Blocks.FIRE || b == Blocks.MAGMA_BLOCK
							|| b == Blocks.TORCH || b == Blocks.WALL_TORCH
							|| ((b == Blocks.FURNACE || b == Blocks.BLAST_FURNACE || b == Blocks.SMOKER) && st.getLuminance() > 0);
						boolean soul = b == Blocks.SOUL_CAMPFIRE || b == Blocks.SOUL_FIRE || b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH;
						if ((fire || soul) && mc.world.isAir(scan.up())) {
							sources.add(new HeatSource(scan.getX() + 0.5, scan.getY() + 0.65, scan.getZ() + 0.5, soul));
						}
					}
				}
			}
		}

		ThreadLocalRandom rng = ThreadLocalRandom.current();
		if (!sources.isEmpty()) {
			int cap = count.getInt();
			for (int k = 0; k < 2 && embers.size() < cap; k++) {
				HeatSource src = sources.get(rng.nextInt(sources.size()));
				Ember e = new Ember();
				e.x = src.x + rng.nextDouble(-0.32, 0.32);
				e.y = src.y + rng.nextDouble(0.0, 0.25);
				e.z = src.z + rng.nextDouble(-0.32, 0.32);
				e.vx = rng.nextDouble(-0.22, 0.22);
				e.vy = rng.nextDouble(0.55, 1.35);
				e.vz = rng.nextDouble(-0.22, 0.22);
				e.phase = rng.nextFloat() * 6.28f;
				e.size = (float) rng.nextDouble(0.045, 0.085);
				e.color = src.soul
					? (rng.nextBoolean() ? 0xFF38BDF8 : 0xFFA5F3FC)
					: (rng.nextBoolean() ? 0xFFFF8C2B : 0xFFFDE047);
				e.bornMs = now;
				e.lifeMs = rng.nextLong(1400L, 2700L);
				embers.add(e);
			}
		}

		for (int i = embers.size() - 1; i >= 0; i--) {
			Ember e = embers.get(i);
			long age = now - e.bornMs;
			if (age >= e.lifeMs) {
				embers.remove(i);
				continue;
			}
			double ageSec = age * 0.001;
			e.x += (e.vx + Math.sin(ageSec * 4.5 + e.phase) * 0.28) * dt;
			e.y += e.vy * dt;
			e.z += (e.vz + Math.cos(ageSec * 4.2 + e.phase) * 0.28) * dt;

			float t = age / (float) e.lifeMs;
			float alpha = (float) Math.sin(t * Math.PI);
			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				e.x, e.y, e.z,
				e.size * (1.0f - t * 0.35f),
				t * 3.0f,
				ColorUtils.withAlpha(ColorUtils.brighten(e.color, 0.45f), Math.round(230 * alpha)),
				ColorUtils.withAlpha(e.color, 0),
				false
			);
		}
	}
}
