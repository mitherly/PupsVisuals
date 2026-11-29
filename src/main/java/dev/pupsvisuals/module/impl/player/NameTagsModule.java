package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.Locale;

public class NameTagsModule extends Module {
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер 3D плашек ников", 1.0, 0.5, 2.0, 0.05));
	public final BooleanSetting showHealth = addSetting(new BooleanSetting("Здоровье HP", "Показывать количество HP игрока", true));
	public final BooleanSetting showPing = addSetting(new BooleanSetting("Пинг", "Показывать пинг игрока", true));

	public NameTagsModule() {
		super("NameTags", "Чёткие 3D плашки над игроками с HP и пингом", Category.PLAYER, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, float tickDelta) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null || mc.textRenderer == null) return;

		TextRenderer tr = mc.textRenderer;
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			if (p == mc.player && mc.options.getPerspective().isFirstPerson()) continue;
			if (!p.isAlive() || p.isInvisibleTo(mc.player)) continue;

			Vec3d pos = p.getLerpedPos(tickDelta);
			double dist = pos.distanceTo(camPos);
			if (dist > 96.0) continue;

			double tagY = pos.y + p.getHeight() + 0.42 + (dist * 0.015);
			float s = (float) Math.max(0.022, dist * 0.0028) * scale.getFloat();

			StringBuilder sb = new StringBuilder(p.getName().getString());
			if (showHealth.isEnabled()) {
				float hp = p.getHealth() + p.getAbsorptionAmount();
				sb.append("  ").append(String.format(Locale.US, "%.1f", hp));
			}
			if (showPing.isEnabled() && mc.getNetworkHandler() != null) {
				PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(p.getUuid());
				if (entry != null) {
					sb.append("  ").append(entry.getLatency()).append("ms");
				}
			}

			String textStr = sb.toString();
			Text styled = FontRenderer2D.styled(textStr, FontRenderer2D.Weight.SEMIBOLD);
			int tw = tr.getWidth(styled);
			float padX = 5.0f;
			float boxW = tw + padX * 2.0f;
			float boxH = 13.0f;

			// Draw translucent dark backing quad behind text in 3D space
			Render3D.drawBillboardRect(
				matrices, consumers, camPos, camRot,
				pos.x, tagY + (boxH * 0.5f - 2.0f) * s, pos.z,
				boxW * 0.5f * s, boxH * 0.5f * s,
				ColorUtils.withAlpha(theme.getSurfaceDark(), 205),
				ColorUtils.withAlpha(theme.getSurfaceCard(), 205)
			);

			matrices.push();
			matrices.translate(pos.x - camPos.x, tagY - camPos.y, pos.z - camPos.z);
			matrices.multiply(camRot);
			matrices.scale(s, -s, s);
			Matrix4f mat = matrices.peek().getPositionMatrix();

			tr.draw(
				styled,
				-tw * 0.5f, -boxH * 0.5f + 2.5f,
				0xFFF8FAFC,
				false,
				mat,
				consumers,
				TextRenderer.TextLayerType.NORMAL,
				0,
				LightmapTextureManager.MAX_LIGHT_COORDINATE
			);
			matrices.pop();
		}
	}
}
