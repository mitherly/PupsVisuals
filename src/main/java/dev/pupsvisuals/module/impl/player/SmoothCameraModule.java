package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.anim.Animation;

public class SmoothCameraModule extends Module {
	public final NumberSetting distance = addSetting(new NumberSetting("Дистанция F5", "Удаление камеры от третьего лица", 4.4, 2.5, 8.0, 0.2));
	public final BooleanSetting smoothF5 = addSetting(new BooleanSetting("Плавный F5", "Плавный выезд камеры при переключении вида", true));

	private final Animation distAnim = new Animation(0.0, 10.0);
	private boolean wasThirdPerson = false;

	public SmoothCameraModule() {
		super("SmoothCamera", "Плавный выезд F5-камеры и настройка дистанции третьего лица", Category.PLAYER, false);
	}

	public float getAnimatedDistance(float vanillaDistance) {
		if (!isEnabled()) {
			wasThirdPerson = true;
			return vanillaDistance;
		}
		float target = distance.getFloat();
		if (!wasThirdPerson) {
			distAnim.snap(0.4);
			wasThirdPerson = true;
		}
		if (smoothF5.isEnabled()) {
			distAnim.setTarget(target);
			return (float) distAnim.update();
		}
		distAnim.snap(target);
		return target;
	}

	public void resetFirstPerson() {
		wasThirdPerson = false;
	}
}
