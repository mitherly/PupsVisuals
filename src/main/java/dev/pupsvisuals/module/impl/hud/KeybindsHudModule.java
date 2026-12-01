package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.KeyNames;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public class KeybindsHudModule extends Module {
	private final List<Module> boundModules = new ArrayList<>();

	public KeybindsHudModule() {
		super("KeybindsHUD", "Список модулей с назначенными клавишами и их статус", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;

		boundModules.clear();
		for (Module m : PupsVisuals.get().getModuleManager().getModules()) {
			if (m.getKeyCode() > 0 && m.getCategory() != Category.THEME) {
				boundModules.add(m);
			}
		}

		if (boundModules.isEmpty() && !editorMode) {
			bounds.setWidth(116.0f);
			bounds.setHeight(24.0f);
			return;
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float width = 122.0f;
		if (boundModules.isEmpty()) {
			width = 132.0f;
		} else {
			for (Module m : boundModules) {
				String key = "[" + KeyNames.getKeyName(m.getKeyCode()) + "]";
				float needed = FontRenderer2D.widthScaled(m.getName(), 0.74f, FontRenderer2D.Weight.MEDIUM)
					+ FontRenderer2D.widthScaled(key, 0.70f, FontRenderer2D.Weight.SEMIBOLD) + 28.0f;
				if (needed > width) width = needed;
			}
		}

		int rows = Math.max(1, boundModules.size());
		float headerH = 15.0f;
		float rowH = 13.5f;
		float height = headerH + rows * rowH + 5.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(8);
		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 90),
			ColorUtils.withAlpha(c1, Math.round(35 * theme.getGlowIntensity())),
			7.0f
		);

		FontRenderer2D.drawGradient(ctx, dev.pupsvisuals.util.i18n.Lang.tr("Keybinds"), x + 8.0f, y + 4.0f, 0.74f, c1, c2, FontRenderer2D.Weight.BOLD, false);

		float cy = y + headerH + 1.0f;
		if (boundModules.isEmpty()) {
			FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.t("Нет биндов", "No keybinds"), x + 8.0f, cy + 1.0f, 0.72f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
			return;
		}

		for (Module m : boundModules) {
			Render2D.circle(ctx, x + 9.5f, cy + 5.5f, 2.2f, m.isEnabled() ? 0xFF22C55E : theme.getTextMuted());
			FontRenderer2D.drawScaled(ctx, m.getName(), x + 15.5f, cy + 1.5f, 0.74f,
				m.isEnabled() ? theme.getTextPrimary() : theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
			String key = "[" + KeyNames.getKeyName(m.getKeyCode()) + "]";
			float kw = FontRenderer2D.widthScaled(key, 0.70f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawScaled(ctx, key, x + width - 8.0f - kw, cy + 1.5f, 0.70f, c2, FontRenderer2D.Weight.SEMIBOLD, false);
			cy += rowH;
		}
	}
}
