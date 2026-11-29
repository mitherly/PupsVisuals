package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.TntEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Locale;

public class ExplosiveRadiusModule extends Module {
	public final BooleanSetting crystals = addSetting(new BooleanSetting("Энд-кристаллы", "Показывать радиус взрыва кристаллов (6.0м)", true));
	public final BooleanSetting tnt = addSetting(new BooleanSetting("Динамит (TNT)", "Показывать радиус и таймер взрыва TNT", true));

	public ExplosiveRadiusModule() {
		super("ExplosiveRadius", "3D зона поражения вокруг кристаллов Энда и таймер TNT", Category.COMBAT, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, float tickDelta) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		double time = (System.currentTimeMillis() % 4000L) * 0.005;
		for (Entity e : mc.world.getEntities()) {
			if (e.squaredDistanceTo(mc.player) > 2500.0) continue;

			if (crystals.isEnabled() && e instanceof EndCrystalEntity) {
				Vec3d pos = e.getLerpedPos(tickDelta);
				float pulse = (float) (0.72 + 0.28 * Math.sin(time + e.getId()));
				int col = 0xFFE879F9;
				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos, pos.x, pos.y + 0.06, pos.z,
					5.55f, 6.0f,
					ColorUtils.withAlpha(col, 0), ColorUtils.withAlpha(col, Math.round(145 * pulse)),
					48, false
				);
				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos, pos.x, pos.y + 0.06, pos.z,
					2.8f, 3.05f,
					ColorUtils.withAlpha(0xFFF43F5E, 0), ColorUtils.withAlpha(0xFFF43F5E, Math.round(130 * pulse)),
					32, false
				);
			} else if (tnt.isEnabled() && e instanceof TntEntity tntEnt) {
				Vec3d pos = e.getLerpedPos(tickDelta);
				int fuse = tntEnt.getFuse();
				float frac = Math.max(0.0f, Math.min(1.0f, 1.0f - fuse / 80.0f));
				int col = ColorUtils.lerp(0xFFF59E0B, 0xFFEF4444, frac);

				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos, pos.x, pos.y + 0.05, pos.z,
					3.65f, 4.0f,
					ColorUtils.withAlpha(col, 0), ColorUtils.withAlpha(col, 175),
					36, false
				);

				if (mc.textRenderer != null) {
					String label = String.format(Locale.US, "%.1fs", fuse / 20.0f);
					Text styled = FontRenderer2D.styled(label, FontRenderer2D.Weight.BOLD);
					float tw = mc.textRenderer.getWidth(styled);
					float s = 0.025f;
					matrices.push();
					matrices.translate(pos.x - camPos.x, pos.y + 1.25 - camPos.y, pos.z - camPos.z);
					matrices.multiply(camRot);
					matrices.scale(s, -s, s);
					Matrix4f mat = matrices.peek().getPositionMatrix();
					mc.textRenderer.draw(styled, -tw * 0.5f, 0.0f, ColorUtils.withAlpha(col, 255), true, mat, consumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
					matrices.pop();
				}
			}
		}
	}
}
