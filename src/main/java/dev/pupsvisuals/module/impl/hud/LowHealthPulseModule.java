package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class LowHealthPulseModule extends Module {
	public final NumberSetting threshold = addSetting(new NumberSetting("Порог HP", "Доля HP для включения пульса", 0.35, 0.10, 0.65, 0.05));
	public final NumberSetting pulseSpeed = addSetting(new NumberSetting("Скорость пульса", "Частота сердцебиения", 1.15, 0.4, 3.0, 0.05));
	public final NumberSetting intensity = addSetting(new NumberSetting("Насыщенность", "Яркость красной виньетки", 0.75, 0.2, 1.0, 0.05));
	public final BooleanSetting doubleBeat = addSetting(new BooleanSetting("Ритм сердца", "Двойной удар сердца вместо ровной волны", true));

	private final Animation alphaAnim = new Animation(0.0, 9.0);

	public LowHealthPulseModule() {
		super("LowHealthPulse", "Пульсирующая красная виньетка при низком HP", Category.HUD, false);
	}

	public void renderOverlay(DrawContext ctx, int screenW, int screenH) {
		if (!isEnabled() || screenW <= 0 || screenH <= 0) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.player.isDead() || mc.player.isCreative() || mc.player.isSpectator()) {
			alphaAnim.setTarget(0.0);
			alphaAnim.update();
			return;
		}

		float hp = mc.player.getHealth();
		float maxHp = Math.max(1.0f, mc.player.getMaxHealth());
		float frac = hp / maxHp;
		float thr = threshold.getFloat();

		float targetSeverity = frac < thr ? Math.min(1.0f, (thr - frac) / Math.max(0.05f, thr)) : 0.0f;
		alphaAnim.setTarget(targetSeverity);
		float sev = (float) alphaAnim.update();
		if (sev <= 0.015f) return;

		double cycleSec = 1.15 / Math.max(0.25, pulseSpeed.getValue());
		double phase = ((System.currentTimeMillis() % Math.round(cycleSec * 1000.0)) / (cycleSec * 1000.0));
		float beat;
		if (doubleBeat.isEnabled()) {
			double b1 = Math.exp(-Math.pow((phase - 0.16) / 0.075, 2.0));
			double b2 = 0.72 * Math.exp(-Math.pow((phase - 0.34) / 0.085, 2.0));
			beat = (float) (0.28 + 0.72 * Math.min(1.0, b1 + b2));
		} else {
			beat = (float) (0.35 + 0.65 * (0.5 + 0.5 * Math.sin(phase * Math.PI * 2.0)));
		}

		float master = sev * beat * intensity.getFloat();
		int edgeCol = ColorUtils.withAlpha(0xFFDC142C, Math.round(master * 155.0f));
		int clearCol = 0x00DC142C;

		float edgeV = Math.max(24.0f, screenH * (0.14f + 0.08f * sev));
		float edgeH = Math.max(28.0f, screenW * (0.10f + 0.07f * sev));

		// Smooth gradient vignette on all four screen borders (zero alpha toward center)
		Render2D.roundedRectVertical(ctx, 0.0f, 0.0f, screenW, edgeV, 0.0f, edgeCol, clearCol);
		Render2D.roundedRectVertical(ctx, 0.0f, screenH - edgeV, screenW, edgeV, 0.0f, clearCol, edgeCol);
		Render2D.roundedRectHorizontal(ctx, 0.0f, 0.0f, edgeH, screenH, 0.0f, edgeCol, clearCol);
		Render2D.roundedRectHorizontal(ctx, screenW - edgeH, 0.0f, edgeH, screenH, 0.0f, clearCol, edgeCol);
	}
}
