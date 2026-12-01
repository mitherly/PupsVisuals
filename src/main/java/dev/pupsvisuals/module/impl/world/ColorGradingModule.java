package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;

public class ColorGradingModule extends Module {
	public final ModeSetting preset = addSetting(new ModeSetting(
		"Пресет", "Готовая цветовая схема изображения",
		"Filmic ACES", "Filmic ACES", "Warm Sunset", "Cold Nordic", "Soft Vibrant", "Dreamy Silk", "Custom"
	));
	public final NumberSetting contrast = addSetting(new NumberSetting("Контраст", "Контрастность теней и светов", 1.06, 0.75, 1.35, 0.02));
	public final NumberSetting saturation = addSetting(new NumberSetting("Насыщенность", "Общая насыщенность цветов", 1.12, 0.50, 1.55, 0.02));
	public final NumberSetting vibrance = addSetting(new NumberSetting("Сочность", "Мягкое усиление тусклых оттенков", 0.25, 0.0, 0.80, 0.05));
	public final NumberSetting warmth = addSetting(new NumberSetting("Температура", "Тёплый закатный или холодный оттенок", 0.08, -0.50, 0.50, 0.04));
	public final NumberSetting vignette = addSetting(new NumberSetting("Виньетка", "Мягкое затемнение по краям экрана", 0.14, 0.0, 0.50, 0.02));

	public ColorGradingModule() {
		super("ColorGrading", "Кинематографичная цветокоррекция (ACES, закат, скандинавский, кастом)", Category.WORLD, false);
		contrast.visibleWhen(() -> preset.is("Custom"));
		saturation.visibleWhen(() -> preset.is("Custom"));
		vibrance.visibleWhen(() -> preset.is("Custom"));
		warmth.visibleWhen(() -> preset.is("Custom"));
	}

	public float[] resolveShaderParams() {
		float vig = vignette.getFloat();
		return switch (preset.getValue()) {
			case "Warm Sunset" -> new float[] {1.16f, 1.07f, 0.28f, 0.58f, 0.32f, vig, 0.012f};
			case "Cold Nordic" -> new float[] {0.94f, 1.09f, -0.32f, 0.65f, 0.18f, vig, 0.004f};
			case "Soft Vibrant" -> new float[] {1.22f, 1.03f, 0.05f, 0.28f, 0.42f, vig, 0.015f};
			case "Dreamy Silk" -> new float[] {1.10f, 0.96f, 0.14f, 0.40f, 0.24f, vig * 0.75f, 0.032f};
			case "Custom" -> new float[] {
				saturation.getFloat(),
				contrast.getFloat(),
				warmth.getFloat(),
				0.48f,
				vibrance.getFloat(),
				vig,
				0.008f
			};
			default -> new float[] {1.10f, 1.06f, 0.04f, 0.72f, 0.22f, vig, 0.006f}; // Filmic ACES
		};
	}
}
