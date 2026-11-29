package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.player.NameTagsModule;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ChatBubblesModule extends Module {
	public final NumberSetting distance = addSetting(new NumberSetting("Дистанция", "Дальность видимости облачков чата", 32.0, 8.0, 64.0, 2.0, "м"));
	public final NumberSetting lifetime = addSetting(new NumberSetting("Время жизни", "Сколько секунд висит сообщение", 5.5, 2.0, 12.0, 0.5, "с"));
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер 3D облачка", 1.0, 0.6, 1.6, 0.05));
	public final BooleanSetting showSelf = addSetting(new BooleanSetting("Свои сообщения", "Показывать облачко над собой от 3-го лица", true));

	private static class Bubble {
		final String text;
		final long createdAt;

		Bubble(String text) {
			this.text = text;
			this.createdAt = System.currentTimeMillis();
		}
	}

	private final Map<UUID, List<Bubble>> playerBubbles = new HashMap<>();

	public ChatBubblesModule() {
		super("ChatBubbles", "3D облачка сообщений чата над головами игроков в стиле Liquid Glass", Category.WORLD, true);
	}

	@Override
	protected void onDisable() {
		playerBubbles.clear();
	}

	public void onSignedChat(UUID senderId, String rawContent) {
		if (!isEnabled() || senderId == null || rawContent == null || rawContent.isBlank()) return;
		pushForUuid(senderId, rawContent.trim());
	}

	public void onUnboundChat(Text fullMessage) {
		if (!isEnabled() || fullMessage == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;

		String raw = fullMessage.getString();
		if (raw == null || raw.isBlank()) return;

		// Try matching "<Name> message", "Name: message", or "Name » message" against online players in world
		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			String name = p.getName().getString();
			if (name.isEmpty()) continue;
			String extracted = tryExtractAfterName(raw, name);
			if (extracted != null && !extracted.isBlank()) {
				pushForUuid(p.getUuid(), extracted);
				return;
			}
		}
	}

	private static String tryExtractAfterName(String raw, String playerName) {
		String bracketed = "<" + playerName + ">";
		int bIdx = raw.indexOf(bracketed);
		if (bIdx >= 0 && bIdx <= 36) {
			return raw.substring(bIdx + bracketed.length()).trim();
		}
		String lowerRaw = raw.toLowerCase(Locale.ROOT);
		String lowerName = playerName.toLowerCase(Locale.ROOT);
		int idx = lowerRaw.indexOf(lowerName);
		if (idx < 0 || idx > 36) return null;

		int after = idx + playerName.length();
		if (after >= raw.length()) return null;
		String rest = raw.substring(after).trim();
		if (rest.startsWith(":") || rest.startsWith("»") || rest.startsWith(">") || rest.startsWith("-")) {
			return rest.substring(1).trim();
		}
		if (rest.startsWith("->")) {
			return rest.substring(2).trim();
		}
		return null;
	}

	private void pushForUuid(UUID uuid, String message) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && uuid.equals(mc.player.getUuid()) && !showSelf.isEnabled()) return;

		String clean = message.replaceAll("\\s+", " ").trim();
		if (clean.length() > 42) {
			clean = clean.substring(0, 41) + "…";
		}
		if (clean.isEmpty()) return;

		List<Bubble> list = playerBubbles.computeIfAbsent(uuid, k -> new ArrayList<>(3));
		// Avoid accidental duplicate delivery within 120ms
		long now = System.currentTimeMillis();
		if (!list.isEmpty()) {
			Bubble last = list.get(list.size() - 1);
			if (last.text.equals(clean) && now - last.createdAt < 120L) return;
		}
		list.add(new Bubble(clean));
		while (list.size() > 2) {
			list.remove(0);
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, float tickDelta) {
		if (!isEnabled() || playerBubbles.isEmpty()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null || mc.textRenderer == null) return;

		long now = System.currentTimeMillis();
		long maxAge = Math.round(lifetime.getValue() * 1000.0);
		float maxDist = distance.getFloat();

		// Prune expired bubbles globally
		Iterator<Map.Entry<UUID, List<Bubble>>> mapIt = playerBubbles.entrySet().iterator();
		while (mapIt.hasNext()) {
			List<Bubble> list = mapIt.next().getValue();
			list.removeIf(b -> now - b.createdAt >= maxAge);
			if (list.isEmpty()) mapIt.remove();
		}
		if (playerBubbles.isEmpty()) return;

		NameTagsModule nt = PupsVisuals.get().getModuleManager().get(NameTagsModule.class);
		boolean hasCustomTags = nt != null && nt.isEnabled();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		TextRenderer tr = mc.textRenderer;
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(12);

		for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
			if (p == mc.player && (!showSelf.isEnabled() || mc.options.getPerspective().isFirstPerson())) continue;
			if (!p.isAlive() || p.isInvisibleTo(mc.player)) continue;

			List<Bubble> list = playerBubbles.get(p.getUuid());
			if (list == null || list.isEmpty()) continue;

			Vec3d pos = p.getLerpedPos(tickDelta);
			double dist = pos.distanceTo(camPos);
			if (dist > maxDist) continue;

			float s = (float) Math.max(0.020, dist * 0.0026) * scale.getFloat();
			double baseY = pos.y + p.getHeight() + (hasCustomTags ? 0.78 : 0.56) + (dist * 0.012);

			for (int idx = 0; idx < list.size(); idx++) {
				// Render newest at bottom, older slightly higher
				int fromBottom = (list.size() - 1) - idx;
				Bubble b = list.get(idx);
				long age = now - b.createdAt;
				float appear = (float) Easing.EASE_OUT_BACK.apply(Math.min(1.0, age / 200.0));
				float fade = age > maxAge - 450L ? Math.max(0.0f, (maxAge - age) / 450.0f) : 1.0f;
				float alpha = Math.max(0.0f, Math.min(1.0f, appear * fade));
				if (alpha <= 0.03f) continue;

				double bob = Math.sin((now + idx * 400L) * 0.003) * 0.025;
				double bubbleY = baseY + fromBottom * (16.5f * s) + bob;
				float curScale = s * (0.78f + 0.22f * appear);

				Text styled = FontRenderer2D.styled(b.text, FontRenderer2D.Weight.MEDIUM);
				int tw = tr.getWidth(styled);
				float boxW = tw + 12.0f;
				float boxH = 14.0f;

				Render3D.drawBillboardRect(
					matrices, consumers, camPos, camRot,
					pos.x, bubbleY + (boxH * 0.5f - 2.0f) * curScale, pos.z,
					boxW * 0.5f * curScale, boxH * 0.5f * curScale,
					ColorUtils.withAlpha(theme.getSurfaceDark(), Math.round(215 * alpha)),
					ColorUtils.withAlpha(theme.getSurfaceCard(), Math.round(225 * alpha))
				);

				// Subtle top accent bar on chat bubble
				Render3D.drawBillboardRect(
					matrices, consumers, camPos, camRot,
					pos.x, bubbleY + (boxH - 2.6f) * curScale, pos.z,
					boxW * 0.46f * curScale, 0.75f * curScale,
					ColorUtils.mulAlpha(c1, alpha * 0.9f),
					ColorUtils.mulAlpha(c2, alpha * 0.9f)
				);

				matrices.push();
				matrices.translate(pos.x - camPos.x, bubbleY - camPos.y, pos.z - camPos.z);
				matrices.multiply(camRot);
				matrices.scale(curScale, -curScale, curScale);
				Matrix4f mat = matrices.peek().getPositionMatrix();

				tr.draw(
					styled,
					-tw * 0.5f, -boxH * 0.5f + 2.8f,
					ColorUtils.withAlpha(0xFFF8FAFC, Math.round(255 * alpha)),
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
}
