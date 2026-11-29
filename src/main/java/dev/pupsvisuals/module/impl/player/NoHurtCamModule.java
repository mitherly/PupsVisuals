package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;

public class NoHurtCamModule extends Module {
	public final NumberSetting strength = addSetting(new NumberSetting("Тряска", "Оставшаяся сила тряски (0 = нет)", 0.0, 0.0, 1.0, 0.05));

	public NoHurtCamModule() {
		super("NoHurtCam", "Убирает или ослабляет тряску камеры при получении урона", Category.PLAYER, true);
	}
}
