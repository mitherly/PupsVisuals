package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.CustomTooltipModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipBackgroundRenderer;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TooltipBackgroundRenderer.class)
public class TooltipBackgroundRendererMixin {
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private static void pupsvisuals$renderCustomTooltipBg(DrawContext context, int x, int y, int width, int height, Identifier texture, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CustomTooltipModule mod = app.getModuleManager().get(CustomTooltipModule.class);
		if (mod != null && mod.isEnabled()) {
			ci.cancel();
			mod.renderBackground(context, x, y, width, height);
		}
	}
}
