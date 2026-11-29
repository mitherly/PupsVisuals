package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;

public class NoOverlayModule extends Module {
	public final BooleanSetting lowFire = addSetting(new BooleanSetting("Низкий огонь", "Опускает пламя на экране для обзора в PvP", true));
	public final NumberSetting fireOffset = addSetting(new NumberSetting("Смещение огня", "Насколько опустить огонь вниз", 0.30, 0.05, 0.55, 0.02));
	public final BooleanSetting hideFire = addSetting(new BooleanSetting("Убрать огонь", "Полностью скрыть 2D огонь на экране", false));
	public final BooleanSetting noWater = addSetting(new BooleanSetting("Без оверлея воды", "Убирает синюю плёнку под водой", true));
	public final BooleanSetting noInWall = addSetting(new BooleanSetting("Без застревания", "Убирает затемнение внутри блоков", true));
	public final BooleanSetting noPumpkin = addSetting(new BooleanSetting("Без тыквы", "Убирает оверлей надетой тыквы", true));
	public final BooleanSetting noPortal = addSetting(new BooleanSetting("Без портала", "Убирает искажение портала и тошноты", true));
	public final BooleanSetting noDarkness = addSetting(new BooleanSetting("Без тьмы Вардена", "Убирает эффект затемнения экрана от Вардена", true));

	public NoOverlayModule() {
		super("NoOverlay", "Убирает мешающие оверлеи (огонь, тыква, вода, портал)", Category.COMBAT, true);
		fireOffset.visibleWhen(() -> lowFire.isEnabled() && !hideFire.isEnabled());
	}
}
