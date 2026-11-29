package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LeavesBlock.class)
public class LeavesBlockMixin {
	@Inject(method = "isSideInvisible", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cullInnerLeaves(
		BlockState state,
		BlockState stateFrom,
		Direction direction,
		CallbackInfoReturnable<Boolean> cir
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt != null && opt.isEnabled() && opt.cullLeaves.isEnabled()) {
			if (stateFrom != null && stateFrom.getBlock() instanceof LeavesBlock) {
				cir.setReturnValue(true);
			}
		}
	}
}
