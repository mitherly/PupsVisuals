package dev.pupsvisuals.module.impl.theme;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.color.ThemePreset;
import dev.pupsvisuals.util.i18n.Lang;
import org.lwjgl.glfw.GLFW;

public class ClickGuiModule extends Module {
	public final ModeSetting hudStyle = addSetting(new ModeSetting(
		"Стиль HUD", "Оформление всех карточек (Clean Dark, Liquid Glass и др.)",
		"Clean Dark",
		"Clean Dark", "Liquid Glass", "Pulse Glass", "Neon Outline", "Minimal Solid"
	));
	public final ModeSetting themePreset = addSetting(new ModeSetting(
		"Пресет темы", "Цветовая схема интерфейса",
		"Midnight Pulse",
		"Midnight Pulse", "Pure Dark", "Dark Azure", "AMOLED", "Pulse Violet", "iOS Ice", "Rival Crimson", "Cyber Mint", "Frost Blue", "Sunset Gold", "Obsidian"
	));
	public final BooleanSetting customColors = addSetting(new BooleanSetting("Свои цвета", "Переопределить акцентные цвета", false));
	public final ColorSetting primaryColor = addSetting(new ColorSetting("Основной цвет", "Первый акцентный цвет", 0xFF8B5CF6));
	public final ColorSetting secondaryColor = addSetting(new ColorSetting("Второй цвет", "Второй цвет градиента", 0xFF38BDF8));
	public final NumberSetting panelAlpha = addSetting(new NumberSetting("Прозрачность", "Прозрачность карточек и меню", 0.88, 0.35, 1.0, 0.02));
	public final NumberSetting cornerRadius = addSetting(new NumberSetting("Скругление", "Радиус углов карточек", 7.0, 2.0, 14.0, 0.5));
	public final NumberSetting glowIntensity = addSetting(new NumberSetting("Свечение", "Сила свечения UI", 0.08, 0.0, 1.5, 0.05));
	public final BooleanSetting animatedGradient = addSetting(new BooleanSetting("Анимация цвета", "Плавный перелив градиента", false));
	public final BooleanSetting animatedBorders = addSetting(new BooleanSetting("Бегущий контур", "Перелив обводки карточек", false));
	public final ModeSetting fontStyle = addSetting(new ModeSetting("Шрифт", "Стиль шрифта интерфейса", "Montserrat", "Montserrat", "Montserrat Bold", "Vanilla Clean"));
	public final NumberSetting fontScale = addSetting(new NumberSetting("Размер шрифта", "Множитель кегля текста", 1.0, 0.85, 1.18, 0.02));
	public final BooleanSetting textShadow = addSetting(new BooleanSetting("Тень текста", "Тень под буквами в HUD и меню", false));
	public final BooleanSetting customMenu = addSetting(new BooleanSetting("Кастом меню", "iOS Liquid Glass главное меню с часами и обоями", true));
	public final ModeSetting wallpaperPreset = addSetting(new ModeSetting("Обои меню", "Анимированные обои главного экрана", "iOS Ocean", "iOS Ocean", "Dynamic Violet", "Sunset Bloom", "Midnight Aurora"));
	public final BooleanSetting blurBackground = addSetting(new BooleanSetting("Размытие фона", "Эффект матового стекла в меню (может снижать FPS)", false));
	public final ModeSetting language = addSetting(new ModeSetting("Язык", "Язык интерфейса и HUD", "RU", "RU", "EN"));

	public ClickGuiModule() {
		super("ClickGUI", "Главное меню настройки визуалов и тем (Right Shift)", Category.THEME, false);
		setKeyCode(GLFW.GLFW_KEY_RIGHT_SHIFT);
		primaryColor.visibleWhen(customColors::isEnabled);
		secondaryColor.visibleWhen(customColors::isEnabled);
		wallpaperPreset.visibleWhen(customMenu::isEnabled);
	}

	public void syncThemeToManager() {
		ThemeManager tm = PupsVisuals.get().getThemeManager();
		for (ThemePreset preset : ThemePreset.values()) {
			if (preset.displayName.equalsIgnoreCase(themePreset.getValue())) {
				tm.setPreset(preset);
				break;
			}
		}
		for (ThemeManager.HudStyle s : ThemeManager.HudStyle.values()) {
			if (s.displayName.equalsIgnoreCase(hudStyle.getValue())) {
				tm.setHudStyle(s);
				break;
			}
		}
		for (ThemeManager.FontStyle f : ThemeManager.FontStyle.values()) {
			if (f.displayName.equalsIgnoreCase(fontStyle.getValue())) {
				tm.setFontStyle(f);
				break;
			}
		}
		tm.setUseCustomAccent(customColors.isEnabled());
		tm.setCustomPrimary(primaryColor.getEffectiveColor());
		tm.setCustomSecondary(secondaryColor.getEffectiveColor());
		tm.setPanelAlpha(panelAlpha.getFloat());
		tm.setCornerRadius(cornerRadius.getFloat());
		tm.setGlowIntensity(glowIntensity.getFloat());
		tm.setAnimatedGradient(animatedGradient.isEnabled());
		tm.setAnimatedBorders(animatedBorders.isEnabled());
		tm.setFontScale(fontScale.getFloat());
		tm.setTextShadow(textShadow.isEnabled());
		tm.setWallpaperPreset(switch (wallpaperPreset.getValue()) {
			case "Dynamic Violet" -> 1;
			case "Sunset Bloom" -> 2;
			case "Midnight Aurora" -> 3;
			default -> 0;
		});
		tm.setLanguage("EN".equalsIgnoreCase(language.getValue()) ? Lang.Language.EN : Lang.Language.RU);
	}
}
