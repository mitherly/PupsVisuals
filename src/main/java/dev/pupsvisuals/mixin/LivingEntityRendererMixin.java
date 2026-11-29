package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.combat.HitColorModule;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {
	@Inject(method = "getMixColor", at = @At("RETURN"), cancellable = true)
	private void pupsvisuals$hitColor(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
		if (!state.hurt) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		HitColorModule hc = app.getModuleManager().get(HitColorModule.class);
		if (hc != null && hc.isEnabled()) {
			int col = hc.syncTheme.isEnabled()
				? app.getThemeManager().getPrimary()
				: hc.color.getEffectiveColor();
			cir.setReturnValue(col);
		}
	}
}
