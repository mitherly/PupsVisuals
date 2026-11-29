package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.FreelookModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityLookMixin {
	@Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$freelookMouse(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || (Object) this != mc.player) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		FreelookModule fl = app.getModuleManager().get(FreelookModule.class);
		if (fl != null && fl.isFreelooking()) {
			fl.addDelta(cursorDeltaX, cursorDeltaY);
			ci.cancel();
		}
	}
}
