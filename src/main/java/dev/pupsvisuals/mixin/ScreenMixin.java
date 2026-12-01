package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.theme.CleanMenusModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
	@Shadow
	public int width;
	@Shadow
	public int height;
	@Shadow
	protected MinecraftClient client;

	@Inject(method = "applyBlur", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$applyHandledScreenBlur(DrawContext context, CallbackInfo ci) {
		if (!(((Object) this) instanceof HandledScreen<?>)) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm != null && cm.isEnabled() && cm.blurScreens.isEnabled()) {
			if (this.client != null && this.client.options.getMenuBackgroundBlurrinessValue() < 1) {
				context.applyBlur();
				ci.cancel();
			}
		}
	}

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cleanConnectBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
		if (!(((Object) this) instanceof ConnectScreen)) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm == null || !cm.isEnabled() || !cm.cleanLoading.isEnabled()) return;

		ThemeManager tm = app.getThemeManager();
		Render2D.wallpaper(context, this.width, this.height, tm.getWallpaperPreset(), mouseX, mouseY);
		float cardW = Math.min(280.0f, this.width - 36.0f);
		float cardH = 112.0f;
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f - 18.0f;
		Render2D.glassCard(
			context, cx, cy, cardW, cardH, tm.getCornerRadius(),
			tm.getSurfaceDark(), tm.getSurfaceCard(), tm.getBorder(),
			ColorUtils.withAlpha(tm.getPrimary(), 85), 6.0f
		);
		Render2D.drawLogo(context, (this.width - 28.0f) * 0.5f, cy + 12.0f, 28.0f, 0xFFFFFFFF);
		FontRenderer2D.drawCenteredScaled(context, dev.pupsvisuals.util.i18n.Lang.t("Подключение к серверу", "Connecting to server"), this.width * 0.5f, cy + 48.0f, tm.getTextPrimary(), 1.15f, FontRenderer2D.Weight.SEMIBOLD);
		ci.cancel();
	}
}
