package dev.pupsvisuals.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.CustomGlintModule;
import net.minecraft.client.gl.DynamicUniforms;
import net.minecraft.client.render.RenderLayer;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.joml.Vector4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(RenderLayer.class)
public class RenderLayerMixin {
	@Redirect(
		method = "draw",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gl/DynamicUniforms;write(Lorg/joml/Matrix4fc;Lorg/joml/Vector4fc;Lorg/joml/Vector3fc;Lorg/joml/Matrix4fc;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"
		)
	)
	private GpuBufferSlice pupsvisuals$tintGlint(
		DynamicUniforms uniforms,
		Matrix4fc modelView,
		Vector4fc colorModulator,
		Vector3fc modelOffset,
		Matrix4fc textureMatrix
	) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null && CustomGlintModule.isGlintLayer((RenderLayer) (Object) this)) {
			CustomGlintModule glint = app.getModuleManager().get(CustomGlintModule.class);
			if (glint != null && glint.isEnabled()) {
				return uniforms.write(modelView, glint.getTintColorModulator(), modelOffset, textureMatrix);
			}
		}
		return uniforms.write(modelView, colorModulator, modelOffset, textureMatrix);
	}
}
