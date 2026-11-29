package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;

public class DepthTintModule extends Module {
	public final NumberSetting intensity = addSetting(new NumberSetting("Сила виньетки", "Яркость тонирования краёв экрана", 0.75, 0.2, 1.5, 0.05));

	private float smoothDepth = 0.0f;
	private float smoothHeat = 0.0f;
	private float smoothCold = 0.0f;
	private long lastNanos = System.nanoTime();

	public DepthTintModule() {
		super("DepthTint", "Мягкая атмосферная виньетка по краям экрана в пещерах, Незере и на морозе", Category.HUD, false);
	}

	public void renderOverlay(DrawContext ctx, int sw, int sh) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		long now = System.nanoTime();
		float dt = Math.min((now - lastNanos) / 1_000_000_000.0f, 0.05f);
		lastNanos = now;

		float targetDepth = mc.world.getRegistryKey() == World.OVERWORLD
			? MathHelper.clamp((0.0f - (float) mc.player.getY()) / 48.0f, 0.0f, 1.0f)
			: 0.0f;
		float targetHeat = (mc.world.getRegistryKey() == World.NETHER || mc.player.isOnFire()) ? 0.85f : 0.0f;
		float targetCold = mc.player.isFrozen() ? 0.9f : 0.0f;

		float k = Math.min(1.0f, dt * 4.5f);
		smoothDepth = MathHelper.lerp(k, smoothDepth, targetDepth);
		smoothHeat = MathHelper.lerp(k, smoothHeat, targetHeat);
		smoothCold = MathHelper.lerp(k, smoothCold, targetCold);

		int col = 0;
		float strength = 0.0f;
		if (smoothCold > 0.03f) {
			col = 0xFF7DD3FC;
			strength = smoothCold;
		} else if (smoothHeat > 0.03f) {
			col = 0xFFEA580C;
			strength = smoothHeat * 0.72f;
		} else if (smoothDepth > 0.03f) {
			col = 0xFF020617;
			strength = smoothDepth;
		}

		if (strength <= 0.03f) return;

		int alpha = Math.min(115, Math.round(strength * 68.0f * intensity.getFloat()));
		if (alpha <= 2) return;

		int edge = ColorUtils.withAlpha(col, alpha);
		int mid = ColorUtils.withAlpha(col, Math.round(alpha * 0.35f));
		int zero = ColorUtils.withAlpha(col, 0);

		int band = Math.max(18, Math.round(Math.min(sw, sh) * 0.065f));
		ctx.fillGradient(0, 0, sw, band, edge, mid);
		ctx.fillGradient(0, band, sw, band * 2, mid, zero);
		ctx.fillGradient(0, sh - band * 2, sw, sh - band, zero, mid);
		ctx.fillGradient(0, sh - band, sw, sh, mid, edge);
	}
}
