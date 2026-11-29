package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.CustomGlintModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.TextureTransform;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextureTransform.class)
public class TextureTransformMixin {
	@Inject(method = "getGlintTransformation", at = @At("HEAD"), cancellable = true)
	private static void pupsvisuals$customGlintTransform(float scale, CallbackInfoReturnable<Matrix4f> cir) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CustomGlintModule glint = app.getModuleManager().get(CustomGlintModule.class);
		if (glint == null || !glint.isEnabled()) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		double vanillaSpeed = mc != null ? mc.options.getGlintSpeed().getValue() : 0.5;
		long timeMs = (long) (Util.getMeasuringTimeMs() * vanillaSpeed * glint.speed.getValue() * 8.0);
		float tx = (timeMs % 110000L) / 110000.0f;
		float ty = (timeMs % 30000L) / 30000.0f;
		Matrix4f mat = new Matrix4f().translation(-tx, ty, 0.0f);
		mat.rotateZ(0.17453292f).scale(scale * glint.patternScale.getFloat());
		cir.setReturnValue(mat);
	}
}
