package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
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

public class ArmorWarningModule extends Module {
	public final NumberSetting threshold = addSetting(new NumberSetting("Порог %", "При какой прочности предупреждать", 22.0, 5.0, 50.0, 1.0, "%"));

	private final List<String> alerts = new ArrayList<>();

	public ArmorWarningModule() {
		super("ArmorWarning", "Пульсирующий баннер при низкой прочности брони", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		alerts.clear();
		double thresh = threshold.getValue();
		ItemStack warnStack = ItemStack.EMPTY;
		EquipmentSlot[] slots = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
		String[] names = {
			dev.pupsvisuals.util.i18n.Lang.t("Шлем", "Helmet"),
			dev.pupsvisuals.util.i18n.Lang.t("Нагрудник", "Chestplate"),
			dev.pupsvisuals.util.i18n.Lang.t("Поножи", "Leggings"),
			dev.pupsvisuals.util.i18n.Lang.t("Ботинки", "Boots")
		};

		for (int i = 0; i < slots.length; i++) {
			ItemStack stack = mc.player.getEquippedStack(slots[i]);
			if (!stack.isEmpty() && stack.isDamageable()) {
				int max = Math.max(1, stack.getMaxDamage());
				int pct = Math.round(((max - stack.getDamage()) / (float) max) * 100.0f);
				if (pct <= thresh) {
					alerts.add(names[i] + " " + pct + "%");
					if (warnStack.isEmpty()) warnStack = stack;
				}
			}
		}

		if (alerts.isEmpty()) {
			if (!editorMode) {
				bounds.setWidth(154.0f);
				bounds.setHeight(24.0f);
				return;
			}
			alerts.add(dev.pupsvisuals.util.i18n.Lang.t("Нагрудник 14%", "Chestplate 14%"));
			warnStack = new ItemStack(Items.NETHERITE_CHESTPLATE);
		}

		String text = dev.pupsvisuals.util.i18n.Lang.t("Броня: ", "Armor: ") + String.join(", ", alerts);
		float tw = FontRenderer2D.widthScaled(text, 0.76f, FontRenderer2D.Weight.BOLD);
		float width = Math.max(138.0f, tw + 36.0f);
		float height = 24.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float pulse = (float) (0.55 + 0.45 * Math.sin((System.currentTimeMillis() % 1200L) / 1200.0 * Math.PI * 2.0));
		int warnCol = ColorUtils.lerp(0xFFF59E0B, 0xFFEF4444, pulse);

		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			ColorUtils.withAlpha(0xFF1F0A10, 215), ColorUtils.withAlpha(0xFF14070B, 225),
			ColorUtils.withAlpha(warnCol, 195),
			ColorUtils.withAlpha(warnCol, Math.round(70 * pulse * theme.getGlowIntensity())),
			9.0f
		);

		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x + 6.0f, y + 4.0f);
		ctx.getMatrices().scale(0.95f, 0.95f);
		ctx.drawItem(warnStack, 0, 0);
		ctx.getMatrices().popMatrix();

		FontRenderer2D.drawScaled(ctx, text, x + 26.0f, y + 7.5f, 0.76f, 0xFFFEE2E2, FontRenderer2D.Weight.BOLD, false);
	}
}
