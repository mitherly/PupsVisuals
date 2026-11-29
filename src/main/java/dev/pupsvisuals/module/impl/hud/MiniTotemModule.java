package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;

public class MiniTotemModule extends Module {
	public final NumberSetting totemScale = addSetting(new NumberSetting("Размер тотема", "Масштаб 3D-анимации срабатывания тотема", 0.42, 0.15, 1.0, 0.05));
	public final NumberSetting offsetX = addSetting(new NumberSetting("Сдвиг X", "Смещение тотема влево/вправо от центра", 0.52, -0.85, 0.85, 0.05));
	public final NumberSetting offsetY = addSetting(new NumberSetting("Сдвиг Y", "Смещение тотема вниз/вверх от центра", -0.35, -0.75, 0.75, 0.05));

	public MiniTotemModule() {
		super("MiniTotem", "Компактная анимация сработавшего тотема в углу без перекрытия экрана", Category.HUD, false);
	}
}
