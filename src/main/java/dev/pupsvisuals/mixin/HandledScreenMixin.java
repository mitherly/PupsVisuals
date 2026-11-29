package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.combat.TotemSwapModule;
import dev.pupsvisuals.module.impl.hud.CustomTooltipModule;
import dev.pupsvisuals.module.impl.player.InventoryExtrasModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin extends Screen {
	@Shadow
	public abstract ScreenHandler getScreenHandler();

	@Shadow
	protected Slot focusedSlot;
	@Shadow
	protected int backgroundWidth;
	@Shadow
	protected int backgroundHeight;
	@Shadow
	protected int x;
	@Shadow
	protected int y;

	protected HandledScreenMixin(Text title) {
		super(title);
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void pupsvisuals$renderInventoryExtras(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		TotemSwapModule totemSwap = app.getModuleManager().get(TotemSwapModule.class);
		if (totemSwap != null && totemSwap.isEnabled()) {
			totemSwap.onInventorySlotHover(this.focusedSlot, this.getScreenHandler().syncId);
		}

		InventoryExtrasModule ext = app.getModuleManager().get(InventoryExtrasModule.class);
		if (ext == null || !ext.isEnabled()) return;
		boolean hasSlot = this.focusedSlot != null && this.focusedSlot.hasStack();
		int sx = hasSlot ? (this.x + this.focusedSlot.x) : 0;
		int sy = hasSlot ? (this.y + this.focusedSlot.y) : 0;
		ext.renderOverlay(context, this.x, this.y, this.backgroundWidth, this.backgroundHeight, hasSlot, sx, sy);
	}

	@Inject(method = "drawMouseoverTooltip", at = @At("HEAD"))
	private void pupsvisuals$captureHoveredStack(DrawContext context, int x, int y, CallbackInfo ci) {
		if (this.focusedSlot != null && this.focusedSlot.hasStack()) {
			CustomTooltipModule.setHoveredStack(this.focusedSlot.getStack());
		} else {
			CustomTooltipModule.clearHoveredStack();
		}
	}

	@Inject(method = "drawMouseoverTooltip", at = @At("TAIL"))
	private void pupsvisuals$renderShulkerPreview(DrawContext context, int x, int y, CallbackInfo ci) {
		try {
			if (this.focusedSlot == null || !this.focusedSlot.hasStack()) return;
			PupsVisuals app = PupsVisuals.get();
			if (app == null) return;
			CustomTooltipModule mod = app.getModuleManager().get(CustomTooltipModule.class);
			if (mod != null) {
				mod.renderShulkerPreview(context, this.focusedSlot.getStack(), x, y, this.width, this.height);
			}
		} finally {
			CustomTooltipModule.clearHoveredStack();
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$onKeyPressed(KeyInput input, CallbackInfoReturnable<Boolean> cir) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		TotemSwapModule totemSwap = app.getModuleManager().get(TotemSwapModule.class);
		if (totemSwap != null && totemSwap.isEnabled()) {
			if (totemSwap.onInventoryKeyPress(input.key(), this.focusedSlot, this.getScreenHandler().syncId)) {
				cir.setReturnValue(true);
			}
		}
	}
}
