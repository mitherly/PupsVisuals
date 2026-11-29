package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.combat.NoOverlayModule;
import dev.pupsvisuals.module.impl.hud.ActionBarRestylerModule;
import dev.pupsvisuals.module.impl.world.OptimizationModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public class InGameHudMixin {
	@Inject(method = "renderOverlay", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$renderOverlay(DrawContext context, Identifier texture, float opacity, CallbackInfo ci) {
		if (texture == null || !texture.getPath().contains("pumpkin")) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
		if (no != null && no.isEnabled() && no.noPumpkin.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderPortalOverlay", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$portalOverlay(DrawContext context, float nauseaStrength, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
		if (no != null && no.isEnabled() && no.noPortal.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderNauseaOverlay", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$nauseaOverlay(DrawContext context, float nauseaStrength, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		NoOverlayModule no = app.getModuleManager().get(NoOverlayModule.class);
		if (no != null && no.isEnabled() && no.noPortal.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderOverlayMessage", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cancelVanillaActionBar(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ActionBarRestylerModule ab = app.getModuleManager().get(ActionBarRestylerModule.class);
		if (ab != null && ab.isEnabled() && ab.restyleActionBar.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderTitleAndSubtitle", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cancelVanillaTitle(DrawContext context, RenderTickCounter tickCounter, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ActionBarRestylerModule ab = app.getModuleManager().get(ActionBarRestylerModule.class);
		if (ab != null && ab.isEnabled() && ab.restyleTitle.isEnabled()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderVignetteOverlay", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$skipVignette(DrawContext context, Entity entity, CallbackInfo ci) {
		OptimizationModule opt = OptimizationModule.INSTANCE;
		if (opt != null && opt.isEnabled() && opt.reduceWeather.isEnabled()) {
			ci.cancel();
		}
	}
}
