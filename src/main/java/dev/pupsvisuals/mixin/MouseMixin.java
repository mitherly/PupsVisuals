package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.KeystrokesModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mouse.class)
public class MouseMixin {
	@Inject(method = "onMouseButton", at = @At("HEAD"))
	private void pupsvisuals$onMouseButton(long window, MouseInput input, int action, CallbackInfo ci) {
		if (action != GLFW.GLFW_PRESS) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen != null || window != mc.getWindow().getHandle()) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		KeystrokesModule ks = app.getModuleManager().get(KeystrokesModule.class);
		if (ks != null && ks.isEnabled()) {
			ks.recordMouseClick(input.button());
		}

		dev.pupsvisuals.module.impl.combat.QuickPearlModule qp =
			app.getModuleManager().get(dev.pupsvisuals.module.impl.combat.QuickPearlModule.class);
		if (qp != null) {
			qp.onMouseButton(input.button());
		}
	}
}
