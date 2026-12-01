package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.RenderStateBridge;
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
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class WaterCausticsModule extends Module {
	public final ModeSetting tintMode = addSetting(new ModeSetting("Оттенок", "Цвет водных каустик", "Aqua Sun", "Aqua Sun", "Theme Sync"));
	public final NumberSetting intensity = addSetting(new NumberSetting("Яркость", "Выразительность бликов и переливов", 0.90, 0.25, 1.80, 0.05));
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус", "Дальность отображения водных бликов", 14.0, 8.0, 22.0, 2.0));

	private record WaterTile(int x, float y, int z, boolean underwaterFloor) {}

	private final List<WaterTile> tiles = new ArrayList<>();
	private long lastScanMs = 0L;
	private BlockPos lastOrigin = null;

	public WaterCausticsModule() {
		super("WaterCaustics", "Анимированные солнечные каустики и переливы на поверхности воды и мелководье", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled()) {
			tiles.clear();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		long now = System.currentTimeMillis();
		int rad = radius.getInt();
		BlockPos center = mc.player.getBlockPos();

		if (lastOrigin == null || now - lastScanMs > 220L || center.getSquaredDistance(lastOrigin) > 4.0) {
			lastScanMs = now;
			lastOrigin = center;
			tiles.clear();

			int minY = Math.max(mc.world.getBottomY(), center.getY() - 8);
			int maxY = Math.min(mc.world.getTopYInclusive(), center.getY() + 8);
			BlockPos.Mutable scan = new BlockPos.Mutable();
			BlockPos.Mutable up = new BlockPos.Mutable();
			BlockPos.Mutable down = new BlockPos.Mutable();

			for (int dx = -rad; dx <= rad && tiles.size() < 480; dx++) {
				for (int dz = -rad; dz <= rad && tiles.size() < 480; dz++) {
					if (dx * dx + dz * dz > rad * rad) continue;
					int bx = center.getX() + dx;
					int bz = center.getZ() + dz;
					for (int y = maxY; y >= minY; y--) {
						scan.set(bx, y, bz);
						BlockState st = mc.world.getBlockState(scan);
						if (!st.isOf(Blocks.WATER)) continue;

						up.set(bx, y + 1, bz);
						down.set(bx, y - 1, bz);
						BlockState above = mc.world.getBlockState(up);
						BlockState below = mc.world.getBlockState(down);

						if (above.isAir() && mc.world.isSkyVisible(up)) {
							tiles.add(new WaterTile(bx, y + 0.90f, bz, false));
						} else if (below.isSideSolidFullSquare(mc.world, down, Direction.UP) && mc.world.isSkyVisible(up)) {
							tiles.add(new WaterTile(bx, y + 0.02f, bz, true));
						}
					}
				}
			}
		}

		if (tiles.isEmpty()) return;

		float sunAngle = RenderStateBridge.sunAngleRad;
		Vector3f sunDir = new Vector3f(0.0f, 1.0f, 0.0f)
			.rotateX(sunAngle)
			.rotateY((float) (-Math.PI * 0.5))
			.normalize();
		float dayFactor = MathHelper.clamp((sunDir.y + 0.25f) / 0.55f, 0.22f, 1.0f);

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		double time = (now % 120000L) * 0.0022;
		float str = intensity.getFloat() * dayFactor;
		int baseCol = tintMode.is("Theme Sync")
			? ColorUtils.brighten(PupsVisuals.get().getThemeManager().getAccent(8), 0.35f)
			: 0xFF9BE7FF;
		float maxR = Math.max(6.0f, rad);

		for (WaterTile tile : tiles) {
			float rx = (float) (tile.x - camPos.x);
			float rz = (float) (tile.z - camPos.z);
			float dist = (float) Math.sqrt(rx * rx + rz * rz);
			float fade = MathHelper.clamp(1.0f - dist / maxR, 0.0f, 1.0f);
			if (fade <= 0.04f) continue;

			double w1 = Math.sin(tile.x * 1.15 + tile.z * 0.75 + time);
			double w2 = Math.cos(tile.z * 1.25 - tile.x * 0.65 + time * 1.28);
			float net = (float) Math.pow(Math.max(0.0, 0.5 + 0.5 * w1 * w2), 2.1);
			if (net <= 0.06f) continue;

			int alpha = Math.round(MathHelper.clamp((tile.underwaterFloor ? 82 : 48) * net * str * fade, 0.0f, 120.0f));
			int col = ColorUtils.withAlpha(baseCol, alpha);
			float ry = (float) (tile.y - camPos.y);

			vc.vertex(mat, rx + 0.06f, ry, rz + 0.06f).color(col);
			vc.vertex(mat, rx + 0.06f, ry, rz + 0.94f).color(col);
			vc.vertex(mat, rx + 0.94f, ry, rz + 0.94f).color(col);
			vc.vertex(mat, rx + 0.94f, ry, rz + 0.06f).color(col);
		}
	}
}
