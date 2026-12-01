package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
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

public class LowMistModule extends Module {
	public final NumberSetting density = addSetting(new NumberSetting("Плотность", "Прозрачность утренней и ночной дымки", 0.85, 0.25, 1.50, 0.05));
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус", "Дальность слоёв тумана", 18.0, 10.0, 26.0, 2.0));
	public final BooleanSetting nightDawnOnly = addSetting(new BooleanSetting("Утро / Ночь / Дождь", "Скрывать дымку ярким днём в солнечную погоду", true));

	private record MistCell(int x, float y, int z, boolean overWater) {}

	private final List<MistCell> cells = new ArrayList<>();
	private long lastScanMs = 0L;
	private BlockPos lastOrigin = null;

	public LowMistModule() {
		super("LowMist", "Мягкий стелющийся туман над реками, полянами и низинами на рассвете и ночью", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled()) {
			cells.clear();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		float timeMult = 1.0f;
		if (nightDawnOnly.isEnabled()) {
			long tod = Math.floorMod(mc.world.getTimeOfDay(), 24000L);
			boolean rain = mc.world.getRainGradient(1.0f) > 0.2f;
			if (!rain && tod > 2400L && tod < 11400L) {
				cells.clear();
				return;
			}
		}

		long now = System.currentTimeMillis();
		int rad = radius.getInt();
		BlockPos center = mc.player.getBlockPos();

		if (lastOrigin == null || now - lastScanMs > 260L || center.getSquaredDistance(lastOrigin) > 4.0) {
			lastScanMs = now;
			lastOrigin = center;
			cells.clear();

			int minY = Math.max(mc.world.getBottomY(), center.getY() - 8);
			int maxY = Math.min(mc.world.getTopYInclusive(), center.getY() + 8);
			BlockPos.Mutable scan = new BlockPos.Mutable();
			BlockPos.Mutable up = new BlockPos.Mutable();

			for (int dx = -rad; dx <= rad && cells.size() < 220; dx += 2) {
				for (int dz = -rad; dz <= rad && cells.size() < 220; dz += 2) {
					if (dx * dx + dz * dz > rad * rad) continue;
					int bx = center.getX() + dx;
					int bz = center.getZ() + dz;
					for (int y = maxY; y >= minY; y--) {
						scan.set(bx, y, bz);
						BlockState st = mc.world.getBlockState(scan);
						boolean water = st.isOf(Blocks.WATER);
						boolean solid = st.isSideSolidFullSquare(mc.world, scan, Direction.UP);
						if (!water && !solid) continue;

						up.set(bx, y + 1, bz);
						if (mc.world.isAir(up) && mc.world.isSkyVisible(up)) {
							cells.add(new MistCell(bx, y + (water ? 1.18f : 1.24f), bz, water));
						}
						break;
					}
				}
			}
		}

		if (cells.isEmpty()) return;

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		double time = (now % 180000L) * 0.00045;
		float dens = density.getFloat() * timeMult;
		int tint = ColorUtils.lerp(0xFFD6E2F5, PupsVisuals.get().getThemeManager().getAccent(0), 0.14f);
		float maxR = Math.max(8.0f, rad);

		for (MistCell cell : cells) {
			double drift = Math.sin(time + cell.x * 0.18 + cell.z * 0.14) * 0.35;
			float rx = (float) (cell.x + drift - camPos.x);
			float rz = (float) (cell.z + Math.cos(time + cell.z * 0.2) * 0.30 - camPos.z);
			float dist = (float) Math.sqrt(rx * rx + rz * rz);

			// Keep immediate camera area clear so mist never clouds close combat visibility
			float nearFade = MathHelper.clamp((dist - 2.6f) / 3.8f, 0.0f, 1.0f);
			float farFade = MathHelper.clamp(1.0f - dist / maxR, 0.0f, 1.0f);
			float fade = nearFade * farFade;
			if (fade <= 0.03f) continue;

			float ry = (float) (cell.y + Math.sin(time * 1.8 + cell.x) * 0.06 - camPos.y);
			int alpha = Math.round(MathHelper.clamp((cell.overWater ? 32 : 20) * dens * fade, 0.0f, 48.0f));
			int col = ColorUtils.withAlpha(tint, alpha);

			vc.vertex(mat, rx - 0.55f, ry, rz - 0.55f).color(col);
			vc.vertex(mat, rx - 0.55f, ry, rz + 1.55f).color(col);
			vc.vertex(mat, rx + 1.55f, ry, rz + 1.55f).color(col);
			vc.vertex(mat, rx + 1.55f, ry, rz - 0.55f).color(col);
		}
	}
}
