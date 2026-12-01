package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.AutoScreenshotModule;
import dev.pupsvisuals.module.impl.player.AspectRatioModule;
import dev.pupsvisuals.module.impl.player.NoHurtCamModule;
import dev.pupsvisuals.module.impl.player.ZoomModule;
import dev.pupsvisuals.render.PostShaderRenderer;
import dev.pupsvisuals.render.RenderStateBridge;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	@Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$tiltViewWhenHurt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoHurtCamModule noHurt = app.getModuleManager().get(NoHurtCamModule.class);
		if (noHurt != null && noHurt.isEnabled()) {
			float str = noHurt.strength.getFloat();
			if (str <= 0.02f) {
				ci.cancel();
			}
		}
	}

	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void pupsvisuals$getFov(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
		if (!changingFov) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) {
			RenderStateBridge.latestFovDeg = cir.getReturnValue();
			return;
		}
		ZoomModule zoom = app.getModuleManager().get(ZoomModule.class);
		float fov = zoom != null ? zoom.applyFov(cir.getReturnValue()) : cir.getReturnValue();
		RenderStateBridge.latestFovDeg = fov;
		if (zoom != null) {
			cir.setReturnValue(fov);
		}
	}

	@Inject(method = "getBasicProjectionMatrix", at = @At("RETURN"), cancellable = true)
	private void pupsvisuals$aspectRatio(float fovDegrees, CallbackInfoReturnable<Matrix4f> cir) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AspectRatioModule aspect = app.getModuleManager().get(AspectRatioModule.class);
		if (aspect != null && aspect.isEnabled()) {
			Matrix4f mat = cir.getReturnValue();
			float mul = aspect.ratio.getFloat();
			if (mul > 0.05f) {
				mat.m00(mat.m00() / mul);
			}
		}
	}

	@Inject(method = "bobView", at = @At("TAIL"))
	private void pupsvisuals$cameraTilt(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		dev.pupsvisuals.module.impl.player.CameraTiltModule tilt =
			app.getModuleManager().get(dev.pupsvisuals.module.impl.player.CameraTiltModule.class);
		if (tilt != null && tilt.isEnabled()) {
			tilt.applyCameraRoll(matrices);
		}
	}

	@Inject(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/render/WorldRenderer;drawEntityOutlinesFramebuffer()V",
			shift = At.Shift.AFTER
		)
	)
	private void pupsvisuals$worldPostProcess(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
		PostShaderRenderer.applyWorldPost();
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void pupsvisuals$afterRender(RenderTickCounter tickCounter, boolean tick, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		AutoScreenshotModule autoShot = app.getModuleManager().get(AutoScreenshotModule.class);
		if (autoShot != null && autoShot.isEnabled()) {
			autoShot.captureOnRenderEnd();
		}
	}
}
