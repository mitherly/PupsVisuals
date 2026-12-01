package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.theme.CleanMenusModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.world.ClientChunkLoadProgress;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin extends Screen {
	@Shadow
	private ClientChunkLoadProgress chunkLoadProgress;
	@Shadow
	private float loadProgress;
	@Shadow
	private long lastNarrationTime;

	protected LevelLoadingScreenMixin(Text title) {
		super(title);
	}

	@Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cleanLoadingBg(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm == null || !cm.isEnabled() || !cm.cleanLoading.isEnabled()) return;

		ThemeManager tm = app.getThemeManager();
		Render2D.wallpaper(context, this.width, this.height, tm.getWallpaperPreset(), mouseX, mouseY);
		ci.cancel();
	}

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$cleanLoadingRender(DrawContext context, int mouseX, int mouseY, float deltaTicks, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm == null || !cm.isEnabled() || !cm.cleanLoading.isEnabled()) return;

		super.render(context, mouseX, mouseY, deltaTicks);
		long now = Util.getMeasuringTimeMs();
		if (now - this.lastNarrationTime > 2000L) {
			this.lastNarrationTime = now;
			this.narrateScreenIfNarrationEnabled(true);
		}

		float raw = this.chunkLoadProgress != null ? this.chunkLoadProgress.getLoadProgress() : 0.0f;
		this.loadProgress = MathHelper.clamp(this.loadProgress * 0.85f + raw * 0.15f, 0.0f, 1.0f);

		ThemeManager tm = app.getThemeManager();
		float cardW = Math.min(280.0f, this.width - 36.0f);
		float cardH = 104.0f;
		float cx = (this.width - cardW) * 0.5f;
		float cy = (this.height - cardH) * 0.5f;

		Render2D.glassCard(
			context, cx, cy, cardW, cardH, tm.getCornerRadius(),
			tm.getSurfaceDark(), tm.getSurfaceCard(), tm.getBorder(),
			ColorUtils.withAlpha(tm.getPrimary(), 85), 6.0f
		);
		Render2D.drawLogo(context, (this.width - 28.0f) * 0.5f, cy + 12.0f, 28.0f, 0xFFFFFFFF);
		FontRenderer2D.drawCenteredScaled(context, dev.pupsvisuals.util.i18n.Lang.t("Загрузка мира", "Loading world"), this.width * 0.5f, cy + 48.0f, tm.getTextPrimary(), 1.15f, FontRenderer2D.Weight.SEMIBOLD);

		int pct = Math.round(this.loadProgress * 100.0f);
		FontRenderer2D.drawCenteredScaled(context, pct + "%", this.width * 0.5f, cy + 64.0f, tm.getTextMuted(), 0.92f, FontRenderer2D.Weight.MEDIUM);

		float barX = cx + 22.0f;
		float barY = cy + 80.0f;
		float barW = cardW - 44.0f;
		float barH = 6.0f;
		Render2D.roundedRect(context, barX, barY, barW, barH, 3.0f, 0x33FFFFFF);
		float fillW = Math.max(barW * this.loadProgress, this.loadProgress > 0.01f ? 6.0f : 0.0f);
		if (fillW > 0.5f) {
			Render2D.roundedRectHorizontal(context, barX, barY, fillW, barH, 3.0f, tm.getPrimary(), tm.getSecondary());
		}

		ci.cancel();
	}
}
