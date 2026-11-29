package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

public class ComboCounterModule extends Module {
	private int comboCount = 0;
	private int lastTargetId = -1;
	private long lastHitMs = 0L;
	private double lastHitDist = 0.0;
	private final Animation punchAnim = new Animation(1.0, 14.0);

	public ComboCounterModule() {
		super("ComboCounter", "Счётчик серии комбо-ударов и дистанции атаки", Category.HUD, false);
	}

	public void onAttack(LivingEntity target) {
		if (!isEnabled() || target == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = System.currentTimeMillis();
		if (target.getId() != lastTargetId || now - lastHitMs > 3200L) {
			comboCount = 1;
		} else {
			comboCount++;
		}
		lastTargetId = target.getId();
		lastHitMs = now;
		if (mc.player != null) {
			lastHitDist = mc.player.distanceTo(target);
		}
		punchAnim.snap(1.18);
		punchAnim.setTarget(1.0);
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null && mc.player.hurtTime >= 8) {
			comboCount = 0;
		}
		if (comboCount > 0 && System.currentTimeMillis() - lastHitMs > 3200L) {
			comboCount = 0;
		}
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		int displayCombo = comboCount > 0 ? comboCount : (editorMode ? 4 : 0);
		if (displayCombo <= 0) {
			bounds.setWidth(104.0f);
			bounds.setHeight(21.0f);
			return;
		}

		double dist = comboCount > 0 ? lastHitDist : 2.84;
		String label = "Combo " + displayCombo + "x";
		String sub = String.format(java.util.Locale.US, "%.2fm", dist);

		float w1 = FontRenderer2D.widthScaled(label, 0.80f, FontRenderer2D.Weight.BOLD);
		float w2 = FontRenderer2D.widthScaled(sub, 0.72f, FontRenderer2D.Weight.MEDIUM);
		float width = Math.max(96.0f, w1 + w2 + 28.0f);
		float height = 21.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		float sc = (float) punchAnim.update();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(10);

		float cx = x + width * 0.5f;
		float cy = y + height * 0.5f;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx, cy);
		ctx.getMatrices().scale(sc, sc);
		ctx.getMatrices().translate(-cx, -cy);

		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 105),
			ColorUtils.withAlpha(c1, Math.round(45 * theme.getGlowIntensity())),
			7.0f
		);

		Render2D.circle(ctx, x + 9.5f, y + height * 0.5f, 2.8f, c1);
		FontRenderer2D.drawGradient(ctx, label, x + 16.0f, y + 6.5f, 0.80f, c1, c2, FontRenderer2D.Weight.BOLD, false);
		FontRenderer2D.drawScaled(ctx, sub, x + width - w2 - 8.0f, y + 7.0f, 0.72f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
		ctx.getMatrices().popMatrix();
	}
}
