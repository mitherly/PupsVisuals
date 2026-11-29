package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.ShaderHandsModule;
import dev.pupsvisuals.module.impl.player.SwingAnimationModule;
import dev.pupsvisuals.module.impl.player.ViewModelModule;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemRendererMixin {
	@Inject(
		method = "renderFirstPersonItem",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/render/item/HeldItemRenderer;renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V"
		)
	)
	private void pupsvisuals$viewModel(
		AbstractClientPlayerEntity player,
		float tickProgress,
		float pitch,
		Hand hand,
		float swingProgress,
		ItemStack item,
		float equipProgress,
		MatrixStack matrices,
		OrderedRenderCommandQueue queue,
		int light,
		CallbackInfo ci
	) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		ShaderHandsModule sh = app.getModuleManager().get(ShaderHandsModule.class);
		if (sh != null && sh.isEnabled()) {
			sh.renderHandEffect(matrices, queue, hand == Hand.MAIN_HAND);
		}

		dev.pupsvisuals.module.impl.player.WeaponSwayModule sway =
			app.getModuleManager().get(dev.pupsvisuals.module.impl.player.WeaponSwayModule.class);
		if (sway != null && sway.isEnabled()) {
			sway.applyFirstPersonSway(matrices, hand == Hand.MAIN_HAND);
		}

		dev.pupsvisuals.module.impl.player.SwingTrailModule trail =
			app.getModuleManager().get(dev.pupsvisuals.module.impl.player.SwingTrailModule.class);
		if (trail != null && trail.isEnabled()) {
			trail.renderHandTrail(matrices, queue, swingProgress, hand == Hand.MAIN_HAND);
		}

		ViewModelModule vm = app.getModuleManager().get(ViewModelModule.class);
		if (vm == null || !vm.isEnabled()) return;

		if (hand == Hand.MAIN_HAND) {
			matrices.translate(vm.mainX.getFloat(), vm.mainY.getFloat(), vm.mainZ.getFloat());
			if (vm.rotX.getFloat() != 0.0f) matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(vm.rotX.getFloat()));
			if (vm.rotY.getFloat() != 0.0f) matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(vm.rotY.getFloat()));
			if (vm.rotZ.getFloat() != 0.0f) matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(vm.rotZ.getFloat()));
			float s = vm.mainScale.getFloat();
			matrices.scale(s, s, s);
		} else {
			matrices.translate(vm.offX.getFloat(), vm.offY.getFloat(), vm.offZ.getFloat());
			float s = vm.mainScale.getFloat();
			matrices.scale(s, s, s);
		}
	}

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$swingArm(float swingProgress, MatrixStack matrices, int armX, Arm arm, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		SwingAnimationModule sa = app.getModuleManager().get(SwingAnimationModule.class);
		if (sa == null || !sa.isEnabled() || sa.mode.is("Vanilla")) return;

		ci.cancel();
		float power = sa.power.getFloat();
		float sinSqrt = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);

		switch (sa.mode.getValue()) {
			case "Smooth" -> matrices.translate(armX * (-0.18f * sinSqrt * power), 0.06f * sinSqrt, -0.14f * sinSqrt);
			case "1.7 Block" -> matrices.translate(armX * 0.08f * sinSqrt, -0.05f * sinSqrt * power, -0.18f * sinSqrt * power);
			case "Spin" -> matrices.translate(0.0f, 0.04f * sinSqrt, -0.08f * sinSqrt);
			case "Slap" -> matrices.translate(armX * (-0.28f * sinSqrt * power), -0.12f * sinSqrt * power, -0.25f * sinSqrt);
			default -> {}
		}
	}

	@Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$applySwingOffset(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		SwingAnimationModule sa = app.getModuleManager().get(SwingAnimationModule.class);
		if (sa == null || !sa.isEnabled() || sa.mode.is("Vanilla")) return;

		ci.cancel();
		int dir = arm == Arm.RIGHT ? 1 : -1;
		float power = sa.power.getFloat();
		float sinSqrt = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
		float sinSq = MathHelper.sin(swingProgress * swingProgress * (float) Math.PI);

		switch (sa.mode.getValue()) {
			case "Smooth" -> {
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(dir * (18.0f - sinSq * 14.0f)));
				matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(dir * sinSqrt * -16.0f * power));
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sinSqrt * -52.0f * power));
			}
			case "1.7 Block" -> {
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(dir * 38.0f));
				matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(dir * (-25.0f + sinSqrt * -18.0f * power)));
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-45.0f + sinSqrt * -42.0f * power));
			}
			case "Spin" -> {
				matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(dir * (-swingProgress * 360.0f)));
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sinSqrt * -32.0f * power));
			}
			case "Slap" -> {
				matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(dir * sinSqrt * 35.0f * power));
				matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(dir * sinSqrt * -40.0f * power));
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(sinSqrt * -65.0f * power));
			}
			default -> {}
		}
	}
}
