package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.BlockPopModule;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
	@Shadow
	@Final
	private MinecraftClient client;

	@Unique
	private BlockState pupsvisuals$brokenState;
	@Unique
	private BlockPos pupsvisuals$placeTarget;
	@Unique
	private boolean pupsvisuals$canPlace;

	@Inject(method = "breakBlock", at = @At("HEAD"))
	private void pupsvisuals$captureBreakState(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		this.pupsvisuals$brokenState = this.client.world != null ? this.client.world.getBlockState(pos) : null;
	}

	@Inject(method = "breakBlock", at = @At("RETURN"))
	private void pupsvisuals$onBreakReturn(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
		BlockState old = this.pupsvisuals$brokenState;
		this.pupsvisuals$brokenState = null;
		if (!cir.getReturnValueZ() || old == null) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		BlockPopModule mod = app.getModuleManager().get(BlockPopModule.class);
		if (mod != null && mod.isEnabled()) {
			mod.onBlockBroken(pos, old);
		}
	}

	@Inject(method = "interactBlock", at = @At("HEAD"))
	private void pupsvisuals$capturePlacePos(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
		this.pupsvisuals$placeTarget = null;
		this.pupsvisuals$canPlace = false;
		if (this.client.world == null || hitResult == null) return;
		BlockPos clicked = hitResult.getBlockPos();
		BlockPos target = this.client.world.getBlockState(clicked).isReplaceable()
			? clicked
			: clicked.offset(hitResult.getSide());
		BlockState targetState = this.client.world.getBlockState(target);
		this.pupsvisuals$placeTarget = target;
		this.pupsvisuals$canPlace = targetState.isAir() || targetState.isReplaceable();
	}

	@Inject(method = "interactBlock", at = @At("RETURN"))
	private void pupsvisuals$onPlaceReturn(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
		BlockPos target = this.pupsvisuals$placeTarget;
		boolean canPlace = this.pupsvisuals$canPlace;
		this.pupsvisuals$placeTarget = null;
		this.pupsvisuals$canPlace = false;
		if (!canPlace || target == null || this.client.world == null) return;
		if (!cir.getReturnValue().isAccepted()) return;
		if (this.client.world.getBlockState(target).isAir()) return;

		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		BlockPopModule mod = app.getModuleManager().get(BlockPopModule.class);
		if (mod != null && mod.isEnabled()) {
			mod.onBlockPlaced(target);
		}
	}
}
