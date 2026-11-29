package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.combat.NoOverlayModule;
import dev.pupsvisuals.module.impl.hud.MiniTotemModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class InGameOverlayRendererMixin {
	@Shadow
	private ItemStack floatingItem;

	@Unique
	private static boolean pupsvisuals$pushedFire = false;

	@Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
	private static void pupsvisuals$fireHead(MatrixStack matrices, VertexConsumerProvider vertexConsumers, Sprite sprite, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
		if (no == null || !no.isEnabled()) return;

		if (no.hideFire.isEnabled()) {
			ci.cancel();
			return;
		}
		if (no.lowFire.isEnabled()) {
			matrices.push();
			matrices.translate(0.0f, -no.fireOffset.getFloat(), 0.0f);
			pupsvisuals$pushedFire = true;
		}
	}

	@Inject(method = "renderFireOverlay", at = @At("RETURN"))
	private static void pupsvisuals$fireReturn(MatrixStack matrices, VertexConsumerProvider vertexConsumers, Sprite sprite, CallbackInfo ci) {
		if (pupsvisuals$pushedFire) {
			matrices.pop();
			pupsvisuals$pushedFire = false;
		}
	}

	@Inject(method = "renderUnderwaterOverlay", at = @At("HEAD"), cancellable = true)
	private static void pupsvisuals$waterOverlay(MinecraftClient client, MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
		if (no != null && no.isEnabled() && no.noWater.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderInWallOverlay", at = @At("HEAD"), cancellable = true)
	private static void pupsvisuals$inWallOverlay(Sprite sprite, MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
		if (no != null && no.isEnabled() && no.noInWall.isEnabled()) {
			ci.cancel();
		}
	}

	@Redirect(
		method = "renderFloatingItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V")
	)
	private void pupsvisuals$miniTotemTranslate(MatrixStack matrices, float x, float y, float z) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null && this.floatingItem != null && this.floatingItem.isOf(Items.TOTEM_OF_UNDYING)) {
			MiniTotemModule mt = app.getModuleManager().get(MiniTotemModule.class);
			if (mt != null && mt.isEnabled()) {
				float sc = mt.totemScale.getFloat();
				float depthScale = Math.max(0.5f, -z * 0.12f);
				matrices.translate(
					x * sc + mt.offsetX.getFloat() * depthScale,
					y * sc + mt.offsetY.getFloat() * depthScale,
					z
				);
				return;
			}
		}
		matrices.translate(x, y, z);
	}

	@Redirect(
		method = "renderFloatingItem",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;scale(FFF)V")
	)
	private void pupsvisuals$miniTotemScale(MatrixStack matrices, float x, float y, float z) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null && this.floatingItem != null && this.floatingItem.isOf(Items.TOTEM_OF_UNDYING)) {
			MiniTotemModule mt = app.getModuleManager().get(MiniTotemModule.class);
			if (mt != null && mt.isEnabled()) {
				float sc = mt.totemScale.getFloat();
				matrices.scale(x * sc, y * sc, z * sc);
				return;
			}
		}
		matrices.scale(x, y, z);
	}
}
