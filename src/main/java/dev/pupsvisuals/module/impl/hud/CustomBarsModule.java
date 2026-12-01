package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.Locale;

public class CustomBarsModule extends Module {
	public final BooleanSetting showHealth = addSetting(new BooleanSetting("Здоровье", "Показывать полосу здоровья", true));
	public final BooleanSetting showFood = addSetting(new BooleanSetting("Сытость", "Показывать полосу еды", true));
	public final BooleanSetting showXp = addSetting(new BooleanSetting("Полоса опыта", "Показывать шкалу XP и уровень", true));
	public final BooleanSetting showArmor = addSetting(new BooleanSetting("Броня и воздух", "Показывать индикатор брони и кислорода", true));

	private final Animation hpAnim = new Animation(20.0, 14.0);
	private final Animation foodAnim = new Animation(20.0, 14.0);
	private final Animation xpAnim = new Animation(0.0, 12.0);

	public CustomBarsModule() {
		super("CustomBars", "Полосы здоровья, еды, брони и опыта", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		if (!editorMode && mc.interactionManager != null && !mc.interactionManager.hasStatusBars()) return;

		boolean hasTop = showHealth.isEnabled() || showFood.isEnabled();
		float w = 184.0f;
		float h = (hasTop ? 16.0f : 0.0f) + (showXp.isEnabled() ? 9.0f : 0.0f);
		if (h < 8.0f) h = 8.0f;
		bounds.setWidth(w);
		bounds.setHeight(h);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(18);
		float r = 7.0f;

		float maxHp = Math.max(1.0f, mc.player.getMaxHealth());
		float hp = Math.max(0.0f, mc.player.getHealth());
		float absorb = mc.player.getAbsorptionAmount();
		hpAnim.setTarget(Math.min(1.0, hp / maxHp));
		float hpFrac = (float) hpAnim.update();

		float halfW = (showHealth.isEnabled() && showFood.isEnabled()) ? 86.0f : w;
		float barH = 13.0f;

		if (showHealth.isEnabled()) {
			Render2D.glassCard(ctx, x, y, halfW, barH, r, theme.getSurfaceDark(), theme.getSurfaceCard(),
				ColorUtils.withAlpha(0xFFF43F5E, 95), 0, 0);
			float fillW = Math.max(0.0f, (halfW - 4.0f) * hpFrac);
			if (fillW > 2.0f) {
				Render2D.roundedRectHorizontal(ctx, x + 2.0f, y + 2.0f, fillW, barH - 4.0f, 4.5f,
					0xFFE11D48, 0xFFFB7185);
			}
			if (absorb > 0.1f) {
				float absW = Math.min(halfW - 4.0f, (absorb / maxHp) * (halfW - 4.0f));
				if (absW > 2.0f) {
					Render2D.roundedRectHorizontal(ctx, x + 2.0f, y + barH - 4.0f, absW, 2.0f, 1.0f, 0xFFFACC15, 0xFFF59E0B);
				}
			}
			String hpStr = String.format(Locale.ROOT, "%.0f HP", hp + absorb);
			FontRenderer2D.drawCenteredScaled(ctx, hpStr, x + halfW * 0.5f, y + 3.2f, 0xFFFFFFFF, 0.78f, FontRenderer2D.Weight.BOLD);
		}

		float rx = showHealth.isEnabled() ? (x + w - halfW) : x;
		if (showFood.isEnabled()) {
			float food = mc.player.getHungerManager().getFoodLevel();
			foodAnim.setTarget(Math.min(1.0, food / 20.0));
			float foodFrac = (float) foodAnim.update();

			Render2D.glassCard(ctx, rx, y, halfW, barH, r, theme.getSurfaceDark(), theme.getSurfaceCard(),
				ColorUtils.withAlpha(0xFFF59E0B, 95), 0, 0);
			float foodFill = Math.max(0.0f, (halfW - 4.0f) * foodFrac);
			if (foodFill > 2.0f) {
				Render2D.roundedRectHorizontal(ctx, rx + halfW - 2.0f - foodFill, y + 2.0f, foodFill, barH - 4.0f, 4.5f,
					0xFFD97706, 0xFFFBBF24);
			}
			String foodStr = Math.round(food) + "/20";
			FontRenderer2D.drawCenteredScaled(ctx, foodStr, rx + halfW * 0.5f, y + 3.2f, 0xFFFFFFFF, 0.78f, FontRenderer2D.Weight.BOLD);
		}

		if (showArmor.isEnabled()) {
			int armor = mc.player.getArmor();
			if (armor > 0) {
				String aTxt = dev.pupsvisuals.util.i18n.Lang.t("Броня ", "Armor ") + armor;
				FontRenderer2D.drawScaled(ctx, aTxt, x + 3.0f, y - 9.0f, ColorUtils.withAlpha(0xFF93C5FD, 235), 0.72f, FontRenderer2D.Weight.SEMIBOLD);
			}
			int air = mc.player.getAir();
			int maxAir = mc.player.getMaxAir();
			if (air < maxAir) {
				int pct = Math.max(0, Math.round((air / (float) maxAir) * 100.0f));
				String airTxt = dev.pupsvisuals.util.i18n.Lang.t("Воздух ", "Air ") + pct + "%";
				float aw = FontRenderer2D.widthScaled(airTxt, 0.72f, FontRenderer2D.Weight.SEMIBOLD);
				FontRenderer2D.drawScaled(ctx, airTxt, rx + halfW - aw - 3.0f, y - 9.0f, ColorUtils.withAlpha(0xFF38BDF8, 240), 0.72f, FontRenderer2D.Weight.SEMIBOLD);
			}
		}

		if (showXp.isEnabled()) {
			float xy = hasTop ? (y + barH + 3.5f) : y;
			float xh = 6.5f;
			xpAnim.setTarget(mc.player.experienceProgress);
			float xFrac = (float) xpAnim.update();

			Render2D.roundedRect(ctx, x, xy, w, xh, 3.2f, ColorUtils.withAlpha(theme.getSurfaceDark(), 210));
			Render2D.roundedOutline(ctx, x, xy, w, xh, 3.2f, 0.8f, ColorUtils.withAlpha(theme.getBorder(), 130));
			float xfW = Math.max(0.0f, (w - 2.0f) * xFrac);
			if (xfW > 2.0f) {
				Render2D.roundedRectHorizontal(ctx, x + 1.0f, xy + 1.0f, xfW, xh - 2.0f, 2.2f, c1, c2);
			}

			int lvl = mc.player.experienceLevel;
			if (lvl > 0 || editorMode) {
				String lvlStr = String.valueOf(lvl);
				float lw = Math.max(14.0f, FontRenderer2D.widthScaled(lvlStr, 0.78f, FontRenderer2D.Weight.BOLD) + 8.0f);
				float lx = x + (w - lw) * 0.5f;
				float ly = xy - 3.0f;
				Render2D.roundedRectHorizontal(ctx, lx, ly, lw, 11.5f, 5.5f, c1, c2);
				FontRenderer2D.drawCenteredScaled(ctx, lvlStr, lx + lw * 0.5f, ly + 2.0f, 0xFFFFFFFF, 0.78f, FontRenderer2D.Weight.BOLD);
			}
		}
	}
}
