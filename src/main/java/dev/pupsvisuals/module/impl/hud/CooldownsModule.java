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
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CooldownsModule extends Module {
	private static final ItemStack[] WATCHED = new ItemStack[] {
		new ItemStack(Items.ENDER_PEARL),
		new ItemStack(Items.CHORUS_FRUIT),
		new ItemStack(Items.ENCHANTED_GOLDEN_APPLE),
		new ItemStack(Items.GOLDEN_APPLE),
		new ItemStack(Items.SHIELD),
		new ItemStack(Items.WIND_CHARGE),
		new ItemStack(Items.FIREWORK_ROCKET)
	};

	private static final String[] LABELS = new String[] {
		"Ender Pearl", "Chorus", "EGap", "GApple", "Shield", "Wind Charge", "Firework"
	};

	private final List<CooldownEntry> active = new ArrayList<>();

	private record CooldownEntry(ItemStack stack, String label, float progress) {}

	public CooldownsModule() {
		super("CooldownsHUD", "Таймеры перезарядки пёрла, щита и яблок", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		active.clear();
		ItemCooldownManager mgr = mc.player.getItemCooldownManager();
		float tickDelta = mc.getRenderTickCounter().getTickProgress(false);

		for (int i = 0; i < WATCHED.length; i++) {
			float prog = mgr.getCooldownProgress(WATCHED[i], tickDelta);
			if (prog > 0.005f) {
				active.add(new CooldownEntry(WATCHED[i], LABELS[i], prog));
			}
		}

		if (active.isEmpty()) {
			if (!editorMode) {
				bounds.setWidth(116.0f);
				bounds.setHeight(24.0f);
				return;
			}
			active.add(new CooldownEntry(WATCHED[0], "Ender Pearl", 0.65f));
			active.add(new CooldownEntry(WATCHED[4], "Shield", 0.35f));
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float width = 122.0f;
		float rowH = 18.0f;
		float headerH = 15.0f;
		float height = headerH + active.size() * rowH + 5.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(10);

		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 90),
			ColorUtils.withAlpha(c1, Math.round(40 * theme.getGlowIntensity())),
			7.0f
		);

		FontRenderer2D.drawGradient(ctx, dev.pupsvisuals.util.i18n.Lang.tr("Cooldowns"), x + 8.0f, y + 4.0f, 0.74f, c1, c2, FontRenderer2D.Weight.BOLD, false);

		float cy = y + headerH + 1.0f;
		for (CooldownEntry e : active) {
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(x + 7.0f, cy + 1.5f);
			ctx.getMatrices().scale(0.75f, 0.75f);
			ctx.drawItem(e.stack(), 0, 0);
			ctx.getMatrices().popMatrix();

			FontRenderer2D.drawScaled(ctx, e.label(), x + 22.0f, cy + 2.0f, 0.72f, theme.getTextPrimary(), FontRenderer2D.Weight.MEDIUM, false);
			String pct = String.format(Locale.US, "%d%%", Math.round(e.progress() * 100.0f));
			float pw = FontRenderer2D.widthScaled(pct, 0.68f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawScaled(ctx, pct, x + width - 8.0f - pw, cy + 2.0f, 0.68f, c2, FontRenderer2D.Weight.SEMIBOLD, false);

			float barX = x + 22.0f;
			float barY = cy + 12.0f;
			float barW = width - 30.0f;
			Render2D.roundedRect(ctx, barX, barY, barW, 2.5f, 1.25f, ColorUtils.withAlpha(0xFF000000, 140));
			Render2D.roundedRectHorizontal(ctx, barX, barY, Math.max(2.5f, barW * e.progress()), 2.5f, 1.25f, c1, c2);

			cy += rowH;
		}
	}
}
