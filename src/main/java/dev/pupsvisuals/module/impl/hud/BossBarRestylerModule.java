package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ClientBossBar;
import net.minecraft.entity.boss.BossBar;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class BossBarRestylerModule extends Module {
	public final BooleanSetting islandAware = addSetting(new BooleanSetting("Отступ под Island", "Сдвигать боссбары ниже Dynamic Island по центру", true));
	public final BooleanSetting showPercent = addSetting(new BooleanSetting("Процент HP", "Показывать точный процент здоровья босса", true));
	public final BooleanSetting glowBar = addSetting(new BooleanSetting("Свечение", "Неоновый ореол под шкалой босса", true));

	private final Map<UUID, Float> smoothPercents = new HashMap<>();

	public BossBarRestylerModule() {
		super("BossBarRestyler", "Перерисовывает боссбары в аккуратные карточки", Category.HUD, false);
	}

	public boolean renderBossBars(DrawContext ctx, Map<UUID, ClientBossBar> bossBars) {
		if (!isEnabled()) return false;
		if (bossBars == null || bossBars.isEmpty()) {
			smoothPercents.clear();
			return true;
		}

		// Prune stale boss bars
		Iterator<UUID> it = smoothPercents.keySet().iterator();
		while (it.hasNext()) {
			if (!bossBars.containsKey(it.next())) it.remove();
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int sw = ctx.getScaledWindowWidth();
		int sh = ctx.getScaledWindowHeight();

		float y = 10.0f;
		if (islandAware.isEnabled()) {
			DynamicIslandModule island = PupsVisuals.get().getModuleManager().get(DynamicIslandModule.class);
			if (island != null && island.isEnabled() && island.centered.isEnabled()) {
				y = 36.0f;
			}
		}

		float cardW = Math.min(204.0f, sw - 24.0f);
		float cardH = 22.0f;
		float x = sw * 0.5f - cardW * 0.5f;

		for (ClientBossBar bar : bossBars.values()) {
			if (y + cardH > sh / 3.0f + 22.0f) break;

			float targetPct = Math.max(0.0f, Math.min(1.0f, bar.getPercent()));
			float curPct = smoothPercents.getOrDefault(bar.getUuid(), targetPct);
			curPct += (targetPct - curPct) * 0.16f;
			smoothPercents.put(bar.getUuid(), curPct);

			int c1, c2;
			switch (bar.getColor()) {
				case PINK -> { c1 = 0xFFF472B6; c2 = 0xFFDB2777; }
				case BLUE -> { c1 = 0xFF38BDF8; c2 = 0xFF2563EB; }
				case RED -> { c1 = 0xFFFB7185; c2 = 0xFFE11D48; }
				case GREEN -> { c1 = 0xFF4ADE80; c2 = 0xFF16A34A; }
				case YELLOW -> { c1 = 0xFFFACC15; c2 = 0xFFEA580C; }
				case PURPLE -> { c1 = 0xFFC084FC; c2 = 0xFF7C3AED; }
				default -> { c1 = theme.getAccent(0); c2 = theme.getAccent(12); }
			}

			Render2D.glassCard(
				ctx, x, y, cardW, cardH, 8.5f,
				theme.getSurfaceDark(), theme.getSurfaceCard(),
				ColorUtils.withAlpha(c1, 110),
				glowBar.isEnabled() ? ColorUtils.withAlpha(c1, Math.round(45 * theme.getGlowIntensity())) : 0,
				8.0f
			);

			String name = bar.getName().getString();
			String pctStr = showPercent.isEnabled() ? String.format(Locale.US, "%d%%", Math.round(targetPct * 100.0f)) : "";
			float pctW = pctStr.isEmpty() ? 0.0f : FontRenderer2D.widthScaled(pctStr, 0.66f, FontRenderer2D.Weight.BOLD) + 6.0f;
			float maxNameW = cardW - 18.0f - pctW;
			while (name.length() > 3 && FontRenderer2D.widthScaled(name, 0.72f, FontRenderer2D.Weight.SEMIBOLD) > maxNameW) {
				name = name.substring(0, name.length() - 2) + "…";
			}

			FontRenderer2D.drawScaled(ctx, name, x + 8.0f, y + 3.5f, 0.72f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
			if (!pctStr.isEmpty()) {
				FontRenderer2D.drawScaled(ctx, pctStr, x + cardW - 8.0f - FontRenderer2D.widthScaled(pctStr, 0.66f, FontRenderer2D.Weight.BOLD), y + 3.8f, 0.66f, c2, FontRenderer2D.Weight.BOLD, false);
			}

			float barX = x + 8.0f;
			float barY = y + 13.8f;
			float barW = cardW - 16.0f;
			float barH = 4.6f;
			float barR = barH * 0.5f;

			Render2D.roundedRect(ctx, barX, barY, barW, barH, barR, ColorUtils.withAlpha(0xFF000000, 125));
			if (curPct > 0.005f) {
				float fillW = Math.max(barH, barW * curPct);
				Render2D.roundedRectHorizontal(ctx, barX, barY, fillW, barH, barR, c1, c2);

				float shimmerCycle = (System.currentTimeMillis() % 1900L) / 1900.0f;
				float shimW = Math.min(24.0f, fillW * 0.45f);
				float shimX = barX + (fillW - shimW) * shimmerCycle;
				Render2D.roundedRectHorizontal(ctx, shimX, barY + 0.5f, shimW, barH - 1.0f, barR, 0x00FFFFFF, 0x45FFFFFF);

				if (glowBar.isEnabled()) {
					Render2D.glow(ctx, barX, barY, fillW, barH, barR, 4.0f, ColorUtils.mulAlpha(c1, 0.30f));
				}
			}

			int notches = switch (bar.getStyle()) {
				case NOTCHED_6 -> 6;
				case NOTCHED_10 -> 10;
				case NOTCHED_12 -> 12;
				case NOTCHED_20 -> 20;
				default -> 0;
			};
			for (int n = 1; n < notches; n++) {
				float nx = barX + barW * (n / (float) notches);
				Render2D.roundedRect(ctx, nx - 0.35f, barY, 0.7f, barH, 0.0f, ColorUtils.withAlpha(0xFF05070B, 145));
			}

			y += cardH + 5.0f;
		}
		return true;
	}
}
