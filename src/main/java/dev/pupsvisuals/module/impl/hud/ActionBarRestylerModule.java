package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.mixin.InGameHudAccessor;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public class ActionBarRestylerModule extends Module {
	public final BooleanSetting restyleActionBar = addSetting(new BooleanSetting("ActionBar", "Стеклянная плашка вместо текста над хотбаром", true));
	public final BooleanSetting restyleTitle = addSetting(new BooleanSetting("Title и Subtitle", "Элегантное стеклянное оформление заголовков сервера", true));

	public ActionBarRestylerModule() {
		super("ActionBarRestyler", "Стильные стеклянные плашки для ActionBar и Title сообщений", Category.HUD, false);
	}

	public void renderOverlay(DrawContext ctx, int screenWidth, int screenHeight) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.inGameHud == null) return;

		InGameHudAccessor acc = (InGameHudAccessor) mc.inGameHud;
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		if (restyleActionBar.isEnabled()) {
			Text msg = acc.pupsvisuals$getOverlayMessage();
			int rem = acc.pupsvisuals$getOverlayRemaining();
			if (msg != null && rem > 0) {
				String s = msg.getString();
				if (!s.isBlank()) {
					float alpha = Math.min(1.0f, rem / 14.0f);
					float tw = FontRenderer2D.width(s, FontRenderer2D.Weight.SEMIBOLD);
					float w = tw + 22.0f;
					float h = 20.0f;
					float x = (screenWidth - w) * 0.5f;
					float y = screenHeight - 68.0f;
					int c1 = theme.getAccent(0);

					Render2D.glassCard(
						ctx, x, y, w, h, 9.0f,
						ColorUtils.mulAlpha(theme.getSurfaceDark(), alpha),
						ColorUtils.mulAlpha(theme.getSurfaceCard(), alpha),
						ColorUtils.withAlpha(c1, Math.round(105 * alpha)),
						ColorUtils.withAlpha(c1, Math.round(35 * alpha * theme.getGlowIntensity())),
						6.0f
					);
					FontRenderer2D.drawCentered(ctx, s, screenWidth * 0.5f, y + 5.5f,
						ColorUtils.withAlpha(theme.getTextPrimary(), Math.round(255 * alpha)), FontRenderer2D.Weight.SEMIBOLD);
				}
			}
		}

		if (restyleTitle.isEnabled()) {
			int titleRem = acc.pupsvisuals$getTitleRemainTicks();
			Text title = acc.pupsvisuals$getTitle();
			Text subtitle = acc.pupsvisuals$getSubtitle();
			if (titleRem > 0 && title != null && !title.getString().isBlank()) {
				float alpha = Math.min(1.0f, titleRem / 18.0f);
				String ts = title.getString();
				String ss = subtitle != null ? subtitle.getString() : "";
				float tw = FontRenderer2D.widthScaled(ts, 1.55f, FontRenderer2D.Weight.BOLD);
				float sw = ss.isBlank() ? 0.0f : FontRenderer2D.width(ss, FontRenderer2D.Weight.MEDIUM);
				float w = Math.max(170.0f, Math.max(tw, sw) + 38.0f);
				float h = ss.isBlank() ? 32.0f : 44.0f;
				float x = (screenWidth - w) * 0.5f;
				float y = screenHeight * 0.24f;
				int c1 = theme.getAccent(0);
				int c2 = theme.getAccent(22);

				Render2D.glassCard(
					ctx, x, y, w, h, 12.0f,
					ColorUtils.mulAlpha(theme.getSurfaceDark(), alpha),
					ColorUtils.mulAlpha(theme.getSurfaceCard(), alpha),
					ColorUtils.withAlpha(c1, Math.round(125 * alpha)),
					ColorUtils.withAlpha(c1, Math.round(55 * alpha * theme.getGlowIntensity())),
					9.0f
				);
				Render2D.roundedRectHorizontal(ctx, x + 16.0f, y + 2.0f, w - 32.0f, 1.8f, 0.9f,
					ColorUtils.withAlpha(c1, Math.round(230 * alpha)),
					ColorUtils.withAlpha(c2, Math.round(230 * alpha))
				);

				FontRenderer2D.drawCenteredScaled(ctx, ts, screenWidth * 0.5f, y + 9.0f,
					ColorUtils.withAlpha(theme.getTextPrimary(), Math.round(255 * alpha)), 1.55f, FontRenderer2D.Weight.BOLD);
				if (!ss.isBlank()) {
					FontRenderer2D.drawCentered(ctx, ss, screenWidth * 0.5f, y + 27.5f,
						ColorUtils.withAlpha(theme.getTextMuted(), Math.round(230 * alpha)), FontRenderer2D.Weight.MEDIUM);
				}
			}
		}
	}
}
