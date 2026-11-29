package dev.pupsvisuals.mixin;

import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientPlayerInteractionManager.class)
public interface ClientPlayerInteractionManagerAccessor {
	@Accessor("currentBreakingPos")
	BlockPos pupsvisuals$getCurrentBreakingPos();

	@Accessor("currentBreakingProgress")
	float pupsvisuals$getCurrentBreakingProgress();

	@Invoker("syncSelectedSlot")
	void pupsvisuals$syncSelectedSlot();
}
