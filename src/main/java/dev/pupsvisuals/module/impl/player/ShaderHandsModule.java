package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public class ShaderHandsModule extends Module {
	public final NumberSetting glowRadius = addSetting(new NumberSetting("Радиус ауры", "Размер энергетических частиц у руки", 0.22, 0.08, 0.45, 0.02));
	public final BooleanSetting orbitingSparks = addSetting(new BooleanSetting("Искры у руки", "Вращающиеся неоновые огни вокруг предмета", true));

	public ShaderHandsModule() {
		super("ShaderHands", "Неоновое свечение и энергетические орбы вокруг рук и предмета", Category.PLAYER, false);
	}

	public void renderHandEffect(MatrixStack matrices, OrderedRenderCommandQueue queue, boolean mainHand) {
		if (!isEnabled()) return;
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(12);
		float r = glowRadius.getFloat();
		boolean sparks = orbitingSparks.isEnabled();
		double time = (System.currentTimeMillis() % 60000L) * 0.001;

		queue.submitCustom(matrices, PupsPipelines.WORLD_QUADS_THROUGH_LAYER, (entry, vc) -> {
			Matrix4f mat = entry.getPositionMatrix();
			float ox = mainHand ? 0.04f : -0.04f;
			float oy = -0.05f;
			float oz = -0.10f;

			// Soft additive glow diamond behind held hand/item
			int centerCol = ColorUtils.withAlpha(c1, 88);
			int edgeCol = ColorUtils.withAlpha(c2, 0);
			vc.vertex(mat, ox, oy, oz).color(centerCol);
			vc.vertex(mat, ox, oy + r, oz).color(edgeCol);
			vc.vertex(mat, ox + r, oy, oz).color(edgeCol);
			vc.vertex(mat, ox, oy - r, oz).color(edgeCol);

			vc.vertex(mat, ox, oy, oz).color(centerCol);
			vc.vertex(mat, ox, oy - r, oz).color(edgeCol);
			vc.vertex(mat, ox - r, oy, oz).color(edgeCol);
			vc.vertex(mat, ox, oy + r, oz).color(edgeCol);

			if (sparks) {
				for (int i = 0; i < 4; i++) {
					double a = time * 3.2 + i * (Math.PI * 0.5);
					float sx = ox + (float) Math.cos(a) * r * 0.85f;
					float sy = oy + (float) Math.sin(a * 1.4) * r * 0.55f;
					float sz = oz + (float) Math.sin(a) * r * 0.45f;
					float szOrb = 0.025f;
					int sc = ColorUtils.withAlpha(i % 2 == 0 ? c1 : c2, 220);
					int se = ColorUtils.withAlpha(sc, 10);

					vc.vertex(mat, sx, sy, sz).color(sc);
					vc.vertex(mat, sx, sy + szOrb, sz).color(se);
					vc.vertex(mat, sx + szOrb, sy, sz).color(se);
					vc.vertex(mat, sx, sy - szOrb, sz).color(se);

					vc.vertex(mat, sx, sy, sz).color(sc);
					vc.vertex(mat, sx, sy - szOrb, sz).color(se);
					vc.vertex(mat, sx - szOrb, sy, sz).color(se);
					vc.vertex(mat, sx, sy + szOrb, sz).color(se);
				}
			}
		});
	}
}
