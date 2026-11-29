package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;

public class ShieldHudModule extends Module {
	public final NumberSetting offsetY = addSetting(new NumberSetting("Сдвиг вниз", "Расстояние под прицелом", 22.0, 10.0, 50.0, 1.0));

	public ShieldHudModule() {
		super("ShieldHud", "Компактный индикатор прочности и отката щита у прицела", Category.HUD, false);
	}

	public void renderOverlay(DrawContext ctx, int sw, int sh) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		ItemStack shield = ItemStack.EMPTY;
		if (mc.player.getOffHandStack().isOf(Items.SHIELD)) {
			shield = mc.player.getOffHandStack();
		} else if (mc.player.getMainHandStack().isOf(Items.SHIELD)) {
			shield = mc.player.getMainHandStack();
		}
		if (shield.isEmpty()) return;

		float cdFrac = mc.player.getItemCooldownManager().getCooldownProgress(shield, 0.0f);
		boolean cooling = cdFrac > 0.001f;
		boolean blocking = mc.player.isBlocking();
		if (!cooling && !blocking) return;

		ThemeManager tm = PupsVisuals.get().getThemeManager();
		float cx = sw * 0.5f;
		float cy = sh * 0.5f + offsetY.getFloat();
		float w = 52.0f;
		float h = 11.0f;
		float x = cx - w * 0.5f;

		Render2D.roundedRect(ctx, x, cy, w, h, 4.0f, 0xA80B101B);
		int edgeCol = cooling ? 0xFFEF4444 : tm.getPrimary();
		Render2D.roundedOutline(ctx, x, cy, w, h, 4.0f, 0.9f, ColorUtils.withAlpha(edgeCol, 190));

		int maxD = Math.max(1, shield.getMaxDamage());
		float durFrac = MathHelper.clamp((maxD - shield.getDamage()) / (float) maxD, 0.0f, 1.0f);
		float fillFrac = cooling ? (1.0f - cdFrac) : durFrac;
		float barW = (w - 6.0f) * fillFrac;
		if (barW > 1.0f) {
			int left = cooling ? 0xFFEF4444 : tm.getPrimary();
			int right = cooling ? 0xFFF97316 : tm.getSecondary();
			Render2D.roundedRectHorizontal(ctx, x + 3.0f, cy + h - 3.6f, barW, 2.0f, 1.0f, left, right);
		}

		String label = cooling
			? String.format("%.1fs", cdFrac * 5.0f)
			: Math.round(durFrac * 100.0f) + "%";
		FontRenderer2D.drawCenteredScaled(ctx, label, cx, cy + 1.2f, cooling ? 0xFFFCA5A5 : tm.getTextPrimary(), 0.70f, FontRenderer2D.Weight.SEMIBOLD);
	}
}
