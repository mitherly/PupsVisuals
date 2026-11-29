package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.config.ConfigManager;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.ModuleManager;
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
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ClickGuiScreen extends Screen {
	private Category selectedCategory = Category.HUD;
	private boolean configsTab = false;
	private Module selectedModule = null;

	private String searchQuery = "";
	private boolean searchFocused = false;

	private String configNameInput = "";
	private boolean configInputFocused = false;

	private Module bindingModule = null;
	private BindSetting listeningBindSetting = null;
	private StringSetting editingStringSetting = null;
	private NumberSetting draggingSlider = null;
	private float sliderTrackX = 0.0f;
	private float sliderTrackW = 1.0f;

	private ColorSetting expandedColor = null;
	private int colorDragChannel = 0; // 1 = SV box, 2 = Hue, 3 = Alpha
	private float pickerBoxX, pickerBoxY, pickerBoxW, pickerBoxH;
	private float hueBarY, alphaBarY;

	private float moduleScroll = 0.0f;
	private float settingsScroll = 0.0f;
	private float configScroll = 0.0f;

	private String hoverTooltip = null;
	private List<ConfigManager.ProfileMeta> cachedProfiles = new ArrayList<>();
	private long lastProfileRefreshMs = 0L;

	private final Animation openAnim = new Animation(0.0, 18.0);
	private float winX, winY, winW, winH;

	public ClickGuiScreen() {
		super(Text.literal("PupsVisuals"));
		openAnim.setTarget(1.0);
		dev.pupsvisuals.module.impl.player.CosmeticsModule cos =
			PupsVisuals.get().getModuleManager().get(dev.pupsvisuals.module.impl.player.CosmeticsModule.class);
		if (cos != null) cos.refreshCapes();
		List<Module> initial = PupsVisuals.get().getModuleManager().getByCategory(selectedCategory);
		if (!initial.isEmpty()) {
			selectedModule = initial.get(0);
		}
		refreshProfiles();
	}

	public void selectCategory(Category cat) {
		this.configsTab = false;
		this.selectedCategory = cat;
		this.moduleScroll = 0.0f;
		this.settingsScroll = 0.0f;
		this.expandedColor = null;
		this.editingStringSetting = null;
		List<Module> list = getFilteredModules();
		this.selectedModule = list.isEmpty() ? null : list.get(0);
	}

	public void openConfigsTab() {
		this.configsTab = true;
		this.searchFocused = false;
		this.editingStringSetting = null;
		refreshProfiles();
	}

	private void refreshProfiles() {
		cachedProfiles = PupsVisuals.get().getConfigManager().listProfileMeta();
		lastProfileRefreshMs = System.currentTimeMillis();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void close() {
		PupsVisuals.get().getConfigManager().save(PupsVisuals.get().getActiveProfile());
		super.close();
	}

	private void computeLayout() {
		winW = Math.min(548.0f, Math.max(420.0f, width - 28.0f));
		winH = Math.min(346.0f, Math.max(256.0f, height - 26.0f));
		winX = (width - winW) * 0.5f;
		winY = (height - winH) * 0.5f;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		computeLayout();
		hoverTooltip = null;

		float animP = Math.max(0.25f, (float) openAnim.update());
		ClickGuiModule guiMod = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
		boolean blur = guiMod != null && guiMod.blurBackground.isEnabled();
		Render2D.roundedRect(ctx, 0, 0, width, height, 0, ColorUtils.rgba(6, 8, 16, Math.round((blur ? 165 : 115) * animP)));

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(22);
		float radius = Math.min(16.0f, Math.max(8.0f, theme.getCornerRadius() + 2.0f));

		Render2D.glassCard(
			ctx, winX, winY, winW, winH, radius,
			ColorUtils.mulAlpha(theme.getSurfaceDark(), animP),
			ColorUtils.mulAlpha(theme.getSurfaceCard(), animP),
			ColorUtils.withAlpha(c1, Math.round(75 * animP)),
			ColorUtils.withAlpha(c1, Math.round(28 * animP * theme.getGlowIntensity())),
			9.0f
		);

		renderHeader(ctx, mouseX, mouseY, theme, c1, c2);
		renderSidebar(ctx, mouseX, mouseY, theme, c1, c2);

		if (configsTab) {
			renderConfigsView(ctx, mouseX, mouseY, theme, c1, c2);
		} else {
			renderModulesColumn(ctx, mouseX, mouseY, theme, c1, c2);
			renderSettingsInspector(ctx, mouseX, mouseY, theme, c1, c2);
		}

		renderFooterTooltip(ctx, theme, c1);

		if (draggingSlider != null) {
			double norm = MathHelper.clamp((mouseX - sliderTrackX) / Math.max(1.0f, sliderTrackW), 0.0, 1.0);
			draggingSlider.setFromNormalized(norm);
			onSettingChanged();
		}
		if (colorDragChannel != 0 && expandedColor != null) {
			updateColorFromMouse(mouseX, mouseY);
		}
	}

	private void renderHeader(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		float hy = winY + 10.0f;
		Render2D.drawLogo(ctx, winX + 12.0f, hy + 1.0f, 20.0f, 0xFFFFFFFF);
		FontRenderer2D.draw(ctx, "PupsVisuals", winX + 37.0f, hy + 2.0f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD);

		String prof = "Профиль: " + PupsVisuals.get().getActiveProfile();
		float profW = FontRenderer2D.widthScaled(prof, 0.72f, FontRenderer2D.Weight.SEMIBOLD) + 12.0f;
		Render2D.roundedRect(ctx, winX + 37.0f, hy + 14.0f, profW, 12.0f, 4.0f, ColorUtils.withAlpha(c1, 42));
		FontRenderer2D.drawScaled(ctx, prof, winX + 43.0f, hy + 16.5f, c1, 0.72f, FontRenderer2D.Weight.SEMIBOLD);

		// Search box
		float searchW = 148.0f;
		float searchX = winX + winW - searchW - 158.0f;
		float searchY = hy + 2.0f;
		float searchH = 20.0f;
		boolean searchHover = inRect(mouseX, mouseY, searchX, searchY, searchW, searchH);
		Render2D.roundedRect(ctx, searchX, searchY, searchW, searchH, 7.0f,
			ColorUtils.withAlpha(theme.getSurfaceCard(), searchFocused ? 235 : (searchHover ? 200 : 155)));
		Render2D.roundedOutline(ctx, searchX, searchY, searchW, searchH, 7.0f, 0.9f,
			searchFocused ? c1 : ColorUtils.withAlpha(theme.getBorder(), 145));

		String sDisplay = searchQuery.isEmpty() ? (searchFocused ? "|" : "Поиск модулей...") : searchQuery + (searchFocused && blink() ? "|" : "");
		int sCol = searchQuery.isEmpty() && !searchFocused ? theme.getTextMuted() : theme.getTextPrimary();
		FontRenderer2D.drawScaled(ctx, trimText(sDisplay, searchW - 24.0f, 0.8f), searchX + 8.0f, searchY + 6.0f, sCol, 0.8f, FontRenderer2D.Weight.MEDIUM);
		if (!searchQuery.isEmpty()) {
			FontRenderer2D.drawScaled(ctx, "×", searchX + searchW - 12.0f, searchY + 5.0f, theme.getTextMuted(), 0.95f, FontRenderer2D.Weight.BOLD);
		}

		// Quick actions top-right: Screenshots & HUD Editor
		float hudBtnX = winX + winW - 84.0f;
		float shotBtnX = hudBtnX - 66.0f;
		drawHeaderButton(ctx, mouseX, mouseY, shotBtnX, searchY, 60.0f, searchH, "Скрины", false, theme, c1, c2);
		drawHeaderButton(ctx, mouseX, mouseY, hudBtnX, searchY, 72.0f, searchH, "HUD Позиции", true, theme, c1, c2);

		Render2D.roundedRect(ctx, winX + 12.0f, winY + 38.0f, winW - 24.0f, 1.0f, 0.5f, ColorUtils.withAlpha(theme.getBorder(), 95));
	}

	private void drawHeaderButton(DrawContext ctx, int mx, int my, float x, float y, float w, float h, String label, boolean accent, ThemeManager theme, int c1, int c2) {
		boolean hover = inRect(mx, my, x, y, w, h);
		if (accent) {
			Render2D.roundedRectHorizontal(ctx, x, y, w, h, 7.0f,
				hover ? ColorUtils.brighten(c1, 0.1f) : c1, hover ? ColorUtils.brighten(c2, 0.1f) : c2);
			FontRenderer2D.drawCenteredScaled(ctx, label, x + w * 0.5f, y + 6.0f, 0xFFFFFFFF, 0.78f, FontRenderer2D.Weight.BOLD);
		} else {
			Render2D.roundedRect(ctx, x, y, w, h, 7.0f, ColorUtils.withAlpha(theme.getSurfaceCard(), hover ? 235 : 165));
			Render2D.roundedOutline(ctx, x, y, w, h, 7.0f, 0.8f, hover ? c1 : ColorUtils.withAlpha(theme.getBorder(), 140));
			FontRenderer2D.drawCenteredScaled(ctx, label, x + w * 0.5f, y + 6.0f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
		}
	}

	private void renderSidebar(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		float sbX = winX + 12.0f;
		float sbY = winY + 46.0f;
		float sbW = 114.0f;
		float sbH = winH - 72.0f;

		Render2D.roundedRect(ctx, sbX, sbY, sbW, sbH, 10.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 165));
		Render2D.roundedOutline(ctx, sbX, sbY, sbW, sbH, 10.0f, 0.7f, ColorUtils.withAlpha(theme.getBorder(), 95));

		ModuleManager mm = PupsVisuals.get().getModuleManager();
		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			Category cat = cats[i];
			float cy = sbY + 6.0f + i * 28.0f;
			boolean active = !configsTab && searchQuery.isEmpty() && cat == selectedCategory;
			boolean hover = inRect(mouseX, mouseY, sbX + 5.0f, cy, sbW - 10.0f, 24.0f);

			if (active) {
				Render2D.roundedRectHorizontal(ctx, sbX + 5.0f, cy, sbW - 10.0f, 24.0f, 7.0f,
					ColorUtils.withAlpha(c1, 80), ColorUtils.withAlpha(c2, 55));
				Render2D.roundedOutline(ctx, sbX + 5.0f, cy, sbW - 10.0f, 24.0f, 7.0f, 0.9f, ColorUtils.withAlpha(c1, 185));
				Render2D.roundedRectVertical(ctx, sbX + 7.5f, cy + 5.0f, 2.2f, 14.0f, 1.1f, c1, c2);
			} else if (hover) {
				Render2D.roundedRect(ctx, sbX + 5.0f, cy, sbW - 10.0f, 24.0f, 7.0f, ColorUtils.withAlpha(theme.getSurfaceCard(), 160));
			}

			Render2D.circle(ctx, sbX + 14.0f, cy + 12.0f, active ? 2.8f : 2.0f, active ? c1 : theme.getTextMuted());
			FontRenderer2D.drawScaled(ctx, cat.title, sbX + 23.0f, cy + 7.5f, active ? 0xFFFFFFFF : theme.getTextPrimary(), 0.82f, FontRenderer2D.Weight.SEMIBOLD);

			List<Module> byCat = mm.getByCategory(cat);
			long enabledCnt = byCat.stream().filter(Module::isEnabled).count();
			String cntStr = enabledCnt + "/" + byCat.size();
			float cw = FontRenderer2D.widthScaled(cntStr, 0.68f, FontRenderer2D.Weight.MEDIUM);
			FontRenderer2D.drawScaled(ctx, cntStr, sbX + sbW - 10.0f - cw, cy + 8.5f, active ? theme.getTextPrimary() : theme.getTextMuted(), 0.68f, FontRenderer2D.Weight.MEDIUM);
		}

		// Quick preset strip + Configs button at bottom of sidebar
		float cfgBtnY = sbY + sbH - 29.0f;
		boolean cfgHover = inRect(mouseX, mouseY, sbX + 5.0f, cfgBtnY, sbW - 10.0f, 24.0f);
		if (configsTab) {
			Render2D.roundedRectHorizontal(ctx, sbX + 5.0f, cfgBtnY, sbW - 10.0f, 24.0f, 7.0f, c1, c2);
			FontRenderer2D.drawCenteredScaled(ctx, "Конфиги (" + cachedProfiles.size() + ")", sbX + sbW * 0.5f, cfgBtnY + 8.0f, 0xFFFFFFFF, 0.8f, FontRenderer2D.Weight.BOLD);
		} else {
			Render2D.roundedRect(ctx, sbX + 5.0f, cfgBtnY, sbW - 10.0f, 24.0f, 7.0f, ColorUtils.withAlpha(theme.getSurfaceCard(), cfgHover ? 230 : 155));
			Render2D.roundedOutline(ctx, sbX + 5.0f, cfgBtnY, sbW - 10.0f, 24.0f, 7.0f, 0.8f, ColorUtils.withAlpha(c1, cfgHover ? 190 : 95));
			FontRenderer2D.drawCenteredScaled(ctx, "Конфиги (" + cachedProfiles.size() + ")", sbX + sbW * 0.5f, cfgBtnY + 8.0f, theme.getTextPrimary(), 0.8f, FontRenderer2D.Weight.SEMIBOLD);
		}

		// 4 quick preset pills (2x2 grid) directly above Configs button
		float qpY1 = cfgBtnY - 39.0f;
		float qpY2 = cfgBtnY - 20.0f;
		String[] quicks = {"default", "white", "pvp", "chill"};
		String[] qLabels = {"Default", "White", "PvP", "Chill"};
		float qw = (sbW - 13.0f) * 0.5f;
		String activeProf = PupsVisuals.get().getActiveProfile();
		for (int i = 0; i < 4; i++) {
			float qx = sbX + 5.0f + (i % 2) * (qw + 3.0f);
			float qy = (i < 2) ? qpY1 : qpY2;
			boolean cur = quicks[i].equalsIgnoreCase(activeProf);
			boolean qh = inRect(mouseX, mouseY, qx, qy, qw, 16.5f);
			Render2D.roundedRect(ctx, qx, qy, qw, 16.5f, 5.0f,
				cur ? ColorUtils.withAlpha(c1, 130) : ColorUtils.withAlpha(theme.getSurfaceCard(), qh ? 210 : 120));
			if (cur) Render2D.roundedOutline(ctx, qx, qy, qw, 16.5f, 5.0f, 0.8f, c1);
			FontRenderer2D.drawCenteredScaled(ctx, qLabels[i], qx + qw * 0.5f, qy + 4.8f, cur ? 0xFFFFFFFF : theme.getTextMuted(), 0.7f, FontRenderer2D.Weight.BOLD);
		}
		FontRenderer2D.drawScaled(ctx, "Быстрые профили:", sbX + 6.0f, qpY1 - 10.0f, theme.getTextMuted(), 0.68f, FontRenderer2D.Weight.MEDIUM);
	}

	private void renderModulesColumn(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		float mx = winX + 134.0f;
		float my = winY + 46.0f;
		float mw = 188.0f;
		float mh = winH - 72.0f;

		Render2D.roundedRect(ctx, mx, my, mw, mh, 10.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 165));
		Render2D.roundedOutline(ctx, mx, my, mw, mh, 10.0f, 0.7f, ColorUtils.withAlpha(theme.getBorder(), 95));

		List<Module> list = getFilteredModules();
		if (list.isEmpty()) {
			FontRenderer2D.drawCentered(ctx, "Модули не найдены", mx + mw * 0.5f, my + mh * 0.5f - 4.0f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM);
			return;
		}

		float cardH = 38.0f;
		float maxScroll = Math.max(0.0f, list.size() * cardH - (mh - 10.0f));
		moduleScroll = MathHelper.clamp(moduleScroll, 0.0f, maxScroll);

		ctx.enableScissor(Math.round(mx + 2.0f), Math.round(my + 3.0f), Math.round(mx + mw - 2.0f), Math.round(my + mh - 3.0f));
		for (int i = 0; i < list.size(); i++) {
			Module m = list.get(i);
			float cy = my + 5.0f + i * cardH - moduleScroll;
			if (cy + cardH < my || cy > my + mh) continue;

			m.updateToggleProgress();
			float tp = m.getToggleProgress();
			boolean selected = m == selectedModule;
			boolean hover = inRect(mouseX, mouseY, mx + 5.0f, cy, mw - 12.0f, cardH - 4.0f);
			if (hover) {
				hoverTooltip = m.getDescription();
			}

			int cardBg = selected
				? ColorUtils.withAlpha(c1, 48)
				: ColorUtils.withAlpha(theme.getSurfaceCard(), hover ? 225 : 155);
			Render2D.roundedRect(ctx, mx + 5.0f, cy, mw - 12.0f, cardH - 4.0f, 8.0f, cardBg);
			Render2D.roundedOutline(ctx, mx + 5.0f, cy, mw - 12.0f, cardH - 4.0f, 8.0f, 0.8f,
				selected ? c1 : (tp > 0.1f ? ColorUtils.withAlpha(c1, Math.round(115 * tp)) : ColorUtils.withAlpha(theme.getBorder(), 95)));

			if (tp > 0.04f) {
				Render2D.roundedRectVertical(ctx, mx + 7.5f, cy + 7.0f, 2.2f, cardH - 18.0f, 1.1f,
					ColorUtils.withAlpha(c1, Math.round(255 * tp)), ColorUtils.withAlpha(c2, Math.round(255 * tp)));
			}

			FontRenderer2D.drawScaled(ctx, trimText(m.getName(), 108.0f, 0.88f), mx + 14.0f, cy + 6.5f,
				m.isEnabled() || selected ? theme.getTextPrimary() : theme.getTextMuted(), 0.88f, FontRenderer2D.Weight.SEMIBOLD);

			String sub = m.getSettings().isEmpty() ? "Без настроек" : ("Настроек: " + m.getSettings().size());
			FontRenderer2D.drawScaled(ctx, sub, mx + 14.0f, cy + 19.0f, theme.getTextMuted(), 0.7f, FontRenderer2D.Weight.MEDIUM);

			// Bind chip
			String bindTxt = bindingModule == m ? "[...]" : (m.getKeyCode() >= 0 ? "[" + keyName(m.getKeyCode()) + "]" : "[Бинд]");
			float bw = FontRenderer2D.widthScaled(bindTxt, 0.68f, FontRenderer2D.Weight.MEDIUM) + 6.0f;
			float bx = mx + mw - 42.0f - bw;
			boolean bindActive = bindingModule == m || m.getKeyCode() >= 0;
			FontRenderer2D.drawScaled(ctx, bindTxt, bx + 3.0f, cy + 19.0f,
				bindingModule == m ? c1 : (bindActive ? theme.getTextPrimary() : ColorUtils.withAlpha(theme.getTextMuted(), 150)),
				0.68f, FontRenderer2D.Weight.MEDIUM);

			// iOS toggle switch
			float swX = mx + mw - 38.0f;
			float swY = cy + 10.0f;
			drawSwitch(ctx, swX, swY, tp, c1, c2, theme);
		}
		ctx.disableScissor();

		if (maxScroll > 1.0f) {
			drawScrollbar(ctx, mx + mw - 4.0f, my + 6.0f, mh - 12.0f, moduleScroll, maxScroll, list.size() * cardH, c1);
		}
	}

	private void renderSettingsInspector(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		float ix = winX + 330.0f;
		float iy = winY + 46.0f;
		float iw = winX + winW - 12.0f - ix;
		float ih = winH - 72.0f;

		Render2D.roundedRect(ctx, ix, iy, iw, ih, 10.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 165));
		Render2D.roundedOutline(ctx, ix, iy, iw, ih, 10.0f, 0.7f, ColorUtils.withAlpha(theme.getBorder(), 95));

		if (selectedModule == null) {
			FontRenderer2D.drawCentered(ctx, "Выберите модуль слева", ix + iw * 0.5f, iy + ih * 0.5f - 4.0f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM);
			return;
		}

		// Module summary header inside Inspector
		Render2D.roundedRect(ctx, ix + 7.0f, iy + 6.0f, iw - 14.0f, 44.0f, 8.0f, ColorUtils.withAlpha(theme.getSurfaceCard(), 175));
		FontRenderer2D.draw(ctx, trimText(selectedModule.getName(), iw - 82.0f, 1.0f), ix + 14.0f, iy + 12.0f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD);

		boolean en = selectedModule.isEnabled();
		String statusTxt = en ? "ВКЛ" : "ВЫКЛ";
		float pillW = 36.0f;
		float pillX = ix + iw - pillW - 13.0f;
		Render2D.roundedRectHorizontal(ctx, pillX, iy + 10.0f, pillW, 14.0f, 6.0f,
			en ? c1 : ColorUtils.withAlpha(theme.getSurfaceDark(), 220),
			en ? c2 : ColorUtils.withAlpha(theme.getSurfaceDark(), 220));
		FontRenderer2D.drawCenteredScaled(ctx, statusTxt, pillX + pillW * 0.5f, iy + 13.2f, en ? 0xFFFFFFFF : theme.getTextMuted(), 0.72f, FontRenderer2D.Weight.BOLD);

		List<String> descLines = wrapText(selectedModule.getDescription(), iw - 28.0f, 0.74f, 2);
		for (int i = 0; i < descLines.size(); i++) {
			FontRenderer2D.drawScaled(ctx, descLines.get(i), ix + 14.0f, iy + 26.0f + i * 9.5f, theme.getTextMuted(), 0.74f, FontRenderer2D.Weight.MEDIUM);
		}

		float bodyY = iy + 55.0f;
		float bodyH = ih - 61.0f;
		List<Setting<?>> visibleSettings = new ArrayList<>();
		for (Setting<?> s : selectedModule.getSettings()) {
			if (s.isVisible()) visibleSettings.add(s);
		}

		if (visibleSettings.isEmpty()) {
			FontRenderer2D.drawCenteredScaled(ctx, "У этого модуля нет настроек.\nНажмите ПКМ по модулю чтобы забиндить.", ix + iw * 0.5f, bodyY + bodyH * 0.45f, theme.getTextMuted(), 0.8f, FontRenderer2D.Weight.MEDIUM);
			return;
		}

		float totalH = 4.0f;
		for (Setting<?> s : visibleSettings) {
			totalH += settingHeight(s) + 5.0f;
		}
		float maxScroll = Math.max(0.0f, totalH - bodyH);
		settingsScroll = MathHelper.clamp(settingsScroll, 0.0f, maxScroll);

		ctx.enableScissor(Math.round(ix + 2.0f), Math.round(bodyY), Math.round(ix + iw - 2.0f), Math.round(iy + ih - 3.0f));
		float curY = bodyY + 2.0f - settingsScroll;
		float cardW = iw - 18.0f;
		float cardX = ix + 7.0f;

		for (Setting<?> s : visibleSettings) {
			float sh = settingHeight(s);
			if (curY + sh >= bodyY && curY <= iy + ih) {
				boolean hover = inRect(mouseX, mouseY, cardX, curY, cardW, sh);
				if (hover) hoverTooltip = s.getDescription();

				Render2D.roundedRect(ctx, cardX, curY, cardW, sh, 7.5f,
					ColorUtils.withAlpha(theme.getSurfaceCard(), hover ? 210 : 155));
				Render2D.roundedOutline(ctx, cardX, curY, cardW, sh, 7.5f, 0.65f,
					ColorUtils.withAlpha(theme.getBorder(), hover ? 150 : 80));

				drawSettingControl(ctx, mouseX, mouseY, s, cardX, curY, cardW, sh, theme, c1, c2);
			}
			curY += sh + 5.0f;
		}
		ctx.disableScissor();

		if (maxScroll > 1.0f) {
			drawScrollbar(ctx, ix + iw - 4.0f, bodyY + 2.0f, bodyH - 4.0f, settingsScroll, maxScroll, totalH, c1);
		}
	}

	private void drawSettingControl(DrawContext ctx, int mx, int my, Setting<?> s, float x, float y, float w, float h, ThemeManager theme, int c1, int c2) {
		if (s instanceof BooleanSetting bs) {
			FontRenderer2D.drawScaled(ctx, trimText(s.getName(), w - 42.0f, 0.83f), x + 8.0f, y + 8.5f, theme.getTextPrimary(), 0.83f, FontRenderer2D.Weight.SEMIBOLD);
			drawSwitch(ctx, x + w - 32.0f, y + 6.5f, bs.isEnabled() ? 1.0f : 0.0f, c1, c2, theme);
		} else if (s instanceof NumberSetting ns) {
			FontRenderer2D.drawScaled(ctx, trimText(s.getName(), w - 58.0f, 0.81f), x + 8.0f, y + 6.0f, theme.getTextPrimary(), 0.81f, FontRenderer2D.Weight.SEMIBOLD);
			String valStr = ns.format();
			float vw = FontRenderer2D.widthScaled(valStr, 0.78f, FontRenderer2D.Weight.BOLD);
			FontRenderer2D.drawScaled(ctx, valStr, x + w - vw - 8.0f, y + 6.0f, c1, 0.78f, FontRenderer2D.Weight.BOLD);

			float tx = x + 9.0f;
			float ty = y + 21.5f;
			float tw = w - 18.0f;
			Render2D.roundedRect(ctx, tx, ty, tw, 4.0f, 2.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 230));
			float norm = (float) ns.getNormalized();
			float fw = Math.max(4.0f, tw * norm);
			Render2D.roundedRectHorizontal(ctx, tx, ty, fw, 4.0f, 2.0f, c1, c2);
			Render2D.circle(ctx, tx + tw * norm, ty + 2.0f, 4.2f, 0xFFFFFFFF);
			Render2D.circle(ctx, tx + tw * norm, ty + 2.0f, 2.3f, c1);
		} else if (s instanceof ModeSetting ms) {
			FontRenderer2D.drawScaled(ctx, trimText(s.getName(), w - 16.0f, 0.79f), x + 8.0f, y + 5.5f, theme.getTextMuted(), 0.79f, FontRenderer2D.Weight.MEDIUM);
			float selX = x + 7.0f;
			float selY = y + 17.0f;
			float selW = w - 14.0f;
			float selH = 16.0f;
			Render2D.roundedRect(ctx, selX, selY, selW, selH, 5.5f, ColorUtils.withAlpha(theme.getSurfaceDark(), 210));
			Render2D.roundedOutline(ctx, selX, selY, selW, selH, 5.5f, 0.7f, ColorUtils.withAlpha(c1, 105));
			FontRenderer2D.drawCenteredScaled(ctx, "<", selX + 10.0f, selY + 4.5f, c1, 0.85f, FontRenderer2D.Weight.BOLD);
			FontRenderer2D.drawCenteredScaled(ctx, trimText(ms.getValue(), selW - 36.0f, 0.8f), selX + selW * 0.5f, selY + 4.5f, theme.getTextPrimary(), 0.8f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawCenteredScaled(ctx, ">", selX + selW - 10.0f, selY + 4.5f, c1, 0.85f, FontRenderer2D.Weight.BOLD);
		} else if (s instanceof StringSetting str) {
			FontRenderer2D.drawScaled(ctx, trimText(s.getName(), w - 16.0f, 0.79f), x + 8.0f, y + 5.5f, theme.getTextMuted(), 0.79f, FontRenderer2D.Weight.MEDIUM);
			float ix = x + 7.0f;
			float iy = y + 17.0f;
			float iw = w - 14.0f;
			boolean focused = editingStringSetting == str;
			Render2D.roundedRect(ctx, ix, iy, iw, 16.0f, 5.5f, ColorUtils.withAlpha(theme.getSurfaceDark(), focused ? 245 : 205));
			Render2D.roundedOutline(ctx, ix, iy, iw, 16.0f, 5.5f, 0.8f, focused ? c1 : ColorUtils.withAlpha(theme.getBorder(), 120));
			String val = str.getValue();
			String txt = val.isEmpty() ? (focused ? "|" : str.getPlaceholder()) : val + (focused && blink() ? "|" : "");
			int col = val.isEmpty() && !focused ? theme.getTextMuted() : theme.getTextPrimary();
			FontRenderer2D.drawScaled(ctx, trimText(txt, iw - 12.0f, 0.78f), ix + 6.0f, iy + 4.5f, col, 0.78f, FontRenderer2D.Weight.MEDIUM);
		} else if (s instanceof BindSetting bs) {
			FontRenderer2D.drawScaled(ctx, trimText(s.getName(), w - 72.0f, 0.82f), x + 8.0f, y + 8.5f, theme.getTextPrimary(), 0.82f, FontRenderer2D.Weight.SEMIBOLD);
			String label = listeningBindSetting == bs ? "Нажмите..." : (bs.getKey() >= 0 ? keyName(bs.getKey()) : "Нет");
			float bw = Math.max(38.0f, FontRenderer2D.widthScaled(label, 0.76f, FontRenderer2D.Weight.BOLD) + 12.0f);
			float bx = x + w - bw - 8.0f;
			Render2D.roundedRect(ctx, bx, y + 5.5f, bw, 15.0f, 5.0f,
				listeningBindSetting == bs ? ColorUtils.withAlpha(c1, 130) : ColorUtils.withAlpha(theme.getSurfaceDark(), 220));
			Render2D.roundedOutline(ctx, bx, y + 5.5f, bw, 15.0f, 5.0f, 0.7f, ColorUtils.withAlpha(c1, 120));
			FontRenderer2D.drawCenteredScaled(ctx, label, bx + bw * 0.5f, y + 9.5f, theme.getTextPrimary(), 0.76f, FontRenderer2D.Weight.BOLD);
		} else if (s instanceof ColorSetting cs) {
			FontRenderer2D.drawScaled(ctx, trimText(s.getName(), w - 76.0f, 0.82f), x + 8.0f, y + 8.0f, theme.getTextPrimary(), 0.82f, FontRenderer2D.Weight.SEMIBOLD);

			// Rainbow badge
			float rgbX = x + w - 54.0f;
			Render2D.roundedRect(ctx, rgbX, y + 5.5f, 24.0f, 14.0f, 4.5f,
				cs.isRainbow() ? ColorUtils.withAlpha(c1, 165) : ColorUtils.withAlpha(theme.getSurfaceDark(), 210));
			FontRenderer2D.drawCenteredScaled(ctx, "RGB", rgbX + 12.0f, y + 9.0f, cs.isRainbow() ? 0xFFFFFFFF : theme.getTextMuted(), 0.68f, FontRenderer2D.Weight.BOLD);

			// Swatch
			float swX = x + w - 25.0f;
			Render2D.roundedRect(ctx, swX, y + 5.5f, 17.0f, 14.0f, 4.5f, cs.getEffectiveColor());
			Render2D.roundedOutline(ctx, swX, y + 5.5f, 17.0f, 14.0f, 4.5f, 0.8f, 0x80FFFFFF);

			if (expandedColor == cs) {
				drawColorPickerBody(ctx, cs, x + 8.0f, y + 26.0f, w - 16.0f);
			}
		}
	}

	private void drawColorPickerBody(DrawContext ctx, ColorSetting cs, float bx, float by, float bw) {
		this.pickerBoxX = bx;
		this.pickerBoxY = by;
		this.pickerBoxW = bw;
		this.pickerBoxH = 44.0f;
		float[] hsb = argbToHsb(cs.getValue());
		float hue = hsb[0];
		int pureHue = ColorUtils.hsbToRgb(hue, 1.0f, 1.0f, 255);

		// Saturation horizontal + Value vertical approximation grid
		Render2D.roundedRectGradient(ctx, bx, by, bw, pickerBoxH, 4.0f, 0xFFFFFFFF, pureHue, 0xFF000000, 0xFF000000);
		float knobX = bx + hsb[1] * bw;
		float knobY = by + (1.0f - hsb[2]) * pickerBoxH;
		Render2D.circle(ctx, knobX, knobY, 3.8f, 0xFFFFFFFF);
		Render2D.circle(ctx, knobX, knobY, 2.2f, cs.getValue() | 0xFF000000);

		// Hue strip
		this.hueBarY = by + pickerBoxH + 5.0f;
		float segW = bw / 6.0f;
		int[] hueStops = {0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};
		for (int i = 0; i < 6; i++) {
			Render2D.roundedRectHorizontal(ctx, bx + i * segW, hueBarY, segW + 0.6f, 6.0f, 1.0f, hueStops[i], hueStops[i + 1]);
		}
		Render2D.circle(ctx, bx + hue * bw, hueBarY + 3.0f, 3.8f, 0xFFFFFFFF);

		// Alpha strip
		this.alphaBarY = hueBarY + 10.0f;
		float alphaFrac = ColorUtils.alpha(cs.getValue()) / 255.0f;
		Render2D.roundedRectHorizontal(ctx, bx, alphaBarY, bw, 6.0f, 2.0f, 0xFF1E293B, cs.getValue() | 0xFF000000);
		Render2D.circle(ctx, bx + alphaFrac * bw, alphaBarY + 3.0f, 3.8f, 0xFFFFFFFF);
	}

	private void renderConfigsView(DrawContext ctx, int mouseX, int mouseY, ThemeManager theme, int c1, int c2) {
		if (System.currentTimeMillis() - lastProfileRefreshMs > 2500L) {
			refreshProfiles();
		}
		float cx = winX + 134.0f;
		float cy = winY + 46.0f;
		float cw = winX + winW - 12.0f - cx;
		float ch = winH - 72.0f;

		Render2D.roundedRect(ctx, cx, cy, cw, ch, 10.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 165));
		Render2D.roundedOutline(ctx, cx, cy, cw, ch, 10.0f, 0.7f, ColorUtils.withAlpha(theme.getBorder(), 95));

		String activeProf = PupsVisuals.get().getActiveProfile();

		// Row 1: Active status + Folder + Import from clipboard
		float r1Y = cy + 8.0f;
		FontRenderer2D.drawScaled(ctx, "Активный конфиг: ", cx + 12.0f, r1Y + 5.5f, theme.getTextMuted(), 0.78f, FontRenderer2D.Weight.MEDIUM);
		float lblW = FontRenderer2D.widthScaled("Активный конфиг: ", 0.78f, FontRenderer2D.Weight.MEDIUM);
		FontRenderer2D.drawScaled(ctx, activeProf, cx + 12.0f + lblW, r1Y + 5.5f, c1, 0.82f, FontRenderer2D.Weight.BOLD);

		float impClipX = cx + cw - 94.0f;
		float folderX = impClipX - 60.0f;
		if (inRect(mouseX, mouseY, folderX, r1Y, 54.0f, 20.0f)) hoverTooltip = "Открыть папку config/pupsvisuals в проводнике";
		if (inRect(mouseX, mouseY, impClipX, r1Y, 84.0f, 20.0f)) hoverTooltip = "Импортировать PUPSCFG или JSON из буфера обмена";
		drawHeaderButton(ctx, mouseX, mouseY, folderX, r1Y, 54.0f, 20.0f, "Папка", false, theme, c1, c2);
		drawHeaderButton(ctx, mouseX, mouseY, impClipX, r1Y, 84.0f, 20.0f, "Импорт кода", false, theme, c1, c2);

		// Row 2: Built-in quick presets
		float r2Y = cy + 33.0f;
		FontRenderer2D.drawScaled(ctx, "Пресеты:", cx + 12.0f, r2Y + 5.0f, theme.getTextMuted(), 0.76f, FontRenderer2D.Weight.MEDIUM);
		String[] pKeys = {"default", "white", "pvp", "chill"};
		String[] pNames = {"Default", "White (FPS)", "PvP", "Chill"};
		String[] pTips = {
			"Сбалансированный базовый профиль",
			"Чистый белый дизайн + максимум FPS + CineSky",
			"Боевой пресет (TargetESP, WTapCue, AutoSprint, TotemSwap)",
			"Спокойный ночной стиль с авророй и листвой"
		};
		float px = cx + 62.0f;
		float pw = (cw - 72.0f - 15.0f) / 4.0f;
		for (int i = 0; i < 4; i++) {
			float bx = px + i * (pw + 5.0f);
			boolean act = pKeys[i].equalsIgnoreCase(activeProf);
			if (inRect(mouseX, mouseY, bx, r2Y, pw, 19.0f)) hoverTooltip = pTips[i];
			drawHeaderButton(ctx, mouseX, mouseY, bx, r2Y, pw, 19.0f, pNames[i], act, theme, c1, c2);
		}

		// Row 3: Create / Save As bar
		float r3Y = cy + 57.0f;
		float inputX = cx + 10.0f;
		float inputW = cw - 118.0f;
		boolean inpHover = inRect(mouseX, mouseY, inputX, r3Y, inputW, 22.0f);
		Render2D.roundedRect(ctx, inputX, r3Y, inputW, 22.0f, 7.0f,
			ColorUtils.withAlpha(theme.getSurfaceCard(), configInputFocused ? 240 : (inpHover ? 205 : 160)));
		Render2D.roundedOutline(ctx, inputX, r3Y, inputW, 22.0f, 7.0f, 0.85f,
			configInputFocused ? c1 : ColorUtils.withAlpha(theme.getBorder(), 135));
		String inpText = configNameInput.isEmpty()
			? (configInputFocused ? "|" : "Имя нового конфига...")
			: configNameInput + (configInputFocused && blink() ? "|" : "");
		FontRenderer2D.drawScaled(ctx, trimText(inpText, inputW - 14.0f, 0.8f), inputX + 8.0f, r3Y + 7.0f,
			configNameInput.isEmpty() && !configInputFocused ? theme.getTextMuted() : theme.getTextPrimary(), 0.8f, FontRenderer2D.Weight.MEDIUM);

		float saveX = inputX + inputW + 6.0f;
		drawHeaderButton(ctx, mouseX, mouseY, saveX, r3Y, 92.0f, 22.0f, "+ Создать", true, theme, c1, c2);

		// Profile list
		float listY = cy + 85.0f;
		float listH = ch - 91.0f;
		float rowH = 38.0f;
		float maxScroll = Math.max(0.0f, cachedProfiles.size() * rowH - listH);
		configScroll = MathHelper.clamp(configScroll, 0.0f, maxScroll);

		SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm");

		ctx.enableScissor(Math.round(cx + 4.0f), Math.round(listY), Math.round(cx + cw - 4.0f), Math.round(cy + ch - 4.0f));
		for (int i = 0; i < cachedProfiles.size(); i++) {
			ConfigManager.ProfileMeta pm = cachedProfiles.get(i);
			float ry = listY + i * rowH - configScroll;
			if (ry + rowH < listY || ry > cy + ch) continue;

			boolean isActive = pm.name().equalsIgnoreCase(activeProf);
			Render2D.roundedRect(ctx, cx + 10.0f, ry, cw - 24.0f, rowH - 5.0f, 8.0f,
				isActive ? ColorUtils.withAlpha(c1, 45) : ColorUtils.withAlpha(theme.getSurfaceCard(), 165));
			Render2D.roundedOutline(ctx, cx + 10.0f, ry, cw - 24.0f, rowH - 5.0f, 8.0f, 0.8f,
				isActive ? c1 : ColorUtils.withAlpha(theme.getBorder(), 100));

			FontRenderer2D.draw(ctx, trimText(pm.name(), 132.0f, 0.9f), cx + 18.0f, ry + 7.0f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD);
			String meta = "Вкл: " + pm.enabledCount() + "  •  " + fmt.format(new Date(pm.lastModifiedMs()));
			FontRenderer2D.drawScaled(ctx, meta, cx + 18.0f, ry + 19.5f, isActive ? c1 : theme.getTextMuted(), 0.72f, FontRenderer2D.Weight.MEDIUM);

			boolean canDelete = !"default".equalsIgnoreCase(pm.name());
			float right = cx + cw - 20.0f;
			if (canDelete) {
				float delX = right - 44.0f;
				boolean dh = inRect(mouseX, mouseY, delX, ry + 7.5f, 42.0f, 18.0f);
				Render2D.roundedRect(ctx, delX, ry + 7.5f, 42.0f, 18.0f, 5.5f, ColorUtils.withAlpha(0xFFE11D48, dh ? 195 : 100));
				FontRenderer2D.drawCenteredScaled(ctx, "Удалить", delX + 21.0f, ry + 12.5f, 0xFFFFFFFF, 0.68f, FontRenderer2D.Weight.BOLD);
				right = delX - 4.0f;
			}

			float codeX = right - 34.0f;
			if (inRect(mouseX, mouseY, codeX, ry + 7.5f, 34.0f, 18.0f)) hoverTooltip = "Скопировать share-код PUPSCFG в буфер";
			drawHeaderButton(ctx, mouseX, mouseY, codeX, ry + 7.5f, 34.0f, 18.0f, "Код", false, theme, c1, c2);

			float copyX = codeX - 44.0f;
			if (inRect(mouseX, mouseY, copyX, ry + 7.5f, 40.0f, 18.0f)) hoverTooltip = "Создать дубликат профиля";
			drawHeaderButton(ctx, mouseX, mouseY, copyX, ry + 7.5f, 40.0f, 18.0f, "Копия", false, theme, c1, c2);

			float updX = copyX - 44.0f;
			if (inRect(mouseX, mouseY, updX, ry + 7.5f, 40.0f, 18.0f)) hoverTooltip = "Перезаписать профиль текущими настройками";
			drawHeaderButton(ctx, mouseX, mouseY, updX, ry + 7.5f, 40.0f, 18.0f, "Сохр.", false, theme, c1, c2);

			float loadX = updX - 58.0f;
			drawHeaderButton(ctx, mouseX, mouseY, loadX, ry + 7.5f, 54.0f, 18.0f, isActive ? "Активен" : "Загрузить", !isActive, theme, c1, c2);
		}
		ctx.disableScissor();
	}

	private void renderFooterTooltip(DrawContext ctx, ThemeManager theme, int c1) {
		float fy = winY + winH - 21.0f;
		Render2D.roundedRect(ctx, winX + 12.0f, fy, winW - 24.0f, 14.0f, 5.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 170));
		String tip = hoverTooltip != null
			? hoverTooltip
			: "ЛКМ: переключить / изменить  •  ПКМ: бинд клавиши  •  G: быстрое меню";
		FontRenderer2D.drawScaled(ctx, trimText(tip, winW - 42.0f, 0.74f), winX + 18.0f, fy + 3.5f, theme.getTextMuted(), 0.74f, FontRenderer2D.Weight.MEDIUM);
	}

	private void drawSwitch(DrawContext ctx, float x, float y, float progress, int c1, int c2, ThemeManager theme) {
		float w = 25.0f;
		float h = 13.0f;
		int bg = ColorUtils.lerp(ColorUtils.withAlpha(theme.getSurfaceDark(), 220), c1, progress);
		int bg2 = ColorUtils.lerp(ColorUtils.withAlpha(theme.getSurfaceDark(), 220), c2, progress);
		Render2D.roundedRectHorizontal(ctx, x, y, w, h, 6.5f, bg, bg2);
		Render2D.roundedOutline(ctx, x, y, w, h, 6.5f, 0.7f, ColorUtils.withAlpha(theme.getBorder(), 110));
		float kx = x + 6.5f + progress * (w - 13.0f);
		Render2D.circle(ctx, kx, y + h * 0.5f, 4.6f, 0xFFFFFFFF);
	}

	private void drawScrollbar(DrawContext ctx, float x, float y, float trackH, float scroll, float maxScroll, float totalH, int c1) {
		float thumbH = Math.max(18.0f, trackH * (trackH / Math.max(trackH, totalH)));
		float thumbY = y + (scroll / Math.max(1.0f, maxScroll)) * (trackH - thumbH);
		Render2D.roundedRect(ctx, x, y, 2.2f, trackH, 1.1f, 0x33FFFFFF);
		Render2D.roundedRect(ctx, x, thumbY, 2.2f, thumbH, 1.1f, ColorUtils.withAlpha(c1, 185));
	}

	private float settingHeight(Setting<?> s) {
		if (s instanceof BooleanSetting || s instanceof BindSetting) return 26.0f;
		if (s instanceof NumberSetting) return 32.0f;
		if (s instanceof ModeSetting || s instanceof StringSetting) return 38.0f;
		if (s instanceof ColorSetting cs) return expandedColor == cs ? 102.0f : 26.0f;
		return 26.0f;
	}

	private List<Module> getFilteredModules() {
		ModuleManager mm = PupsVisuals.get().getModuleManager();
		if (!searchQuery.isBlank()) {
			String q = searchQuery.toLowerCase(Locale.ROOT).trim();
			List<Module> res = new ArrayList<>();
			for (Module m : mm.getModules()) {
				if (m.getName().toLowerCase(Locale.ROOT).contains(q)
					|| m.getDescription().toLowerCase(Locale.ROOT).contains(q)) {
					res.add(m);
				}
			}
			return res;
		}
		return mm.getByCategory(selectedCategory);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
		float step = (float) (-vAmount * 20.0);
		if (configsTab) {
			configScroll += step;
			return true;
		}
		float mx = winX + 134.0f;
		float mw = 188.0f;
		if (mouseX >= mx && mouseX <= mx + mw) {
			moduleScroll += step;
		} else if (mouseX > mx + mw) {
			settingsScroll += step;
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
		editingStringSetting = null;

		float hy = winY + 10.0f;
		float searchW = 148.0f;
		float searchX = winX + winW - searchW - 158.0f;
		float searchY = hy + 2.0f;
		float hudBtnX = winX + winW - 84.0f;
		float shotBtnX = hudBtnX - 66.0f;

		if (btn == 0 && inRect(mx, my, searchX, searchY, searchW, 20.0f)) {
			if (!searchQuery.isEmpty() && mx >= searchX + searchW - 16.0f) {
				searchQuery = "";
				moduleScroll = 0.0f;
			} else {
				searchFocused = true;
			}
			return true;
		}
		if (btn == 0 && inRect(mx, my, shotBtnX, searchY, 60.0f, 20.0f)) {
			MinecraftClient.getInstance().setScreen(new ScreenshotViewerScreen(this));
			return true;
		}
		if (btn == 0 && inRect(mx, my, hudBtnX, searchY, 72.0f, 20.0f)) {
			MinecraftClient.getInstance().setScreen(new HudEditorScreen(this));
			return true;
		}

		// Sidebar clicks
		float sbX = winX + 12.0f;
		float sbY = winY + 46.0f;
		float sbW = 114.0f;
		float sbH = winH - 72.0f;

		Category[] cats = Category.values();
		for (int i = 0; i < cats.length; i++) {
			float cy = sbY + 6.0f + i * 28.0f;
			if (btn == 0 && inRect(mx, my, sbX + 5.0f, cy, sbW - 10.0f, 24.0f)) {
				searchQuery = "";
				selectCategory(cats[i]);
				return true;
			}
		}

		float cfgBtnY = sbY + sbH - 29.0f;
		if (btn == 0 && inRect(mx, my, sbX + 5.0f, cfgBtnY, sbW - 10.0f, 24.0f)) {
			openConfigsTab();
			return true;
		}

		float qpY1 = cfgBtnY - 39.0f;
		float qpY2 = cfgBtnY - 20.0f;
		String[] quicks = {"default", "white", "pvp", "chill"};
		float qw = (sbW - 13.0f) * 0.5f;
		for (int i = 0; i < 4; i++) {
			float qx = sbX + 5.0f + (i % 2) * (qw + 3.0f);
			float qy = (i < 2) ? qpY1 : qpY2;
			if (btn == 0 && inRect(mx, my, qx, qy, qw, 16.5f)) {
				switchProfileAndNotify(quicks[i]);
				return true;
			}
		}

		if (configsTab) {
			return handleConfigsClick(mx, my, btn);
		}

		// Modules column
		float modX = winX + 134.0f;
		float modY = winY + 46.0f;
		float modW = 188.0f;
		float modH = winH - 72.0f;
		List<Module> list = getFilteredModules();
		float cardH = 38.0f;
		if (inRect(mx, my, modX, modY, modW, modH)) {
			for (int i = 0; i < list.size(); i++) {
				Module m = list.get(i);
				float cy = modY + 5.0f + i * cardH - moduleScroll;
				if (!inRect(mx, my, modX + 5.0f, cy, modW - 12.0f, cardH - 4.0f)) continue;

				if (btn == 1) {
					bindingModule = (bindingModule == m) ? null : m;
					return true;
				}
				if (btn == 0) {
					float swX = modX + modW - 38.0f;
					if (mx >= swX - 4.0f) {
						m.toggle();
					} else {
						selectedModule = m;
						settingsScroll = 0.0f;
						expandedColor = null;
					}
					return true;
				}
			}
		}

		// Settings inspector
		if (selectedModule != null) {
			float ix = winX + 330.0f;
			float iy = winY + 46.0f;
			float iw = winX + winW - 12.0f - ix;
			float ih = winH - 72.0f;

			// Status pill in header of inspector
			float pillX = ix + iw - 49.0f;
			if (btn == 0 && inRect(mx, my, pillX, iy + 10.0f, 36.0f, 14.0f)) {
				selectedModule.toggle();
				return true;
			}

			float bodyY = iy + 55.0f;
			if (inRect(mx, my, ix, bodyY, iw, iy + ih - bodyY)) {
				float curY = bodyY + 2.0f - settingsScroll;
				float cardW = iw - 18.0f;
				float cardX = ix + 7.0f;
				for (Setting<?> s : selectedModule.getSettings()) {
					if (!s.isVisible()) continue;
					float sh = settingHeight(s);
					if (inRect(mx, my, cardX, curY, cardW, sh)) {
						return handleSettingClick(s, mx, my, btn, cardX, curY, cardW);
					}
					curY += sh + 5.0f;
				}
			}
		}

		return super.mouseClicked(click, doubled);
	}

	private boolean handleConfigsClick(double mx, double my, int btn) {
		if (btn != 0) return false;
		float cx = winX + 134.0f;
		float cy = winY + 46.0f;
		float cw = winX + winW - 12.0f - cx;

		ConfigManager cfg = PupsVisuals.get().getConfigManager();
		NotificationManager notify = PupsVisuals.get().getNotificationManager();

		// Row 1: Folder & Import from clipboard
		float r1Y = cy + 8.0f;
		float impClipX = cx + cw - 94.0f;
		float folderX = impClipX - 60.0f;
		if (inRect(mx, my, folderX, r1Y, 54.0f, 20.0f)) {
			cfg.openFolder();
			notify.push("Конфиги", "Папка config/pupsvisuals открыта", NotificationManager.Type.INFO, 1800L);
			return true;
		}
		if (inRect(mx, my, impClipX, r1Y, 84.0f, 20.0f)) {
			String clip = MinecraftClient.getInstance().keyboard.getClipboard();
			String name = configNameInput.isBlank() ? ("shared_" + (cachedProfiles.size() + 1)) : configNameInput;
			String imported = cfg.importShareCode(name, clip);
			if (imported != null) {
				PupsVisuals.get().switchProfile(imported);
				refreshProfiles();
				notify.push("Конфиг", "Импортирован профиль: " + imported, NotificationManager.Type.SUCCESS, 2200L);
			} else {
				notify.push("Конфиг", "Буфер не содержит PUPSCFG или JSON", NotificationManager.Type.DISABLE, 2200L);
			}
			return true;
		}

		// Row 2: Built-in quick presets
		float r2Y = cy + 33.0f;
		String[] pKeys = {"default", "white", "pvp", "chill"};
		float px = cx + 62.0f;
		float pw = (cw - 72.0f - 15.0f) / 4.0f;
		for (int i = 0; i < 4; i++) {
			float bx = px + i * (pw + 5.0f);
			if (inRect(mx, my, bx, r2Y, pw, 19.0f)) {
				switchProfileAndNotify(pKeys[i]);
				return true;
			}
		}

		// Row 3: Name input + Create
		float r3Y = cy + 57.0f;
		float inputX = cx + 10.0f;
		float inputW = cw - 118.0f;
		if (inRect(mx, my, inputX, r3Y, inputW, 22.0f)) {
			configInputFocused = true;
			return true;
		}
		float saveX = inputX + inputW + 6.0f;
		if (inRect(mx, my, saveX, r3Y, 92.0f, 22.0f)) {
			String name = configNameInput.isBlank() ? ("custom_" + (cachedProfiles.size() + 1)) : ConfigManager.sanitize(configNameInput);
			PupsVisuals.get().switchProfile(name);
			cfg.save(name);
			configNameInput = "";
			refreshProfiles();
			notify.push("Конфиг", "Создан профиль: " + name, NotificationManager.Type.SUCCESS, 2000L);
			return true;
		}

		// Profile rows
		float listY = cy + 85.0f;
		float rowH = 38.0f;
		for (int i = 0; i < cachedProfiles.size(); i++) {
			ConfigManager.ProfileMeta pm = cachedProfiles.get(i);
			float ry = listY + i * rowH - configScroll;
			if (!inRect(mx, my, cx + 10.0f, ry, cw - 24.0f, rowH - 5.0f)) continue;

			boolean canDelete = !"default".equalsIgnoreCase(pm.name());
			float right = cx + cw - 20.0f;
			if (canDelete) {
				float delX = right - 44.0f;
				if (inRect(mx, my, delX, ry + 7.5f, 42.0f, 18.0f)) {
					if (pm.name().equalsIgnoreCase(PupsVisuals.get().getActiveProfile())) {
						PupsVisuals.get().switchProfile("default");
					}
					cfg.deleteProfile(pm.name());
					refreshProfiles();
					notify.push("Конфиг", "Профиль удалён: " + pm.name(), NotificationManager.Type.INFO, 1800L);
					return true;
				}
				right = delX - 4.0f;
			}

			float codeX = right - 34.0f;
			if (inRect(mx, my, codeX, ry + 7.5f, 34.0f, 18.0f)) {
				String code = cfg.exportShareCode(pm.name());
				if (code != null) {
					MinecraftClient.getInstance().keyboard.setClipboard(code);
					notify.push("Конфиг", "Share-код скопирован (" + pm.name() + ")", NotificationManager.Type.SUCCESS, 2000L);
				}
				return true;
			}

			float copyX = codeX - 44.0f;
			if (inRect(mx, my, copyX, ry + 7.5f, 40.0f, 18.0f)) {
				String dstName = ConfigManager.sanitize(pm.name() + "_copy");
				if (cfg.duplicateProfile(pm.name(), dstName)) {
					refreshProfiles();
					notify.push("Конфиг", "Скопирован в " + dstName, NotificationManager.Type.SUCCESS, 1800L);
				}
				return true;
			}

			float updX = copyX - 44.0f;
			if (inRect(mx, my, updX, ry + 7.5f, 40.0f, 18.0f)) {
				cfg.save(pm.name());
				refreshProfiles();
				notify.push("Конфиг", "Обновлён: " + pm.name(), NotificationManager.Type.SUCCESS, 1800L);
				return true;
			}

			float loadX = updX - 58.0f;
			if (inRect(mx, my, loadX, ry + 7.5f, 54.0f, 18.0f)) {
				switchProfileAndNotify(pm.name());
				refreshProfiles();
				return true;
			}
		}
		return false;
	}

	private void switchProfileAndNotify(String name) {
		PupsVisuals.get().switchProfile(name);
		refreshProfiles();
		PupsVisuals.get().getNotificationManager().push("Конфиг", "Активен профиль: " + name, NotificationManager.Type.SUCCESS, 1800L);
	}

	private boolean handleSettingClick(Setting<?> s, double mx, double my, int btn, float x, float y, float w) {
		if (s instanceof BooleanSetting bs && btn == 0) {
			bs.toggle();
			onSettingChanged();
			return true;
		}
		if (s instanceof NumberSetting ns && btn == 0) {
			sliderTrackX = x + 9.0f;
			sliderTrackW = w - 18.0f;
			draggingSlider = ns;
			ns.setFromNormalized(MathHelper.clamp((mx - sliderTrackX) / Math.max(1.0f, sliderTrackW), 0.0, 1.0));
			onSettingChanged();
			return true;
		}
		if (s instanceof ModeSetting ms && btn == 0) {
			float selX = x + 7.0f;
			float selW = w - 14.0f;
			int dir = (mx < selX + selW * 0.4f) ? -1 : 1;
			ms.cycle(dir);
			onSettingChanged();
			return true;
		}
		if (s instanceof StringSetting str && btn == 0) {
			editingStringSetting = str;
			return true;
		}
		if (s instanceof BindSetting bs && btn == 0) {
			listeningBindSetting = (listeningBindSetting == bs) ? null : bs;
			return true;
		}
		if (s instanceof ColorSetting cs && btn == 0) {
			float rgbX = x + w - 54.0f;
			if (my <= y + 23.0f) {
				if (mx >= rgbX && mx < rgbX + 25.0f) {
					cs.setRainbow(!cs.isRainbow());
					onSettingChanged();
				} else {
					expandedColor = (expandedColor == cs) ? null : cs;
				}
				return true;
			}
			if (expandedColor == cs) {
				if (my >= pickerBoxY && my <= pickerBoxY + pickerBoxH) colorDragChannel = 1;
				else if (my >= hueBarY - 2.0f && my <= hueBarY + 8.0f) colorDragChannel = 2;
				else if (my >= alphaBarY - 2.0f && my <= alphaBarY + 8.0f) colorDragChannel = 3;
				updateColorFromMouse((int) mx, (int) my);
				return true;
			}
		}
		return false;
	}

	private void updateColorFromMouse(int mx, int my) {
		if (expandedColor == null) return;
		float[] hsb = argbToHsb(expandedColor.getValue());
		int alpha = ColorUtils.alpha(expandedColor.getValue());
		float nx = MathHelper.clamp((mx - pickerBoxX) / Math.max(1.0f, pickerBoxW), 0.0f, 1.0f);
		float ny = MathHelper.clamp((my - pickerBoxY) / Math.max(1.0f, pickerBoxH), 0.0f, 1.0f);

		if (colorDragChannel == 1) {
			hsb[1] = nx;
			hsb[2] = 1.0f - ny;
		} else if (colorDragChannel == 2) {
			hsb[0] = nx;
		} else if (colorDragChannel == 3) {
			alpha = Math.max(20, Math.round(nx * 255.0f));
		}
		expandedColor.setValue(ColorUtils.hsbToRgb(hsb[0], hsb[1], hsb[2], alpha));
		onSettingChanged();
	}

	private void onSettingChanged() {
		ClickGuiModule gui = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
		if (gui != null) gui.syncThemeToManager();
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
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
				bindingModule.setKeyCode(-1);
			} else {
				bindingModule.setKeyCode(key);
			}
			bindingModule = null;
			return true;
		}
		if (listeningBindSetting != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_BACKSPACE) {
				listeningBindSetting.setKey(-1);
			} else {
				listeningBindSetting.setKey(key);
			}
			listeningBindSetting = null;
			return true;
		}

		boolean ctrl = (input.modifiers() & GLFW.GLFW_MOD_CONTROL) != 0;
		if (editingStringSetting != null) {
			if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
				editingStringSetting = null;
				return true;
			}
			if (ctrl && key == GLFW.GLFW_KEY_V) {
				String clip = MinecraftClient.getInstance().keyboard.getClipboard();
				if (clip != null) {
					editingStringSetting.setValue(editingStringSetting.getValue() + clip.replace("\n", " "));
					onSettingChanged();
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				String cur = editingStringSetting.getValue();
				if (!cur.isEmpty()) {
					editingStringSetting.setValue(cur.substring(0, cur.length() - 1));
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
			if (key == GLFW.GLFW_KEY_ESCAPE) {
				searchFocused = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE && !searchQuery.isEmpty()) {
				searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
				moduleScroll = 0.0f;
				return true;
			}
		}

		if (key == GLFW.GLFW_KEY_ESCAPE) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		if (!input.isValidChar()) return false;
		String s = input.asString();
		if (editingStringSetting != null) {
			editingStringSetting.setValue(editingStringSetting.getValue() + s);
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
				moduleScroll = 0.0f;
			}
			return true;
		}
		return super.charTyped(input);
	}

	private static String categoryIcon(Category cat) {
		return switch (cat) {
			case HUD -> "◈";
			case COMBAT -> "⚔";
			case WORLD -> "✦";
			case PLAYER -> "♟";
			case THEME -> "☀";
		};
	}

	private static String keyName(int keyCode) {
		if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) return "RSHIFT";
		if (keyCode == GLFW.GLFW_KEY_LEFT_SHIFT) return "LSHIFT";
		if (keyCode == GLFW.GLFW_KEY_RIGHT_CONTROL) return "RCTRL";
		if (keyCode == GLFW.GLFW_KEY_LEFT_ALT) return "LALT";
		return InputUtil.Type.KEYSYM.createFromCode(keyCode).getLocalizedText().getString().toUpperCase(Locale.ROOT);
	}

	private static String trimText(String txt, float maxW, float scale) {
		if (FontRenderer2D.widthScaled(txt, scale, FontRenderer2D.Weight.MEDIUM) <= maxW) return txt;
		String s = txt;
		while (s.length() > 1 && FontRenderer2D.widthScaled(s + "…", scale, FontRenderer2D.Weight.MEDIUM) > maxW) {
			s = s.substring(0, s.length() - 1);
		}
		return s + "…";
	}

	private static List<String> wrapText(String txt, float maxW, float scale, int maxLines) {
		List<String> lines = new ArrayList<>();
		if (txt == null || txt.isBlank()) return lines;
		String[] words = txt.split("\\s+");
		StringBuilder cur = new StringBuilder();
		for (String w : words) {
			String cand = cur.isEmpty() ? w : cur + " " + w;
			if (FontRenderer2D.widthScaled(cand, scale, FontRenderer2D.Weight.MEDIUM) > maxW && !cur.isEmpty()) {
				lines.add(cur.toString());
				if (lines.size() >= maxLines) return lines;
				cur = new StringBuilder(w);
			} else {
				cur = new StringBuilder(cand);
			}
		}
		if (!cur.isEmpty() && lines.size() < maxLines) lines.add(cur.toString());
		return lines;
	}

	private static float[] argbToHsb(int argb) {
		int r = (argb >> 16) & 0xFF;
		int g = (argb >> 8) & 0xFF;
		int b = argb & 0xFF;
		int max = Math.max(r, Math.max(g, b));
		int min = Math.min(r, Math.min(g, b));
		float v = max / 255.0f;
		float s = max == 0 ? 0.0f : (max - min) / (float) max;
		float h = 0.0f;
		if (max != min) {
			float d = max - min;
			if (max == r) h = (g - b) / d + (g < b ? 6.0f : 0.0f);
			else if (max == g) h = (b - r) / d + 2.0f;
			else h = (r - g) / d + 4.0f;
			h /= 6.0f;
		}
		return new float[]{h, s, v};
	}

	private static boolean blink() {
		return ((System.currentTimeMillis() / 500L) & 1L) == 0L;
	}

	private static boolean inRect(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
