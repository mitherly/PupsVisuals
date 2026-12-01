package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class WetPuddlesModule extends Module {
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус", "Дальность луж и бликов на земле", 14.0, 8.0, 22.0, 2.0));
	public final NumberSetting strength = addSetting(new NumberSetting("Насыщенность", "Выразительность отражения и мокрой поверхности", 0.85, 0.25, 1.50, 0.05));
	public final BooleanSetting rainRipples = addSetting(new BooleanSetting("Круги от капель", "Мелкие брызги и круги в лужах под дождём", true));

	private record PuddlePatch(int x, int y, int z, float scale) {}

	private static class Splash {
		double x, y, z;
		long bornMs, lifeMs;
	}

	private final List<PuddlePatch> patches = new ArrayList<>();
	private final List<Splash> splashes = new ArrayList<>();
	private long lastScanMs = 0L;
	private BlockPos lastOrigin = null;

	public WetPuddlesModule() {
		super("WetPuddles", "Блестящие лужи на земле и круги от капель дождя под открытым небом", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled()) {
			patches.clear();
			splashes.clear();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		AmbienceModule amb = PupsVisuals.get().getModuleManager().get(AmbienceModule.class);
		boolean snowOnly = amb != null && amb.isEnabled() && amb.weather.is("Snow");
		float rain = mc.world.getRainGradient(1.0f);
		if (snowOnly || rain < 0.22f) {
			patches.clear();
			splashes.clear();
			return;
		}

		long now = System.currentTimeMillis();
		int rad = radius.getInt();
		BlockPos center = mc.player.getBlockPos();

		if (lastOrigin == null || now - lastScanMs > 240L || center.getSquaredDistance(lastOrigin) > 4.0) {
			lastScanMs = now;
			lastOrigin = center;
			patches.clear();

			int minY = Math.max(mc.world.getBottomY(), center.getY() - 8);
			int maxY = Math.min(mc.world.getTopYInclusive(), center.getY() + 10);
			BlockPos.Mutable scan = new BlockPos.Mutable();
			BlockPos.Mutable up = new BlockPos.Mutable();

			for (int dx = -rad; dx <= rad && patches.size() < 260; dx++) {
				for (int dz = -rad; dz <= rad && patches.size() < 260; dz++) {
					if (dx * dx + dz * dz > rad * rad) continue;
					int bx = center.getX() + dx;
					int bz = center.getZ() + dz;
					// Deterministic sparse organic pattern across grid
					long h = (bx * 73856093L) ^ (bz * 19349663L);
					if ((h & 3L) != 0L) continue;

					for (int y = maxY; y >= minY; y--) {
						scan.set(bx, y, bz);
						BlockState st = mc.world.getBlockState(scan);
						if (st.isAir() || !st.getFluidState().isEmpty()) continue;
						if (!st.isSideSolidFullSquare(mc.world, scan, Direction.UP)
							|| st.isOf(Blocks.SNOW) || st.isOf(Blocks.SNOW_BLOCK)) {
							break;
						}
						up.set(bx, y + 1, bz);
						BlockState above = mc.world.getBlockState(up);
						if ((above.isAir() || above.isReplaceable()) && above.getFluidState().isEmpty() && mc.world.isSkyVisible(up)) {
							float size = 0.65f + ((Math.abs(h >> 4) % 30) / 100.0f);
							patches.add(new PuddlePatch(bx, y, bz, size));
						}
						break;
					}
				}
			}
		}

		if (patches.isEmpty()) return;

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		float str = strength.getFloat() * MathHelper.clamp(rain, 0.25f, 1.0f);
		float maxR = Math.max(6.0f, rad);

		for (PuddlePatch p : patches) {
			float rx = (float) (p.x - camPos.x);
			float rz = (float) (p.z - camPos.z);
			float dist = (float) Math.sqrt(rx * rx + rz * rz);
			float fade = MathHelper.clamp(1.0f - dist / maxR, 0.0f, 1.0f);
			if (fade <= 0.05f) continue;

			float py = (float) (p.y + 1.009 - camPos.y);
			float margin = (1.0f - p.scale) * 0.5f;
			int sheen = ColorUtils.rgba(165, 205, 238, Math.round(74 * str * fade));

			vc.vertex(mat, rx + margin, py, rz + margin).color(sheen);
			vc.vertex(mat, rx + margin, py, rz + 1.0f - margin).color(sheen);
			vc.vertex(mat, rx + 1.0f - margin, py, rz + 1.0f - margin).color(sheen);
			vc.vertex(mat, rx + 1.0f - margin, py, rz + margin).color(sheen);
		}

		if (rainRipples.isEnabled()) {
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			if (splashes.size() < 22 && rng.nextFloat() < 0.45f) {
				PuddlePatch pick = patches.get(rng.nextInt(patches.size()));
				Splash s = new Splash();
				s.x = pick.x + 0.25 + rng.nextDouble(0.5);
				s.y = pick.y + 1.015;
				s.z = pick.z + 0.25 + rng.nextDouble(0.5);
				s.bornMs = now;
				s.lifeMs = rng.nextLong(360L, 620L);
				splashes.add(s);
			}

			for (int i = splashes.size() - 1; i >= 0; i--) {
				Splash s = splashes.get(i);
				long age = now - s.bornMs;
				if (age >= s.lifeMs) {
					splashes.remove(i);
					continue;
				}
				float t = age / (float) s.lifeMs;
				float rOuter = 0.06f + t * 0.36f;
				float rInner = Math.max(0.01f, rOuter - 0.045f);
				float a = (1.0f - t) * str;
				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos,
					s.x, s.y, s.z,
					rInner, rOuter,
					ColorUtils.withAlpha(0xFFD6EEFF, Math.round(135 * a)),
					ColorUtils.withAlpha(0xFF9ACFFF, 0),
					14, false
				);
			}
		}
	}
}
