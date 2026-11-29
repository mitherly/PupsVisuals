package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.render.block.entity.BlockEntityRenderManager;
import net.minecraft.client.render.block.entity.state.BlockEntityRenderState;
import net.minecraft.client.render.command.ModelCommandRenderer;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityRenderManager.class)
public class BlockEntityRenderManagerMixin {
	@Shadow
	private Vec3d cameraPos;

	@Inject(method = "getRenderState", at = @At("HEAD"), cancellable = true)
	private <E extends BlockEntity, S extends BlockEntityRenderState> void pupsvisuals$cullBlockEntity(
		E blockEntity,
		float tickProgress,
		ModelCommandRenderer.CrumblingOverlayCommand crumblingOverlay,
		CallbackInfoReturnable<S> cir
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled() || blockEntity == null) return;
		if (!opt.shouldRenderBlockEntity(blockEntity, this.cameraPos)) {
			cir.setReturnValue(null);
		}
	}
}
