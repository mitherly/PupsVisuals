package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.AmbienceModule;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(World.class)
public class WorldMixin {
	@Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$timeOfDay(CallbackInfoReturnable<Long> cir) {
		if (!((Object) this instanceof ClientWorld)) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb != null && amb.isEnabled()) {
			cir.setReturnValue(amb.getTargetTimeOfDay());
		}
	}

	@Inject(method = "getRainGradient", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$rainGradient(float tickProgress, CallbackInfoReturnable<Float> cir) {
		if (!((Object) this instanceof ClientWorld)) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb != null && amb.isEnabled() && !amb.weather.is("Vanilla")) {
			cir.setReturnValue(amb.weather.is("Clear") ? 0.0f : 1.0f);
		}
	}

	@Inject(method = "getThunderGradient", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$thunderGradient(float tickProgress, CallbackInfoReturnable<Float> cir) {
		if (!((Object) this instanceof ClientWorld)) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb != null && amb.isEnabled() && !amb.weather.is("Vanilla")) {
			cir.setReturnValue(amb.weather.is("Thunder") ? 1.0f : 0.0f);
		}
	}
}
