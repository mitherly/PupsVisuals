package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.AmbienceModule;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
public class BiomeMixin {
	@Inject(method = "hasPrecipitation", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$forceSnowHasPrecipitation(CallbackInfoReturnable<Boolean> cir) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb != null && amb.isEnabled() && amb.weather.is("Snow")) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "getPrecipitation", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$forceSnowPrecipitation(BlockPos pos, int seaLevel, CallbackInfoReturnable<Biome.Precipitation> cir) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb != null && amb.isEnabled() && amb.weather.is("Snow")) {
			cir.setReturnValue(Biome.Precipitation.SNOW);
		}
	}
}
