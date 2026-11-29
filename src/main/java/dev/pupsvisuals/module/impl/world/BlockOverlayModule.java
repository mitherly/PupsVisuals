package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.state.OutlineRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;

import java.util.List;

public class BlockOverlayModule extends Module {
	public final BooleanSetting fill = addSetting(new BooleanSetting("Заливка", "Полупрозрачная подсветка граней блока", true));
	public final NumberSetting fillAlpha = addSetting(new NumberSetting("Прозрачность заливки", "Прозрачность внутренней заливки", 0.22, 0.05, 0.75, 0.02));
	public final NumberSetting lineWidth = addSetting(new NumberSetting("Толщина линий", "Толщина обводки блока", 2.0, 1.0, 5.0, 0.25));
	public final BooleanSetting pulse = addSetting(new BooleanSetting("Пульсация", "Плавное дыхание яркости", true));

	private BlockPos cachedPos;
	private VoxelShape cachedShape;
	private List<Box> cachedBoxes = List.of();

	public BlockOverlayModule() {
		super("BlockOverlay", "Подсветка и обводка выбранного блока", Category.WORLD, true);
		fillAlpha.visibleWhen(fill::isEnabled);
	}

	public boolean renderOutline(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, OutlineRenderState state) {
		if (!isEnabled() || state == null) return true;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float wave = pulse.isEnabled() ? (float) (0.78 + 0.22 * Math.sin(System.currentTimeMillis() * 0.004)) : 1.0f;
		int accent = theme.getAccent(0);

		BlockPos pos = state.pos();
		VoxelShape shape = state.shape();
		if (!pos.equals(cachedPos) || shape != cachedShape) {
			cachedPos = pos.toImmutable();
			cachedShape = shape;
			List<Box> local = shape.getBoundingBoxes();
			java.util.ArrayList<Box> offsetBoxes = new java.util.ArrayList<>(local.size());
			for (Box b : local) {
				offsetBoxes.add(b.offset(pos.getX(), pos.getY(), pos.getZ()).expand(0.002));
			}
			cachedBoxes = offsetBoxes;
		}

		for (Box worldBox : cachedBoxes) {
			if (fill.isEnabled()) {
				int fCol = ColorUtils.withAlpha(accent, Math.round(fillAlpha.getFloat() * 255.0f * wave));
				Render3D.drawFilledBox(matrices, consumers, camPos, worldBox, fCol, false);
			}
			int lineCol = ColorUtils.withAlpha(accent, Math.round(235.0f * wave));
			Render3D.drawBoxOutline(matrices, consumers, camPos, worldBox, lineCol, lineWidth.getFloat());
		}
		return false;
	}
}
