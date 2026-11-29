package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;

public class ItemPhysicsModule extends Module {
	public final NumberSetting spinSpeed = addSetting(new NumberSetting("Вращение", "Скорость вращения лежащих предметов", 0.35, 0.0, 2.0, 0.05));

	public ItemPhysicsModule() {
		super("ItemPhysics", "Выброшенные предметы реалистично лежат плашмя на земле", Category.WORLD, true);
	}
}
