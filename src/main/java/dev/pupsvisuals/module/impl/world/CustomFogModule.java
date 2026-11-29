package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;

public class CustomFogModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting("Режим", "Мягкий горизонт без обрезания неба или плотная дымка", "Soft Horizon", "Soft Horizon", "Atmospheric", "No Fog"));
	public final NumberSetting startDist = addSetting(new NumberSetting("Начало", "Дистанция начала тумана", 48.0, 2.0, 180.0, 2.0));
	public final NumberSetting endDist = addSetting(new NumberSetting("Конец", "Дистанция полного растворения", 145.0, 12.0, 280.0, 4.0));
	public final NumberSetting blendStrength = addSetting(new NumberSetting("Плотность", "Прозрачность тумана (1.0 = густой)", 0.72, 0.15, 1.0, 0.05));
	public final BooleanSetting syncWithSky = addSetting(new BooleanSetting("Цвет как у неба", "Убирает шов между туманом и небом из Ambience", true));
	public final BooleanSetting syncTheme = addSetting(new BooleanSetting("Цвет темы", "Брать оттенок текущей темы", true));
	public final ColorSetting fogColor = addSetting(new ColorSetting("Цвет тумана", "Свой цвет тумана", 0xFF6B5CE7));
	public final BooleanSetting clearWater = addSetting(new BooleanSetting("Чистая вода", "Увеличивает дальность видимости под водой", true));
	public final BooleanSetting clearNether = addSetting(new BooleanSetting("Чистый Незер", "Убирает близкий удушающий туман в Аду", true));

	public CustomFogModule() {
		super("CustomFog", "Плавный цветной туман без резких границ на небе и в Незере", Category.WORLD, false);
		booleanShowRules();
	}

	private void booleanShowRules() {
		startDist.visibleWhen(() -> !mode.is("No Fog"));
		endDist.visibleWhen(() -> !mode.is("No Fog"));
		blendStrength.visibleWhen(() -> !mode.is("No Fog"));
		syncWithSky.visibleWhen(() -> !mode.is("No Fog"));
		syncTheme.visibleWhen(() -> !mode.is("No Fog"));
		fogColor.visibleWhen(() -> !mode.is("No Fog") && !syncTheme.isEnabled());
	}

	public int resolveEffectiveColor() {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return fogColor.getEffectiveColor();

		if (syncWithSky.isEnabled()) {
			AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
			if (amb != null && amb.isEnabled() && !amb.skyPreset.is("Vanilla")) {
				return amb.resolveHorizonColor();
			}
		}

		ThemeManager tm = app.getThemeManager();
		int base = syncTheme.isEnabled() ? ColorUtils.lerp(tm.getPrimary(), tm.getSecondary(), 0.35f) : fogColor.getEffectiveColor();
		// Soft Horizon blends base color gently so sky doesn't turn neon wall
		return mode.is("Soft Horizon") ? ColorUtils.lerp(0xFF0E1629, base, 0.55f) : base;
	}
}
