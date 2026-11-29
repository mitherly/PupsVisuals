package dev.pupsvisuals.module.impl.theme;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;

public class CustomPauseMenuModule extends Module {
	public final BooleanSetting showStatsBadge = addSetting(new BooleanSetting("Статус в шапке", "Показывать FPS, профиль и текущий сервер в меню паузы", true));

	public CustomPauseMenuModule() {
		super("CustomPauseMenu", "Перерисованное меню паузы с быстрым доступом", Category.THEME, true);
	}
}
