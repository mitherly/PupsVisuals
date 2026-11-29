package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Rarity;
import net.minecraft.util.collection.DefaultedList;

public class CustomTooltipModule extends Module {
	public final BooleanSetting rarityAccent = addSetting(new BooleanSetting("Цвет редкости", "Полоска редкости предмета слева", true));
	public final BooleanSetting shulkerPreview = addSetting(new BooleanSetting("Превью шалкеров", "Показывать сетку 9×3 содержимого шалкера", true));

	private static ItemStack currentHovered = ItemStack.EMPTY;
	private static final DefaultedList<ItemStack> SHULKER_SLOTS = DefaultedList.ofSize(27, ItemStack.EMPTY);

	public CustomTooltipModule() {
		super("CustomTooltip", "Стеклянные скруглённые тултипы и превью шалкеров", Category.HUD, true);
	}

	public static void setHoveredStack(ItemStack stack) {
		currentHovered = stack != null ? stack : ItemStack.EMPTY;
	}

	public static void clearHoveredStack() {
		currentHovered = ItemStack.EMPTY;
	}

	public int getAccentColor() {
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		if (rarityAccent.isEnabled() && !currentHovered.isEmpty()) {
			Rarity rarity = currentHovered.getRarity();
			if (rarity != null) {
				Integer col = rarity.getFormatting().getColorValue();
				if (col != null && rarity != Rarity.COMMON) {
					return col | 0xFF000000;
				}
			}
		}
		return theme.getPrimary();
	}

	public void renderBackground(DrawContext ctx, int x, int y, int width, int height) {
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int accent = getAccentColor();
		float bx = x - 5.0f;
		float by = y - 5.0f;
		float bw = width + 10.0f;
		float bh = height + 10.0f;
		float r = Math.min(theme.getCornerRadius(), 8.0f);

		Render2D.glassCard(
			ctx, bx, by, bw, bh, r,
			ColorUtils.withAlpha(theme.getSurfaceDark(), 230),
			ColorUtils.withAlpha(theme.getSurfaceCard(), 238),
			ColorUtils.withAlpha(accent, 145),
			ColorUtils.withAlpha(accent, Math.round(45 * theme.getGlowIntensity())),
			8.0f
		);

		if (rarityAccent.isEnabled() && bh > 10.0f) {
			Render2D.roundedRectVertical(ctx, bx + 2.0f, by + 4.0f, 2.0f, bh - 8.0f, 1.0f, accent, theme.getSecondary());
		}
	}

	public void renderShulkerPreview(DrawContext ctx, ItemStack stack, int mouseX, int mouseY, int screenW, int screenH) {
		if (!isEnabled() || !shulkerPreview.isEnabled() || stack == null || stack.isEmpty()) return;
		ContainerComponent comp = stack.get(DataComponentTypes.CONTAINER);
		if (comp == null || comp.streamNonEmpty().findAny().isEmpty()) return;

		for (int i = 0; i < SHULKER_SLOTS.size(); i++) {
			SHULKER_SLOTS.set(i, ItemStack.EMPTY);
		}
		comp.copyTo(SHULKER_SLOTS);

		float cell = 17.0f;
		float pad = 6.0f;
		float headerH = 14.0f;
		float w = 9.0f * cell + pad * 2.0f;
		float h = headerH + 3.0f * cell + pad;

		float px = Math.min(screenW - w - 6.0f, Math.max(6.0f, mouseX + 12.0f));
		float py = mouseY - h - 14.0f;
		if (py < 6.0f) {
			py = Math.min(screenH - h - 6.0f, mouseY + 18.0f);
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(10);

		Render2D.glassCard(
			ctx, px, py, w, h, Math.min(theme.getCornerRadius(), 8.0f),
			ColorUtils.withAlpha(theme.getSurfaceDark(), 240),
			ColorUtils.withAlpha(theme.getSurfaceCard(), 245),
			ColorUtils.withAlpha(c1, 150),
			ColorUtils.withAlpha(c1, Math.round(50 * theme.getGlowIntensity())),
			9.0f
		);

		String title = stack.getName().getString();
		if (title.length() > 22) title = title.substring(0, 21) + "…";
		FontRenderer2D.drawGradient(ctx, title, px + pad, py + 4.0f, 0.72f, c1, c2, FontRenderer2D.Weight.BOLD, false);

		MinecraftClient mc = MinecraftClient.getInstance();
		float startX = px + pad;
		float startY = py + headerH;
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				int idx = row * 9 + col;
				float sx = startX + col * cell;
				float sy = startY + row * cell;
				Render2D.roundedRect(ctx, sx + 0.8f, sy + 0.8f, cell - 1.6f, cell - 1.6f, 2.5f, ColorUtils.withAlpha(0xFFFFFFFF, 18));
				ItemStack item = SHULKER_SLOTS.get(idx);
				if (!item.isEmpty()) {
					int ix = Math.round(sx + 0.5f);
					int iy = Math.round(sy + 0.5f);
					ctx.drawItem(item, ix, iy);
					ctx.drawStackOverlay(mc.textRenderer, item, ix, iy);
				}
			}
		}
	}
}
