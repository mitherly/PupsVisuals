package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;

public class CustomDeathScreenModule extends Module {
	public final BooleanSetting deathParticles = addSetting(new BooleanSetting("Частицы", "Плавающие алые частицы на экране смерти", true));
	public final BooleanSetting showCause = addSetting(new BooleanSetting("Причина и очки", "Показывать причину гибели и счёт", true));

	private final Animation openAnim = new Animation(0.0, 9.0);

	public CustomDeathScreenModule() {
		super("CustomDeathScreen", "iOS Liquid Glass экран смерти вместо стандартного", Category.HUD, true);
	}

	public void onOpen() {
		openAnim.snap(0.0);
		openAnim.setTarget(1.0);
	}

	public void renderDeathScreen(
		DrawContext ctx, int sw, int sh, int mx, int my,
		int ticksSinceDeath, boolean isHardcore, Text message, Text scoreText
	) {
		if (!isEnabled()) return;
		openAnim.setTarget(1.0);
		float open = (float) openAnim.update();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		// Dark crimson backdrop gradient
		Render2D.roundedRectVertical(
			ctx, 0.0f, 0.0f, sw, sh, 0.0f,
			ColorUtils.withAlpha(0xFF14040A, Math.round(165 * open)),
			ColorUtils.withAlpha(0xFF060205, Math.round(215 * open))
		);

		if (deathParticles.isEnabled()) {
			long t = System.currentTimeMillis();
			for (int i = 0; i < 14; i++) {
				float px = (float) (sw * 0.5 + Math.sin(t * 0.00055 + i * 1.37) * sw * 0.36);
				float py = (float) (sh * 0.5 + Math.cos(t * 0.0007 + i * 1.13) * sh * 0.34);
				float pr = 1.8f + (float) (Math.sin(t * 0.0018 + i) * 1.2 + 1.2);
				Render2D.circle(ctx, px, py, pr, ColorUtils.withAlpha(0xFFF43F5E, Math.round(52 * open)));
			}
		}

		float[] card = cardRect(sw, sh);
		float cardX = card[0];
		float cardY = card[1] + (1.0f - open) * 16.0f;
		float cardW = card[2];
		float cardH = card[3];
		float cx = sw * 0.5f;

		Render2D.glassCard(
			ctx, cardX, cardY, cardW, cardH, 16.0f,
			ColorUtils.withAlpha(0xFF1A0810, Math.round(205 * open)),
			ColorUtils.withAlpha(0xFF0D0408, Math.round(225 * open)),
			ColorUtils.withAlpha(0xFFF43F5E, Math.round(115 * open)),
			ColorUtils.withAlpha(0xFFF43F5E, Math.round(75 * open)),
			20.0f
		);

		// Pulsing crimson emblem
		float pulse = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() * 0.0045));
		float emblemY = cardY + 32.0f;
		Render2D.circle(ctx, cx, emblemY, 17.0f + pulse * 3.0f, ColorUtils.withAlpha(0xFFF43F5E, Math.round(45 * open)));
		Render2D.circle(ctx, cx, emblemY, 12.5f, ColorUtils.withAlpha(0xFFEF4444, Math.round(215 * open)));
		Render2D.roundedRect(ctx, cx - 1.3f, emblemY - 5.5f, 2.6f, 11.0f, 1.3f, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(240 * open)));
		Render2D.roundedRect(ctx, cx - 5.5f, emblemY - 1.3f, 11.0f, 2.6f, 1.3f, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(240 * open)));

		String title = isHardcore
			? dev.pupsvisuals.util.i18n.Lang.t("Игра окончена", "Game Over")
			: dev.pupsvisuals.util.i18n.Lang.t("Вы погибли", "You Died");
		float titleW = FontRenderer2D.widthScaled(title, 1.35f, FontRenderer2D.Weight.HERO);
		FontRenderer2D.drawGradient(
			ctx, title, cx - titleW * 0.5f, cardY + 56.0f,
			1.35f, ColorUtils.withAlpha(0xFFFF6B81, open), ColorUtils.withAlpha(0xFFEF4444, open),
			FontRenderer2D.Weight.HERO, false
		);

		if (showCause.isEnabled()) {
			String cause = message != null ? message.getString() : "";
			while (cause.length() > 4 && FontRenderer2D.widthScaled(cause, 0.76f, FontRenderer2D.Weight.MEDIUM) > cardW - 28.0f) {
				cause = cause.substring(0, cause.length() - 2) + "…";
			}
			if (!cause.isEmpty()) {
				FontRenderer2D.drawCentered(ctx, cause, cx, cardY + 78.0f, 0.76f, ColorUtils.mulAlpha(theme.getTextPrimary(), open * 0.9f), FontRenderer2D.Weight.MEDIUM, false);
			}
			String score = scoreText != null ? scoreText.getString() : "";
			if (!score.isEmpty()) {
				FontRenderer2D.drawCentered(ctx, score, cx, cardY + 91.0f, 0.72f, ColorUtils.withAlpha(0xFFFACC15, Math.round(230 * open)), FontRenderer2D.Weight.SEMIBOLD, false);
			}
		}

		boolean ready = ticksSinceDeath >= 20;
		float[] rBtn = respawnBtnRect(sw, sh);
		float[] mBtn = menuBtnRect(sw, sh);
		float rY = rBtn[1] + (1.0f - open) * 16.0f;
		float mY = mBtn[1] + (1.0f - open) * 16.0f;

		boolean hovRespawn = ready && isInside(mx, my, rBtn[0], rBtn[1], rBtn[2], rBtn[3]);
		boolean hovMenu = ready && isInside(mx, my, mBtn[0], mBtn[1], mBtn[2], mBtn[3]);

		int rBg1 = ColorUtils.withAlpha(ready ? (hovRespawn ? 0xFFF43F5E : 0xFFE11D48) : 0xFF334155, Math.round((ready ? 195 : 110) * open));
		int rBg2 = ColorUtils.withAlpha(ready ? (hovRespawn ? 0xFFFB7185 : 0xFFBE123C) : 0xFF1E293B, Math.round((ready ? 210 : 120) * open));
		Render2D.roundedRectHorizontal(ctx, rBtn[0], rY, rBtn[2], rBtn[3], 9.0f, rBg1, rBg2);
		if (!ready) {
			float waitFrac = Math.min(1.0f, ticksSinceDeath / 20.0f);
			Render2D.roundedRect(ctx, rBtn[0] + 2.0f, rY + rBtn[3] - 3.0f, Math.max(4.0f, (rBtn[2] - 4.0f) * waitFrac), 2.0f, 1.0f, ColorUtils.withAlpha(0xFFF43F5E, Math.round(210 * open)));
		}
		String respawnTxt = isHardcore
			? dev.pupsvisuals.util.i18n.Lang.t("Наблюдать", "Spectate")
			: (ready ? dev.pupsvisuals.util.i18n.Lang.t("Возродиться", "Respawn") : dev.pupsvisuals.util.i18n.Lang.t("Подождите...", "Wait..."));
		FontRenderer2D.drawCentered(ctx, respawnTxt, rBtn[0] + rBtn[2] * 0.5f, rY + 8.5f, 0.80f, ColorUtils.withAlpha(0xFFFFFFFF, ready ? open : open * 0.65f), FontRenderer2D.Weight.BOLD, false);

		int mBg = ColorUtils.withAlpha(0xFFFFFFFF, Math.round((hovMenu ? 54 : 26) * open));
		Render2D.liquidGlassFill(ctx, mBtn[0], mY, mBtn[2], mBtn[3], 9.0f, mBg, mBg, mBg, mBg);
		FontRenderer2D.drawCentered(ctx, dev.pupsvisuals.util.i18n.Lang.t("Главное меню", "Title Screen"), mBtn[0] + mBtn[2] * 0.5f, mY + 8.5f, 0.80f, ColorUtils.mulAlpha(theme.getTextPrimary(), ready ? open : open * 0.65f), FontRenderer2D.Weight.SEMIBOLD, false);
	}

	public boolean isRespawnClicked(double mx, double my, int sw, int sh, int ticksSinceDeath) {
		if (!isEnabled() || ticksSinceDeath < 20) return false;
		float[] r = respawnBtnRect(sw, sh);
		return isInside(mx, my, r[0], r[1], r[2], r[3]);
	}

	public boolean isMenuClicked(double mx, double my, int sw, int sh, int ticksSinceDeath) {
		if (!isEnabled() || ticksSinceDeath < 20) return false;
		float[] m = menuBtnRect(sw, sh);
		return isInside(mx, my, m[0], m[1], m[2], m[3]);
	}

	private static float[] cardRect(int sw, int sh) {
		float w = Math.min(264.0f, sw - 28.0f);
		float h = 156.0f;
		return new float[] { sw * 0.5f - w * 0.5f, sh * 0.5f - h * 0.5f, w, h };
	}

	private static float[] respawnBtnRect(int sw, int sh) {
		float[] c = cardRect(sw, sh);
		float btnW = (c[2] - 34.0f) * 0.5f;
		return new float[] { c[0] + 13.0f, c[1] + c[3] - 38.0f, btnW, 26.0f };
	}

	private static float[] menuBtnRect(int sw, int sh) {
		float[] c = cardRect(sw, sh);
		float btnW = (c[2] - 34.0f) * 0.5f;
		return new float[] { c[0] + 21.0f + btnW, c[1] + c[3] - 38.0f, btnW, 26.0f };
	}

	private static boolean isInside(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
