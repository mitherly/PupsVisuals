package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.client.render.state.WeatherRenderState;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WeatherRendering.class)
public class WeatherRenderingMixin {
	@Inject(method = "buildPrecipitationPieces", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$skipHeavyWeather(
		World world,
		int ticks,
		float tickProgress,
		Vec3d pos,
		WeatherRenderState state,
		CallbackInfo ci
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt != null && opt.isEnabled() && opt.reduceWeather.isEnabled()) {
			ci.cancel();
		}
	}
}
