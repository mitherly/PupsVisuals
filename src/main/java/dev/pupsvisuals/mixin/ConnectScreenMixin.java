package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.theme.CleanMenusModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin extends Screen {
	@Shadow
	private Text status;

	protected ConnectScreenMixin(Text title) {
		super(title);
	}

	@Redirect(
		method = "render",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/DrawContext;drawCenteredTextWithShadow(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;III)V"
		)
	)
	private void pupsvisuals$suppressVanillaStatus(DrawContext ctx, TextRenderer renderer, Text text, int x, int y, int color) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
			if (cm != null && cm.isEnabled() && cm.cleanLoading.isEnabled()) {
				return;
			}
		}
		ctx.drawCenteredTextWithShadow(renderer, text, x, y, color);
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void pupsvisuals$renderCleanConnect(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm == null || !cm.isEnabled() || !cm.cleanLoading.isEnabled()) return;

		ThemeManager tm = app.getThemeManager();
		float cy = (this.height - 112.0f) * 0.5f - 18.0f;
		String msg = this.status != null ? this.status.getString() : "...";
		FontRenderer2D.drawCenteredScaled(context, msg, this.width * 0.5f, cy + 65.0f, tm.getTextMuted(), 0.92f, FontRenderer2D.Weight.MEDIUM);

		float angle = (float) ((System.currentTimeMillis() % 1400L) / 1400.0 * 360.0);
		Render2D.ring(context, this.width * 0.5f, cy + 91.0f, 8.5f, 1.8f, 0x33FFFFFF);
		Render2D.arc(context, this.width * 0.5f, cy + 91.0f, 8.5f, 2.0f, angle, 105.0f, tm.getPrimary(), tm.getSecondary());
	}
}
