package dev.pupsvisuals.module.impl.theme;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;

public class CleanMenusModule extends Module {
	public final BooleanSetting blurScreens = addSetting(new BooleanSetting("Блюр в инвентаре", "Мягкое размытие фона за контейнерами и инвентарём", true));
	public final BooleanSetting cleanLoading = addSetting(new BooleanSetting("Экран подключения", "Чистый экран входа на сервер и загрузки мира", true));
	public final BooleanSetting chatRedesign = addSetting(new BooleanSetting("Дизайн чата", "Скруглённая подложка под строками чата", true));
	public final BooleanSetting highlightMentions = addSetting(new BooleanSetting("Подсветка ника", "Выделение сообщений, где упоминается ваш ник", true));
	public final BooleanSetting collapseDuplicates = addSetting(new BooleanSetting("Скрывать повторы [xN]", "Объединение одинаковых подряд сообщений в чате", true));

	public CleanMenusModule() {
		super("CleanMenus", "Аккуратные экраны загрузки, размытие инвентаря и доработанный чат", Category.THEME, false);
	}
}
