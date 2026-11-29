package dev.pupsvisuals.module.impl.player;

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
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class InventoryExtrasModule extends Module {
	public final BooleanSetting pvpCounters = addSetting(new BooleanSetting("Счётчики PvP", "Панель количества тотемов, гэплов и пёрлов сбоку инвентаря", true));
	public final BooleanSetting slotGlow = addSetting(new BooleanSetting("Подсветка слота", "Мягкий контур на наведённом предмете", true));

	public InventoryExtrasModule() {
		super("InventoryExtras", "Боковая панель PvP-ресурсов и подсветка слотов в инвентаре", Category.PLAYER, false);
	}

	public void renderOverlay(DrawContext ctx, int guiX, int guiY, int guiW, int guiH, boolean hasHoveredSlot, int slotScreenX, int slotScreenY) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);

		if (slotGlow.isEnabled() && hasHoveredSlot) {
			Render2D.roundedOutline(ctx, slotScreenX - 0.5f, slotScreenY - 0.5f, 17.0f, 17.0f, 3.0f, 1.2f, ColorUtils.withAlpha(c1, 215));
		}

		if (!pvpCounters.isEnabled()) return;

		int totems = countItem(mc, Items.TOTEM_OF_UNDYING);
		int gapples = countItem(mc, Items.GOLDEN_APPLE);
		int egaps = countItem(mc, Items.ENCHANTED_GOLDEN_APPLE);
		int pearls = countItem(mc, Items.ENDER_PEARL);
		int xpBottles = countItem(mc, Items.EXPERIENCE_BOTTLE);
		int windCharges = countItem(mc, Items.WIND_CHARGE);

		float panelW = 54.0f;
		float panelX = guiX - panelW - 6.0f;
		if (panelX < 4.0f) {
			panelX = guiX + guiW + 6.0f;
		}
		float rowH = 18.0f;
		float panelH = rowH * 6.0f + 18.0f;
		float panelY = guiY + Math.max(0.0f, (guiH - panelH) * 0.5f);

		Render2D.glassCard(
			ctx, panelX, panelY, panelW, panelH, 10.0f,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 95),
			ColorUtils.withAlpha(c1, Math.round(35 * theme.getGlowIntensity())),
			6.0f
		);
		FontRenderer2D.drawCenteredScaled(ctx, "PvP", panelX + panelW * 0.5f, panelY + 5.0f, theme.getTextMuted(), 0.78f, FontRenderer2D.Weight.BOLD);

		Item[] items = {Items.TOTEM_OF_UNDYING, Items.ENCHANTED_GOLDEN_APPLE, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.EXPERIENCE_BOTTLE, Items.WIND_CHARGE};
		int[] counts = {totems, egaps, gapples, pearls, xpBottles, windCharges};

		for (int i = 0; i < items.length; i++) {
			float ry = panelY + 15.0f + i * rowH;
			ctx.drawItem(new ItemStack(items[i]), Math.round(panelX + 5.0f), Math.round(ry));
			int col = counts[i] > 0 ? theme.getTextPrimary() : theme.getTextMuted();
			FontRenderer2D.draw(ctx, "x" + counts[i], panelX + 24.0f, ry + 4.5f, col, FontRenderer2D.Weight.SEMIBOLD);
		}
	}

	private int countItem(MinecraftClient mc, Item item) {
		int total = 0;
		ItemStack off = mc.player.getOffHandStack();
		if (off.isOf(item)) total += off.getCount();
		for (int i = 0; i < mc.player.getInventory().size(); i++) {
			ItemStack st = mc.player.getInventory().getStack(i);
			if (st.isOf(item)) total += st.getCount();
		}
		return total;
	}
}
