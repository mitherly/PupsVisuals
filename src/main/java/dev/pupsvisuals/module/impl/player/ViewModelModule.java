package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;

public class ViewModelModule extends Module {
	public final NumberSetting mainX = addSetting(new NumberSetting("Main X", "Смещение правой руки по X", 0.0, -0.8, 0.8, 0.02));
	public final NumberSetting mainY = addSetting(new NumberSetting("Main Y", "Смещение правой руки по Y", -0.04, -0.8, 0.8, 0.02));
	public final NumberSetting mainZ = addSetting(new NumberSetting("Main Z", "Смещение правой руки по Z", -0.1, -0.8, 0.8, 0.02));
	public final NumberSetting mainScale = addSetting(new NumberSetting("Scale", "Размер предмета в руке", 0.88, 0.4, 1.5, 0.02));
	public final NumberSetting rotX = addSetting(new NumberSetting("Rot X", "Поворот по X", 0.0, -90.0, 90.0, 1.0, "°"));
	public final NumberSetting rotY = addSetting(new NumberSetting("Rot Y", "Поворот по Y", 0.0, -90.0, 90.0, 1.0, "°"));
	public final NumberSetting rotZ = addSetting(new NumberSetting("Rot Z", "Поворот по Z", 0.0, -90.0, 90.0, 1.0, "°"));
	public final NumberSetting offX = addSetting(new NumberSetting("Off X", "Смещение левой руки по X", 0.0, -0.8, 0.8, 0.02));
	public final NumberSetting offY = addSetting(new NumberSetting("Off Y", "Смещение левой руки по Y", -0.02, -0.8, 0.8, 0.02));
	public final NumberSetting offZ = addSetting(new NumberSetting("Off Z", "Смещение левой руки по Z", 0.0, -0.8, 0.8, 0.02));

	public ViewModelModule() {
		super("ViewModel", "Позиция, размер и поворот рук и предметов", Category.PLAYER, false);
	}
}
