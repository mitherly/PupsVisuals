package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.SoundVisualizerModule;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundSystem;
import net.minecraft.sound.SoundCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public class SoundManagerMixin {
	@Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;)Lnet/minecraft/client/sound/SoundSystem$PlayResult;", at = @At("RETURN"))
	private void pupsvisuals$onPlay(SoundInstance sound, CallbackInfoReturnable<SoundSystem.PlayResult> cir) {
		pupsvisuals$forwardSound(sound);
	}

	@Inject(method = "play(Lnet/minecraft/client/sound/SoundInstance;I)V", at = @At("RETURN"))
	private void pupsvisuals$onPlayDelayed(SoundInstance sound, int delay, CallbackInfo ci) {
		pupsvisuals$forwardSound(sound);
	}

	@Unique
	private static void pupsvisuals$forwardSound(SoundInstance sound) {
		if (sound == null) return;
		SoundCategory cat = sound.getCategory();
		if (cat == SoundCategory.MUSIC || cat == SoundCategory.AMBIENT || cat == SoundCategory.UI) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		float vol = sound.getSound() != null ? sound.getVolume() : 1.0f;
		SoundVisualizerModule viz = app.getModuleManager().get(SoundVisualizerModule.class);
		if (viz != null && viz.isEnabled()) {
			viz.onSoundPlay(sound.getId(), cat, vol, sound.getX(), sound.getY(), sound.getZ());
		}
	}
}
