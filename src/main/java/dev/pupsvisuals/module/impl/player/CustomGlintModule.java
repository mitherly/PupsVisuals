package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import org.joml.Vector4f;

public class CustomGlintModule extends Module {
	public final ModeSetting colorMode = addSetting(new ModeSetting("Цвет", "Источник цвета перелива зачарований", "Theme", "Theme", "Custom", "Rainbow"));
	public final ColorSetting customColor = addSetting(new ColorSetting("Свой цвет", "Пользовательский оттенок перелива", 0xFFA855F7));
	public final NumberSetting speed = addSetting(new NumberSetting("Скорость", "Скорость движения блика", 1.2, 0.2, 3.0, 0.1));
	public final NumberSetting strength = addSetting(new NumberSetting("Яркость", "Насыщенность свечения зачарования", 1.0, 0.2, 1.5, 0.05));
	public final NumberSetting patternScale = addSetting(new NumberSetting("Масштаб узора", "Крупность сетки бликов", 1.0, 0.4, 2.2, 0.1));

	public CustomGlintModule() {
		super("GlintFX", "Кастомный цвет, скорость и яркость перелива зачарованных предметов и брони", Category.PLAYER, false);
		customColor.visibleWhen(() -> colorMode.is("Custom"));
	}

	public static boolean isGlintLayer(RenderLayer layer) {
		return layer == RenderLayers.glint()
			|| layer == RenderLayers.glintTranslucent()
			|| layer == RenderLayers.entityGlint()
			|| layer == RenderLayers.armorEntityGlint();
	}

	public Vector4f getTintColorModulator() {
		int argb;
		if (colorMode.is("Rainbow")) {
			float hue = (System.currentTimeMillis() % 4500L) / 4500.0f;
			argb = ColorUtils.hsbToRgb(hue, 0.80f, 1.0f, 255);
		} else if (colorMode.is("Custom")) {
			argb = customColor.getEffectiveColor();
		} else {
			PupsVisuals app = PupsVisuals.get();
			ThemeManager tm = app != null ? app.getThemeManager() : null;
			if (tm != null) {
				double wave = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 0.0022);
				argb = ColorUtils.lerp(tm.getPrimary(), tm.getSecondary(), (float) wave);
			} else {
				argb = 0xFFA855F7;
			}
		}

		float s = strength.getFloat();
		float r = ((argb >> 16) & 0xFF) / 255.0f * s;
		float g = ((argb >> 8) & 0xFF) / 255.0f * s;
		float b = (argb & 0xFF) / 255.0f * s;
		return new Vector4f(r, g, b, 1.0f);
	}
}
