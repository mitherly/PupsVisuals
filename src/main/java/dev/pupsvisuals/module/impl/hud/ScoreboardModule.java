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
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardEntry;
import net.minecraft.scoreboard.ScoreboardObjective;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ScoreboardModule extends Module {
	public final BooleanSetting hideScores = addSetting(new BooleanSetting("Скрыть цифры", "Убирает красные числа справа", true));

	private record Row(String left, String right) {}
	private final List<Row> rows = new ArrayList<>();

	public ScoreboardModule() {
		super("CustomScoreboard", "Стильный скруглённый скорборд с перетаскиванием", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;

		Scoreboard sb = mc.world.getScoreboard();
		ScoreboardObjective obj = sb.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
		rows.clear();
		String title = "Scoreboard";

		if (obj != null) {
			title = obj.getDisplayName().getString();
			List<ScoreboardEntry> entries = new ArrayList<>(sb.getScoreboardEntries(obj));
			entries.sort(Comparator.comparingInt(ScoreboardEntry::value).reversed());
			int limit = Math.min(15, entries.size());
			for (int i = 0; i < limit; i++) {
				ScoreboardEntry e = entries.get(i);
				String left = e.display() != null ? e.display().getString() : e.name().getString();
				String right = hideScores.isEnabled() ? "" : String.valueOf(e.value());
				rows.add(new Row(left, right));
			}
		} else if (editorMode) {
			title = "PupsVisuals";
			rows.add(new Row(dev.pupsvisuals.util.i18n.Lang.t("Сервер: Anarchy", "Server: Anarchy"), ""));
			rows.add(new Row(dev.pupsvisuals.util.i18n.Lang.t("Баланс: $12,450", "Balance: $12,450"), ""));
			rows.add(new Row(dev.pupsvisuals.util.i18n.Lang.t("Убийств: 14", "Kills: 14"), ""));
		} else {
			bounds.setWidth(110.0f);
			bounds.setHeight(24.0f);
			return;
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float width = Math.max(105.0f, FontRenderer2D.widthScaled(title, 0.84f, FontRenderer2D.Weight.BOLD) + 20.0f);
		for (Row r : rows) {
			float rw = FontRenderer2D.widthScaled(r.left(), 0.76f, FontRenderer2D.Weight.MEDIUM)
				+ (r.right().isEmpty() ? 0.0f : FontRenderer2D.widthScaled(r.right(), 0.74f, FontRenderer2D.Weight.SEMIBOLD) + 10.0f)
				+ 18.0f;
			if (rw > width) width = rw;
		}

		float rowH = 12.5f;
		float headerH = 18.0f;
		float height = headerH + rows.size() * rowH + 6.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(8);

		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 8.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 85),
			ColorUtils.withAlpha(c1, Math.round(35 * theme.getGlowIntensity())),
			7.0f
		);

		FontRenderer2D.drawCentered(ctx, title, x + width * 0.5f, y + 5.0f, 0.84f, c1, FontRenderer2D.Weight.BOLD, false);
		Render2D.roundedRect(ctx, x + 7.0f, y + headerH - 1.5f, width - 14.0f, 1.0f, 0.5f, ColorUtils.withAlpha(theme.getBorder(), 130));

		float cy = y + headerH + 2.0f;
		for (Row r : rows) {
			FontRenderer2D.drawScaled(ctx, r.left(), x + 8.0f, cy, 0.76f, theme.getTextPrimary(), FontRenderer2D.Weight.MEDIUM, false);
			if (!r.right().isEmpty()) {
				float rw = FontRenderer2D.widthScaled(r.right(), 0.74f, FontRenderer2D.Weight.SEMIBOLD);
				FontRenderer2D.drawScaled(ctx, r.right(), x + width - 8.0f - rw, cy, 0.74f, c2, FontRenderer2D.Weight.SEMIBOLD, false);
			}
			cy += rowH;
		}
	}
}
