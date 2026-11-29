package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

public class FreelookModule extends Module {
	public final BindSetting holdKey = addSetting(new BindSetting("Клавиша обзора", "Удерживайте для свободного обзора", GLFW.GLFW_KEY_LEFT_ALT));
	public final NumberSetting sensitivity = addSetting(new NumberSetting("Чувствительность", "Множитель поворота камеры", 1.0, 0.3, 2.0, 0.05));

	private boolean active = false;
	private float freeYaw = 0.0f;
	private float freePitch = 0.0f;

	public FreelookModule() {
		super("Freelook", "Свободный обзор камерой на 360° без поворота персонажа", Category.PLAYER, true);
	}

	public void setActive(boolean down) {
		if (!isEnabled()) {
			active = false;
			return;
		}
		if (down && !active) {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player != null) {
				freeYaw = mc.player.getYaw();
				freePitch = mc.player.getPitch();
				active = true;
			}
		} else if (!down) {
			active = false;
		}
	}

	public boolean isFreelooking() {
		return isEnabled() && active;
	}

	public void addDelta(double deltaX, double deltaY) {
		float sens = 0.15f * sensitivity.getFloat();
		freeYaw += (float) deltaX * sens;
		freePitch = MathHelper.clamp(freePitch + (float) deltaY * sens, -90.0f, 90.0f);
	}

	public float getFreeYaw() {
		return freeYaw;
	}

	public float getFreePitch() {
		return freePitch;
	}
}
