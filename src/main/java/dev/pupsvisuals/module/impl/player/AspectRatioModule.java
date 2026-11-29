package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;

public class AspectRatioModule extends Module {
	public final NumberSetting ratio = addSetting(new NumberSetting("Соотношение", "Множитель растяжения (1.0 = стандарт)", 1.25, 0.6, 2.2, 0.02));

	public AspectRatioModule() {
		super("AspectRatio", "Изменяет пропорции экрана (stretched PvP)", Category.PLAYER, false);
	}
}
