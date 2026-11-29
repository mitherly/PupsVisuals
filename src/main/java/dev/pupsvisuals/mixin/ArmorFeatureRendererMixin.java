package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArmorFeatureRenderer.class)
public class ArmorFeatureRendererMixin {
	@Inject(
		method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;ILnet/minecraft/client/render/entity/state/BipedEntityRenderState;FF)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void pupsvisuals$cullDistantArmor(
		MatrixStack matrices,
		OrderedRenderCommandQueue queue,
		int light,
		BipedEntityRenderState state,
		float limbAngle,
		float limbDistance,
		CallbackInfo ci
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled() || !opt.cullDistantArmor.isEnabled() || state == null) return;
		if (state.squaredDistanceToCamera > (24.0 * 24.0)) {
			ci.cancel();
		}
	}
}
