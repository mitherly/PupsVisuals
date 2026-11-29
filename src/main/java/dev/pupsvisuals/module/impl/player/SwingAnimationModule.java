package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;

public class SwingAnimationModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting("Стиль", "Режим анимации взмаха", "Smooth", "Smooth", "1.7 Block", "Spin", "Slap", "Vanilla"));
	public final NumberSetting speed = addSetting(new NumberSetting("Скорость", "Множитель скорости взмаха", 1.0, 0.3, 2.5, 0.05, "x"));
	public final NumberSetting power = addSetting(new NumberSetting("Амплитуда", "Сила размаха", 1.15, 0.4, 2.0, 0.05));

	public SwingAnimationModule() {
		super("SwingAnimation", "Плавные и стильные анимации удара рукой", Category.PLAYER, false);
	}
}
