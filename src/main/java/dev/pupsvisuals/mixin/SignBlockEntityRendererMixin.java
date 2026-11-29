package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.render.block.entity.AbstractSignBlockEntityRenderer;
import net.minecraft.client.render.block.entity.state.SignBlockEntityRenderState;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSignBlockEntityRenderer.class)
public class SignBlockEntityRendererMixin {
	@Inject(method = "renderText", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cullSignText(
		SignBlockEntityRenderState state,
		MatrixStack matrices,
		OrderedRenderCommandQueue queue,
		boolean front,
		CallbackInfo ci
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled() || state == null || state.pos == null) return;
		if (!opt.shouldRenderSignText(state.pos)) {
			ci.cancel();
		}
	}
}
