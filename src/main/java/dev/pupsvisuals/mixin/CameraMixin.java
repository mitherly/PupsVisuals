package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.FreelookModule;
import dev.pupsvisuals.module.impl.player.SmoothCameraModule;
import net.minecraft.client.render.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	protected abstract void setRotation(float yaw, float pitch);

	@Shadow
	private float clipToSpace(float desiredCameraDistance) {
		throw new AssertionError();
	}

	@Shadow
	private boolean thirdPerson;

	@Redirect(
		method = "update",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;setRotation(FF)V")
	)
	private void pupsvisuals$freelookRotation(Camera instance, float yaw, float pitch) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			if (!this.thirdPerson) {
				SmoothCameraModule sc = app.getModuleManager().get(SmoothCameraModule.class);
				if (sc != null) sc.resetFirstPerson();
			}
			FreelookModule fl = app.getModuleManager().get(FreelookModule.class);
			if (fl != null && fl.isFreelooking()) {
				this.setRotation(fl.getFreeYaw(), fl.getFreePitch());
				return;
			}
		}
		this.setRotation(yaw, pitch);
	}

	@Redirect(
		method = "update",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/Camera;clipToSpace(F)F")
	)
	private float pupsvisuals$smoothThirdPersonCamera(Camera instance, float desiredCameraDistance) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			SmoothCameraModule sc = app.getModuleManager().get(SmoothCameraModule.class);
			if (sc != null && sc.isEnabled()) {
				float dist = sc.getAnimatedDistance(desiredCameraDistance);
				return this.clipToSpace(dist);
			}
		}
		return this.clipToSpace(desiredCameraDistance);
	}
}
