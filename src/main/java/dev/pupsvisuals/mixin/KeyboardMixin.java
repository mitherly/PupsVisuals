package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.FreelookModule;
import dev.pupsvisuals.module.impl.player.ZoomModule;
import net.minecraft.client.Keyboard;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.KeyInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Keyboard.class)
public class KeyboardMixin {
	@Inject(method = "onKey", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$onKey(long window, int action, KeyInput input, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (window != mc.getWindow().getHandle()) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		int key = input.key();
		ZoomModule zoom = app.getModuleManager().get(ZoomModule.class);
		if (zoom != null && key == zoom.holdKey.getKey()) {
			if (mc.currentScreen == null && action == GLFW.GLFW_PRESS) {
				zoom.updateHoldState(true);
			} else if (action == GLFW.GLFW_RELEASE) {
				zoom.updateHoldState(false);
			}
		}

		FreelookModule freelook = app.getModuleManager().get(FreelookModule.class);
		if (freelook != null && key == freelook.holdKey.getKey()) {
			if (mc.currentScreen == null && action == GLFW.GLFW_PRESS) {
				freelook.setActive(true);
			} else if (action == GLFW.GLFW_RELEASE) {
				freelook.setActive(false);
			}
		}

		if (action == GLFW.GLFW_PRESS && mc.currentScreen == null) {
			if (app.handleKeyPress(key)) {
				ci.cancel();
			}
		}
	}
}
