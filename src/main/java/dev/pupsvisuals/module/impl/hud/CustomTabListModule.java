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
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.ReadableScoreboardScore;
import net.minecraft.scoreboard.ScoreHolder;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.Text;

import java.util.List;
import java.util.function.Function;

public class CustomTabListModule extends Module {
	public final BooleanSetting showHeaderFooter = addSetting(new BooleanSetting("Заголовок сервера", "Показывать верхний и нижний текст сервера в табе", true));
	public final BooleanSetting numericPing = addSetting(new BooleanSetting("Пинг в мс", "Показывать числовой пинг рядом со шкалой сигнала", true));

	public CustomTabListModule() {
		super("CustomTab", "Стеклянный iOS Tab-лист со скинами, пингом и счётом", Category.HUD, false);
	}

	public void render(
		DrawContext ctx,
		int screenWidth,
		Scoreboard scoreboard,
		ScoreboardObjective objective,
		List<PlayerListEntry> entries,
		Function<PlayerListEntry, Text> nameGetter,
		Text header,
		Text footer
	) {
		if (!isEnabled() || entries == null || entries.isEmpty()) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int maxShow = Math.min(entries.size(), 60);
		int cols = maxShow <= 14 ? 1 : (maxShow <= 34 ? 2 : 3);
		int rows = (int) Math.ceil(maxShow / (double) cols);

		float colW = 144.0f;
		float colGap = 6.0f;
		float rowH = 16.0f;
		float pad = 10.0f;

		String headerStr = showHeaderFooter.isEnabled() && header != null ? stripTrim(header.getString()) : "";
		String footerStr = showHeaderFooter.isEnabled() && footer != null ? stripTrim(footer.getString()) : "";
		float headerH = headerStr.isEmpty() ? 0.0f : 18.0f;
		float footerH = footerStr.isEmpty() ? 0.0f : 16.0f;

		float totalW = Math.max(180.0f, cols * colW + (cols - 1) * colGap + pad * 2.0f);
		float totalH = pad * 2.0f + 16.0f + headerH + rows * rowH + footerH;
		float x = (screenWidth - totalW) * 0.5f;
		float y = 16.0f;

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(20);
		float radius = Math.min(theme.getCornerRadius(), 14.0f);

		Render2D.glassCard(
			ctx, x, y, totalW, totalH, radius,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 110),
			ColorUtils.withAlpha(c1, Math.round(45 * theme.getGlowIntensity())),
			10.0f
		);
		Render2D.roundedRectHorizontal(ctx, x + 22.0f, y + 2.0f, totalW - 44.0f, 1.8f, 0.9f, c1, c2);

		float curY = y + pad;
		String countStr = dev.pupsvisuals.util.i18n.Lang.t("Онлайн: ", "Online: ") + entries.size();
		FontRenderer2D.draw(ctx, dev.pupsvisuals.util.i18n.Lang.t("Игроки", "Players"), x + pad, curY, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD);
		float cw = FontRenderer2D.widthScaled(countStr, 0.85f, FontRenderer2D.Weight.SEMIBOLD);
		FontRenderer2D.drawScaled(ctx, countStr, x + totalW - pad - cw, curY + 1.0f, c1, 0.85f, FontRenderer2D.Weight.SEMIBOLD);
		curY += 15.0f;

		if (!headerStr.isEmpty()) {
			FontRenderer2D.drawCenteredScaled(ctx, trimToWidth(headerStr, totalW - pad * 2.0f), x + totalW * 0.5f, curY + 2.0f,
				theme.getTextMuted(), 0.82f, FontRenderer2D.Weight.MEDIUM);
			curY += headerH;
		}

