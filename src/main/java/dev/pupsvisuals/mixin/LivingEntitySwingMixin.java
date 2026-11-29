package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.SwingAnimationModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public class LivingEntitySwingMixin {
	@Inject(method = "getHandSwingDuration", at = @At("RETURN"), cancellable = true)
	private void pupsvisuals$swingSpeed(CallbackInfoReturnable<Integer> cir) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || (Object) this != mc.player) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		SwingAnimationModule sa = app.getModuleManager().get(SwingAnimationModule.class);
		if (sa != null && sa.isEnabled()) {
			float spd = Math.max(0.25f, sa.speed.getFloat());
			int scaled = Math.max(2, Math.round(cir.getReturnValue() / spd));
			cir.setReturnValue(scaled);
		}
	}
}
