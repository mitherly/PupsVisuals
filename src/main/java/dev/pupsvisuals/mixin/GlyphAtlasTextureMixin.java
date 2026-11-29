package dev.pupsvisuals.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.pupsvisuals.render.CustomFontTracker;
import net.minecraft.client.font.GlyphAtlasTexture;
import net.minecraft.client.font.TextRenderLayerSet;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

@Mixin(GlyphAtlasTexture.class)
public abstract class GlyphAtlasTextureMixin extends AbstractTexture {
	@Shadow
	@Final
	private boolean hasColor;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void pups$useLinearForCustomFonts(Supplier<String> nameSupplier, TextRenderLayerSet layers, boolean hasColor, CallbackInfo ci) {
		if (this.glTexture == null) return;
		String suppliedName = nameSupplier != null ? nameSupplier.get() : null;
		String glLabel = this.glTexture.getLabel();
		boolean isPups = (suppliedName != null && suppliedName.startsWith("pupsvisuals:"))
			|| (glLabel != null && glLabel.startsWith("pupsvisuals:"));
		if (!isPups) return;

		CustomFontTracker.register(this.glTexture);

		// Zero the atlas once matching the actual allocated texture dimensions (e.g., 256x256 vanilla or 1024x1024 with ImmediatelyFast).
		int texW = Math.max(1, this.glTexture.getWidth(0));
		int texH = Math.max(1, this.glTexture.getHeight(0));
		try (NativeImage zeroed = new NativeImage(this.hasColor ? NativeImage.Format.RGBA : NativeImage.Format.LUMINANCE, texW, texH, true)) {
			RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.glTexture, zeroed);
		}
		this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
	}
}
