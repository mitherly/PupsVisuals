package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

public class SwingTrailModule extends Module {
	public final NumberSetting width = addSetting(new NumberSetting("Толщина", "Ширина ленты следа при взмахе", 1.0, 0.4, 2.2, 0.1));
	public final NumberSetting opacity = addSetting(new NumberSetting("Яркость", "Насыщенность шлейфа меча", 0.85, 0.2, 1.0, 0.05));

	public SwingTrailModule() {
		super("SwingTrail", "Светящийся шлейф за оружием от первого лица при взмахе", Category.PLAYER, false);
	}

	public void renderHandTrail(MatrixStack matrices, OrderedRenderCommandQueue queue, float swingProgress, boolean mainHand) {
		if (!isEnabled() || !mainHand || swingProgress <= 0.02f || swingProgress >= 0.92f) return;

		ThemeManager tm = PupsVisuals.get().getThemeManager();
		int c1 = tm.getAccent(0);
		int c2 = tm.getAccent(10);

		float arcFade = (float) Math.sin(swingProgress * Math.PI);
		float ribbonHalf = 0.075f * width.getFloat() * arcFade;
		float alpha = opacity.getFloat() * arcFade;
		int colHead = ColorUtils.withAlpha(c1, Math.round(190 * alpha));
		int colTail = ColorUtils.withAlpha(c2, 0);

		queue.submitCustom(matrices, PupsPipelines.WORLD_QUADS_THROUGH_LAYER, (entry, vc) -> {
			Matrix4f mat = entry.getPositionMatrix();
			float tipX = 0.05f;
			float tipY = 0.22f;
			float tipZ = -0.14f;
			float lagX = 0.28f * arcFade;
			float lagY = 0.14f * arcFade;
			float lagZ = 0.22f * arcFade;

			vc.vertex(mat, tipX, tipY + ribbonHalf, tipZ).color(colHead);
			vc.vertex(mat, tipX, tipY - ribbonHalf, tipZ).color(colHead);
			vc.vertex(mat, tipX + lagX, tipY - lagY - ribbonHalf * 0.25f, tipZ + lagZ).color(colTail);
			vc.vertex(mat, tipX + lagX, tipY - lagY + ribbonHalf * 0.25f, tipZ + lagZ).color(colTail);
		});
	}
}
