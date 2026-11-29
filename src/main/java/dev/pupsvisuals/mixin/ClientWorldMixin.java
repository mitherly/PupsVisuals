package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientWorld.class)
public class ClientWorldMixin {
	@Inject(method = "doRandomBlockDisplayTicks", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$throttleAmbientBlockTicks(int centerX, int centerY, int centerZ, CallbackInfo ci) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt != null && opt.isEnabled() && !opt.shouldRunAmbientBlockTick()) {
			ci.cancel();
		}
	}
}
