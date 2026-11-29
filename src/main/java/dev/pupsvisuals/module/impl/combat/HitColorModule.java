package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;

public class HitColorModule extends Module {
	public final BooleanSetting syncTheme = addSetting(new BooleanSetting("Цвет темы", "Использовать акцент текущей темы", true));
	public final ColorSetting color = addSetting(new ColorSetting("Цвет урона", "Цвет подсветки при получении удара", 0x99F43F5E));

	public HitColorModule() {
		super("HitColor", "Красивая подсветка сущности при получении урона", Category.COMBAT, true);
		color.visibleWhen(() -> !syncTheme.isEnabled());
	}
}
