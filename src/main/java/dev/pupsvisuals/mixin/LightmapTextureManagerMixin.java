package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.combat.NoOverlayModule;
import dev.pupsvisuals.module.impl.world.FullbrightModule;
import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapTextureManager.class)
public abstract class LightmapTextureManagerMixin {
	@Shadow
	private boolean dirty;

	@Shadow
	protected abstract float getDarkness(LivingEntity entity, float delta, float timeOfDay);

	@Unique
	private boolean pupsvisuals$lastEnabled = false;

	@Inject(method = "update", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$markDirty(float tickProgress, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		FullbrightModule fb = app.getModuleManager().get(FullbrightModule.class);
		boolean now = fb != null && fb.isEnabled();
		boolean changed = (now != pupsvisuals$lastEnabled);
		if (changed) {
			pupsvisuals$lastEnabled = now;
			this.dirty = true;
			return;
		}
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (this.dirty && opt != null && opt.isEnabled() && !opt.shouldAllowLightmapUpdateNow()) {
			ci.cancel();
		}
	}

	@Redirect(
		method = "update",
		at = @At(value = "INVOKE", target = "Ljava/lang/Double;floatValue()F", ordinal = 1)
	)
	private float pupsvisuals$fullbrightGamma(Double instance) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			FullbrightModule fb = app.getModuleManager().get(FullbrightModule.class);
			if (fb != null && fb.isEnabled()) {
				return 18.0f;
			}
		}
		return instance.floatValue();
	}

	@Redirect(
		method = "update",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/LightmapTextureManager;getDarkness(Lnet/minecraft/entity/LivingEntity;FF)F")
	)
	private float pupsvisuals$noDarkness(LightmapTextureManager instance, LivingEntity entity, float delta, float timeOfDay) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
			if (no != null && no.isEnabled() && no.noDarkness.isEnabled()) {
				return 0.0f;
			}
		}
		return getDarkness(entity, delta, timeOfDay);
	}
}

