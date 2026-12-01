package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

import java.util.ArrayDeque;
import java.util.Deque;

public class KeystrokesModule extends Module {
	public final BooleanSetting showWasd = addSetting(new BooleanSetting("Клавиши WASD", "Показывать кнопки передвижения", true));
	public final BooleanSetting showMouse = addSetting(new BooleanSetting("Кнопки мыши", "Показывать ЛКМ и ПКМ", true));
	public final BooleanSetting showCps = addSetting(new BooleanSetting("Счётчик CPS", "Показывать клики в секунду", true));
	public final BooleanSetting showSpace = addSetting(new BooleanSetting("Пробел", "Показывать клавишу прыжка", true));
	public final BooleanSetting glowOnPress = addSetting(new BooleanSetting("Подсветка нажатия", "Свечение при нажатии (вне Clean Dark)", false));

	private final Animation animW = new Animation(0.0, 18.0);
	private final Animation animA = new Animation(0.0, 18.0);
	private final Animation animS = new Animation(0.0, 18.0);
	private final Animation animD = new Animation(0.0, 18.0);
	private final Animation animLmb = new Animation(0.0, 18.0);
	private final Animation animRmb = new Animation(0.0, 18.0);
	private final Animation animSpace = new Animation(0.0, 18.0);

	private final Deque<Long> leftClicks = new ArrayDeque<>();
	private final Deque<Long> rightClicks = new ArrayDeque<>();

	public KeystrokesModule() {
		super("Keystrokes", "Нажатия клавиш движения, мыши и CPS", Category.HUD, false);
	}

	public void recordMouseClick(int button) {
		long now = System.currentTimeMillis();
		if (button == 0) leftClicks.addLast(now);
		else if (button == 1) rightClicks.addLast(now);
	}

	private int getCps(Deque<Long> queue) {
		long cutoff = System.currentTimeMillis() - 1000L;
		while (!queue.isEmpty() && queue.peekFirst() < cutoff) {
			queue.removeFirst();
		}
		return queue.size();
	}

	public void render(DrawContext ctx, float x, float y, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		float keySize = 20.0f;
		float gap = 2.5f;
		float totalW = keySize * 3.0f + gap * 2.0f;

		float mh = showCps.isEnabled() ? 17.0f : 13.5f;
		float spaceH = 12.5f;
		float totalH = 0.0f;
		if (showWasd.isEnabled()) totalH += keySize * 2.0f + gap;
		if (showMouse.isEnabled()) totalH += mh + gap;
		if (showSpace.isEnabled()) totalH += spaceH + gap;
		if (totalH <= 1.0f) totalH = 16.0f;

		bounds.setWidth(totalW);
		bounds.setHeight(totalH);

		float curY = y;
		if (showWasd.isEnabled()) {
			renderKey(ctx, x + keySize + gap, curY, keySize, keySize, "W", null, mc.options.forwardKey, animW, theme);
			float row2Y = curY + keySize + gap;
			renderKey(ctx, x, row2Y, keySize, keySize, "A", null, mc.options.leftKey, animA, theme);
			renderKey(ctx, x + keySize + gap, row2Y, keySize, keySize, "S", null, mc.options.backKey, animS, theme);
			renderKey(ctx, x + (keySize + gap) * 2, row2Y, keySize, keySize, "D", null, mc.options.rightKey, animD, theme);
			curY = row2Y + keySize + gap;
		}

		if (showMouse.isEnabled()) {
			float mouseW = (totalW - gap) * 0.5f;
			String lSub = showCps.isEnabled() ? (getCps(leftClicks) + " CPS") : null;
			String rSub = showCps.isEnabled() ? (getCps(rightClicks) + " CPS") : null;
			renderKey(ctx, x, curY, mouseW, mh, "LMB", lSub, mc.options.attackKey, animLmb, theme);
			renderKey(ctx, x + mouseW + gap, curY, mouseW, mh, "RMB", rSub, mc.options.useKey, animRmb, theme);
			curY += mh + gap;
		}

		if (showSpace.isEnabled()) {
			renderSpace(ctx, x, curY, totalW, spaceH, mc.options.jumpKey, animSpace, theme);
		}
	}

	private void renderKey(
		DrawContext ctx,
		float x, float y, float w, float h,
		String label, String sub,
		KeyBinding binding, Animation anim, ThemeManager theme
	) {
		boolean pressed = binding != null && binding.isPressed();
		anim.setTarget(pressed ? 1.0 : 0.0);
		float t = (float) anim.update();

		int accent = theme.getAccent(Math.round(x * 0.1f));
		int idleBg = theme.getSurfaceDark();
		int activeBg = ColorUtils.lerp(idleBg, ColorUtils.withAlpha(accent, 145), t);
		int border = ColorUtils.lerp(ColorUtils.withAlpha(theme.getBorder(), 110), accent, t);
		int glowCol = (glowOnPress.isEnabled() && t > 0.05f)
			? ColorUtils.withAlpha(accent, Math.round(55 * t * theme.getGlowIntensity()))
			: 0;

		float radius = Math.min(theme.getCornerRadius(), 5.5f);
		Render2D.glassCard(ctx, x, y, w, h, radius, activeBg, ColorUtils.mulAlpha(activeBg, 0.96f), border, glowCol, 5.0f);

		int txtCol = ColorUtils.lerp(theme.getTextPrimary(), 0xFFFFFFFF, t);
		if (sub == null) {
			FontRenderer2D.drawCentered(ctx, label, x + w * 0.5f, y + (h - 8.0f) * 0.5f, 0.84f, txtCol, FontRenderer2D.Weight.SEMIBOLD, false);
		} else {
			FontRenderer2D.drawCentered(ctx, label, x + w * 0.5f, y + 2.0f, 0.70f, txtCol, FontRenderer2D.Weight.BOLD, false);
			FontRenderer2D.drawCentered(ctx, sub, x + w * 0.5f, y + 9.2f, 0.60f, ColorUtils.lerp(theme.getTextMuted(), 0xFFE2E8F0, t), FontRenderer2D.Weight.MEDIUM, false);
		}
	}

	private void renderSpace(DrawContext ctx, float x, float y, float w, float h, KeyBinding binding, Animation anim, ThemeManager theme) {
		boolean pressed = binding != null && binding.isPressed();
		anim.setTarget(pressed ? 1.0 : 0.0);
		float t = (float) anim.update();

		int accent = theme.getAccent(6);
		int bg = ColorUtils.lerp(theme.getSurfaceDark(), ColorUtils.withAlpha(accent, 145), t);
		int border = ColorUtils.lerp(ColorUtils.withAlpha(theme.getBorder(), 110), accent, t);
		float radius = Math.min(theme.getCornerRadius(), 5.0f);
		Render2D.glassCard(ctx, x, y, w, h, radius, bg, bg, border,
			(glowOnPress.isEnabled() && t > 0.05f) ? ColorUtils.withAlpha(accent, Math.round(50 * t * theme.getGlowIntensity())) : 0, 5.0f);

		float lineW = w * (0.45f + 0.15f * t);
		Render2D.roundedRectHorizontal(
			ctx,
			x + (w - lineW) * 0.5f,
			y + h * 0.5f - 1.0f,
			lineW, 2.0f, 1.0f,
			ColorUtils.lerp(theme.getTextMuted(), 0xFFFFFFFF, t),
			ColorUtils.lerp(theme.getTextMuted(), theme.getSecondary(), t)
		);
	}
}
