package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.mixin.ClientPlayerInteractionManagerAccessor;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

public class BreakProgressModule extends Module {
	public final BooleanSetting showPercent = addSetting(new BooleanSetting("Проценты", "Показывать точный % разрушения над блоком", true));
	public final BooleanSetting scaleFromCenter = addSetting(new BooleanSetting("Расширение", "Плавное расширение куба из центра блока", true));

	private float smoothProgress = 0.0f;

	public BreakProgressModule() {
		super("BreakProgress", "Неоновый 3D прогресс разрушения блока вместо трещин", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		smoothProgress = 0.0f;
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.interactionManager == null || mc.world == null || !mc.interactionManager.isBreakingBlock()) {
			smoothProgress = 0.0f;
			return;
		}

		ClientPlayerInteractionManagerAccessor acc = (ClientPlayerInteractionManagerAccessor) mc.interactionManager;
		BlockPos pos = acc.pupsvisuals$getCurrentBreakingPos();
		if (pos == null) return;

		float target = MathHelper.clamp(acc.pupsvisuals$getCurrentBreakingProgress(), 0.0f, 1.0f);
		smoothProgress += (target - smoothProgress) * 0.32f;
		float p = MathHelper.clamp(smoothProgress, 0.02f, 1.0f);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int col = ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), p);
		int fillCol = ColorUtils.withAlpha(col, Math.round(45 + p * 75));
		int lineCol = ColorUtils.withAlpha(ColorUtils.brighten(col, 0.2f), 230);

		double shrink = scaleFromCenter.isEnabled() ? (1.0 - p) * 0.45 : -0.002;
		Box box = new Box(
			pos.getX() + shrink,
			pos.getY() + shrink,
			pos.getZ() + shrink,
			pos.getX() + 1.0 - shrink,
			pos.getY() + 1.0 - shrink,
			pos.getZ() + 1.0 - shrink
		);

		Render3D.drawFilledBox(matrices, consumers, camPos, box, fillCol, false);
		Render3D.drawBoxOutline(matrices, consumers, camPos, box.expand(0.002), lineCol, 2.0f);

		if (showPercent.isEnabled() && mc.textRenderer != null) {
			String label = Math.round(target * 100.0f) + "%";
			double tx = pos.getX() + 0.5;
			double ty = pos.getY() + 0.55;
			double tz = pos.getZ() + 0.5;
			double dist = camPos.distanceTo(new Vec3d(tx, ty, tz));
			float textScale = (float) Math.max(0.022, dist * 0.0038);

			matrices.push();
			matrices.translate((float) (tx - camPos.x), (float) (ty - camPos.y), (float) (tz - camPos.z));
			matrices.multiply(camRot);
			matrices.scale(-textScale, -textScale, textScale);
			int tw = mc.textRenderer.getWidth(label);
			mc.textRenderer.draw(
				Text.literal(label),
				-tw * 0.5f, -4.0f,
				0xFFFFFFFF,
				true,
				matrices.peek().getPositionMatrix(),
				consumers,
				TextRenderer.TextLayerType.NORMAL,
				ColorUtils.rgba(10, 12, 20, 150),
				LightmapTextureManager.MAX_LIGHT_COORDINATE
			);
			matrices.pop();
		}
	}
}
