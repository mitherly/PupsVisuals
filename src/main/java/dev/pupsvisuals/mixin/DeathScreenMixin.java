package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.AutoScreenshotModule;
import dev.pupsvisuals.module.impl.hud.CustomDeathScreenModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(DeathScreen.class)
public abstract class DeathScreenMixin {
	@Shadow
	private int ticksSinceDeath;
	@Shadow
	@Final
	private Text message;
	@Shadow
	@Final
	private boolean isHardcore;
	@Shadow
	@Final
	private ClientPlayerEntity decedent;
	@Shadow
	@Final
	private Text scoreText;
	@Shadow
	@Final
	private List<ButtonWidget> buttons;

	@Shadow
	protected abstract void onTitleScreenButtonClicked();

	@Inject(method = "init", at = @At("TAIL"))
	private void pupsvisuals$onInit(CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		AutoScreenshotModule autoShot = app.getModuleManager().get(AutoScreenshotModule.class);
		if (autoShot != null) autoShot.onPlayerDeath();

		CustomDeathScreenModule mod = app.getModuleManager().get(CustomDeathScreenModule.class);
		if (mod != null && mod.isEnabled()) {
			mod.onOpen();
			for (ButtonWidget b : buttons) {
				b.visible = false;
				b.active = false;
			}
		}
	}

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cancelVanillaBg(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CustomDeathScreenModule mod = app.getModuleManager().get(CustomDeathScreenModule.class);
		if (mod != null && mod.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$customRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CustomDeathScreenModule mod = app.getModuleManager().get(CustomDeathScreenModule.class);
		if (mod != null && mod.isEnabled()) {
			Screen self = (Screen) (Object) this;
			mod.renderDeathScreen(context, self.width, self.height, mouseX, mouseY, ticksSinceDeath, isHardcore, message, scoreText);
			ci.cancel();
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$customClick(Click click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
		if (click.button() != 0) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CustomDeathScreenModule mod = app.getModuleManager().get(CustomDeathScreenModule.class);
		if (mod == null || !mod.isEnabled()) return;

		Screen self = (Screen) (Object) this;
		if (mod.isRespawnClicked(click.x(), click.y(), self.width, self.height, ticksSinceDeath)) {
			if (decedent != null) {
				decedent.requestRespawn();
				MinecraftClient.getInstance().setScreen(null);
			}
			cir.setReturnValue(true);
			return;
		}
		if (mod.isMenuClicked(click.x(), click.y(), self.width, self.height, ticksSinceDeath)) {
			onTitleScreenButtonClicked();
			cir.setReturnValue(true);
		}
	}
}
