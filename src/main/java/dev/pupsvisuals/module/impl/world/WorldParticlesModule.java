package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class WorldParticlesModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting("Тип", "Вид атмосферных частиц в мире", "Biome Foliage", "Biome Foliage", "Fireflies", "Snow", "Embers", "Sakura"));
	public final NumberSetting count = addSetting(new NumberSetting("Количество", "Число частиц вокруг игрока", 40.0, 10.0, 100.0, 5.0));
	public final NumberSetting size = addSetting(new NumberSetting("Размер", "Масштаб частиц", 0.09, 0.04, 0.22, 0.01));

	private static class AmbParticle {
		double x, y, z;
		double vx, vy, vz;
		float phase, spin;
		float colorMix;
		int customColor;
		boolean petalShape;
		long createdAt, lifeMs;
	}

	private final List<AmbParticle> particles = new ArrayList<>();
	private final IdentityHashMap<Block, Integer> leafColorCache = new IdentityHashMap<>();
	private final BlockPos.Mutable probe = new BlockPos.Mutable();
	private long lastNanos = System.nanoTime();

	public WorldParticlesModule() {
		super("WorldParticles", "Реальная листва из крон деревьев, пепел Незера, светлячки или снег", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		particles.clear();
		leafColorCache.clear();
	}

	private int resolveLeafColor(Block block) {
		return leafColorCache.computeIfAbsent(block, b -> {
			String name = Registries.BLOCK.getId(b).getPath();
			if (name.contains("cherry")) return 0xFFFFA8CC;
			if (name.contains("spruce")) return 0xFF3F6E4A;
			if (name.contains("birch")) return 0xFF8CC452;
			if (name.contains("azalea")) return 0xFF7BD36E;
			if (name.contains("pale_oak")) return 0xFFA2A89C;
			if (name.contains("acacia") || name.contains("mangrove")) return 0xFF7CA83B;
			return 0xFF5BB952;
		});
	}

	private AmbParticle spawnBiomeParticle(MinecraftClient mc, Vec3d pPos, long now, ThreadLocalRandom rng) {
		World world = mc.world;
		if (world != null && world.getRegistryKey() == World.NETHER) {
			AmbParticle p = new AmbParticle();
			p.x = pPos.x + rng.nextDouble(-12.0, 12.0);
			p.y = pPos.y + rng.nextDouble(-1.0, 6.0);
			p.z = pPos.z + rng.nextDouble(-12.0, 12.0);
			p.vx = rng.nextDouble(-0.45, 0.45);
			p.vy = rng.nextDouble(0.55, 1.35);
			p.vz = rng.nextDouble(-0.45, 0.45);
			p.customColor = rng.nextBoolean() ? 0xFFFF8C42 : 0xFFCBD5E1;
			p.petalShape = false;
			p.phase = rng.nextFloat() * 6.28f;
			p.spin = rng.nextFloat() * 6.28f;
			p.createdAt = now;
			p.lifeMs = rng.nextLong(2600L, 4800L);
			return p;
		}

		if (world != null) {
			for (int tries = 0; tries < 10; tries++) {
				int bx = (int) Math.floor(pPos.x + rng.nextDouble(-12.0, 12.0));
				int by = (int) Math.floor(pPos.y + rng.nextDouble(0.0, 11.0));
				int bz = (int) Math.floor(pPos.z + rng.nextDouble(-12.0, 12.0));
				probe.set(bx, by, bz);
				BlockState st = world.getBlockState(probe);
				if (st.isIn(BlockTags.LEAVES)) {
					probe.set(bx, by - 1, bz);
					if (world.getBlockState(probe).isAir()) {
						AmbParticle p = new AmbParticle();
						p.x = bx + rng.nextDouble(0.15, 0.85);
						p.y = by - 0.08;
						p.z = bz + rng.nextDouble(0.15, 0.85);
						p.vx = rng.nextDouble(-0.45, 0.45);
						p.vy = rng.nextDouble(-0.95, -0.45);
						p.vz = rng.nextDouble(-0.45, 0.45);
						p.customColor = resolveLeafColor(st.getBlock());
						p.petalShape = true;
						p.phase = rng.nextFloat() * 6.28f;
						p.spin = rng.nextFloat() * 6.28f;
						p.createdAt = now;
						p.lifeMs = rng.nextLong(3200L, 6200L);
						return p;
					}
				}
			}
			// Desert sand wind check at feet
			probe.set((int) pPos.x, (int) Math.floor(pPos.y) - 1, (int) pPos.z);
			if (world.getBlockState(probe).isIn(BlockTags.SAND)) {
				AmbParticle p = new AmbParticle();
				p.x = pPos.x + rng.nextDouble(-11.0, 11.0);
				p.y = pPos.y + rng.nextDouble(0.2, 3.2);
				p.z = pPos.z + rng.nextDouble(-11.0, 11.0);
				p.vx = rng.nextDouble(0.8, 1.8);
				p.vy = rng.nextDouble(-0.15, 0.25);
				p.vz = rng.nextDouble(-0.4, 0.4);
				p.customColor = 0xFFE9C98A;
				p.petalShape = false;
				p.phase = rng.nextFloat() * 6.28f;
				p.spin = rng.nextFloat() * 6.28f;
				p.createdAt = now;
				p.lifeMs = rng.nextLong(2200L, 4000L);
				return p;
			}
		}
		return null;
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastNanos) / 1_000_000_000.0, 0.05);
		lastNanos = nowNanos;
		long now = System.currentTimeMillis();

		Vec3d pPos = mc.player.getEntityPos();
		int targetCount = count.getInt();
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		boolean biomeMode = mode.is("Biome Foliage");

		int spawnBudget = biomeMode ? 3 : targetCount;
		while (particles.size() < targetCount && spawnBudget-- > 0) {
			if (biomeMode) {
				AmbParticle bp = spawnBiomeParticle(mc, pPos, now, rng);
				if (bp != null) particles.add(bp);
				continue;
			}
			AmbParticle p = new AmbParticle();
			p.x = pPos.x + rng.nextDouble(-13.0, 13.0);
			p.z = pPos.z + rng.nextDouble(-13.0, 13.0);
			p.y = pPos.y + ((mode.is("Snow") || mode.is("Sakura")) ? rng.nextDouble(3.0, 11.0) : rng.nextDouble(-1.0, 6.0));
			p.phase = rng.nextFloat() * 6.28f;
			p.spin = rng.nextFloat() * 6.28f;
			p.colorMix = rng.nextFloat();
			p.createdAt = now;
			p.lifeMs = rng.nextLong(3500L, 6500L);
			if (mode.is("Snow")) {
				p.vx = rng.nextDouble(-0.35, 0.35);
				p.vy = rng.nextDouble(-1.6, -0.8);
				p.vz = rng.nextDouble(-0.35, 0.35);
			} else if (mode.is("Sakura")) {
				p.vx = rng.nextDouble(-0.55, 0.55);
				p.vy = rng.nextDouble(-1.15, -0.55);
				p.vz = rng.nextDouble(-0.55, 0.55);
			} else if (mode.is("Embers")) {
				p.vx = rng.nextDouble(-0.4, 0.4);
				p.vy = rng.nextDouble(0.7, 1.5);
				p.vz = rng.nextDouble(-0.4, 0.4);
			} else {
				p.vx = rng.nextDouble(-0.45, 0.45);
				p.vy = rng.nextDouble(-0.2, 0.25);
				p.vz = rng.nextDouble(-0.45, 0.45);
			}
			particles.add(p);
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float baseSize = size.getFloat();
		boolean fireflies = mode.is("Fireflies");
		boolean sakura = mode.is("Sakura");

		for (int i = particles.size() - 1; i >= 0; i--) {
			AmbParticle p = particles.get(i);
			long age = now - p.createdAt;
			double distSq = (p.x - pPos.x) * (p.x - pPos.x) + (p.z - pPos.z) * (p.z - pPos.z);
			if (age >= p.lifeMs || distSq > 260.0) {
				particles.remove(i);
				continue;
			}

			if (fireflies) {
				double sway = Math.sin(now * 0.002 + p.phase) * 0.5;
				p.x += (p.vx + sway) * dt;
				p.y += (p.vy + Math.cos(now * 0.0025 + p.phase) * 0.35) * dt;
				p.z += (p.vz - sway) * dt;
			} else if (sakura || (biomeMode && p.petalShape)) {
				double flutter = Math.sin(now * 0.0028 + p.phase) * 0.65;
				p.x += (p.vx + flutter) * dt;
				p.y += p.vy * dt;
				p.z += (p.vz + Math.cos(now * 0.0024 + p.phase) * 0.45) * dt;
			} else {
				p.x += p.vx * dt;
				p.y += p.vy * dt;
				p.z += p.vz * dt;
			}
			p.spin += ((sakura || p.petalShape) ? 2.4f : 1.5f) * (float) dt;

			float lifeFrac = age / (float) p.lifeMs;
			float fade = (float) Math.sin(lifeFrac * Math.PI);
			int col = biomeMode
				? p.customColor
				: mode.is("Snow")
					? 0xFFFFFFFF
					: sakura
						? ColorUtils.lerp(0xFFFFB7D5, 0xFFFF7AA8, p.colorMix)
						: ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), p.colorMix);

			if (sakura || (biomeMode && p.petalShape)) {
				Render3D.drawBillboardPetal(
					matrices, consumers, camPos, camRot,
					p.x, p.y, p.z,
					baseSize * 1.15f * (0.7f + 0.3f * fade),
					p.spin,
					ColorUtils.withAlpha(col, Math.round(230 * fade)),
					ColorUtils.withAlpha(ColorUtils.lerp(col, 0xFFFFFFFF, 0.35f), Math.round(115 * fade))
				);
			} else {
				Render3D.drawBillboardDiamond(
					matrices, consumers, camPos, camRot,
					p.x, p.y, p.z,
					baseSize * (0.65f + 0.35f * fade),
					p.spin,
					ColorUtils.withAlpha(col, Math.round(220 * fade)),
					ColorUtils.withAlpha(col, Math.round(20 * fade))
				);
			}
		}
	}
}
