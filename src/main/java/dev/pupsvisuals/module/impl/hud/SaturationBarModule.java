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

import java.util.Locale;

public class SaturationBarModule extends Module {
	public final BooleanSetting hideVanillaFood = addSetting(new BooleanSetting("Скрыть ванильную еду", "Заменяет стандартные иконки голода над хотбаром", true));
	public final BooleanSetting showLabel = addSetting(new BooleanSetting("Значения", "Показывать цифры сытости и насыщения", true));
	public final BooleanSetting hideWhenFull = addSetting(new BooleanSetting("Прятать при 100%", "Скрывать полоску, когда голод и насыщение полные", false));

	private final Animation foodAnim = new Animation(1.0, 10.0);
	private final Animation satAnim = new Animation(0.5, 8.0);

	public SaturationBarModule() {
		super("SaturationBar", "Индикатор еды и уровня насыщения", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null && !editorMode) return;
		if (!editorMode && mc.player != null && (mc.player.isCreative() || mc.player.isSpectator())) {
			bounds.setWidth(112.0f);
			bounds.setHeight(showLabel.isEnabled() ? 24.0f : 16.0f);
			return;
		}

		int food = editorMode || mc.player == null ? 16 : mc.player.getHungerManager().getFoodLevel();
		float sat = editorMode || mc.player == null ? 9.5f : mc.player.getHungerManager().getSaturationLevel();
		float foodFrac = Math.max(0.0f, Math.min(1.0f, food / 20.0f));
		float satFrac = Math.max(0.0f, Math.min(1.0f, sat / 20.0f));

		float barW = 112.0f;
		boolean labels = showLabel.isEnabled();
		float height = labels ? 24.0f : 16.0f;
		bounds.setWidth(barW);
		bounds.setHeight(height);

		if (!editorMode && hideWhenFull.isEnabled() && food >= 20 && sat >= 19.5f) {
			return;
		}

		foodAnim.setTarget(foodFrac);
		satAnim.setTarget(satFrac);
		float smoothFood = (float) foodAnim.update();
		float smoothSat = (float) satAnim.update();

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float r = Math.min(theme.getCornerRadius(), 7.0f);
		Render2D.glassCard(
			ctx, x, y, barW, height, r,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(0xFFF59E0B, 95),
			ColorUtils.withAlpha(0xFFF59E0B, Math.round(28 * theme.getGlowIntensity())), 6.0f
		);

		float innerW = barW - 12.0f;
		float trackX = x + 6.0f;
		float curY = y + (labels ? 12.5f : 4.5f);

		if (labels) {
			FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.t("Еда ", "Food ") + food + "/20", trackX, y + 3.5f, 0.62f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
			String satTxt = String.format(Locale.US, "Sat %.1f", sat);
			float stw = FontRenderer2D.widthScaled(satTxt, 0.60f, FontRenderer2D.Weight.BOLD);
			FontRenderer2D.drawScaled(ctx, satTxt, trackX + innerW - stw, y + 3.7f, 0.60f, 0xFFFACC15, FontRenderer2D.Weight.BOLD, false);
		}

		// Food progress track
		Render2D.roundedRect(ctx, trackX, curY, innerW, 4.2f, 2.1f, ColorUtils.withAlpha(0xFFFFFFFF, 24));
		if (smoothFood > 0.01f) {
			int fc1 = foodFrac > 0.45f ? 0xFFF97316 : (foodFrac > 0.25f ? 0xFFF59E0B : 0xFFEF4444);
			int fc2 = foodFrac > 0.45f ? 0xFFEA580C : 0xFFDC2626;
			Render2D.roundedRectHorizontal(ctx, trackX, curY, Math.max(4.2f, innerW * smoothFood), 4.2f, 2.1f, fc1, fc2);
		}

		// Golden saturation progress track
		float satY = curY + 5.5f;
		Render2D.roundedRect(ctx, trackX, satY, innerW, 2.4f, 1.2f, ColorUtils.withAlpha(0xFFFFFFFF, 18));
		if (smoothSat > 0.01f) {
			Render2D.roundedRectHorizontal(ctx, trackX, satY, Math.max(2.4f, innerW * smoothSat), 2.4f, 1.2f, 0xFFFEF08A, 0xFFFACC15);
		}
	}
}
