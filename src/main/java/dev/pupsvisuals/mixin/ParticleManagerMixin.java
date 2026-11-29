package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.client.particle.ParticleRenderer;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Queue;

@Mixin(ParticleManager.class)
public class ParticleManagerMixin {
	@Shadow
	private Map<ParticleTextureSheet, ParticleRenderer<?>> particles;

	@Shadow
	private Queue<Particle> newParticles;

	@Inject(
		method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
		at = @At("HEAD"),
		cancellable = true
	)
	private void pupsvisuals$cullParticleSpawn(
		ParticleEffect parameters,
		double x, double y, double z,
		double velocityX, double velocityY, double velocityZ,
		CallbackInfoReturnable<Particle> cir
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled()) return;
		if (!opt.shouldSpawnParticleAt(x, y, z) || pupsvisuals$countParticles() >= opt.maxParticles.getValue().intValue()) {
			cir.setReturnValue(null);
		}
	}

	@Inject(
		method = "addParticle(Lnet/minecraft/client/particle/Particle;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void pupsvisuals$capDirectParticle(Particle particle, CallbackInfo ci) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled()) return;
		if (pupsvisuals$countParticles() >= opt.maxParticles.getValue().intValue()) {
			ci.cancel();
		}
	}

	@Unique
	private int pupsvisuals$countParticles() {
		int total = newParticles != null ? newParticles.size() : 0;
		if (particles != null) {
			for (ParticleRenderer<?> renderer : particles.values()) {
				total += renderer.size();
			}
		}
		return total;
	}
}
