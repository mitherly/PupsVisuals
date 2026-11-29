package dev.pupsvisuals.module.impl.theme;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.ui.gui.QuickWheelScreen;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

public class QuickWheelModule extends Module {
	public QuickWheelModule() {
		super("QuickWheel", "Радиальное колесо быстрого выбора пресетов, профилей и косметики", Category.THEME, false);
		setKeyCode(GLFW.GLFW_KEY_G);
	}

	@Override
	protected void onEnable() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen == null && mc.player != null) {
			mc.setScreen(new QuickWheelScreen());
		}
		setEnabledSilent(false);
	}
}
