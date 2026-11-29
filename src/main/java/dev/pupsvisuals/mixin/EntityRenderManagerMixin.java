package dev.pupsvisuals.mixin;

import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderManager.class)
public class EntityRenderManagerMixin {
	@Shadow
	public Camera camera;

	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private <E extends Entity> void pupsvisuals$cullEntity(
		E entity,
		Frustum frustum,
		double x,
		double y,
		double z,
		CallbackInfoReturnable<Boolean> cir
	) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt == null || !opt.isEnabled() || entity == null) return;
		Vec3d cam = camera != null ? camera.getCameraPos() : null;
		double cx = cam != null ? cam.x : x;
		double cy = cam != null ? cam.y : y;
		double cz = cam != null ? cam.z : z;
		if (!opt.shouldRenderEntityFast(entity, cx, cy, cz)) {
			cir.setReturnValue(false);
		}
	}
}
