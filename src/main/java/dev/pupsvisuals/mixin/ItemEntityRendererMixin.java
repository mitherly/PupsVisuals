package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.ItemPhysicsModule;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.entity.state.ItemStackEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.ItemEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin extends EntityRenderer<ItemEntity, ItemEntityRenderState> {
	@Shadow
	@Final
	private Random random;

	@Shadow
	public static void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, ItemStackEntityRenderState state, Random random, Box box) {}

	protected ItemEntityRendererMixin(EntityRendererFactory.Context context) {
		super(context);
	}

	@Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$flatItemPhysics(
		ItemEntityRenderState state,
		MatrixStack matrices,
		OrderedRenderCommandQueue queue,
		CameraRenderState cameraState,
		CallbackInfo ci
	) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ItemPhysicsModule phys = app.getModuleManager().get(ItemPhysicsModule.class);
		if (phys == null || !phys.isEnabled() || state.itemRenderState.isEmpty()) return;

		ci.cancel();
		matrices.push();
		Box box = state.itemRenderState.getModelBoundingBox();
		matrices.translate(0.0f, 0.045f, 0.0f);
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));
		float angle = state.uniqueOffset * 6.283185f + state.age * 0.04f * phys.spinSpeed.getFloat();
		matrices.multiply(RotationAxis.POSITIVE_Z.rotation(angle));
		render(matrices, queue, state.light, state, this.random, box);
		matrices.pop();
		super.render(state, matrices, queue, cameraState);
	}
}
