package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class CrosshairModule extends Module {
	public final NumberSetting length = addSetting(new NumberSetting("Длина", "Длина лучей прицела", 5.5, 2.0, 14.0, 0.5));
	public final NumberSetting thickness = addSetting(new NumberSetting("Толщина", "Толщина линий", 1.5, 1.0, 4.0, 0.25));
	public final NumberSetting baseGap = addSetting(new NumberSetting("Зазор", "Базовое расстояние от центра", 3.5, 1.0, 10.0, 0.5));
	public final BooleanSetting dynamic = addSetting(new BooleanSetting("Динамический", "Реакция на удары, бег, прыжок и КД атаки", true));
	public final BooleanSetting centerDot = addSetting(new BooleanSetting("Точка в центре", "Показывать точку посередине", true));

	private final Animation gapAnim = new Animation(3.5, 18.0);
	private final Animation punchAnim = new Animation(0.0, 16.0);
	private long hitUntilMs = 0L;

	public CrosshairModule() {
		super("Crosshair", "Динамический настраиваемый прицел", Category.HUD, false);
	}

	public void onAttackPunch() {
		hitUntilMs = System.currentTimeMillis() + 120L;
		punchAnim.snap(1.0);
		punchAnim.setTarget(0.0);
	}

	public void render(DrawContext ctx) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || !mc.options.getPerspective().isFirstPerson() || mc.currentScreen != null) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float cx = mc.getWindow().getScaledWidth() * 0.5f;
		float cy = mc.getWindow().getScaledHeight() * 0.5f;

		float targetGap = baseGap.getFloat();
		float punch = 0.0f;
		if (dynamic.isEnabled()) {
			if (mc.player.isSprinting()) targetGap += 2.2f;
			if (!mc.player.isOnGround()) targetGap += 2.2f;
			float cd = 1.0f - mc.player.getAttackCooldownProgress(0.5f);
			targetGap += cd * 3.8f;
			punchAnim.setTarget(System.currentTimeMillis() < hitUntilMs ? 1.0 : 0.0);
			punch = (float) punchAnim.update();
			targetGap += punch * 3.0f;
		}
		gapAnim.setTarget(targetGap);
		float gap = (float) gapAnim.update();

		float len = length.getFloat() + punch * 1.2f;
		float th = thickness.getFloat();
		int accent = punch > 0.1f ? ColorUtils.lerp(theme.getAccent(0), 0xFFF43F5E, punch) : theme.getAccent(0);
		int outline = 0xCC090B10;

		// Top, Bottom, Left, Right with dark outline + colored core
		drawBar(ctx, cx - th * 0.5f, cy - gap - len, th, len, accent, outline);
		drawBar(ctx, cx - th * 0.5f, cy + gap, th, len, accent, outline);
		drawBar(ctx, cx - gap - len, cy - th * 0.5f, len, th, accent, outline);
		drawBar(ctx, cx + gap, cy - th * 0.5f, len, th, accent, outline);

		if (centerDot.isEnabled()) {
			Render2D.circle(ctx, cx, cy, th * 0.72f + 0.6f, outline);
			Render2D.circle(ctx, cx, cy, th * 0.72f, 0xFFFFFFFF);
		}
	}

	private void drawBar(DrawContext ctx, float x, float y, float w, float h, int color, int outline) {
		Render2D.roundedRect(ctx, x - 0.7f, y - 0.7f, w + 1.4f, h + 1.4f, 0.8f, outline);
		Render2D.roundedRect(ctx, x, y, w, h, 0.6f, ColorUtils.withAlpha(color, 245));
	}
}
