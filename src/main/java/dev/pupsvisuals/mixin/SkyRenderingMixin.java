package dev.pupsvisuals.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.AmbienceModule;
import dev.pupsvisuals.module.impl.world.CineSkyModule;
import dev.pupsvisuals.render.RenderStateBridge;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.gl.DynamicUniforms;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.SkyRendering;
import net.minecraft.client.render.state.SkyRenderState;
import net.minecraft.client.world.ClientWorld;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRendering.class)
public class SkyRenderingMixin {
	@Unique
	private float pupsvisuals$sunAngle = 0.0f;
	@Unique
	private float pupsvisuals$rainGradient = 0.0f;

	@Inject(method = "updateRenderState", at = @At("TAIL"))
	private void pupsvisuals$skyTint(ClientWorld world, float tickProgress, Camera camera, SkyRenderState state, CallbackInfo ci) {
		this.pupsvisuals$sunAngle = state.sunAngle;
		this.pupsvisuals$rainGradient = state.rainGradient;
		RenderStateBridge.sunAngleRad = state.sunAngle;
		RenderStateBridge.rainGradient = state.rainGradient;

		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		CineSkyModule cineSky = app.getModuleManager().get(CineSkyModule.class);
		if (cineSky != null && cineSky.isEnabled()) {
			state.sunriseAndSunsetColor = 0;
			if (cineSky.replaceVanillaStars.isEnabled()) {
				state.starBrightness = 0.0f;
			}
		}

		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb == null || !amb.isEnabled()) return;

		if (!amb.skyPreset.is("Vanilla")) {
			int top = amb.resolveTopSkyColor();
			int horizon = amb.resolveHorizonColor();
			state.skyColor = top;
			if (cineSky == null || !cineSky.isEnabled()) {
				state.sunriseAndSunsetColor = ColorUtils.withAlpha(horizon, 165);
			}
		}
		if (amb.boostStars.isEnabled() && (cineSky == null || !cineSky.isEnabled())) {
			state.starBrightness = Math.max(state.starBrightness, 0.65f);
		}
	}

	@Inject(method = "renderTopSky", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$renderCineSky(int color, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CineSkyModule cineSky = app.getModuleManager().get(CineSkyModule.class);
		if (cineSky != null && cineSky.renderShaderSky(this.pupsvisuals$sunAngle, this.pupsvisuals$rainGradient)) {
			ci.cancel();
		}
	}

	@Redirect(
		method = "renderSun",
		at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;scale(FFF)Lorg/joml/Matrix4f;")
	)
	private Matrix4f pupsvisuals$scaleSun(Matrix4fStack stack, float x, float y, float z) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
			if (amb != null && amb.isEnabled()) {
				float s = amb.sunScale.getFloat();
				return stack.scale(x * s, y, z * s);
			}
		}
		return stack.scale(x, y, z);
	}

	@Redirect(
		method = "renderMoon",
		at = @At(value = "INVOKE", target = "Lorg/joml/Matrix4fStack;scale(FFF)Lorg/joml/Matrix4f;")
	)
	private Matrix4f pupsvisuals$scaleMoon(Matrix4fStack stack, float x, float y, float z) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
			if (amb != null && amb.isEnabled()) {
				float s = amb.moonScale.getFloat();
				return stack.scale(x * s, y, z * s);
			}
		}
		return stack.scale(x, y, z);
	}

	@Redirect(
		method = "renderSun",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gl/DynamicUniforms;write(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
		)
	)
	private GpuBufferSlice pupsvisuals$tintSun(
		DynamicUniforms uniforms,
		Matrix4fc modelView,
		Vector4fc colorModulator,
		Vector3fc modelOffset,
		Matrix4fc textureMatrix
	) {
		return uniforms.write(modelView, resolveCelestialTint(colorModulator, true), modelOffset, textureMatrix);
	}

	@Redirect(
		method = "renderMoon",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gl/DynamicUniforms;write(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
		)
	)
	private GpuBufferSlice pupsvisuals$tintMoon(
		DynamicUniforms uniforms,
		Matrix4fc modelView,
		Vector4fc colorModulator,
		Vector3fc modelOffset,
		Matrix4fc textureMatrix
	) {
		return uniforms.write(modelView, resolveCelestialTint(colorModulator, false), modelOffset, textureMatrix);
	}

	private static Vector4fc resolveCelestialTint(Vector4fc orig, boolean sun) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return orig;
		AmbienceModule amb = app.getModuleManager().get(AmbienceModule.class);
		if (amb == null || !amb.isEnabled() || !amb.celestialTint.isEnabled()) return orig;
		int col = sun ? amb.resolveHorizonColor() : amb.resolveTopSkyColor();
		int tinted = ColorUtils.lerp(0xFFFFFFFF, col, 0.45f);
		float r = ((tinted >> 16) & 0xFF) / 255.0f * orig.x();
		float g = ((tinted >> 8) & 0xFF) / 255.0f * orig.y();
		float b = (tinted & 0xFF) / 255.0f * orig.z();
		return new Vector4f(r, g, b, orig.w());
	}
}
