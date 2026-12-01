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
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.math.ColorHelper;

import java.util.ArrayList;
import java.util.List;

public class PotionsModule extends Module {
	public PotionsModule() {
		super("PotionsHUD", "Активные эффекты зелий с иконками и таймерами", Category.HUD, false);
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
			rows.add(new PotionRow(inst.getEffectType(), title, dur, col));
		}

		if (rows.isEmpty()) {
			if (!editorMode) {
				bounds.setWidth(116.0f);
				bounds.setHeight(24.0f);
				return;
			}
			rows.add(new PotionRow(StatusEffects.FIRE_RESISTANCE, dev.pupsvisuals.util.i18n.Lang.t("Огнестойкость", "Fire Resistance"), "03:00", 0xFFFF983A));
			rows.add(new PotionRow(StatusEffects.SPEED, dev.pupsvisuals.util.i18n.Lang.t("Скорость II", "Speed II"), "01:45", 0xFF38BDF8));
			rows.add(new PotionRow(StatusEffects.STRENGTH, dev.pupsvisuals.util.i18n.Lang.t("Сила II", "Strength II"), "01:12", 0xFFF43F5E));
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float width = 114.0f;
		float headerH = 14.5f;
		float rowH = 13.5f;
		float padBottom = 4.5f;

		for (PotionRow row : rows) {
			float needed = FontRenderer2D.widthScaled(row.title, 0.72f, FontRenderer2D.Weight.MEDIUM)
				+ FontRenderer2D.widthScaled(row.time, 0.70f, FontRenderer2D.Weight.SEMIBOLD) + 34.0f;
			if (needed > width) width = needed;
		}

		float height = headerH + rows.size() * rowH + padBottom;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int accent = theme.getAccent(4);
		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 7.5f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(accent, 65),
			0, 0.0f
		);

		// Compact header inside card
		Render2D.circle(ctx, x + 9.0f, y + 7.5f, 2.2f, accent);
		FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.tr("Potions"), x + 15.0f, y + 4.3f, 0.72f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
		Render2D.roundedRect(ctx, x + 5.0f, y + headerH - 0.5f, width - 10.0f, 1.0f, 0.5f, 0x12FFFFFF);

		float cy = y + headerH + 2.0f;
		for (PotionRow row : rows) {
			if (row.effect != null) {
				ctx.drawGuiTexture(
					RenderPipelines.GUI_TEXTURED,
					InGameHud.getEffectTexture(row.effect),
					Math.round(x + 6.5f),
					Math.round(cy + 1.5f),
					9,
					9,
					ColorHelper.getWhite(1.0f)
				);
			} else {
				Render2D.circle(ctx, x + 10.5f, cy + 6.0f, 2.3f, row.color);
			}

			FontRenderer2D.drawScaled(ctx, row.title, x + 19.0f, cy + 2.2f, 0.72f, theme.getTextPrimary(), FontRenderer2D.Weight.MEDIUM, false);
			float tw = FontRenderer2D.widthScaled(row.time, 0.70f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawScaled(ctx, row.time, x + width - 7.0f - tw, cy + 2.3f, 0.70f, theme.getTextMuted(), FontRenderer2D.Weight.SEMIBOLD, false);
			cy += rowH;
		}
	}

	private record PotionRow(RegistryEntry<StatusEffect> effect, String title, String time, int color) {}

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
