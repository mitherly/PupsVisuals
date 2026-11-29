package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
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
import java.util.concurrent.ThreadLocalRandom;

public class DamageNumbersModule extends Module {
	public final NumberSetting scale = addSetting(new NumberSetting("Размер", "Масштаб цифр урона", 1.0, 0.5, 2.0, 0.05));
	public final NumberSetting duration = addSetting(new NumberSetting("Длительность", "Время показа цифр", 1.1, 0.4, 2.5, 0.1, "с"));

	private static class Popup {
		double x, y, z;
		double vx, vy, vz;
		final String label;
		final boolean crit;
		final long createdAt;
		final long maxAgeMs;

		Popup(double x, double y, double z, String label, boolean crit, long maxAgeMs) {
			this.x = x;
			this.y = y;
			this.z = z;
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			this.vx = rng.nextDouble(-0.7, 0.7);
			this.vy = 1.65;
			this.vz = rng.nextDouble(-0.7, 0.7);
			this.label = label;
			this.crit = crit;
			this.createdAt = System.currentTimeMillis();
			this.maxAgeMs = maxAgeMs;
		}
	}

	private record TrackedEntity(LivingEntity entity, float lastHealth, long expiresAtMs) {}

	private final Map<Integer, TrackedEntity> tracked = new HashMap<>();
	private final List<Popup> popups = new ArrayList<>();
	private long lastUpdateNanos = System.nanoTime();

	public DamageNumbersModule() {
		super("DamageNumbers", "Всплывающие 3D цифры урона над поражёнными целями", Category.COMBAT, true);
	}

	public void trackEntity(LivingEntity entity) {
		if (!isEnabled() || entity == null) return;
		float hp = entity.getHealth() + entity.getAbsorptionAmount();
		tracked.put(entity.getId(), new TrackedEntity(entity, hp, System.currentTimeMillis() + 3000L));
	}

	@Override
	public void onTick() {
		long now = System.currentTimeMillis();
		Iterator<Map.Entry<Integer, TrackedEntity>> it = tracked.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<Integer, TrackedEntity> entry = it.next();
			TrackedEntity te = entry.getValue();
			LivingEntity entity = te.entity();
			if (entity == null || entity.isRemoved() || now > te.expiresAtMs()) {
				it.remove();
				continue;
			}
			float currentHp = entity.getHealth() + entity.getAbsorptionAmount();
			float delta = te.lastHealth() - currentHp;
			if (delta > 0.05f) {
				boolean crit = delta >= 6.0f;
				String text = String.format(Locale.US, "-%.1f", delta);
				long maxMs = Math.round(duration.getValue() * 1000.0);
				popups.add(new Popup(
					entity.getX(),
					entity.getY() + entity.getHeight() + 0.15,
					entity.getZ(),
					text,
					crit,
					maxMs
				));
				entry.setValue(new TrackedEntity(entity, currentHp, now + 3000L));
			} else if (currentHp > te.lastHealth()) {
				entry.setValue(new TrackedEntity(entity, currentHp, te.expiresAtMs()));
			}
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || popups.isEmpty()) {
			lastUpdateNanos = System.nanoTime();
			return;
		}

		MinecraftClient mc = MinecraftClient.getInstance();
		TextRenderer tr = mc.textRenderer;
		if (tr == null) return;

		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastUpdateNanos) / 1_000_000_000.0, 0.05);
		lastUpdateNanos = nowNanos;

		long now = System.currentTimeMillis();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float baseScale = 0.028f * scale.getFloat();

		for (int i = popups.size() - 1; i >= 0; i--) {
			Popup p = popups.get(i);
			long age = now - p.createdAt;
			if (age >= p.maxAgeMs) {
				popups.remove(i);
				continue;
			}

			p.vy -= 3.6 * dt;
			p.x += p.vx * dt;
			p.y += p.vy * dt;
			p.z += p.vz * dt;

			float frac = 1.0f - (age / (float) p.maxAgeMs);
			float alpha = Math.min(1.0f, frac * 1.6f);
			int col = p.crit ? 0xFFF43F5E : theme.getPrimary();
			int argb = ColorUtils.withAlpha(col, Math.round(255 * alpha));

			matrices.push();
			matrices.translate(p.x - camPos.x, p.y - camPos.y, p.z - camPos.z);
			matrices.multiply(camRot);
			float s = baseScale * (0.85f + 0.25f * (float) Math.sin(Math.min(1.0, age / 180.0) * Math.PI * 0.5));
			matrices.scale(s, -s, s);

			Text styled = FontRenderer2D.styled(p.label, FontRenderer2D.Weight.BOLD);
			float halfW = tr.getWidth(styled) * 0.5f;
			Matrix4f mat = matrices.peek().getPositionMatrix();

			tr.draw(
				styled,
				-halfW, 0.0f,
				argb,
				true,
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
