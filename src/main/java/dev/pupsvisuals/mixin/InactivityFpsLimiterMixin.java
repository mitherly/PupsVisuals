package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.InactivityFpsLimiter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InactivityFpsLimiter.class)
public class InactivityFpsLimiterMixin {
	@Shadow
	@Final
	private MinecraftClient client;

	@Inject(method = "update", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$limitUnfocusedFps(CallbackInfoReturnable<Integer> cir) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled() || !opt.unfocusedFpsLimit.isEnabled()) return;
		if (client != null && client.getWindow() != null && !client.getWindow().isMinimized() && !client.isWindowFocused()) {
			cir.setReturnValue(15);
		}
	}
}
