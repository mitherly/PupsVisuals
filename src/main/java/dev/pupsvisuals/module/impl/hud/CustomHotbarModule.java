package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public class CustomHotbarModule extends Module {
	public final BooleanSetting glow = addSetting(new BooleanSetting("Свечение слота", "Неоновое свечение выбранного слота", true));
	public final BooleanSetting smoothSlide = addSetting(new BooleanSetting("Плавный выбор", "Скольжение подсветки между слотами", true));

	private final Animation slotAnim = new Animation(0.0, 20.0);

	public CustomHotbarModule() {
		super("CustomHotbar", "Стеклянный скруглённый хотбар с плавным переключением слотов", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float slotSize = 20.0f;
		float width = slotSize * 9.0f + 4.0f;
		float height = 24.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(10);
		float r = Math.min(theme.getCornerRadius(), 8.0f);

		Render2D.glassCard(
			ctx, x, y, width, height, r,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 100),
			glow.isEnabled() ? ColorUtils.withAlpha(c1, Math.round(45 * theme.getGlowIntensity())) : 0,
			8.0f
		);

		int sel = mc.player.getInventory().getSelectedSlot();
		if (smoothSlide.isEnabled()) {
			slotAnim.setTarget(sel);
			sel = Math.round((float) slotAnim.update());
		} else {
			slotAnim.snap(sel);
		}
		float animSlot = slotAnim.getFloat();

		float selX = x + 2.0f + animSlot * slotSize;
		float selY = y + 2.0f;
		Render2D.roundedRectHorizontal(
			ctx, selX, selY, slotSize, slotSize, Math.max(4.0f, r - 2.0f),
			ColorUtils.withAlpha(c1, 125), ColorUtils.withAlpha(c2, 125)
		);
		Render2D.roundedOutline(ctx, selX, selY, slotSize, slotSize, Math.max(4.0f, r - 2.0f), 1.0f, c1);
		if (glow.isEnabled() && theme.getGlowIntensity() > 0.05f) {
			Render2D.glow(ctx, selX, selY, slotSize, slotSize, Math.max(4.0f, r - 2.0f), 5.0f, ColorUtils.withAlpha(c1, Math.round(65 * theme.getGlowIntensity())));
		}

		for (int i = 0; i < 9; i++) {
			ItemStack stack = mc.player.getInventory().getStack(i);
			if (!stack.isEmpty()) {
				int ix = Math.round(x + 4.0f + i * slotSize);
				int iy = Math.round(y + 4.0f);
				ctx.drawItem(stack, ix, iy);
				ctx.drawStackOverlay(mc.textRenderer, stack, ix, iy);
			}
		}

		ItemStack offhand = mc.player.getOffHandStack();
		if (!offhand.isEmpty()) {
			float ox = x - 26.0f;
			if (ox >= 4.0f) {
				Render2D.glassCard(ctx, ox, y, 22.0f, height, r, theme.getSurfaceDark(), theme.getSurfaceCard(), ColorUtils.withAlpha(c2, 95), 0, 0);
				int oix = Math.round(ox + 3.0f);
				int oiy = Math.round(y + 4.0f);
				ctx.drawItem(offhand, oix, oiy);
				ctx.drawStackOverlay(mc.textRenderer, offhand, oix, oiy);
			}
		}
	}
}
