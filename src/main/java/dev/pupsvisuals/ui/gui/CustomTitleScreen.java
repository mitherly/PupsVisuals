package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.theme.ClickGuiModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.i18n.Lang;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class CustomTitleScreen extends Screen {
	private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
	private static final String[] DAYS_RU = {
		"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"
	};
	private static final String[] DAYS_EN = {
		"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
	};
	private static final String[] MONTHS_RU = {
		"января", "февраля", "марта", "апреля", "мая", "июня",
		"июля", "августа", "сентября", "октября", "ноября", "декабря"
	};
	private static final String[] MONTHS_EN = {
		"January", "February", "March", "April", "May", "June",
		"July", "August", "September", "October", "November", "December"
	};
	private static final String[] WALLPAPER_NAMES = {
		"iOS Ocean", "Dynamic Violet", "Sunset Bloom", "Midnight Aurora"
	};

	public static boolean bypassOnce = false;

	private final Animation introAnim = new Animation(0.0, 8.0);
	private final Animation[] btnHoverAnims = {
		new Animation(0.0, 14.0),
		new Animation(0.0, 14.0),
		new Animation(0.0, 14.0),
		new Animation(0.0, 14.0)
	};

	public CustomTitleScreen() {
		super(Text.literal("PupsVisuals Lockscreen"));
	}

	@Override
	protected void init() {
		super.init();
		introAnim.snap(0.0);
		introAnim.setTarget(1.0);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		Render2D.wallpaper(context, this.width, this.height, theme.getWallpaperPreset(), mouseX, mouseY);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float open = (float) introAnim.update();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(10);

		float cx = this.width * 0.5f;
		float slideY = (1.0f - open) * 14.0f;

		// Crisp Lockscreen Date & Clock with clear vertical separation (HERO font uses larger baseline size)
		LocalDate today = LocalDate.now();
		DayOfWeek dow = today.getDayOfWeek();
		String dateStr = Lang.isEn()
			? DAYS_EN[dow.getValue() - 1] + ", " + MONTHS_EN[today.getMonthValue() - 1] + " " + today.getDayOfMonth()
			: DAYS_RU[dow.getValue() - 1] + ", " + today.getDayOfMonth() + " " + MONTHS_RU[today.getMonthValue() - 1];
		float dateY = Math.max(18.0f, this.height * 0.08f) + slideY;
		int shadowSub = ColorUtils.withAlpha(0xFF000000, Math.round(65 * open));
		FontRenderer2D.drawCentered(context, dateStr, cx + 0.6f, dateY + 0.8f, 0.94f, shadowSub, FontRenderer2D.Weight.SEMIBOLD, false);
		FontRenderer2D.drawCentered(context, dateStr, cx, dateY, 0.94f, ColorUtils.withAlpha(0xFFE2E8F0, open * 0.94f), FontRenderer2D.Weight.SEMIBOLD, false);

		String timeStr = LocalTime.now().format(TIME_FMT);
		float clockY = dateY + 34.0f;
		int shadowHero = ColorUtils.withAlpha(0xFF000000, Math.round(50 * open));
		FontRenderer2D.drawCentered(context, timeStr, cx + 0.9f, clockY + 1.2f, 1.28f, shadowHero, FontRenderer2D.Weight.HERO, false);
		FontRenderer2D.drawCentered(context, timeStr, cx, clockY, 1.28f, ColorUtils.withAlpha(0xFFFFFFFF, open), FontRenderer2D.Weight.HERO, false);

		// Main action panel
		float cardW = Math.min(248.0f, this.width - 32.0f);
		float headerH = 30.0f;
		float btnH = 25.0f;
		float gap = 7.0f;
		float panelPad = 12.0f;
		float cardH = headerH + panelPad + 4 * btnH + 3 * gap + panelPad;
		float cardX = cx - cardW * 0.5f;
		float cardY = Math.max(clockY + 46.0f, (this.height - cardH) * 0.57f) + slideY;

		Render2D.glassCard(
			context, cardX, cardY, cardW, cardH, 12.0f,
			ColorUtils.withAlpha(0xFF0D111A, Math.round(185 * open)),
			ColorUtils.withAlpha(0xFF080B12, Math.round(205 * open)),
			ColorUtils.withAlpha(0xFFFFFFFF, Math.round(55 * open)),
			ColorUtils.withAlpha(c1, Math.round(28 * open)),
			10.0f
		);

		String brandTitle = "PupsVisuals";
		float brandW = FontRenderer2D.widthScaled(brandTitle, 1.0f, FontRenderer2D.Weight.BOLD);
		float logoSize = 20.0f;
		float totalBrandW = logoSize + 6.0f + brandW;
		float brandStartX = cx - totalBrandW * 0.5f;
		Render2D.drawLogo(context, brandStartX, cardY + 7.0f, logoSize, ColorUtils.withAlpha(0xFFFFFFFF, open));
		FontRenderer2D.drawScaled(context, brandTitle, brandStartX + logoSize + 6.0f, cardY + 12.0f, 1.0f, ColorUtils.withAlpha(0xFFFFFFFF, open), FontRenderer2D.Weight.BOLD, false);

		String[] labels = { "Одиночная игра", "Сетевая игра", "Визуалы", "Настройки" };
		float curY = cardY + headerH + 6.0f;
		for (int i = 0; i < labels.length; i++) {
			float bx = cardX + panelPad;
			float bw = cardW - panelPad * 2;
			boolean hov = isInside(mouseX, mouseY, bx, curY, bw, btnH);
			btnHoverAnims[i].setTarget(hov ? 1.0 : 0.0);
			float ht = (float) btnHoverAnims[i].update();

			int bg = ColorUtils.lerp(
				ColorUtils.withAlpha(0xFFFFFFFF, Math.round(18 * open)),
				ColorUtils.mulAlpha(ColorUtils.lerp(c1, 0xFFFFFFFF, 0.35f), open * 0.32f),
				ht
			);
			Render2D.roundedRect(context, bx, curY, bw, btnH, 7.0f, bg);
			if (ht > 0.05f) {
				Render2D.roundedOutline(context, bx, curY, bw, btnH, 7.0f, 0.8f, ColorUtils.mulAlpha(c1, ht * 0.65f * open));
			}
			int txtCol = ColorUtils.lerp(0xFFE2E8F0, 0xFFFFFFFF, ht);
			FontRenderer2D.drawCentered(context, Lang.tr(labels[i]), cx, curY + 8.0f, 0.88f, ColorUtils.mulAlpha(txtCol, open), FontRenderer2D.Weight.SEMIBOLD, false);
			curY += btnH + gap;
		}

		// Bottom Liquid Glass Utility Dock (Wallpaper switch, Vanilla Menu switch, Quit)
		float dockW = 248.0f;
		float dockH = 22.0f;
		float dockX = cx - dockW * 0.5f;
		float dockY = Math.min(this.height - 30.0f, cardY + cardH + 12.0f);
		Render2D.liquidPill(context, dockX, dockY, dockW, dockH, open * 0.85f, ColorUtils.withAlpha(c2, 35), 8.0f);

		float segW = dockW / 3.0f;
		boolean hovWall = isInside(mouseX, mouseY, dockX, dockY, segW, dockH);
		boolean hovVan = isInside(mouseX, mouseY, dockX + segW, dockY, segW, dockH);
		boolean hovQuit = isInside(mouseX, mouseY, dockX + segW * 2.0f, dockY, segW, dockH);

		FontRenderer2D.drawCentered(context, Lang.t("Обои", "Wallpaper"), dockX + segW * 0.5f, dockY + 7.0f, 0.74f, hovWall ? c2 : theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
		FontRenderer2D.drawCentered(context, "Vanilla", dockX + segW * 1.5f, dockY + 7.0f, 0.74f, hovVan ? c1 : theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
		FontRenderer2D.drawCentered(context, Lang.t("Выйти", "Quit"), dockX + segW * 2.5f, dockY + 7.0f, 0.74f, hovQuit ? 0xFFF43F5E : theme.getTextMuted(), FontRenderer2D.Weight.SEMIBOLD, false);

		// Top-right RU / EN switcher pill
		float langW = 30.0f;
		float langH = 18.0f;
		float langX = this.width - langW - 12.0f;
		float langY = 12.0f;
		boolean hovLang = isInside(mouseX, mouseY, langX, langY, langW, langH);
		Render2D.liquidPill(context, langX, langY, langW, langH, open * 0.85f,
			hovLang ? ColorUtils.withAlpha(c1, 80) : ColorUtils.withAlpha(0xFF0D111A, 150), 6.0f);
		FontRenderer2D.drawCentered(context, Lang.get().code, langX + langW * 0.5f, langY + 5.5f, 0.76f,
			ColorUtils.mulAlpha(hovLang ? 0xFFFFFFFF : theme.getTextPrimary(), open), FontRenderer2D.Weight.BOLD, false);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0 || this.client == null) return super.mouseClicked(click, doubled);
		double mx = click.x();
		double my = click.y();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		float cx = this.width * 0.5f;
		float dateY = Math.max(18.0f, this.height * 0.08f);
		float clockY = dateY + 34.0f;

		float cardW = Math.min(248.0f, this.width - 32.0f);
		float headerH = 30.0f;
		float btnH = 25.0f;
		float gap = 7.0f;
		float panelPad = 12.0f;
		float cardH = headerH + panelPad + 4 * btnH + 3 * gap + panelPad;
		float cardX = cx - cardW * 0.5f;
		float cardY = Math.max(clockY + 46.0f, (this.height - cardH) * 0.57f);

		float curY = cardY + headerH + 6.0f;
		float bx = cardX + panelPad;
		float bw = cardW - panelPad * 2;
		for (int i = 0; i < 4; i++) {
			if (isInside(mx, my, bx, curY, bw, btnH)) {
				switch (i) {
					case 0 -> this.client.setScreen(new SelectWorldScreen(this));
					case 1 -> this.client.setScreen(new MultiplayerScreen(this));
					case 2 -> this.client.setScreen(new ClickGuiScreen());
					case 3 -> this.client.setScreen(new OptionsScreen(this, this.client.options));
				}
				return true;
			}
			curY += btnH + gap;
		}

		float dockW = 248.0f;
		float dockH = 22.0f;
		float dockX = cx - dockW * 0.5f;
		float dockY = Math.min(this.height - 30.0f, cardY + cardH + 12.0f);
		float segW = dockW / 3.0f;

		if (isInside(mx, my, dockX, dockY, segW, dockH)) {
			int next = (theme.getWallpaperPreset() + 1) % 4;
			theme.setWallpaperPreset(next);
			ClickGuiModule gui = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
			if (gui != null) {
				gui.wallpaperPreset.setValue(WALLPAPER_NAMES[next]);
				PupsVisuals.get().getConfigManager().save(PupsVisuals.get().getActiveProfile());
			}
			return true;
		}
		if (isInside(mx, my, dockX + segW, dockY, segW, dockH)) {
			bypassOnce = true;
			this.client.setScreen(new TitleScreen(false));
			return true;
		}
		if (isInside(mx, my, dockX + segW * 2.0f, dockY, segW, dockH)) {
			this.client.scheduleStop();
			return true;
		}
		if (isInside(mx, my, this.width - 42.0f, 12.0f, 30.0f, 18.0f)) {
			Lang.toggle();
			return true;
		}

		return super.mouseClicked(click, doubled);
	}

	private static boolean isInside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
