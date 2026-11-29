package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

public class ArmorHudModule extends Module {
	public final BooleanSetting showPercent = addSetting(new BooleanSetting("Прочность %", "Процент прочности под предметом", true));
	public final BooleanSetting showHelmet = addSetting(new BooleanSetting("Шлем", "Показывать слот шлема", true));
	public final BooleanSetting showChest = addSetting(new BooleanSetting("Нагрудник", "Показывать слот нагрудника", true));
	public final BooleanSetting showLegs = addSetting(new BooleanSetting("Поножи", "Показывать слот поножей", true));
	public final BooleanSetting showBoots = addSetting(new BooleanSetting("Ботинки", "Показывать слот ботинок", true));
	public final BooleanSetting showHand = addSetting(new BooleanSetting("Предмет в руке", "Показывать прочность предмета в основной руке", false));

	public ArmorHudModule() {
		super("ArmorHUD", "Слоты надетой брони и прочность", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		List<ItemStack> items = new ArrayList<>();
		if (showHelmet.isEnabled()) addIfPresent(items, mc.player.getEquippedStack(EquipmentSlot.HEAD));
		if (showChest.isEnabled()) addIfPresent(items, mc.player.getEquippedStack(EquipmentSlot.CHEST));
		if (showLegs.isEnabled()) addIfPresent(items, mc.player.getEquippedStack(EquipmentSlot.LEGS));
		if (showBoots.isEnabled()) addIfPresent(items, mc.player.getEquippedStack(EquipmentSlot.FEET));
		if (showHand.isEnabled()) addIfPresent(items, mc.player.getMainHandStack());

		if (items.isEmpty()) {
			if (!editorMode) {
				bounds.setWidth(92.0f);
				bounds.setHeight(28.0f);
				return;
			}
			items.add(new ItemStack(Items.NETHERITE_HELMET));
			items.add(new ItemStack(Items.NETHERITE_CHESTPLATE));
			items.add(new ItemStack(Items.NETHERITE_LEGGINGS));
			items.add(new ItemStack(Items.NETHERITE_BOOTS));
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float slotW = 21.0f;
		float width = Math.max(28.0f, items.size() * slotW + 8.0f);
		float height = showPercent.isEnabled() ? 31.0f : 24.0f;

		bounds.setWidth(width);
		bounds.setHeight(height);

		int accent = theme.getAccent(6);
		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 7.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(accent, 90),
			ColorUtils.withAlpha(accent, Math.round(45 * theme.getGlowIntensity())),
			7.0f
		);

		float cx = x + 6.0f;
		for (ItemStack stack : items) {
			ctx.drawItem(stack, Math.round(cx), Math.round(y + 3.0f));
			if (showPercent.isEnabled() && stack.isDamageable()) {
				int max = Math.max(1, stack.getMaxDamage());
				float frac = Math.max(0.0f, Math.min(1.0f, (max - stack.getDamage()) / (float) max));
				int pct = Math.round(frac * 100.0f);
				int col = frac > 0.5f ? ColorUtils.lerp(0xFFF59E0B, 0xFF22C55E, (frac - 0.5f) * 2.0f)
					: ColorUtils.lerp(0xFFEF4444, 0xFFF59E0B, frac * 2.0f);
				FontRenderer2D.drawCentered(ctx, pct + "%", cx + 8.0f, y + 21.5f, 0.62f, col, FontRenderer2D.Weight.SEMIBOLD, false);
			}
			cx += slotW;
		}
	}

	private static void addIfPresent(List<ItemStack> list, ItemStack st) {
		if (!st.isEmpty()) list.add(st);
	}
}
