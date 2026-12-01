package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class InventoryHudModule extends Module {
	public InventoryHudModule() {
		super("InventoryHUD", "Стильный полупрозрачный мини-инвентарь на экране", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		float cell = 14.0f;
		float pad = 5.0f;
		float headerH = 12.0f;
		float width = 9.0f * cell + pad * 2.0f;
		float height = headerH + 3.0f * cell + pad;
		bounds.setWidth(width);
		bounds.setHeight(height);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(8);

		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 85),
			ColorUtils.withAlpha(c1, Math.round(35 * theme.getGlowIntensity())),
			7.0f
		);

		FontRenderer2D.drawGradient(ctx, dev.pupsvisuals.util.i18n.Lang.tr("Inventory"), x + pad + 1.0f, y + 3.2f, 0.68f, c1, c2, FontRenderer2D.Weight.BOLD, false);

		float startX = x + pad;
		float startY = y + headerH;
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				int slot = 9 + row * 9 + col;
				float sx = startX + col * cell;
				float sy = startY + row * cell;
				Render2D.roundedRect(ctx, sx + 0.8f, sy + 0.8f, cell - 1.6f, cell - 1.6f, 2.5f, ColorUtils.withAlpha(0xFFFFFFFF, 14));

				ItemStack stack = mc.player.getInventory().getStack(slot);
				if (!stack.isEmpty()) {
					ctx.getMatrices().pushMatrix();
					ctx.getMatrices().translate(sx + 1.0f, sy + 1.0f);
					ctx.getMatrices().scale(0.75f, 0.75f);
					ctx.drawItem(stack, 0, 0);
					ctx.drawStackOverlay(mc.textRenderer, stack, 0, 0);
					ctx.getMatrices().popMatrix();
				}
			}
		}
	}
}