		int selfPingColor = theme.getPrimary();
		for (int i = 0; i < maxShow; i++) {
			PlayerListEntry entry = entries.get(i);
			int col = i / rows;
			int row = i % rows;
			float ex = x + pad + col * (colW + colGap);
			float ey = curY + row * rowH;

			boolean isSelf = mc.player != null && mc.player.getUuid().equals(entry.getProfile().id());
			Render2D.roundedRect(
				ctx, ex, ey, colW, rowH - 2.0f, 5.0f,
				ColorUtils.withAlpha(isSelf ? selfPingColor : theme.getSurfaceCard(), isSelf ? 48 : 110)
			);

			PlayerSkinDrawer.draw(ctx, entry.getSkinTextures(), Math.round(ex + 3.0f), Math.round(ey + 2.0f), 10);

			int ping = entry.getLatency();
			float rightEdge = ex + colW - 4.0f;
			float pingBarX = rightEdge - 10.0f;
			drawSignalBars(ctx, pingBarX, ey + 9.0f, ping);

			if (numericPing.isEnabled() && ping > 0) {
				String pTxt = ping + "ms";
				float pw = FontRenderer2D.widthScaled(pTxt, 0.7f, FontRenderer2D.Weight.MEDIUM);
				FontRenderer2D.drawScaled(ctx, pTxt, pingBarX - pw - 4.0f, ey + 4.0f, pingColor(ping), 0.7f, FontRenderer2D.Weight.MEDIUM);
				pingBarX -= (pw + 6.0f);
			}

			if (objective != null && scoreboard != null) {
				ReadableScoreboardScore score = scoreboard.getScore(ScoreHolder.fromProfile(entry.getProfile()), objective);
				if (score != null) {
					String sTxt = String.valueOf(score.getScore());
					float sw = FontRenderer2D.widthScaled(sTxt, 0.75f, FontRenderer2D.Weight.BOLD);
					FontRenderer2D.drawScaled(ctx, sTxt, pingBarX - sw - 4.0f, ey + 3.8f, 0xFFFACC15, 0.75f, FontRenderer2D.Weight.BOLD);
					pingBarX -= (sw + 6.0f);
				}
			}

			String rawName = nameGetter != null ? nameGetter.apply(entry).getString() : entry.getProfile().name();
			String display = trimToWidth(rawName, Math.max(24.0f, pingBarX - (ex + 17.0f)));
			FontRenderer2D.drawScaled(ctx, display, ex + 16.0f, ey + 3.5f, theme.getTextPrimary(), 0.84f, FontRenderer2D.Weight.MEDIUM);
		}

		if (!footerStr.isEmpty()) {
			float fy = curY + rows * rowH + 4.0f;
			FontRenderer2D.drawCenteredScaled(ctx, trimToWidth(footerStr, totalW - pad * 2.0f), x + totalW * 0.5f, fy,
				theme.getTextMuted(), 0.8f, FontRenderer2D.Weight.MEDIUM);
		}
	}

	private static void drawSignalBars(DrawContext ctx, float x, float baseY, int ping) {
		int bars = ping <= 0 ? 4 : (ping < 85 ? 4 : (ping < 165 ? 3 : (ping < 280 ? 2 : 1)));
		int activeCol = pingColor(ping);
		int offCol = 0x55475569;
		for (int i = 0; i < 4; i++) {
			float bh = 2.0f + i * 1.5f;
			Render2D.roundedRect(ctx, x + i * 2.4f, baseY - bh, 1.7f, bh, 0.6f, i < bars ? activeCol : offCol);
		}
	}

	private static int pingColor(int ping) {
		if (ping <= 0 || ping < 90) return 0xFF4ADE80;
		if (ping < 180) return 0xFFFACC15;
		return 0xFFF43F5E;
	}

	private static String stripTrim(String s) {
		String oneLine = s.replace('\n', ' ').replaceAll("\\s+", " ").trim();
		return oneLine;
	}

	private static String trimToWidth(String text, float maxW) {
		if (FontRenderer2D.widthScaled(text, 0.84f, FontRenderer2D.Weight.MEDIUM) <= maxW) return text;
		String s = text;
		while (s.length() > 1 && FontRenderer2D.widthScaled(s + "…", 0.84f, FontRenderer2D.Weight.MEDIUM) > maxW) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "…";
	}
}
