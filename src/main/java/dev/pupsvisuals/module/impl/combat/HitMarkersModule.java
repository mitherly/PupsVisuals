package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class HitMarkersModule extends Module {
	public final NumberSetting size = addSetting(new NumberSetting("Размер", "Длина лучей хитмаркера", 5.5, 3.0, 10.0, 0.5));

	private long lastHitMs = 0L;
	private boolean wasCrit = false;

	public HitMarkersModule() {
		super("HitMarkers", "Неоновый X-маркер на прицеле при каждом попадании", Category.COMBAT, true);
	}

	public void triggerHit(boolean crit) {
		if (!isEnabled()) return;
		this.lastHitMs = System.currentTimeMillis();
		this.wasCrit = crit;
	}

	public void render(DrawContext ctx) {
		if (!isEnabled() || lastHitMs == 0L) return;
		long elapsed = System.currentTimeMillis() - lastHitMs;
		if (elapsed > 280L) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.currentScreen != null) return;

		float life = 1.0f - elapsed / 280.0f;
		float cx = mc.getWindow().getScaledWidth() * 0.5f;
		float cy = mc.getWindow().getScaledHeight() * 0.5f;
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int col = ColorUtils.withAlpha(wasCrit ? 0xFFF43F5E : theme.getPrimary(), Math.round(240 * life));

		float spread = (4.5f + (1.0f - life) * 4.5f);
		float len = size.getFloat();
		int steps = 5;
		for (int i = 0; i < steps; i++) {
			float d = spread + (len * i / (float) steps);
			float r = 1.05f * life;
			Render2D.circle(ctx, cx - d, cy - d, r, col);
			Render2D.circle(ctx, cx + d, cy - d, r, col);
			Render2D.circle(ctx, cx - d, cy + d, r, col);
			Render2D.circle(ctx, cx + d, cy + d, r, col);
		}
	}
}
