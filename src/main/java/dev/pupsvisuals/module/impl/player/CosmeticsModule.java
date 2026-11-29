package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.CapeManager;

import java.util.List;

public class CosmeticsModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting(
		"Модель", "Выбор 3D модельки косметики на игроке",
		"Claude Back",
		"Claude Back", "PV Glass Cape", "Custom Cape", "Samurai Hat", "Katana Back", "Angel Halo", "Oni Mask", "Orbiting Blades", "Angel Wings", "Demon Horns", "Cat Ears", "Cyber Crown", "Companion Drone"
	));
	public final ModeSetting customCapeFile;
	public final BooleanSetting capeWavePhysics = addSetting(new BooleanSetting("Физика ткани", "Многосегментная волна плаща на ветру", true));
	public final NumberSetting scale = addSetting(new NumberSetting("Масштаб", "Размер 3D модели", 1.0, 0.6, 1.6, 0.05));
	public final BooleanSetting claudeBrandColors = addSetting(new BooleanSetting("Цвета Claude", "Фирменный терракотовый значок Claude AI", true));
	public final BooleanSetting syncTheme = addSetting(new BooleanSetting("Цвет темы", "Использовать цвета текущей темы", true));
	public final ColorSetting customColor = addSetting(new ColorSetting("Свой цвет", "Цвет модели косметики", 0xFF8B5CF6));
	public final BooleanSetting emissive = addSetting(new BooleanSetting("Свечение модели", "Яркое свечение модели в темноте", true));
	public final BooleanSetting firstPerson = addSetting(new BooleanSetting("Для всех игроков", "Показывать косметику также на других игроках", false));

	public CosmeticsModule() {
		super("Cosmetics", "Кастомные 3D модели и своя папка плащей (.minecraft/capes)", Category.PLAYER, false);
		List<String> capes = CapeManager.refreshAndList();
		this.customCapeFile = addSetting(new ModeSetting("Файл плаща", "PNG файл из папки capes/", capes.get(0), capes.toArray(new String[0])));
		customCapeFile.visibleWhen(() -> mode.is("Custom Cape"));
		capeWavePhysics.visibleWhen(() -> mode.is("Custom Cape") || mode.is("PV Glass Cape"));
		claudeBrandColors.visibleWhen(() -> mode.is("Claude Back"));
		customColor.visibleWhen(() -> !syncTheme.isEnabled() && !mode.is("Custom Cape") && !(mode.is("Claude Back") && claudeBrandColors.isEnabled()));
	}

	public void refreshCapes() {
		customCapeFile.setModes(CapeManager.refreshAndList());
	}
}
