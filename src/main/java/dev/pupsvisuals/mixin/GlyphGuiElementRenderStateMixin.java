package dev.pupsvisuals.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.pupsvisuals.render.CustomFontTracker;
import net.minecraft.client.font.TextDrawable;
import net.minecraft.client.gui.render.state.GlyphGuiElementRenderState;
import net.minecraft.client.texture.TextureSetup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GlyphGuiElementRenderState.class)
public class GlyphGuiElementRenderStateMixin {
	@Shadow
	@Final
	private TextDrawable renderable;

	@Inject(method = "textureSetup", at = @At("HEAD"), cancellable = true)
	private void pups$linearSampleCustomFonts(CallbackInfoReturnable<TextureSetup> cir) {
		if (this.renderable == null) return;
		GpuTextureView view = this.renderable.textureView();
		if (view == null || view.texture() == null) return;
		if (CustomFontTracker.isTracked(view.texture())) {
			cir.setReturnValue(TextureSetup.withLightmap(view, RenderSystem.getSamplerCache().get(FilterMode.LINEAR)));
		}
	}
}
