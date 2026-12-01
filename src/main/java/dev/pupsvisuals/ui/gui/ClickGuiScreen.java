package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.config.ConfigManager;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.player.CosmeticsModule;
import dev.pupsvisuals.module.impl.theme.ClickGuiModule;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.module.setting.Setting;
import dev.pupsvisuals.module.setting.StringSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudEditorScreen;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.KeyNames;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.color.ThemePreset;
import dev.pupsvisuals.util.i18n.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class ClickGuiScreen extends Screen {
	private enum DockPage {
		MODULES,
		THEMES,
		CONFIGS,
		UTILITIES
	}

	private record RectHit(float x, float y, float w, float h) {
		boolean contains(double mx, double my) {
			return mx >= x && mx <= x + w && my >= y && my <= y + h;
		}
	}

	private record CategoryTabHit(Category category, RectHit rect) {}

	private record ModuleCardHit(Module module, RectHit card, RectHit dots, RectHit toggle) {}

	private record SettingHit(Setting<?> setting, float x, float y, float w, float h) {}

	private record ActionHit(String id, RectHit rect, Runnable action) {}

	private Category selectedCategory = Category.HUD;
	private DockPage activePage = DockPage.MODULES;
	private Module editingModule = null;

	private float winX, winY, winW, winH;
	private float bodyX, bodyY, bodyW, bodyH;

	private final Animation openAnim = new Animation(0.0, 16.0);
	private float listScroll = 0.0f;
	private float maxListScroll = 0.0f;
	private float settingsScroll = 0.0f;
	private float maxSettingsScroll = 0.0f;
	private float subpageScroll = 0.0f;
	private float maxSubpageScroll = 0.0f;

	private boolean searchOpen = false;
	private boolean searchFocused = false;
	private String searchQuery = "";

	private Module bindingModule = null;
	private BindSetting bindingSetting = null;
	private NumberSetting draggingSlider = null;
	private float sliderTrackX = 0.0f;
	private float sliderTrackW = 1.0f;

	private StringSetting editingString = null;
	private ColorSetting expandedColor = null;
	private int colorDragChannel = 0; // 1 = sv box, 2 = hue strip, 3 = alpha strip
	private float svBoxX, svBoxY, svBoxW, svBoxH;
	private float hueBarX, hueBarW, alphaBarX, alphaBarW;

	private boolean configInputFocused = false;
	private String configNameInput = "";
	private List<ConfigManager.ProfileMeta> cachedProfiles = new ArrayList<>();

	private final List<CategoryTabHit> categoryHits = new ArrayList<>();
	private final List<ModuleCardHit> moduleHits = new ArrayList<>();
	private final List<SettingHit> settingHits = new ArrayList<>();
	private final List<ActionHit> actionHits = new ArrayList<>();

	private RectHit searchBtnHit = new RectHit(0, 0, 0, 0);
	private RectHit searchFieldHit = new RectHit(0, 0, 0, 0);
	private RectHit langBtnHit = new RectHit(0, 0, 0, 0);
	private RectHit gearBtnHit = new RectHit(0, 0, 0, 0);
	private RectHit avatarHit = new RectHit(0, 0, 0, 0);
	private RectHit backBtnHit = new RectHit(0, 0, 0, 0);
	private RectHit detailBindHit = new RectHit(0, 0, 0, 0);
	private RectHit detailToggleHit = new RectHit(0, 0, 0, 0);
	private RectHit configInputHit = new RectHit(0, 0, 0, 0);
	private final RectHit[] dockHits = new RectHit[5];

	private String hoverTooltip = null;

	public ClickGuiScreen() {
		super(Text.literal("PupsVisuals"));
		openAnim.setTarget(1.0);
		CosmeticsModule cosmetics = PupsVisuals.get().getModuleManager().get(CosmeticsModule.class);
		if (cosmetics != null) {
			cosmetics.refreshCapes();
		}
		refreshProfiles();
	}

	public void selectCategory(Category cat) {
		if (cat == null) return;
		this.selectedCategory = cat;
		this.activePage = DockPage.MODULES;
		this.editingModule = null;
		this.expandedColor = null;
		this.listScroll = 0.0f;
	}

	private void refreshProfiles() {
		cachedProfiles = PupsVisuals.get().getConfigManager().listProfileMeta();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
		// Rendered directly in render() to avoid 1.21.11 single-blur-per-frame conflicts
	}

	@Override
	public void close() {
		PupsVisuals.get().getConfigManager().save(PupsVisuals.get().getActiveProfile());
		super.close();
	}

	private void computeLayout() {
		winW = Math.min(556.0f, Math.max(430.0f, width - 36.0f));
		winH = Math.min(318.0f, Math.max(242.0f, height - 56.0f));
		winX = Math.round((width - winW) * 0.5f);
		winY = Math.round((height - winH) * 0.5f - 6.0f);

		bodyX = winX + 14.0f;
		bodyY = winY + 42.0f;
		bodyW = winW - 28.0f;
		bodyH = winH - 62.0f;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		computeLayout();
		categoryHits.clear();
		moduleHits.clear();
		settingHits.clear();
		actionHits.clear();
		hoverTooltip = null;

		float animP = Math.max(0.25f, (float) openAnim.update());
		ClickGuiModule guiMod = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
		boolean darkBlur = guiMod != null && guiMod.blurBackground.isEnabled();
		Render2D.roundedRect(ctx, 0, 0, width, height, 0.0f,
			ColorUtils.rgba(6, 7, 11, Math.round((darkBlur ? 165 : 108) * animP)));

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(16);
		float radius = Math.min(13.0f, Math.max(7.0f, theme.getCornerRadius() + 2.5f));

		float yOffset = (1.0f - animP) * 8.0f;
		if (yOffset != 0.0f) {
			winY += yOffset;
			bodyY += yOffset;
		}

		// Soft obsidian shadow + main panel
		Render2D.glow(ctx, winX - 2.0f, winY - 2.0f, winW + 4.0f, winH + 4.0f, radius + 2.0f, 12.0f,
			ColorUtils.rgba(0, 0, 0, 120));
		int winBg = ColorUtils.withAlpha(theme.getSurfaceDark(),
			Math.round(MathHelper.clamp(224.0f + theme.getPanelAlpha() * 24.0f, 200.0f, 248.0f) * animP));
		Render2D.roundedRect(ctx, winX, winY, winW, winH, radius, winBg);
		Render2D.roundedOutline(ctx, winX, winY, winW, winH, radius, 1.0f, 0x16FFFFFF);

		// Subtle top ambient sheen
		Render2D.roundedRect(ctx, winX + 1.0f, winY + 1.0f, winW - 2.0f, 38.0f, radius - 1.0f,
			ColorUtils.rgba(255, 255, 255, 4));
		Render2D.roundedRect(ctx, winX + 12.0f, winY + 38.0f, winW - 24.0f, 1.0f, 0.0f, 0x10FFFFFF);

		renderHeader(ctx, mouseX, mouseY, theme, c1);

		// Main scrollable viewport clipped inside panel
		int scL = Math.round(bodyX);
		int scT = Math.round(bodyY);
		int scR = Math.round(bodyX + bodyW);
		int scB = Math.round(bodyY + bodyH);
		ctx.enableScissor(scL, scT, scR, scB);

		switch (activePage) {
			case MODULES -> {
				if (editingModule == null) {
					renderModulesGrid(ctx, mouseX, mouseY, theme, c1);
				} else {
					renderModuleSettings(ctx, mouseX, mouseY, theme, c1, c2);
				}
			}
			case THEMES -> renderThemesPage(ctx, mouseX, mouseY, theme, c1, c2);
			case CONFIGS -> renderConfigsPage(ctx, mouseX, mouseY, theme, c1, c2);
			case UTILITIES -> renderUtilitiesPage(ctx, mouseX, mouseY, theme, c1, c2);
		}

		ctx.disableScissor();

		renderFloatingDock(ctx, mouseX, mouseY, theme, c1);

		if (hoverTooltip != null && !hoverTooltip.isEmpty()) {
			renderTooltip(ctx, mouseX, mouseY, hoverTooltip, theme);
		}
	}

	private void renderHeader(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1) {
		float hy = winY + 10.0f;

		// Left: clean glowing pulse logo icon
		Render2D.drawLogo(ctx, winX + 14.0f, hy + 0.5f, 17.0f, c1);

		// Horizontal Category Tabs (Visuals-like sleek inline text tabs)
		float tabX = winX + 41.0f;
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			Category cat = cats[i];
			String label = cat.title;
			float textW = FontRenderer2D.widthScaled(label, 0.82f, FontRenderer2D.Weight.SEMIBOLD);
			RectHit hit = new RectHit(tabX - 4.0f, winY + 7.0f, textW + 8.0f, 24.0f);
			categoryHits.add(new CategoryTabHit(cat, hit));

			boolean active = activePage == DockPage.MODULES && cat == selectedCategory && editingModule == null;
			boolean hovered = hit.contains(mouseX, mouseY);
			int textCol = active
				? theme.getTextPrimary()
				: (hovered ? 0xFFC2C6DA : 0xFF6B6F85);

			FontRenderer2D.drawScaled(ctx, label, tabX, hy + 5.0f, textCol, 0.82f,
				active ? FontRenderer2D.Weight.SEMIBOLD : FontRenderer2D.Weight.MEDIUM);

			if (active) {
				Render2D.roundedRect(ctx, tabX, winY + 37.0f, textW, 1.5f, 0.75f, c1);
			}

			tabX += textW + 13.0f;
			if (i < cats.length - 1) {
				Render2D.roundedRect(ctx, tabX - 7.0f, hy + 5.5f, 1.0f, 8.0f, 0.5f, 0x16FFFFFF);
			}
		}

		// Right controls: search | gear | avatar
		float rightEdge = winX + winW - 14.0f;
		float avSize = 18.0f;
		float avX = rightEdge - avSize;
		float avY = winY + 10.0f;
		avatarHit = new RectHit(avX - 2.0f, avY - 2.0f, avSize + 4.0f, avSize + 4.0f);

		Render2D.circle(ctx, avX + avSize * 0.5f, avY + avSize * 0.5f, avSize * 0.5f + 1.0f, 0xFF202230);
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null) {
			PlayerSkinDrawer.draw(ctx, mc.player.getSkin(), Math.round(avX + 1.0f), Math.round(avY + 1.0f), Math.round(avSize - 2.0f), 0xFFFFFFFF);
		} else {
			Render2D.circle(ctx, avX + avSize * 0.5f, avY + avSize * 0.5f, 8.0f, ColorUtils.withAlpha(c1, 80));
			FontRenderer2D.drawCenteredScaled(ctx, "P", avX + avSize * 0.5f, avY + 4.5f, 0xFFFFFFFF, 0.72f, FontRenderer2D.Weight.BOLD);
		}
		// Subtle online green status dot
		Render2D.circle(ctx, avX + avSize - 1.5f, avY + avSize - 1.5f, 3.0f, 0xFF101016);
		Render2D.circle(ctx, avX + avSize - 1.5f, avY + avSize - 1.5f, 2.0f, 0xFF22C55E);

		if (avatarHit.contains(mouseX, mouseY) && mc.player != null) {
			hoverTooltip = mc.player.getName().getString() + " • " + Lang.t("Профиль: ", "Profile: ") + PupsVisuals.get().getActiveProfile();
		}

		// Vertical hairline divider before icons
		float divX = avX - 9.0f;
		Render2D.roundedRect(ctx, divX, hy + 4.0f, 1.0f, 10.0f, 0.5f, 0x16FFFFFF);

		// Gear button
		float gearX = divX - 24.0f;
		float gearY = winY + 9.0f;
		gearBtnHit = new RectHit(gearX, gearY, 20.0f, 20.0f);
		boolean gearHover = gearBtnHit.contains(mouseX, mouseY) || activePage == DockPage.UTILITIES;
		if (gearHover) {
			Render2D.roundedRect(ctx, gearX, gearY, 20.0f, 20.0f, 5.0f, 0x12FFFFFF);
		}
		drawGearIcon(ctx, gearX + 10.0f, gearY + 10.0f, 4.3f, gearHover ? 0xFFE6E8F2 : 0xFF7B7F95);

		// Search button
		float searchX = gearX - 24.0f;
		float searchY = winY + 9.0f;
		searchBtnHit = new RectHit(searchX, searchY, 20.0f, 20.0f);
		boolean sHover = searchBtnHit.contains(mouseX, mouseY) || searchOpen;
		if (sHover) {
			Render2D.roundedRect(ctx, searchX, searchY, 20.0f, 20.0f, 5.0f, 0x12FFFFFF);
		}
		drawSearchIcon(ctx, searchX + 9.0f, searchY + 9.0f, sHover ? 0xFFE6E8F2 : 0xFF7B7F95);

		// Language switcher pill (RU / EN)
		float langW = 24.0f;
		float langX = searchX - langW - 4.0f;
		float langY = winY + 10.0f;
		langBtnHit = new RectHit(langX, langY, langW, 18.0f);
		boolean langHover = langBtnHit.contains(mouseX, mouseY);
		Render2D.roundedRect(ctx, langX, langY, langW, 18.0f, 5.0f, langHover ? 0xFF232536 : 0xFF191B27);
		Render2D.roundedOutline(ctx, langX, langY, langW, 18.0f, 5.0f, 1.0f,
			langHover ? ColorUtils.withAlpha(c1, 145) : 0x18FFFFFF);
		FontRenderer2D.drawCenteredScaled(ctx, Lang.get().code, langX + langW * 0.5f, langY + 5.5f,
			langHover ? 0xFFFFFFFF : 0xFFC5C9DB, 0.68f, FontRenderer2D.Weight.BOLD);
		if (langHover) {
			hoverTooltip = Lang.t("Переключить язык (RU / EN)", "Switch language (RU / EN)");
		}

		// Expandable inline search field (only drawn cleanly when open or non-empty)
		if (searchOpen || !searchQuery.isEmpty()) {
			float maxFieldW = Math.max(54.0f, langX - (tabX + 4.0f));
			float fieldW = Math.min(106.0f, maxFieldW);
			if (fieldW >= 54.0f) {
				float fx = langX - fieldW - 5.0f;
				float fy = winY + 9.5f;
				searchFieldHit = new RectHit(fx, fy, fieldW, 19.0f);
				Render2D.roundedRect(ctx, fx, fy, fieldW, 19.0f, 5.5f, 0xFF171823);
				Render2D.roundedOutline(ctx, fx, fy, fieldW, 19.0f, 5.5f, 1.0f,
					searchFocused ? ColorUtils.withAlpha(c1, 165) : 0x20FFFFFF);

				String show = searchQuery.isEmpty()
					? (searchFocused ? "|" : Lang.t("Поиск...", "Search..."))
					: searchQuery + (searchFocused && blink() ? "|" : "");
				int col = searchQuery.isEmpty() && !searchFocused ? 0xFF6B6F85 : theme.getTextPrimary();
				FontRenderer2D.drawScaled(ctx, trimText(show, fieldW - 10.0f, 0.74f), fx + 6.0f, fy + 6.0f,
					col, 0.74f, FontRenderer2D.Weight.MEDIUM);
			} else {
				searchFieldHit = new RectHit(0, 0, 0, 0);
			}
		} else {
			searchFieldHit = new RectHit(0, 0, 0, 0);
		}
	}

	private void renderModulesGrid(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1) {
		List<Module> modules = getFilteredModules();
		if (modules.isEmpty()) {
			FontRenderer2D.drawCenteredScaled(ctx,
				searchQuery.isEmpty() ? Lang.t("Нет модулей", "No modules") : Lang.t("Ничего не найдено", "Nothing found"),
				bodyX + bodyW * 0.5f, bodyY + bodyH * 0.42f, 0xFF6E7287, 0.85f, FontRenderer2D.Weight.MEDIUM);
			maxListScroll = 0.0f;
			return;
		}

		float colGap = 10.0f;
		float rowGap = 6.0f;
		float colW = (bodyW - colGap) * 0.5f;
		float cardH = 29.0f;

		int rows = (modules.size() + 1) / 2;
		float totalH = rows * cardH + Math.max(0, rows - 1) * rowGap + 4.0f;
		maxListScroll = Math.max(0.0f, totalH - bodyH);
		listScroll = MathHelper.clamp(listScroll, 0.0f, maxListScroll);

		boolean mouseInViewport = mouseX >= bodyX && mouseX <= bodyX + bodyW && mouseY >= bodyY && mouseY <= bodyY + bodyH;

		for (int i = 0; i < modules.size(); i++) {
			Module m = modules.get(i);
			int col = i & 1;
			int row = i >> 1;

			float cx = bodyX + col * (colW + colGap);
			float cy = bodyY + row * (cardH + rowGap) - listScroll;

			if (cy + cardH < bodyY - 2.0f || cy > bodyY + bodyH + 2.0f) {
				continue;
			}

			RectHit cardHit = new RectHit(cx, cy, colW, cardH);
			RectHit dotsHit = new RectHit(cx + colW - 55.0f, cy + 2.0f, 18.0f, cardH - 4.0f);
			float tw = 24.0f;
			float th = 12.5f;
			float tx = cx + colW - tw - 10.0f;
			float ty = cy + (cardH - th) * 0.5f;
			RectHit toggleHit = new RectHit(tx - 3.0f, cy + 2.0f, tw + 6.0f, cardH - 4.0f);

			moduleHits.add(new ModuleCardHit(m, cardHit, dotsHit, toggleHit));

			boolean hovered = mouseInViewport && cardHit.contains(mouseX, mouseY);
			boolean dotsHover = mouseInViewport && dotsHit.contains(mouseX, mouseY);
			float anim = m.updateToggleProgress();

			int offBg = hovered ? ColorUtils.rgba(27, 28, 39, 215) : ColorUtils.withAlpha(theme.getSurfaceCard(), 185);
			int onBg = ColorUtils.lerp(offBg, ColorUtils.withAlpha(c1, 245), hovered ? 0.08f : 0.05f);
			int bg = ColorUtils.lerp(offBg, onBg, anim);

			int border = ColorUtils.lerp(
				hovered ? 0x18FFFFFF : 0x0DFFFFFF,
				ColorUtils.withAlpha(c1, 90),
				anim * 0.40f
			);

			float cardR = Math.min(8.0f, Math.max(5.0f, theme.getCornerRadius() - 0.5f));
			Render2D.roundedRect(ctx, cx, cy, colW, cardH, cardR, bg);
			Render2D.roundedOutline(ctx, cx, cy, colW, cardH, cardR, 1.0f, border);

			// Name / bind prompt
			String label = (bindingModule == m) ? Lang.t("Нажмите клавишу...", "Press key...") : m.getName();
			int labelCol = (bindingModule == m)
				? c1
				: ColorUtils.lerp(hovered ? 0xFF9EA2BA : 0xFF6B6F85, 0xFFF3F4F8, anim);
			float maxNameW = colW - 72.0f;
			FontRenderer2D.drawScaled(ctx, trimText(label, maxNameW, 0.82f), cx + 11.0f, cy + 10.0f,
				labelCol, 0.82f, FontRenderer2D.Weight.SEMIBOLD);

			// Bind chip next to title if bound
			if (bindingModule != m && m.getKeyCode() > 0) {
				float nameW = FontRenderer2D.widthScaled(trimText(label, maxNameW, 0.82f), 0.82f, FontRenderer2D.Weight.SEMIBOLD);
				String keyStr = KeyNames.getKeyName(m.getKeyCode());
				float kw = FontRenderer2D.widthScaled(keyStr, 0.60f, FontRenderer2D.Weight.BOLD) + 6.0f;
				if (nameW + kw + 14.0f < maxNameW) {
					float kx = cx + 11.0f + nameW + 6.0f;
					Render2D.roundedRect(ctx, kx, cy + 9.0f, kw, 11.0f, 3.0f, ColorUtils.withAlpha(c1, 36));
					FontRenderer2D.drawCenteredScaled(ctx, keyStr, kx + kw * 0.5f, cy + 11.2f,
						ColorUtils.brighten(c1, 0.4f), 0.60f, FontRenderer2D.Weight.BOLD);
				}
			}

			// ••• Three dots button
			int dotsCol = dotsHover
				? 0xFFFFFFFF
				: (anim > 0.35f ? 0xFFD0D3E2 : 0xFF56596C);
			float dcx = cx + colW - 46.0f;
			float dcy = cy + cardH * 0.5f;
			for (int d = -1; d <= 1; d++) {
				Render2D.circle(ctx, dcx + d * 3.6f, dcy, 1.05f, dotsCol);
			}

			// Compact pill switch
			drawSwitch(ctx, tx, ty, tw, th, anim, c1);

			if (hovered && dotsHover) {
				hoverTooltip = m.getSettings().isEmpty()
					? Lang.tr(m.getDescription()) + Lang.t(" (Настройка бинда)", " (Keybind settings)")
					: Lang.t("Настройки: ", "Settings: ") + m.getName();
			} else if (hovered && !m.getDescription().isEmpty()) {
				hoverTooltip = Lang.tr(m.getDescription());
			}
		}
	}

	private void renderModuleSettings(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		Module m = editingModule;
		if (m == null) return;

		// Top bar inside settings page
		backBtnHit = new RectHit(bodyX, bodyY, 64.0f, 22.0f);
		boolean backHover = backBtnHit.contains(mouseX, mouseY);
		Render2D.roundedRect(ctx, backBtnHit.x, backBtnHit.y, backBtnHit.w, backBtnHit.h, 6.0f,
			backHover ? 0xFF222434 : 0xFF191A26);
		Render2D.roundedOutline(ctx, backBtnHit.x, backBtnHit.y, backBtnHit.w, backBtnHit.h, 6.0f, 1.0f, 0x18FFFFFF);
		drawBackArrowIcon(ctx, backBtnHit.x + 12.0f, backBtnHit.y + 11.0f, backHover ? 0xFFFFFFFF : 0xFFB8BCD0);
		FontRenderer2D.drawScaled(ctx, Lang.t("Назад", "Back"), backBtnHit.x + 21.0f, backBtnHit.y + 6.5f,
			backHover ? 0xFFFFFFFF : 0xFFC5C9DB, 0.78f, FontRenderer2D.Weight.SEMIBOLD);

		FontRenderer2D.drawScaled(ctx, m.getName(), bodyX + 74.0f, bodyY + 3.0f,
			theme.getTextPrimary(), 0.90f, FontRenderer2D.Weight.BOLD);
		FontRenderer2D.drawScaled(ctx, trimText(Lang.tr(m.getDescription()), bodyW - 220.0f, 0.70f), bodyX + 74.0f, bodyY + 14.5f,
			0xFF7B7F95, 0.70f, FontRenderer2D.Weight.MEDIUM);

		// Right controls in settings header: bind button + enable switch
		float swW = 26.0f;
		float swH = 13.5f;
		float swX = bodyX + bodyW - swW - 2.0f;
		float swY = bodyY + 4.0f;
		detailToggleHit = new RectHit(swX - 2.0f, bodyY, swW + 4.0f, 22.0f);
		drawSwitch(ctx, swX, swY, swW, swH, m.updateToggleProgress(), c1);

		String bindLabel = (bindingModule == m) ? Lang.t("Клавиша...", "Key...") : ("Bind: " + KeyNames.getKeyName(m.getKeyCode()));
		float bW = Math.max(58.0f, FontRenderer2D.widthScaled(bindLabel, 0.70f, FontRenderer2D.Weight.SEMIBOLD) + 14.0f);
		float bX = swX - bW - 8.0f;
		detailBindHit = new RectHit(bX, bodyY + 1.0f, bW, 20.0f);
		boolean bindHover = detailBindHit.contains(mouseX, mouseY);
		Render2D.roundedRect(ctx, bX, bodyY + 1.0f, bW, 20.0f, 5.5f,
			bindingModule == m ? ColorUtils.withAlpha(c1, 65) : (bindHover ? 0xFF232536 : 0xFF191A26));
		Render2D.roundedOutline(ctx, bX, bodyY + 1.0f, bW, 20.0f, 5.5f, 1.0f,
			bindingModule == m ? c1 : 0x18FFFFFF);
		FontRenderer2D.drawCenteredScaled(ctx, bindLabel, bX + bW * 0.5f, bodyY + 7.0f,
			bindingModule == m ? 0xFFFFFFFF : 0xFFBCC0D4, 0.70f, FontRenderer2D.Weight.SEMIBOLD);

		// Visible settings
		List<Setting<?>> visible = new ArrayList<>();
		for (Setting<?> s : m.getSettings()) {
			if (s.isVisible()) visible.add(s);
		}

		float listTop = bodyY + 29.0f;
		float listAvailH = Math.max(20.0f, bodyH - 29.0f);

		if (visible.isEmpty()) {
			FontRenderer2D.drawCenteredScaled(ctx, Lang.t("У этого модуля нет дополнительных настроек", "This module has no additional settings"),
				bodyX + bodyW * 0.5f, listTop + listAvailH * 0.4f, 0xFF6B6F85, 0.80f, FontRenderer2D.Weight.MEDIUM);
			maxSettingsScroll = 0.0f;
			return;
		}

		float totalH = 0.0f;
		for (Setting<?> s : visible) {
			totalH += settingHeight(s) + 5.0f;
		}
		maxSettingsScroll = Math.max(0.0f, totalH - listAvailH);
		settingsScroll = MathHelper.clamp(settingsScroll, 0.0f, maxSettingsScroll);

		// Sub-scissor below header row so settings don't overlap "Back" bar
		ctx.enableScissor(Math.round(bodyX), Math.round(listTop), Math.round(bodyX + bodyW), Math.round(bodyY + bodyH));
		float curY = listTop - settingsScroll;
		for (Setting<?> s : visible) {
			float sh = settingHeight(s);
			if (curY + sh >= listTop - 2.0f && curY <= bodyY + bodyH + 2.0f) {
				settingHits.add(new SettingHit(s, bodyX, curY, bodyW, sh));
				renderSettingRow(ctx, s, bodyX, curY, bodyW, sh, mouseX, mouseY, theme, c1, c2);
			}
			curY += sh + 5.0f;
		}
		ctx.disableScissor();
	}

	private float settingHeight(Setting<?> s) {
		if (s instanceof NumberSetting) return 36.0f;
		if (s instanceof ColorSetting cs && cs == expandedColor) return 96.0f;
		return 28.0f;
	}

	private void renderSettingRow(
		DrawContext ctx, Setting<?> s, float x, float y, float w, float h,
		int mouseX, int mouseY, ThemeManager theme, int c1, int c2
	) {
		boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
		Render2D.roundedRect(ctx, x, y, w, h, 6.5f, hovered ? 0xFF1D1E2B : 0xFF171822);
		Render2D.roundedOutline(ctx, x, y, w, h, 6.5f, 1.0f, hovered ? 0x1AFFFFFF : 0x0FFFFFFF);

		if (hovered && !s.getDescription().isEmpty()) {
			hoverTooltip = Lang.tr(s.getDescription());
		}

		if (s instanceof BooleanSetting bs) {
			FontRenderer2D.drawScaled(ctx, Lang.tr(s.getName()), x + 10.0f, y + 9.5f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
			drawSwitch(ctx, x + w - 34.0f, y + 8.0f, 24.0f, 12.0f, bs.getAnimationProgress(), c1);
		} else if (s instanceof NumberSetting ns) {
			FontRenderer2D.drawScaled(ctx, Lang.tr(s.getName()), x + 10.0f, y + 6.5f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
			String val = ns.format();
			float vw = FontRenderer2D.widthScaled(val, 0.74f, FontRenderer2D.Weight.BOLD) + 10.0f;
			Render2D.roundedRect(ctx, x + w - vw - 9.0f, y + 4.5f, vw, 13.0f, 4.0f, ColorUtils.withAlpha(c1, 34));
			FontRenderer2D.drawCenteredScaled(ctx, val, x + w - vw * 0.5f - 9.0f, y + 6.8f,
				ColorUtils.brighten(c1, 0.35f), 0.72f, FontRenderer2D.Weight.BOLD);

			float tx = x + 10.0f;
			float ty = y + 24.5f;
			float tw = w - 20.0f;
			Render2D.roundedRect(ctx, tx, ty, tw, 3.0f, 1.5f, 0xFF272938);
			float norm = (float) ns.getNormalized();
			float fillW = Math.max(3.0f, tw * norm);
			Render2D.roundedRectHorizontal(ctx, tx, ty, fillW, 3.0f, 1.5f, c1, c2);
			Render2D.circle(ctx, tx + tw * norm, ty + 1.5f, 4.3f, 0xFFFFFFFF);
		} else if (s instanceof ModeSetting ms) {
			FontRenderer2D.drawScaled(ctx, Lang.tr(s.getName()), x + 10.0f, y + 9.5f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
			String modeStr = Lang.tr(ms.getValue());
			float pillW = Math.min(180.0f, Math.max(78.0f, FontRenderer2D.widthScaled(modeStr, 0.74f, FontRenderer2D.Weight.SEMIBOLD) + 28.0f));
			float px = x + w - pillW - 9.0f;
			float py = y + 5.0f;
			Render2D.roundedRect(ctx, px, py, pillW, 18.0f, 5.0f, 0xFF212332);
			Render2D.roundedOutline(ctx, px, py, pillW, 18.0f, 5.0f, 1.0f, 0x18FFFFFF);
			FontRenderer2D.drawScaled(ctx, "<", px + 5.5f, py + 5.0f, 0xFF6F748D, 0.74f, FontRenderer2D.Weight.BOLD);
			FontRenderer2D.drawCenteredScaled(ctx, trimText(modeStr, pillW - 22.0f, 0.74f), px + pillW * 0.5f, py + 5.0f,
				ColorUtils.brighten(c1, 0.35f), 0.74f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawScaled(ctx, ">", px + pillW - 10.5f, py + 5.0f, 0xFF6F748D, 0.74f, FontRenderer2D.Weight.BOLD);
		} else if (s instanceof StringSetting ss) {
			FontRenderer2D.drawScaled(ctx, Lang.tr(s.getName()), x + 10.0f, y + 9.5f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
			float boxW = Math.min(190.0f, w * 0.46f);
			float bx = x + w - boxW - 9.0f;
			float by = y + 5.0f;
			boolean focused = editingString == ss;
			Render2D.roundedRect(ctx, bx, by, boxW, 18.0f, 5.0f, 0xFF11121A);
			Render2D.roundedOutline(ctx, bx, by, boxW, 18.0f, 5.0f, 1.0f, focused ? c1 : 0x1CFFFFFF);
			String disp = ss.getValue().isEmpty()
				? (focused ? "|" : Lang.tr(ss.getPlaceholder()))
				: ss.getValue() + (focused && blink() ? "|" : "");
			int col = ss.getValue().isEmpty() && !focused ? 0xFF6B6F85 : theme.getTextPrimary();
			FontRenderer2D.drawScaled(ctx, trimText(disp, boxW - 10.0f, 0.72f), bx + 6.0f, by + 5.2f,
				col, 0.72f, FontRenderer2D.Weight.MEDIUM);
		} else if (s instanceof BindSetting bs) {
			FontRenderer2D.drawScaled(ctx, Lang.tr(s.getName()), x + 10.0f, y + 9.5f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
			boolean listening = bindingSetting == bs;
			String txt = listening ? Lang.t("Клавиша...", "Key...") : KeyNames.getKeyName(bs.getKey());
			float bw = Math.max(58.0f, FontRenderer2D.widthScaled(txt, 0.72f, FontRenderer2D.Weight.SEMIBOLD) + 14.0f);
			float bx = x + w - bw - 9.0f;
			Render2D.roundedRect(ctx, bx, y + 5.0f, bw, 18.0f, 5.0f, listening ? ColorUtils.withAlpha(c1, 65) : 0xFF212332);
			Render2D.roundedOutline(ctx, bx, y + 5.0f, bw, 18.0f, 5.0f, 1.0f, listening ? c1 : 0x18FFFFFF);
			FontRenderer2D.drawCenteredScaled(ctx, txt, bx + bw * 0.5f, y + 10.0f,
				listening ? 0xFFFFFFFF : 0xFFC5C9DB, 0.72f, FontRenderer2D.Weight.SEMIBOLD);
		} else if (s instanceof ColorSetting cs) {
			FontRenderer2D.drawScaled(ctx, Lang.tr(s.getName()), x + 10.0f, y + 9.5f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
			int eff = cs.getEffectiveColor();
			String hex = String.format(Locale.US, "#%06X", eff & 0x00FFFFFF);
			FontRenderer2D.drawScaled(ctx, hex, x + w - 82.0f, y + 9.5f, 0xFF8B90A6, 0.72f, FontRenderer2D.Weight.MEDIUM);
			Render2D.roundedRect(ctx, x + w - 34.0f, y + 6.5f, 24.0f, 15.0f, 4.5f, ColorUtils.withAlpha(eff, 255));
			Render2D.roundedOutline(ctx, x + w - 34.0f, y + 6.5f, 24.0f, 15.0f, 4.5f, 1.0f, 0x35FFFFFF);

			if (cs == expandedColor) {
				renderInlineColorPicker(ctx, cs, x + 10.0f, y + 29.0f, w - 20.0f, c1);
			}
		}
	}

	private void renderInlineColorPicker(DrawContext ctx, ColorSetting cs, float px, float py, float pw, int accent) {
		float[] hsb = Color.RGBtoHSB(ColorUtils.red(cs.getValue()), ColorUtils.green(cs.getValue()), ColorUtils.blue(cs.getValue()), null);
		int huePure = ColorUtils.hsbToRgb(hsb[0], 1.0f, 1.0f, 255);

		svBoxX = px;
		svBoxY = py;
		svBoxW = pw - 96.0f;
		svBoxH = 44.0f;
		Render2D.roundedRectGradient(ctx, svBoxX, svBoxY, svBoxW, svBoxH, 4.0f, 0xFFFFFFFF, huePure, 0xFF000000, 0xFF000000);
		Render2D.roundedOutline(ctx, svBoxX, svBoxY, svBoxW, svBoxH, 4.0f, 1.0f, 0x22FFFFFF);

		float dotX = svBoxX + hsb[1] * svBoxW;
		float dotY = svBoxY + (1.0f - hsb[2]) * svBoxH;
		Render2D.circle(ctx, dotX, dotY, 3.6f, 0xFFFFFFFF);
		Render2D.circle(ctx, dotX, dotY, 2.2f, ColorUtils.withAlpha(cs.getValue(), 255));

		// Right column inside picker: Rainbow button
		float rbx = svBoxX + svBoxW + 8.0f;
		float rbw = pw - svBoxW - 8.0f;
		Render2D.roundedRect(ctx, rbx, py, rbw, 20.0f, 5.0f, cs.isRainbow() ? ColorUtils.withAlpha(accent, 65) : 0xFF212332);
		Render2D.roundedOutline(ctx, rbx, py, rbw, 20.0f, 5.0f, 1.0f, cs.isRainbow() ? accent : 0x18FFFFFF);
		FontRenderer2D.drawCenteredScaled(ctx, cs.isRainbow() ? Lang.t("Радуга: ВКЛ", "Rainbow: ON") : Lang.t("Радуга", "Rainbow"), rbx + rbw * 0.5f, py + 6.0f,
			cs.isRainbow() ? 0xFFFFFFFF : 0xFFB0B4C8, 0.70f, FontRenderer2D.Weight.SEMIBOLD);

		// Hue bar
		hueBarX = px;
		hueBarW = pw;
		float hy = py + 48.0f;
		int segs = 12;
		float segW = pw / segs;
		for (int i = 0; i < segs; i++) {
			int colA = ColorUtils.hsbToRgb(i / (float) segs, 1.0f, 1.0f, 255);
			int colB = ColorUtils.hsbToRgb((i + 1) / (float) segs, 1.0f, 1.0f, 255);
			Render2D.roundedRectHorizontal(ctx, px + i * segW, hy, segW + 0.6f, 6.0f, i == 0 || i == segs - 1 ? 2.5f : 0.0f, colA, colB);
		}
		Render2D.circle(ctx, px + hsb[0] * pw, hy + 3.0f, 3.6f, 0xFFFFFFFF);

		// Alpha bar
		alphaBarX = px;
		alphaBarW = pw;
		float ay = py + 58.0f;
		Render2D.roundedRectHorizontal(ctx, px, ay, pw, 6.0f, 3.0f, 0x331E202C, ColorUtils.withAlpha(cs.getValue(), 255));
		Render2D.circle(ctx, px + ColorUtils.alphaF(cs.getValue()) * pw, ay + 3.0f, 3.6f, 0xFFFFFFFF);
	}

	private void renderThemesPage(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		ClickGuiModule gui = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);

		float totalH = 194.0f + 98.0f;
		maxSubpageScroll = Math.max(0.0f, totalH - bodyH);
		subpageScroll = MathHelper.clamp(subpageScroll, 0.0f, maxSubpageScroll);
		float y = bodyY - subpageScroll;

		// Quick Profiles row
		FontRenderer2D.drawScaled(ctx, Lang.t("Быстрые профили", "Quick Profiles"), bodyX, y + 2.0f, 0xFF8C90A6, 0.76f, FontRenderer2D.Weight.SEMIBOLD);
		y += 14.0f;
		String[][] profiles = {
			{"dark", "Dark Clean"},
			{"pvp", "PvP Mode"},
			{"chill", "Chill Vibe"},
			{"default", "Default"}
		};
		float pGap = 6.0f;
		float pW = (bodyW - pGap * (profiles.length - 1)) / profiles.length;
		for (int i = 0; i < profiles.length; i++) {
			String id = profiles[i][0];
			String title = profiles[i][1];
			float px = bodyX + i * (pW + pGap);
			RectHit hit = new RectHit(px, y, pW, 22.0f);
			boolean active = id.equalsIgnoreCase(PupsVisuals.get().getActiveProfile());
			boolean hov = hit.contains(mouseX, mouseY);
			Render2D.roundedRect(ctx, px, y, pW, 22.0f, 6.0f,
				active ? ColorUtils.withAlpha(c1, 48) : (hov ? 0xFF212230 : 0xFF171823));
			Render2D.roundedOutline(ctx, px, y, pW, 22.0f, 6.0f, 1.0f, active ? c1 : 0x16FFFFFF);
			FontRenderer2D.drawCenteredScaled(ctx, title, px + pW * 0.5f, y + 7.0f,
				active ? 0xFFFFFFFF : 0xFFC5C9DB, 0.74f, FontRenderer2D.Weight.SEMIBOLD);
			actionHits.add(new ActionHit("prof_" + id, hit, () -> {
				PupsVisuals.get().switchProfile(id);
				refreshProfiles();
			}));
		}

		// Color Presets grid (3 columns)
		y += 31.0f;
		FontRenderer2D.drawScaled(ctx, Lang.t("Палитры оформления", "Color Palettes"), bodyX, y, 0xFF8C90A6, 0.76f, FontRenderer2D.Weight.SEMIBOLD);
		y += 12.0f;

		ThemePreset[] presets = ThemePreset.values();
		float tGap = 6.0f;
		float tW = (bodyW - tGap * 2.0f) / 3.0f;
		float tH = 24.0f;
		for (int i = 0; i < presets.length; i++) {
			ThemePreset p = presets[i];
			int col = i % 3;
			int row = i / 3;
			float tx = bodyX + col * (tW + tGap);
			float ty = y + row * (tH + 5.0f);
			RectHit hit = new RectHit(tx, ty, tW, tH);
			boolean active = theme.getPreset() == p && !theme.isUseCustomAccent();
			boolean hov = hit.contains(mouseX, mouseY);
			Render2D.roundedRect(ctx, tx, ty, tW, tH, 6.0f, active ? 0xFF212333 : (hov ? 0xFF1D1E2B : 0xFF171822));
			Render2D.roundedOutline(ctx, tx, ty, tW, tH, 6.0f, 1.0f, active ? c1 : 0x12FFFFFF);
			Render2D.circle(ctx, tx + 11.0f, ty + tH * 0.5f, 4.5f, p.primary);
			Render2D.circle(ctx, tx + 18.0f, ty + tH * 0.5f, 3.6f, p.secondary);
			FontRenderer2D.drawScaled(ctx, trimText(p.displayName, tW - 30.0f, 0.72f), tx + 26.0f, ty + 8.0f,
				active ? 0xFFFFFFFF : 0xFFB8BCD0, 0.72f, FontRenderer2D.Weight.SEMIBOLD);

			actionHits.add(new ActionHit("preset_" + p.name(), hit, () -> {
				if (gui != null) {
					gui.themePreset.setValue(p.displayName);
					gui.customColors.setValue(false);
					gui.syncThemeToManager();
				} else {
					theme.setPreset(p);
				}
			}));
		}

		int presetRows = (presets.length + 2) / 3;
		y += presetRows * (tH + 5.0f) + 6.0f;

		// HUD Style pills
		FontRenderer2D.drawScaled(ctx, Lang.t("Стиль HUD виджетов", "HUD Widget Style"), bodyX, y, 0xFF8C90A6, 0.76f, FontRenderer2D.Weight.SEMIBOLD);
		y += 12.0f;
		ThemeManager.HudStyle[] styles = ThemeManager.HudStyle.values();
		float sW = (bodyW - tGap * (styles.length - 1)) / styles.length;
		for (int i = 0; i < styles.length; i++) {
			ThemeManager.HudStyle st = styles[i];
			float sx = bodyX + i * (sW + tGap);
			RectHit hit = new RectHit(sx, y, sW, 21.0f);
			boolean active = theme.getHudStyle() == st;
			Render2D.roundedRect(ctx, sx, y, sW, 21.0f, 5.5f, active ? ColorUtils.withAlpha(c1, 46) : 0xFF171822);
			Render2D.roundedOutline(ctx, sx, y, sW, 21.0f, 5.5f, 1.0f, active ? c1 : 0x14FFFFFF);
			FontRenderer2D.drawCenteredScaled(ctx, trimText(st.displayName, sW - 6.0f, 0.70f), sx + sW * 0.5f, y + 6.5f,
				active ? 0xFFFFFFFF : 0xFFB8BCD0, 0.70f, FontRenderer2D.Weight.SEMIBOLD);
			actionHits.add(new ActionHit("hudstyle_" + st.name(), hit, () -> {
				if (gui != null) {
					gui.hudStyle.setValue(st.displayName);
					gui.syncThemeToManager();
				} else {
					theme.setHudStyle(st);
				}
			}));
		}

		// Quick Sliders from ClickGuiModule
		if (gui != null) {
			y += 28.0f;
			Setting<?>[] quickSettings = { gui.panelAlpha, gui.cornerRadius, gui.fontStyle, gui.fontScale };
			for (Setting<?> s : quickSettings) {
				float sh = settingHeight(s);
				settingHits.add(new SettingHit(s, bodyX, y, bodyW, sh));
				renderSettingRow(ctx, s, bodyX, y, bodyW, sh, mouseX, mouseY, theme, c1, c2);
				y += sh + 5.0f;
			}
			maxSubpageScroll = Math.max(0.0f, (y + subpageScroll - bodyY) - bodyH + 4.0f);
		}
	}

	private void renderConfigsPage(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		ConfigManager cfg = PupsVisuals.get().getConfigManager();
		String activeName = PupsVisuals.get().getActiveProfile();

		// Top bar: create input + create + import clipboard + folder
		float rY = bodyY;
		float inputW = bodyW - 214.0f;
		configInputHit = new RectHit(bodyX, rY, inputW, 22.0f);
		Render2D.roundedRect(ctx, configInputHit.x, configInputHit.y, configInputHit.w, 22.0f, 6.0f, 0xFF171823);
		Render2D.roundedOutline(ctx, configInputHit.x, configInputHit.y, configInputHit.w, 22.0f, 6.0f, 1.0f,
			configInputFocused ? c1 : 0x1AFFFFFF);
		String inp = configNameInput.isEmpty()
			? (configInputFocused ? "|" : Lang.t("Имя профиля...", "Profile name..."))
			: configNameInput + (configInputFocused && blink() ? "|" : "");
		FontRenderer2D.drawScaled(ctx, trimText(inp, inputW - 12.0f, 0.74f), bodyX + 8.0f, rY + 7.0f,
			configNameInput.isEmpty() && !configInputFocused ? 0xFF6B6F85 : theme.getTextPrimary(), 0.74f, FontRenderer2D.Weight.MEDIUM);

		float bx = bodyX + inputW + 6.0f;
		bx = addButton(ctx, mouseX, mouseY, bx, rY, 64.0f, 22.0f, Lang.t("+ Создать", "+ Create"), true, c1, () -> {
			String name = configNameInput.isBlank() ? ("custom_" + (cachedProfiles.size() + 1)) : ConfigManager.sanitize(configNameInput);
			PupsVisuals.get().switchProfile(name);
			cfg.save(name);
			configNameInput = "";
			refreshProfiles();
			PupsVisuals.get().getNotificationManager().push(Lang.t("Конфиги", "Configs"), Lang.t("Создан профиль ", "Created profile ") + name, NotificationManager.Type.SUCCESS, 1800L);
		});
		bx = addButton(ctx, mouseX, mouseY, bx + 5.0f, rY, 72.0f, 22.0f, Lang.t("Вставить", "Paste"), false, c1, () -> {
			String clip = MinecraftClient.getInstance().keyboard.getClipboard();
			String name = configNameInput.isBlank() ? ("import_" + (cachedProfiles.size() + 1)) : configNameInput;
			String imported = cfg.importShareCode(name, clip);
			if (imported != null) {
				PupsVisuals.get().switchProfile(imported);
				configNameInput = "";
				refreshProfiles();
				PupsVisuals.get().getNotificationManager().push(Lang.t("Конфиги", "Configs"), Lang.t("Импортирован ", "Imported ") + imported, NotificationManager.Type.SUCCESS, 2000L);
			} else {
				PupsVisuals.get().getNotificationManager().push(Lang.t("Конфиги", "Configs"), Lang.t("Буфер не содержит PUPSCFG код", "Clipboard has no PUPSCFG code"), NotificationManager.Type.DISABLE, 2000L);
			}
		});
		addButton(ctx, mouseX, mouseY, bx + 5.0f, rY, 62.0f, 22.0f, Lang.t("Папка", "Folder"), false, c1, cfg::openFolder);

		float listTop = bodyY + 29.0f;
		float listAvailH = Math.max(20.0f, bodyH - 29.0f);
		float rowH = 30.0f;
		float totalH = cachedProfiles.size() * (rowH + 5.0f);
		maxSubpageScroll = Math.max(0.0f, totalH - listAvailH);
		subpageScroll = MathHelper.clamp(subpageScroll, 0.0f, maxSubpageScroll);

		ctx.enableScissor(Math.round(bodyX), Math.round(listTop), Math.round(bodyX + bodyW), Math.round(bodyY + bodyH));
		float cy = listTop - subpageScroll;
		for (ConfigManager.ProfileMeta meta : cachedProfiles) {
			if (cy + rowH >= listTop - 2.0f && cy <= bodyY + bodyH + 2.0f) {
				boolean isActive = meta.name().equalsIgnoreCase(activeName);
				Render2D.roundedRect(ctx, bodyX, cy, bodyW, rowH, 6.5f, isActive ? 0xFF1D1F2E : 0xFF171822);
				Render2D.roundedOutline(ctx, bodyX, cy, bodyW, rowH, 6.5f, 1.0f, isActive ? c1 : 0x10FFFFFF);

				FontRenderer2D.drawScaled(ctx, meta.name() + (isActive ? Lang.t("  • Активен", "  • Active") : ""), bodyX + 10.0f, cy + 5.5f,
					isActive ? 0xFFFFFFFF : 0xFFD4D7E6, 0.80f, FontRenderer2D.Weight.SEMIBOLD);
				FontRenderer2D.drawScaled(ctx, Lang.t("Включено модулей: ", "Enabled modules: ") + meta.enabledCount(), bodyX + 10.0f, cy + 17.5f,
					0xFF70748B, 0.68f, FontRenderer2D.Weight.MEDIUM);

				float btnX = bodyX + bodyW - 224.0f;
				float by = cy + 5.0f;
				btnX = addButton(ctx, mouseX, mouseY, btnX, by, 54.0f, 20.0f, Lang.t("Загрузить", "Load"), !isActive, c1, () -> {
					PupsVisuals.get().switchProfile(meta.name());
					refreshProfiles();
				});
				btnX = addButton(ctx, mouseX, mouseY, btnX + 4.0f, by, 56.0f, 20.0f, Lang.t("Сохранить", "Save"), false, c1, () -> {
					cfg.save(meta.name());
					refreshProfiles();
					PupsVisuals.get().getNotificationManager().push(Lang.t("Конфиги", "Configs"),
						Lang.t("Профиль " + meta.name() + " сохранён", "Profile " + meta.name() + " saved"), NotificationManager.Type.SUCCESS, 1600L);
				});
				btnX = addButton(ctx, mouseX, mouseY, btnX + 4.0f, by, 44.0f, 20.0f, Lang.t("Код", "Code"), false, c1, () -> {
					String code = cfg.exportShareCode(meta.name());
					if (code != null) {
						MinecraftClient.getInstance().keyboard.setClipboard(code);
						PupsVisuals.get().getNotificationManager().push(Lang.t("Конфиги", "Configs"),
							Lang.t("Код скопирован в буфер", "Share code copied"), NotificationManager.Type.SUCCESS, 1800L);
					}
				});
				if (!"default".equalsIgnoreCase(meta.name())) {
					addButton(ctx, mouseX, mouseY, btnX + 4.0f, by, 52.0f, 20.0f, Lang.t("Удалить", "Delete"), false, 0xFFE11D48, () -> {
						cfg.deleteProfile(meta.name());
						refreshProfiles();
					});
				}
			}
			cy += rowH + 5.0f;
		}
		ctx.disableScissor();
	}

	private void renderUtilitiesPage(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		ClickGuiModule gui = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
		maxSubpageScroll = 0.0f;
		float y = bodyY;

		FontRenderer2D.drawScaled(ctx, Lang.t("Инструменты и окна", "Tools & Windows"), bodyX, y + 1.0f, 0xFF8C90A6, 0.76f, FontRenderer2D.Weight.SEMIBOLD);
		y += 14.0f;

		float gap = 7.0f;
		float cardW = (bodyW - gap * 3.0f) / 4.0f;
		addToolCard(ctx, mouseX, mouseY, bodyX, y, cardW, 42.0f, Lang.t("HUD Редактор", "HUD Editor"), Lang.t("Позиции и сетка", "Positions & snap"), c1,
			() -> MinecraftClient.getInstance().setScreen(new HudEditorScreen(this)));
		addToolCard(ctx, mouseX, mouseY, bodyX + cardW + gap, y, cardW, 42.0f, Lang.t("Реплеи", "Replays"), Lang.t("Плеер MP4 / AVI клипов", "MP4 / AVI clip player"), c1,
			() -> MinecraftClient.getInstance().setScreen(new ReplayViewerScreen(this)));
		addToolCard(ctx, mouseX, mouseY, bodyX + (cardW + gap) * 2.0f, y, cardW, 42.0f, Lang.t("Скриншоты", "Screenshots"), Lang.t("Галерея снимков", "Shot gallery"), c1,
			() -> MinecraftClient.getInstance().setScreen(new ScreenshotViewerScreen(this)));
		addToolCard(ctx, mouseX, mouseY, bodyX + (cardW + gap) * 3.0f, y, cardW, 42.0f, "QuickWheel", Lang.t("Колесо доступа", "Quick radial wheel"), c1,
			() -> MinecraftClient.getInstance().setScreen(new QuickWheelScreen()));

		y += 52.0f;
		if (gui != null) {
			FontRenderer2D.drawScaled(ctx, Lang.t("Настройки меню (ClickGUI)", "Menu Settings (ClickGUI)"), bodyX, y, 0xFF8C90A6, 0.76f, FontRenderer2D.Weight.SEMIBOLD);
			y += 14.0f;
			Setting<?>[] menuSettings = {
				gui.blurBackground,
				gui.textShadow,
				gui.customMenu,
				gui.wallpaperPreset,
				gui.animatedGradient
			};
			for (Setting<?> s : menuSettings) {
				if (y + 28.0f > bodyY + bodyH + 4.0f) break;
				settingHits.add(new SettingHit(s, bodyX, y, bodyW, 28.0f));
				renderSettingRow(ctx, s, bodyX, y, bodyW, 28.0f, mouseX, mouseY, theme, c1, c2);
				y += 33.0f;
			}
		}
	}

	private void addToolCard(DrawContext ctx, int mouseX, int mouseY, float x, float y, float w, float h, String title, String sub, int c1, Runnable action) {
		RectHit hit = new RectHit(x, y, w, h);
		boolean hov = hit.contains(mouseX, mouseY);
		Render2D.roundedRect(ctx, x, y, w, h, 7.0f, hov ? 0xFF212232 : 0xFF171822);
		Render2D.roundedOutline(ctx, x, y, w, h, 7.0f, 1.0f, hov ? ColorUtils.withAlpha(c1, 140) : 0x14FFFFFF);
		FontRenderer2D.drawScaled(ctx, title, x + 10.0f, y + 9.0f, 0xFFF2F3F8, 0.80f, FontRenderer2D.Weight.BOLD);
		FontRenderer2D.drawScaled(ctx, trimText(sub, w - 18.0f, 0.66f), x + 10.0f, y + 23.0f, 0xFF7B7F95, 0.66f, FontRenderer2D.Weight.MEDIUM);
		actionHits.add(new ActionHit("tool_" + title, hit, action));
	}

	private float addButton(DrawContext ctx, int mouseX, int mouseY, float x, float y, float w, float h, String label, boolean accentFill, int c1, Runnable action) {
		RectHit hit = new RectHit(x, y, w, h);
		boolean hov = hit.contains(mouseX, mouseY);
		int bg = accentFill
			? ColorUtils.withAlpha(c1, hov ? 220 : 185)
			: (hov ? 0xFF27293B : 0xFF1F202E);
		Render2D.roundedRect(ctx, x, y, w, h, 5.5f, bg);
		Render2D.roundedOutline(ctx, x, y, w, h, 5.5f, 1.0f, accentFill ? ColorUtils.brighten(c1, 0.25f) : 0x18FFFFFF);
		FontRenderer2D.drawCenteredScaled(ctx, label, x + w * 0.5f, y + (h - 7.5f) * 0.5f,
			accentFill ? 0xFFFFFFFF : (hov ? 0xFFFFFFFF : 0xFFC5C9DB), 0.71f, FontRenderer2D.Weight.SEMIBOLD);
		actionHits.add(new ActionHit("btn_" + label + "_" + Math.round(x), hit, action));
		return x + w;
	}

	private void renderFloatingDock(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1) {
		float dockW = 176.0f;
		float dockH = 30.0f;
		float dockX = winX + (winW - dockW) * 0.5f;
		float dockY = winY + winH - 13.0f;

		Render2D.glow(ctx, dockX - 1.0f, dockY - 1.0f, dockW + 2.0f, dockH + 2.0f, 9.0f, 8.0f, 0x68000000);
		Render2D.roundedRect(ctx, dockX, dockY, dockW, dockH, 8.5f, 0xF513131D);
		Render2D.roundedOutline(ctx, dockX, dockY, dockW, dockH, 8.5f, 1.0f, 0x1AFFFFFF);

		float btnSize = 22.0f;
		float gap = 10.0f;
		float startX = dockX + (dockW - (5 * btnSize + 4 * gap)) * 0.5f;
		float by = dockY + 4.0f;

		String[] tips = {"Модули", "HUD Редактор", "Темы и пресеты", "Конфиги", "Инструменты"};
		boolean[] actives = {
			activePage == DockPage.MODULES,
			false,
			activePage == DockPage.THEMES,
			activePage == DockPage.CONFIGS,
			activePage == DockPage.UTILITIES
		};

		for (int i = 0; i < 5; i++) {
			float bx = startX + i * (btnSize + gap);
			RectHit hit = new RectHit(bx, by, btnSize, btnSize);
			dockHits[i] = hit;
			boolean hov = hit.contains(mouseX, mouseY);
			boolean act = actives[i];

			if (act) {
				Render2D.roundedRect(ctx, bx, by, btnSize, btnSize, 5.5f, c1);
			} else if (hov) {
				Render2D.roundedRect(ctx, bx, by, btnSize, btnSize, 5.5f, 0x14FFFFFF);
			}

			int iconCol = act ? 0xFFFFFFFF : (hov ? 0xFFE2E4F0 : 0xFF7B7F94);
			float icx = bx + btnSize * 0.5f;
			float icy = by + btnSize * 0.5f;
			switch (i) {
				case 0 -> drawSlidersIcon(ctx, icx, icy, iconCol);
				case 1 -> drawHudLayoutIcon(ctx, icx, icy, iconCol);
				case 2 -> drawPaletteIcon(ctx, icx, icy, iconCol);
				case 3 -> drawConfigsIcon(ctx, icx, icy, iconCol);
				case 4 -> drawGearIcon(ctx, icx, icy, 3.8f, iconCol);
			}

			if (hov) {
				hoverTooltip = Lang.tr(tips[i]);
			}
		}
	}

	private void renderTooltip(DrawContext ctx, int mouseX, int mouseY, String tip, ThemeManager theme) {
		float tw = Math.min(260.0f, FontRenderer2D.widthScaled(tip, 0.70f, FontRenderer2D.Weight.MEDIUM) + 14.0f);
		float tx = MathHelper.clamp(mouseX + 10.0f, 6.0f, width - tw - 6.0f);
		float ty = MathHelper.clamp(mouseY - 22.0f, 6.0f, height - 22.0f);
		Render2D.roundedRect(ctx, tx, ty, tw, 16.0f, 5.0f, 0xF212131C);
		Render2D.roundedOutline(ctx, tx, ty, tw, 16.0f, 5.0f, 1.0f, 0x20FFFFFF);
		FontRenderer2D.drawScaled(ctx, trimText(tip, tw - 12.0f, 0.70f), tx + 7.0f, ty + 4.5f,
			theme.getTextPrimary(), 0.70f, FontRenderer2D.Weight.MEDIUM);
	}

	private static void drawSwitch(DrawContext ctx, float x, float y, float w, float h, float progress, int c1) {
		float p = MathHelper.clamp(progress, 0.0f, 1.0f);
		int track = ColorUtils.lerp(0xFF252635, c1, p);
		int knob = ColorUtils.lerp(0xFF56596E, 0xFFFFFFFF, p);
		Render2D.roundedRect(ctx, x, y, w, h, h * 0.5f, track);
		float r = h * 0.36f;
		float minCx = x + h * 0.5f;
		float maxCx = x + w - h * 0.5f;
		Render2D.circle(ctx, minCx + (maxCx - minCx) * p, y + h * 0.5f, r, knob);
	}

	private static void drawSearchIcon(DrawContext ctx, float cx, float cy, int col) {
		Render2D.ring(ctx, cx - 1.0f, cy - 1.0f, 3.6f, 1.25f, col);
		Render2D.circle(ctx, cx + 2.2f, cy + 2.2f, 0.85f, col);
		Render2D.circle(ctx, cx + 3.4f, cy + 3.4f, 0.85f, col);
		Render2D.circle(ctx, cx + 4.5f, cy + 4.5f, 0.80f, col);
	}

	private static void drawGearIcon(DrawContext ctx, float cx, float cy, float r, int col) {
		Render2D.ring(ctx, cx, cy, r * 0.72f, 1.35f, col);
		for (int i = 0; i < 6; i++) {
			double a = i * (Math.PI / 3.0);
			float tx = cx + (float) Math.cos(a) * (r + 0.6f);
			float ty = cy + (float) Math.sin(a) * (r + 0.6f);
			Render2D.circle(ctx, tx, ty, 0.95f, col);
		}
	}

	private static void drawBackArrowIcon(DrawContext ctx, float cx, float cy, int col) {
		Render2D.roundedRect(ctx, cx - 3.0f, cy - 0.6f, 7.0f, 1.2f, 0.5f, col);
		Render2D.circle(ctx, cx - 3.2f, cy, 0.9f, col);
		Render2D.circle(ctx, cx - 1.8f, cy - 1.5f, 0.85f, col);
		Render2D.circle(ctx, cx - 1.8f, cy + 1.5f, 0.85f, col);
	}

	private static void drawSlidersIcon(DrawContext ctx, float cx, float cy, int col) {
		Render2D.roundedRect(ctx, cx - 5.0f, cy - 2.8f, 10.0f, 1.2f, 0.6f, col);
		Render2D.circle(ctx, cx + 1.8f, cy - 2.2f, 1.7f, col);
		Render2D.roundedRect(ctx, cx - 5.0f, cy + 1.8f, 10.0f, 1.2f, 0.6f, col);
		Render2D.circle(ctx, cx - 2.0f, cy + 2.4f, 1.7f, col);
	}

	private static void drawHudLayoutIcon(DrawContext ctx, float cx, float cy, int col) {
		Render2D.roundedOutline(ctx, cx - 5.0f, cy - 4.2f, 10.0f, 8.4f, 1.8f, 1.15f, col);
		Render2D.roundedRect(ctx, cx - 1.6f, cy - 3.2f, 1.1f, 6.4f, 0.3f, col);
		Render2D.roundedRect(ctx, cx + 1.2f, cy - 3.2f, 1.1f, 6.4f, 0.3f, col);
	}

	private static void drawPaletteIcon(DrawContext ctx, float cx, float cy, int col) {
		Render2D.ring(ctx, cx - 1.2f, cy - 0.5f, 3.3f, 1.2f, col);
		Render2D.circle(ctx, cx + 2.4f, cy + 1.8f, 1.8f, col);
	}

	private static void drawConfigsIcon(DrawContext ctx, float cx, float cy, int col) {
		Render2D.roundedOutline(ctx, cx - 4.8f, cy - 4.0f, 9.6f, 8.0f, 1.8f, 1.15f, col);
		Render2D.roundedRect(ctx, cx - 2.8f, cy - 1.2f, 5.6f, 1.1f, 0.4f, col);
		Render2D.roundedRect(ctx, cx - 2.8f, cy + 1.1f, 3.8f, 1.1f, 0.4f, col);
	}

	private List<Module> getFilteredModules() {
		List<Module> source = searchQuery.isEmpty()
			? new ArrayList<>(PupsVisuals.get().getModuleManager().getByCategory(selectedCategory))
			: new ArrayList<>(PupsVisuals.get().getModuleManager().getModules());

		if (!searchQuery.isEmpty()) {
			String q = searchQuery.toLowerCase(Locale.ROOT).trim();
			source.removeIf(m ->
				!m.getName().toLowerCase(Locale.ROOT).contains(q)
					&& !m.getDescription().toLowerCase(Locale.ROOT).contains(q)
					&& !Lang.tr(m.getDescription()).toLowerCase(Locale.ROOT).contains(q));
		}

		source.sort(Comparator.comparing(Module::getName, String.CASE_INSENSITIVE_ORDER));
		return source;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
		float delta = (float) vAmount * 18.0f;
		if (activePage == DockPage.MODULES) {
			if (editingModule == null) {
				listScroll = MathHelper.clamp(listScroll - delta, 0.0f, maxListScroll);
			} else {
				settingsScroll = MathHelper.clamp(settingsScroll - delta, 0.0f, maxSettingsScroll);
			}
		} else {
			subpageScroll = MathHelper.clamp(subpageScroll - delta, 0.0f, maxSubpageScroll);
		}
		return true;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x();
		double my = click.y();
		int btn = click.button();

		searchFocused = false;
		configInputFocused = false;
		editingString = null;

		// Bottom floating dock always handles clicks first
		if (btn == 0) {
			for (int i = 0; i < dockHits.length; i++) {
				if (dockHits[i] != null && dockHits[i].contains(mx, my)) {
					editingModule = null;
					bindingModule = null;
					bindingSetting = null;
					subpageScroll = 0.0f;
					switch (i) {
						case 0 -> activePage = DockPage.MODULES;
						case 1 -> MinecraftClient.getInstance().setScreen(new HudEditorScreen(this));
						case 2 -> activePage = DockPage.THEMES;
						case 3 -> {
							refreshProfiles();
							activePage = DockPage.CONFIGS;
						}
						case 4 -> activePage = DockPage.UTILITIES;
					}
					return true;
				}
			}
		}

		// Top bar controls
		if (btn == 0 && searchBtnHit.contains(mx, my)) {
			searchOpen = !searchOpen;
			searchFocused = searchOpen;
			if (!searchOpen) searchQuery = "";
			listScroll = 0.0f;
			return true;
		}
		if (btn == 0 && langBtnHit.contains(mx, my)) {
			Lang.toggle();
			return true;
		}
		if (btn == 0 && searchFieldHit.contains(mx, my)) {
			searchOpen = true;
			searchFocused = true;
			return true;
		}
		if (btn == 0 && gearBtnHit.contains(mx, my)) {
			editingModule = null;
			activePage = activePage == DockPage.UTILITIES ? DockPage.MODULES : DockPage.UTILITIES;
			subpageScroll = 0.0f;
			return true;
		}
		if (btn == 0 && avatarHit.contains(mx, my)) {
			refreshProfiles();
			activePage = DockPage.CONFIGS;
			editingModule = null;
			return true;
		}

		// Category header tabs
		if (btn == 0) {
			for (CategoryTabHit hit : categoryHits) {
				if (hit.rect.contains(mx, my)) {
					selectedCategory = hit.category;
					activePage = DockPage.MODULES;
					editingModule = null;
					bindingModule = null;
					bindingSetting = null;
					expandedColor = null;
					listScroll = 0.0f;
					settingsScroll = 0.0f;
					return true;
				}
			}
		}

		// Body clicks clipped to body bounds
		if (mx < bodyX || mx > bodyX + bodyW || my < bodyY || my > bodyY + bodyH) {
			return super.mouseClicked(click, doubled);
		}

		if (activePage == DockPage.MODULES && editingModule == null) {
			for (ModuleCardHit hit : moduleHits) {
				if (hit.card.contains(mx, my)) {
					if (btn == 1) {
						bindingModule = (bindingModule == hit.module) ? null : hit.module;
						return true;
					}
					if (btn == 0 && hit.dots.contains(mx, my)) {
						editingModule = hit.module;
						settingsScroll = 0.0f;
						expandedColor = null;
						bindingModule = null;
						return true;
					}
					if (btn == 2) {
						editingModule = hit.module;
						settingsScroll = 0.0f;
						expandedColor = null;
						return true;
					}
					if (btn == 0) {
						hit.module.toggle();
						PupsVisuals.get().getConfigManager().save(PupsVisuals.get().getActiveProfile());
						return true;
					}
				}
			}
			return super.mouseClicked(click, doubled);
		}

		if (activePage == DockPage.MODULES && editingModule != null) {
			if (btn == 0 && backBtnHit.contains(mx, my)) {
				editingModule = null;
				expandedColor = null;
				bindingModule = null;
				bindingSetting = null;
				return true;
			}
			if (btn == 0 && detailToggleHit.contains(mx, my)) {
				editingModule.toggle();
				PupsVisuals.get().getConfigManager().save(PupsVisuals.get().getActiveProfile());
				return true;
			}
			if (btn == 0 && detailBindHit.contains(mx, my)) {
				bindingModule = (bindingModule == editingModule) ? null : editingModule;
				bindingSetting = null;
				return true;
			}
			if (handleSettingClick(mx, my, btn)) return true;
			return super.mouseClicked(click, doubled);
		}

		if (activePage == DockPage.CONFIGS && btn == 0 && configInputHit.contains(mx, my)) {
			configInputFocused = true;
			return true;
		}

		if (btn == 0) {
			for (ActionHit ah : actionHits) {
				if (ah.rect.contains(mx, my)) {
					ah.action.run();
					return true;
				}
			}
			if (handleSettingClick(mx, my, btn)) return true;
		}

		return super.mouseClicked(click, doubled);
	}

	private boolean handleSettingClick(double mx, double my, int btn) {
		for (SettingHit hit : settingHits) {
			if (my < hit.y || my > hit.y + hit.h || mx < hit.x || mx > hit.x + hit.w) continue;
			Setting<?> s = hit.setting;

			if (s instanceof BooleanSetting bs && btn == 0) {
				bs.toggle();
				onSettingChanged();
				return true;
			}
			if (s instanceof NumberSetting ns && btn == 0) {
				sliderTrackX = hit.x + 10.0f;
				sliderTrackW = Math.max(1.0f, hit.w - 20.0f);
				draggingSlider = ns;
				ns.setFromNormalized(MathHelper.clamp((mx - sliderTrackX) / sliderTrackW, 0.0, 1.0));
				onSettingChanged();
				return true;
			}
			if (s instanceof ModeSetting ms) {
				if (btn == 1) {
					ms.cycle(-1);
				} else if (btn == 0) {
					float pillW = Math.min(180.0f, Math.max(78.0f, FontRenderer2D.widthScaled(Lang.tr(ms.getValue()), 0.74f, FontRenderer2D.Weight.SEMIBOLD) + 28.0f));
					float px = hit.x + hit.w - pillW - 9.0f;
					ms.cycle(mx < px + pillW * 0.35f ? -1 : 1);
				}
				onSettingChanged();
				return true;
			}
			if (s instanceof StringSetting ss && btn == 0) {
				editingString = ss;
				return true;
			}
			if (s instanceof BindSetting bs && btn == 0) {
				bindingSetting = (bindingSetting == bs) ? null : bs;
				bindingModule = null;
				return true;
			}
			if (s instanceof ColorSetting cs && btn == 0) {
				if (my <= hit.y + 27.0f) {
					expandedColor = (expandedColor == cs) ? null : cs;
					return true;
				}
				if (expandedColor == cs) {
					float rbx = svBoxX + svBoxW + 8.0f;
					float rbw = (hit.w - 20.0f) - svBoxW - 8.0f;
					if (mx >= rbx && mx <= rbx + rbw && my >= svBoxY && my <= svBoxY + 20.0f) {
						cs.setRainbow(!cs.isRainbow());
						onSettingChanged();
						return true;
					}
					if (my >= svBoxY && my <= svBoxY + svBoxH && mx >= svBoxX && mx <= svBoxX + svBoxW) {
						colorDragChannel = 1;
					} else if (my >= svBoxY + 46.0f && my <= svBoxY + 56.0f) {
						colorDragChannel = 2;
					} else if (my >= svBoxY + 56.0f && my <= svBoxY + 67.0f) {
						colorDragChannel = 3;
					}
					if (colorDragChannel != 0) {
						updateColorFromMouse(mx, my);
						return true;
					}
				}
			}
		}
		return false;
	}

	@Override
	public boolean mouseDragged(Click click, double deltaX, double deltaY) {
		if (click.button() == 0) {
			if (draggingSlider != null) {
				draggingSlider.setFromNormalized(MathHelper.clamp((click.x() - sliderTrackX) / Math.max(1.0f, sliderTrackW), 0.0, 1.0));
				onSettingChanged();
				return true;
			}
			if (colorDragChannel != 0 && expandedColor != null) {
				updateColorFromMouse(click.x(), click.y());
				return true;
			}
		}
		return super.mouseDragged(click, deltaX, deltaY);
	}

	private void updateColorFromMouse(double mx, double my) {
		if (expandedColor == null) return;
		int cur = expandedColor.getValue();
		float[] hsb = Color.RGBtoHSB(ColorUtils.red(cur), ColorUtils.green(cur), ColorUtils.blue(cur), null);
		int alpha = ColorUtils.alpha(cur);

		if (colorDragChannel == 1) {
			float sat = (float) MathHelper.clamp((mx - svBoxX) / Math.max(1.0f, svBoxW), 0.0, 1.0);
			float bri = 1.0f - (float) MathHelper.clamp((my - svBoxY) / Math.max(1.0f, svBoxH), 0.0, 1.0);
			expandedColor.setRainbow(false);
			expandedColor.setValue(ColorUtils.hsbToRgb(hsb[0], sat, bri, alpha));
		} else if (colorDragChannel == 2) {
			float hue = (float) MathHelper.clamp((mx - hueBarX) / Math.max(1.0f, hueBarW), 0.0, 0.999);
			expandedColor.setRainbow(false);
			expandedColor.setValue(ColorUtils.hsbToRgb(hue, hsb[1], hsb[2], alpha));
		} else if (colorDragChannel == 3) {
			float a = (float) MathHelper.clamp((mx - alphaBarX) / Math.max(1.0f, alphaBarW), 0.05, 1.0);
			expandedColor.setValue(ColorUtils.withAlpha(cur, a));
		}
		onSettingChanged();
	}

	private void onSettingChanged() {
		ClickGuiModule gui = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
		if (gui != null) {
			gui.syncThemeToManager();
		}
	}

	@Override
	public boolean mouseReleased(Click click) {
		draggingSlider = null;
		colorDragChannel = 0;
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		int key = input.key();

		if (bindingModule != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
				bindingModule.setKeyCode(-1);
			} else {
				bindingModule.setKeyCode(key);
			}
			bindingModule = null;
			return true;
		}
		if (bindingSetting != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
				bindingSetting.setKey(-1);
			} else {
				bindingSetting.setKey(key);
			}
			bindingSetting = null;
			onSettingChanged();
			return true;
		}

		boolean ctrl = (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
		if (editingString != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
				editingString = null;
				return true;
			}
			if (ctrl && key == GLFW.GLFW_KEY_V) {
				String clip = MinecraftClient.getInstance().keyboard.getClipboard();
				if (clip != null && !clip.isEmpty()) {
					editingString.setValue(editingString.getValue() + clip.replace("\n", "").replace("\r", ""));
					onSettingChanged();
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				String cur = editingString.getValue();
				if (!cur.isEmpty()) {
					editingString.setValue(cur.substring(0, cur.length() - 1));
					onSettingChanged();
				}
				return true;
			}
		}

		if (configInputFocused) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
				configInputFocused = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE && !configNameInput.isEmpty()) {
				configNameInput = configNameInput.substring(0, configNameInput.length() - 1);
				return true;
			}
		}

		if (searchFocused) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
				searchFocused = false;
				if (key == GLFW.GLFW_KEY_ESCAPE && searchQuery.isEmpty()) {
					searchOpen = false;
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
				searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
				listScroll = 0.0f;
				return true;
			}
		}

		if (key == GLFW.GLFW_KEY_F && ctrl) {
			searchOpen = true;
			searchFocused = true;
			return true;
		}

		if (key == GLFW.GLFW_KEY_ESCAPE) {
			if (editingModule != null) {
				editingModule = null;
				expandedColor = null;
				return true;
			}
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		if (!input.isValidChar()) return false;
		String s = input.asString();
		if (editingString != null) {
			editingString.setValue(editingString.getValue() + s);
			onSettingChanged();
			return true;
		}
		if (configInputFocused) {
			if (configNameInput.length() < 24) {
				configNameInput += s;
			}
			return true;
		}
		if (searchFocused) {
			if (searchQuery.length() < 28) {
				searchQuery += s;
				listScroll = 0.0f;
			}
			return true;
		}
		return super.charTyped(input);
	}

	private static String trimText(String text, float maxWidth, float scale) {
		if (text == null || text.isEmpty()) return "";
		if (FontRenderer2D.widthScaled(text, scale, FontRenderer2D.Weight.MEDIUM) <= maxWidth) return text;
		String s = text;
		while (s.length() > 1 && FontRenderer2D.widthScaled(s + "..", scale, FontRenderer2D.Weight.MEDIUM) > maxWidth) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "..";
	}

	private static boolean blink() {
		return ((System.currentTimeMillis() / 480L) & 1L) == 0L;
	}
}
