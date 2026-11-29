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
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.List;

public class PotionsModule extends Module {
	public PotionsModule() {
		super("PotionsHUD", "Активные эффекты зелий и таймеры", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		List<PotionRow> rows = new ArrayList<>();
		for (StatusEffectInstance inst : mc.player.getStatusEffects()) {
			String name = inst.getEffectType().value().getName().getString();
			int amp = inst.getAmplifier() + 1;
			String title = amp > 1 ? name + " " + toRoman(amp) : name;
			String dur = inst.isInfinite() ? "∞" : formatTicks(inst.getDuration());
			int col = ColorUtils.withAlpha(inst.getEffectType().value().getColor(), 255);
			rows.add(new PotionRow(title, dur, col));
		}

		if (rows.isEmpty()) {
			if (!editorMode) {
				bounds.setWidth(112.0f);
				bounds.setHeight(20.0f);
				return;
			}
			rows.add(new PotionRow("Скорость II", "01:45", 0xFF38BDF8));
			rows.add(new PotionRow("Сила II", "02:10", 0xFFF43F5E));
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float width = 122.0f;
		float rowH = 16.0f;
		float pad = 6.0f;
		float headerH = 16.0f;

		for (PotionRow row : rows) {
			float needed = FontRenderer2D.widthScaled(row.title, 0.78f, FontRenderer2D.Weight.MEDIUM)
				+ FontRenderer2D.widthScaled(row.time, 0.74f, FontRenderer2D.Weight.SEMIBOLD) + 34.0f;
			if (needed > width) width = needed;
		}

		float height = headerH + rows.size() * rowH + pad;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int accent = theme.getAccent(4);
		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(accent, 90),
			ColorUtils.withAlpha(accent, Math.round(45 * theme.getGlowIntensity())),
			8.0f
		);

		FontRenderer2D.drawGradient(ctx, "Potions", x + 8, y + 4.5f, 0.76f, theme.getPrimary(), theme.getSecondary(), FontRenderer2D.Weight.BOLD, false);
		Render2D.roundedRect(ctx, x + 7, y + headerH - 1.0f, width - 14, 1.0f, 0.5f, ColorUtils.withAlpha(theme.getBorder(), 140));

		float cy = y + headerH + 2.0f;
		for (PotionRow row : rows) {
			Render2D.circle(ctx, x + 10.5f, cy + rowH * 0.5f - 1.0f, 2.5f, row.color);
			FontRenderer2D.drawScaled(ctx, row.title, x + 17.0f, cy + 3.0f, 0.78f, theme.getTextPrimary(), FontRenderer2D.Weight.MEDIUM, false);
			float tw = FontRenderer2D.widthScaled(row.time, 0.74f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawScaled(ctx, row.time, x + width - 8.0f - tw, cy + 3.2f, 0.74f, row.color, FontRenderer2D.Weight.SEMIBOLD, false);
			cy += rowH;
		}
	}

	private record PotionRow(String title, String time, int color) {}

	private static String formatTicks(int ticks) {
		int sec = Math.max(0, ticks / 20);
		int min = sec / 60;
		int rem = sec % 60;
		return String.format("%02d:%02d", min, rem);
	}

	private static String toRoman(int n) {
		return switch (n) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			default -> String.valueOf(n);
		};
	}
}
