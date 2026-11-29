package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.util.anim.Animation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BowItem;
import net.minecraft.item.TridentItem;
import org.lwjgl.glfw.GLFW;

public class ZoomModule extends Module {
	public final NumberSetting targetFov = addSetting(new NumberSetting("FOV приближения", "Угол обзора при приближении", 24.0, 8.0, 55.0, 1.0, "°"));
	public final BooleanSetting bowZoom = addSetting(new BooleanSetting("Зум лука/трезубца", "Плавное приближение при натяжении тетивы", true));
	public final BooleanSetting smoothCamera = addSetting(new BooleanSetting("Плавная камера", "Сглаживать движение мыши при зуме", true));
	public final BindSetting holdKey = addSetting(new BindSetting("Клавиша зума", "Удерживайте для приближения", GLFW.GLFW_KEY_C));

	private final Animation zoomAnim = new Animation(0.0, 14.0);
	private final Animation bowAnim = new Animation(0.0, 8.0);
	private boolean zooming = false;

	public ZoomModule() {
		super("Zoom", "Плавное приближение камеры на клавишу и при натяжении лука", Category.PLAYER, true);
	}

	public void updateHoldState(boolean down) {
		zooming = isEnabled() && down;
	}

	public boolean isZooming() {
		return zooming || zoomAnim.getValue() > 0.01;
	}

	public float applyFov(float vanillaFov) {
		zoomAnim.setTarget(isEnabled() && zooming ? 1.0 : 0.0);
		float keyT = (float) zoomAnim.update();

		float bowTarget = 0.0f;
		if (isEnabled() && bowZoom.isEnabled()) {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player != null && mc.player.isUsingItem()
				&& (mc.player.getActiveItem().getItem() instanceof BowItem || mc.player.getActiveItem().getItem() instanceof TridentItem)) {
				bowTarget = Math.min(1.0f, mc.player.getItemUseTime() / 20.0f);
			}
		}
		bowAnim.setTarget(bowTarget);
		float bowT = (float) bowAnim.update();

		float fov = vanillaFov;
		if (bowT > 0.005f) {
			fov = fov + ((vanillaFov * 0.72f) - fov) * bowT;
		}
		if (keyT > 0.005f) {
			fov = fov + (targetFov.getFloat() - fov) * keyT;
		}
		return fov;
	}
}
