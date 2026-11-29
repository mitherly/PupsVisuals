package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.AmbienceModule;
import dev.pupsvisuals.module.impl.world.CustomFogModule;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.ByteBuffer;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Shadow
	protected abstract void applyFog(ByteBuffer buffer, int bufPos, Vector4f fogColor, float environmentalStart, float environmentalEnd, float renderDistanceStart, float renderDistanceEnd, float skyEnd, float cloudEnd);

	@Shadow
	protected abstract CameraSubmersionType getCameraSubmersionType(Camera camera);

	@Unique
	private Vector4f pupsvisuals$overrideReturnColor = null;

	@Unique
	private boolean pupsvisuals$inWater = false;

	@Unique
	private boolean pupsvisuals$inNether = false;

	@Inject(
		method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
		at = @At("HEAD")
	)
	private void pupsvisuals$captureState(Camera camera, int viewDistance, RenderTickCounter tickCounter, float skyDarkness, ClientWorld world, CallbackInfoReturnable<Vector4f> cir) {
		pupsvisuals$overrideReturnColor = null;
		CameraSubmersionType sub = camera != null ? getCameraSubmersionType(camera) : CameraSubmersionType.NONE;
		pupsvisuals$inWater = (sub == CameraSubmersionType.WATER);
		pupsvisuals$inNether = (world != null && world.getRegistryKey() == World.NETHER);
	}

	@Redirect(
		method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/render/fog/FogRenderer;applyFog(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"
		)
	)
	private void pupsvisuals$overrideFog(
		FogRenderer instance,
		ByteBuffer buffer,
		int bufPos,
		Vector4f fogColor,
		float environmentalStart,
		float environmentalEnd,
		float renderDistanceStart,
		float renderDistanceEnd,
		float skyEnd,
		float cloudEnd
	) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) {
			this.applyFog(buffer, bufPos, fogColor, environmentalStart, environmentalEnd, renderDistanceStart, renderDistanceEnd, skyEnd, cloudEnd);
			return;
		}

		CustomFogModule fog = app.getModuleManager().get(CustomFogModule.class);
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);

		// If Ambience colors the sky/horizon even when CustomFog is disabled, blend horizon fog color cleanly
		if ((fog == null || !fog.isEnabled()) && amb != null && amb.isEnabled() && amb.syncFogWithSky.isEnabled() && !amb.skyPreset.is("Vanilla") && !pupsvisuals$inWater) {
			int col = amb.resolveHorizonColor();
			Vector4f matched = new Vector4f(ColorUtils.redF(col), ColorUtils.greenF(col), ColorUtils.blueF(col), 1.0f);
			pupsvisuals$overrideReturnColor = matched;
			this.applyFog(buffer, bufPos, matched, environmentalStart, environmentalEnd, renderDistanceStart, renderDistanceEnd, skyEnd, cloudEnd);
			return;
		}

		if (fog != null && fog.isEnabled()) {
			if (pupsvisuals$inWater && fog.clearWater.isEnabled()) {
				this.applyFog(buffer, bufPos, fogColor, Math.max(environmentalStart, 24.0f), Math.max(environmentalEnd, 85.0f), Math.max(renderDistanceStart, 40.0f), renderDistanceEnd, skyEnd, cloudEnd);
				return;
			}
			if (fog.mode.is("No Fog") || (pupsvisuals$inNether && fog.clearNether.isEnabled() && fog.mode.is("Soft Horizon"))) {
				float far = 20000.0f;
				if (amb != null && amb.isEnabled() && amb.syncFogWithSky.isEnabled() && !amb.skyPreset.is("Vanilla") && !pupsvisuals$inWater) {
					int col = amb.resolveHorizonColor();
					Vector4f skyMatched = new Vector4f(ColorUtils.redF(col), ColorUtils.greenF(col), ColorUtils.blueF(col), 1.0f);
					pupsvisuals$overrideReturnColor = skyMatched;
					this.applyFog(buffer, bufPos, skyMatched, far, far + 10.0f, far, far + 10.0f, far + 10.0f, far + 10.0f);
				} else {
					this.applyFog(buffer, bufPos, fogColor, far, far + 10.0f, far, far + 10.0f, far + 10.0f, far + 10.0f);
				}
				return;
			}

			int col = fog.resolveEffectiveColor();
			float strength = fog.blendStrength.getFloat();
			// Blend fog color smoothly with vanilla fogColor when density < 1 so horizon transitions feel natural
			Vector4f customColor = new Vector4f(
				fogColor.x + (ColorUtils.redF(col) - fogColor.x) * strength,
				fogColor.y + (ColorUtils.greenF(col) - fogColor.y) * strength,
				fogColor.z + (ColorUtils.blueF(col) - fogColor.z) * strength,
				1.0f
			);
			pupsvisuals$overrideReturnColor = customColor;

			float start = fog.startDist.getFloat();
			float end = Math.max(start + 8.0f, fog.endDist.getFloat());
			if (fog.mode.is("Soft Horizon")) {
				// Keep skyEnd larger than terrain end so the sky dome doesn't cut off into a harsh ring
				float smoothSkyEnd = Math.max(skyEnd, end * 1.35f);
				float smoothCloudEnd = Math.max(cloudEnd, end * 1.45f);
				this.applyFog(buffer, bufPos, customColor, Math.max(start, environmentalStart * 0.5f), Math.max(end, environmentalEnd), start, end, smoothSkyEnd, smoothCloudEnd);
			} else {
				this.applyFog(buffer, bufPos, customColor, start, end, start, end, end * 1.15f, end * 1.25f);
			}
			return;
		}

		this.applyFog(buffer, bufPos, fogColor, environmentalStart, environmentalEnd, renderDistanceStart, renderDistanceEnd, skyEnd, cloudEnd);
	}

	@Inject(
		method = "applyFog(Lnet/minecraft/client/render/Camera;ILnet/minecraft/client/render/RenderTickCounter;FLnet/minecraft/client/world/ClientWorld;)Lorg/joml/Vector4f;",
		at = @At("RETURN"),
		cancellable = true
	)
	private void pupsvisuals$overrideReturnColor(Camera camera, int viewDistance, RenderTickCounter tickCounter, float skyDarkness, ClientWorld world, CallbackInfoReturnable<Vector4f> cir) {
		if (pupsvisuals$overrideReturnColor != null) {
			cir.setReturnValue(new Vector4f(pupsvisuals$overrideReturnColor));
			pupsvisuals$overrideReturnColor = null;
		}
	}
}
