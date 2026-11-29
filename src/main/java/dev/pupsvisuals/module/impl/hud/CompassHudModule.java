package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.world.WaypointsModule;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

public class CompassHudModule extends Module {
	public final NumberSetting widthSetting = addSetting(new NumberSetting("Ширина", "Ширина линейки компаса", 210.0, 140.0, 300.0, 10.0));

	private static final String[] CARDINALS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

	public CompassHudModule() {
		super("CompassHUD", "Верхняя полоса компаса с направлениями и метками Waypoints", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		float w = widthSetting.getFloat();
		float h = 22.0f;
		bounds.setWidth(w);
		bounds.setHeight(h);

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		float r = Math.min(theme.getCornerRadius(), 10.0f);

		Render2D.glassCard(
			ctx, x, y, w, h, r,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 85),
			ColorUtils.withAlpha(c1, Math.round(30 * theme.getGlowIntensity())),
			6.0f
		);

		float cx = x + w * 0.5f;
		float bearing = ((mc.player.getYaw() + 180.0f) % 360.0f + 360.0f) % 360.0f;
		float pxPerDeg = w / 160.0f;

		ctx.enableScissor(Math.round(x + 4.0f), Math.round(y), Math.round(x + w - 4.0f), Math.round(y + h));

		for (int i = 0; i < 8; i++) {
			float dirDeg = i * 45.0f;
			float delta = MathHelper.wrapDegrees(dirDeg - bearing);
			if (Math.abs(delta) > 85.0f) continue;

			float sx = cx + delta * pxPerDeg;
			float fade = 1.0f - Math.abs(delta) / 85.0f;
			boolean main = (i % 2 == 0);
			int col = "N".equals(CARDINALS[i]) ? 0xFFF43F5E : (main ? theme.getTextPrimary() : theme.getTextMuted());
			FontRenderer2D.drawCenteredScaled(
				ctx, CARDINALS[i], sx, y + (main ? 6.0f : 7.0f),
				ColorUtils.withAlpha(col, Math.round(255 * Math.min(1.0f, fade * 1.4f))),
				main ? 0.92f : 0.78f,
				main ? FontRenderer2D.Weight.BOLD : FontRenderer2D.Weight.MEDIUM
			);
		}

		WaypointsModule wpMod = PupsVisuals.get().getModuleManager().get(WaypointsModule.class);
		if (wpMod != null && wpMod.isEnabled()) {
			String dim = mc.world.getRegistryKey().getValue().toString();
			for (WaypointsModule.Waypoint wp : wpMod.getWaypoints()) {
				if (!wp.dimension.equals(dim)) continue;
				double dx = wp.x - mc.player.getX();
				double dz = wp.z - mc.player.getZ();
				float wpBearing = (float) Math.toDegrees(Math.atan2(dx, -dz));
				float delta = MathHelper.wrapDegrees(wpBearing - bearing);
				float sx = cx + MathHelper.clamp(delta, -78.0f, 78.0f) * pxPerDeg;
				int wCol = wp.color != 0 ? wp.color : c1;
				Render2D.circle(ctx, sx, y + 17.0f, 2.2f, wCol);
			}
		}

		ctx.disableScissor();

		// Center tick
		Render2D.roundedRect(ctx, cx - 0.75f, y + 1.5f, 1.5f, 4.0f, 0.7f, c1);
	}
}
