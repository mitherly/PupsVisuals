package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.RedstoneLampBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

public class LightBloomModule extends Module {
	public final ModeSetting tintMode = addSetting(new ModeSetting("Оттенок", "Цвет ореола источников света", "Natural", "Natural", "Theme Sync"));
	public final NumberSetting intensity = addSetting(new NumberSetting("Яркость", "Мягкость и сила свечения", 0.75, 0.2, 1.5, 0.05));
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус", "Дальность поиска фонарей и факелов", 16.0, 8.0, 24.0, 2.0));

	private record LightNode(double x, double y, double z, float size, int color, BlockPos pos) {}

	private final List<LightNode> cached = new ArrayList<>();
	private long lastScanMs = 0L;

	public LightBloomModule() {
		super("LightBloom", "Мягкое атмосферное свечение у видимых фонарей, факелов, костров и лавы", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) {
			cached.clear();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		long now = System.currentTimeMillis();
		int rad = radius.getInt();
		if (now - lastScanMs > 220L) {
			lastScanMs = now;
			cached.clear();

			BlockPos center = mc.player.getBlockPos();
			BlockPos.Mutable scan = new BlockPos.Mutable();
			int radSq = rad * rad;

			for (int dx = -rad; dx <= rad && cached.size() < 28; dx++) {
				for (int dy = -6; dy <= 8 && cached.size() < 28; dy++) {
					for (int dz = -rad; dz <= rad && cached.size() < 28; dz++) {
						if (dx * dx + dy * dy + dz * dz > radSq) continue;
						scan.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
						BlockState st = mc.world.getBlockState(scan);
						if (st.getLuminance() < 8) continue;

						LightNode node = classifyLight(st, scan);
						if (node != null) {
							cached.add(node);
						}
					}
				}
			}
		}

		if (cached.isEmpty()) return;

		Vec3d eye = mc.player.getEyePos();
		float str = intensity.getFloat();
		float pulse = (float) (0.94 + 0.06 * Math.sin(now * 0.0045));

		for (LightNode node : cached) {
			// Strict line-of-sight check: zero wallhack/base-finder leaks through walls
			BlockHitResult hit = mc.world.raycast(new RaycastContext(
				eye, new Vec3d(node.x, node.y, node.z),
				RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, mc.player
			));
			if (hit.getType() != HitResult.Type.MISS && !hit.getBlockPos().equals(node.pos)) {
				continue;
			}

			double d = camPos.distanceTo(new Vec3d(node.x, node.y, node.z));
			float fade = MathHelper.clamp(1.0f - (float) (d / rad), 0.0f, 1.0f);
			if (fade <= 0.04f) continue;

			int col = tintMode.is("Theme Sync") ? PupsVisuals.get().getThemeManager().getAccent(0) : node.color;
			int alphaCore = Math.round(52 * str * fade * pulse);

			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				node.x, node.y, node.z,
				node.size * 0.65f, 0.0f,
				ColorUtils.withAlpha(ColorUtils.brighten(col, 0.5f), alphaCore),
				ColorUtils.withAlpha(col, 0),
				false
			);
			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				node.x, node.y, node.z,
				node.size * 1.45f, 0.785f,
				ColorUtils.withAlpha(col, Math.round(alphaCore * 0.45f)),
				ColorUtils.withAlpha(col, 0),
				false
			);
		}
	}

	private static LightNode classifyLight(BlockState st, BlockPos pos) {
		Block b = st.getBlock();
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;

		if (b == Blocks.TORCH || b == Blocks.WALL_TORCH) {
			return new LightNode(x, y + 0.12, z, 1.15f, 0xFFFFB24A, pos.toImmutable());
		}
		if (b == Blocks.SOUL_TORCH || b == Blocks.SOUL_WALL_TORCH || b == Blocks.SOUL_LANTERN || b == Blocks.SOUL_CAMPFIRE) {
			return new LightNode(x, y + 0.05, z, 1.25f, 0xFF38BDF8, pos.toImmutable());
		}
		if (b == Blocks.LANTERN || b == Blocks.CAMPFIRE || b == Blocks.JACK_O_LANTERN || b == Blocks.SHROOMLIGHT || b == Blocks.GLOWSTONE) {
			return new LightNode(x, y, z, 1.35f, 0xFFFFBC5C, pos.toImmutable());
		}
		if (b == Blocks.SEA_LANTERN || b == Blocks.CONDUIT) {
			return new LightNode(x, y, z, 1.40f, 0xFF7DD3FC, pos.toImmutable());
		}
		if (b == Blocks.END_ROD || b == Blocks.OCHRE_FROGLIGHT || b == Blocks.PEARLESCENT_FROGLIGHT || b == Blocks.VERDANT_FROGLIGHT) {
			return new LightNode(x, y, z, 1.25f, 0xFFFDE68A, pos.toImmutable());
		}
		if (b == Blocks.REDSTONE_LAMP && Boolean.TRUE.equals(st.get(RedstoneLampBlock.LIT))) {
			return new LightNode(x, y, z, 1.45f, 0xFFFFB74D, pos.toImmutable());
		}
		if (b == Blocks.LAVA || b == Blocks.MAGMA_BLOCK) {
			return new LightNode(x, y + 0.35, z, 1.65f, 0xFFFF6D28, pos.toImmutable());
		}
		return null;
	}
}
