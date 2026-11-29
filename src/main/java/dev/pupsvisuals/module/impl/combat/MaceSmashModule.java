package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

import java.util.Locale;

public class MaceSmashModule extends Module {
	private final Animation showAnim = new Animation(0.0, 14.0);

	public MaceSmashModule() {
		super("MaceSmash", "Индикатор высоты падения и урона булавы", Category.COMBAT, false);
	}

	public void render(DrawContext ctx) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.currentScreen != null) return;

		boolean holdingMace = mc.player.getMainHandStack().isOf(Items.MACE);
		double fall = mc.player.fallDistance;
		boolean active = holdingMace && !mc.player.isOnGround() && fall > 1.5;

		showAnim.setTarget(active ? 1.0 : 0.0);
		float a = (float) showAnim.update();
		if (a <= 0.02f) return;

		// Vanilla MC 1.21 Mace bonus smash formula: first 3 blocks +4/blk, next 5 +2/blk, above 8 +1/blk
		double bonusDmg = computeMaceBonus(fall);
		double totalEst = 6.0 + bonusDmg;

		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		boolean lethal = totalEst >= 20.0;
		int col = lethal ? 0xFFF43F5E : (totalEst >= 12.0 ? 0xFFFACC15 : theme.getPrimary());

		String label = String.format(Locale.US, "SMASH  +%.1f DMG  (%.1fm)", totalEst, fall);
		float tw = FontRenderer2D.widthScaled(label, 0.72f, FontRenderer2D.Weight.BOLD);
		float w = tw + 18.0f;
		float h = 17.0f;
		float x = sw * 0.5f - w * 0.5f;
		float y = sh * 0.5f + 16.0f;

		Render2D.glassCard(
			ctx, x, y, w, h, 8.5f,
			ColorUtils.mulAlpha(theme.getSurfaceDark(), a),
			ColorUtils.mulAlpha(theme.getSurfaceCard(), a),
			ColorUtils.mulAlpha(col, a * 0.9f),
			ColorUtils.mulAlpha(col, a * 0.4f), 7.0f
		);
		FontRenderer2D.drawCentered(ctx, label, sw * 0.5f, y + 5.0f, 0.72f, ColorUtils.mulAlpha(col, a), FontRenderer2D.Weight.BOLD, false);
	}

	private static double computeMaceBonus(double fall) {
		if (fall <= 1.5) return 0.0;
		double tier1 = Math.min(fall, 3.0);
		double tier2 = Math.max(0.0, Math.min(fall - 3.0, 5.0));
		double tier3 = Math.max(0.0, fall - 8.0);
		return tier1 * 4.0 + tier2 * 2.0 + tier3 * 1.0;
	}
}
