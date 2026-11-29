package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;

public class PaperDollModule extends Module {
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер мини-модели игрока", 1.0, 0.7, 1.5, 0.05));
	public final BooleanSetting showBackground = addSetting(new BooleanSetting("Подложка", "Стеклянная карточка под куклой", true));

	public PaperDollModule() {
		super("PaperDoll", "Мини-кукла вашего персонажа со всеми 3D косметиками на экране", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		float s = scale.getFloat();
		float w = 48.0f * s;
		float h = 68.0f * s;
		bounds.setWidth(w);
		bounds.setHeight(h);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		float r = Math.min(theme.getCornerRadius(), 10.0f);

		if (showBackground.isEnabled()) {
			Render2D.glassCard(
				ctx, x, y, w, h, r,
				theme.getSurfaceDark(), theme.getSurfaceCard(),
				ColorUtils.withAlpha(c1, 80),
				ColorUtils.withAlpha(c1, Math.round(35 * theme.getGlowIntensity())),
				7.0f
			);
		}

		int x1 = Math.round(x + 2.0f);
		int y1 = Math.round(y + 2.0f);
		int x2 = Math.round(x + w - 2.0f);
		int y2 = Math.round(y + h - 2.0f);

		float lookX = (x1 + x2) * 0.5f + 12.0f * s;
		float lookY = (y1 + y2) * 0.5f - 8.0f * s;
		int modelSize = Math.max(12, Math.round(24.0f * s));

		ctx.enableScissor(x1, y1, x2, y2);
		InventoryScreen.drawEntity(ctx, x1, y1, x2, y2, modelSize, 0.0625f, lookX, lookY, mc.player);
		ctx.disableScissor();
	}
}
