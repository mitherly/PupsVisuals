package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.List;

public class NotificationsModule extends Module {
	public NotificationsModule() {
		super("Notifications", "Плавные перетаскиваемые уведомления", Category.HUD, true);
	}

	public void render(DrawContext ctx, float anchorX, float anchorY, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		List<NotificationManager.Notification> list = PupsVisuals.get().getNotificationManager().getActiveAndPrune();

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		MinecraftClient mc = MinecraftClient.getInstance();
		int sw = mc.getWindow().getScaledWidth();
		float defaultW = 148.0f;
		float cardH = 30.0f;
		bounds.setWidth(defaultW);
		bounds.setHeight(cardH);

		if (list.isEmpty()) {
			if (editorMode) {
				int accent = theme.getPrimary();
				Render2D.glassCard(
					ctx, anchorX, anchorY, defaultW, cardH, Math.min(theme.getCornerRadius(), 7.0f),
					theme.getSurfaceDark(), theme.getSurfaceCard(),
					ColorUtils.withAlpha(accent, 140), ColorUtils.withAlpha(accent, 45), 6.0f
				);
				Render2D.circle(ctx, anchorX + 10.5f, anchorY + 13.5f, 3.0f, accent);
				FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.tr("Notifications"), anchorX + 18.0f, anchorY + 5.5f, 0.82f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
				FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.t("Зона уведомлений", "Notification area"), anchorX + 18.0f, anchorY + 16.0f, 0.72f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
			}
			return;
		}

		boolean alignRight = (anchorX + defaultW * 0.5f) > sw * 0.5f;
		boolean stackUp = anchorY > mc.getWindow().getScaledHeight() * 0.5f;
		float targetY = anchorY;

		for (int i = list.size() - 1; i >= 0; i--) {
			NotificationManager.Notification n = list.get(i);
			if (!n.initializedY) {
				n.yAnim.snap(targetY + (stackUp ? 12.0f : -12.0f));
				n.initializedY = true;
			}
			n.yAnim.setTarget(targetY);
			float curY = (float) n.yAnim.update();
			float slide = n.slideAnim.getFloat();

			float w1 = FontRenderer2D.widthScaled(n.title, 0.82f, FontRenderer2D.Weight.BOLD);
			float w2 = FontRenderer2D.widthScaled(n.message, 0.72f, FontRenderer2D.Weight.MEDIUM);
			float cardW = Math.max(126.0f, Math.max(w1, w2) + 28.0f);

			float x = alignRight
				? (anchorX + defaultW - cardW + (1.0f - slide) * 28.0f)
				: (anchorX - (1.0f - slide) * 28.0f);

			int accent = n.type.accentColor;
			Render2D.glassCard(
				ctx, x, curY, cardW, cardH, Math.min(theme.getCornerRadius(), 7.0f),
				ColorUtils.mulAlpha(theme.getSurfaceDark(), slide),
				ColorUtils.mulAlpha(theme.getSurfaceCard(), slide),
				ColorUtils.mulAlpha(accent, slide * 0.65f),
				ColorUtils.mulAlpha(accent, slide * 0.25f * theme.getGlowIntensity()),
				7.0f
			);

			Render2D.circle(ctx, x + 10.5f, curY + 13.5f, 3.0f, ColorUtils.mulAlpha(accent, slide));
			FontRenderer2D.drawScaled(ctx, n.title, x + 18.0f, curY + 5.5f, 0.82f, ColorUtils.mulAlpha(theme.getTextPrimary(), slide), FontRenderer2D.Weight.BOLD, false);
			FontRenderer2D.drawScaled(ctx, n.message, x + 18.0f, curY + 16.0f, 0.72f, ColorUtils.mulAlpha(theme.getTextMuted(), slide), FontRenderer2D.Weight.MEDIUM, false);

			float rem = n.getRemainingFraction();
			Render2D.roundedRect(ctx, x + 6.0f, curY + cardH - 3.0f, (cardW - 12.0f) * rem, 1.6f, 0.8f, ColorUtils.mulAlpha(accent, slide * 0.9f));

			targetY += stackUp ? -(cardH + 6.0f) : (cardH + 6.0f);
		}
	}
}
