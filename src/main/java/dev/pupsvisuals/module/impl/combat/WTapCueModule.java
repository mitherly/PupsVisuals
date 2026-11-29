package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundEvents;

public class WTapCueModule extends Module {
	public final NumberSetting windowMs = addSetting(new NumberSetting("Окно (мс)", "Длительность подсказки после удара", 130.0, 60.0, 220.0, 10.0));
	public final BooleanSetting soundCue = addSetting(new BooleanSetting("Звуковой клик", "Тихий щелчок в момент хита", false));

	private long cueUntilMs = 0L;
	private long hitStartMs = 0L;

	public WTapCueModule() {
		super("WTapCue", "Визуальная подсказка тайминга сброса W для стабильных комбо", Category.COMBAT, false);
	}

	public void onAttackHit() {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || !mc.player.isSprinting()) return;

		long now = System.currentTimeMillis();
		hitStartMs = now;
		cueUntilMs = now + windowMs.getInt();
		if (soundCue.isEnabled()) {
			mc.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.14f, 1.65f);
		}
	}

	public void renderOverlay(DrawContext ctx, int sw, int sh) {
		if (!isEnabled()) return;
		long now = System.currentTimeMillis();
		if (now > cueUntilMs) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		float total = Math.max(1.0f, (float) (cueUntilMs - hitStartMs));
		float rem = (cueUntilMs - now) / total;
		boolean releasedW = !mc.options.forwardKey.isPressed();

		ThemeManager tm = PupsVisuals.get().getThemeManager();
		int col = releasedW ? 0xFF4ADE80 : tm.getPrimary();
		float cx = sw * 0.5f;
		float cy = sh * 0.5f - 18.0f;

		Render2D.roundedRect(ctx, cx - 12.0f, cy - 5.5f, 24.0f, 11.0f, 4.0f, ColorUtils.withAlpha(0xFF0A0E18, Math.round(165 * rem)));
		Render2D.roundedOutline(ctx, cx - 12.0f, cy - 5.5f, 24.0f, 11.0f, 4.0f, 1.0f, ColorUtils.withAlpha(col, Math.round(230 * rem)));
		FontRenderer2D.drawCenteredScaled(ctx, releasedW ? "OK" : "W", cx, cy - 3.5f, ColorUtils.withAlpha(col, Math.round(255 * rem)), 0.72f, FontRenderer2D.Weight.BOLD);
	}
}
