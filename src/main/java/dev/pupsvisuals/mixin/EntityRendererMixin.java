package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.NameTagsModule;
import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
	@Inject(method = "renderLabelIfPresent", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$hideVanillaNameTag(EntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState cameraState, CallbackInfo ci) {
		if (!(state instanceof PlayerEntityRenderState)) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NameTagsModule nt = app.getModuleManager().get(NameTagsModule.class);
		if (nt != null && nt.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "updateShadow(Lnet/minecraft/client/render/entity/state/EntityRenderState;Lnet/minecraft/client/MinecraftClient;Lnet/minecraft/world/World;)V", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$disableShadow(EntityRenderState state, MinecraftClient client, World world, CallbackInfo ci) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt != null && opt.isEnabled() && opt.disableShadows.isEnabled()) {
			state.shadowPieces.clear();
			ci.cancel();
		}
	}
}
