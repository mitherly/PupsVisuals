package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.biome.Biome;

import java.util.Locale;
import java.util.Optional;

public class InfoHudModule extends Module {
	public final BooleanSetting showCoords = addSetting(new BooleanSetting("Координаты XYZ", "Отображать текущие координаты", true));
	public final BooleanSetting showBps = addSetting(new BooleanSetting("Скорость", "Отображать скорость в блоках/сек", true));
	public final BooleanSetting showNether = addSetting(new BooleanSetting("Незер / Мир", "Отображать пересчёт координат", true));
	public final BooleanSetting showFps = addSetting(new BooleanSetting("FPS", "Показывать частоту кадров", false));
	public final BooleanSetting showBiome = addSetting(new BooleanSetting("Биом", "Показывать название текущего биома", false));

	public InfoHudModule() {
		super("CoordsHUD", "Координаты, скорость и пересчёт Незера", Category.HUD, true);
	}

	public void render(DrawContext ctx, float x, float y, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		Vec3d pos = mc.player.getEntityPos();

		StringBuilder top = new StringBuilder();
		if (showCoords.isEnabled()) {
			top.append(String.format(Locale.US, "XYZ %.0f, %.0f, %.0f", pos.x, pos.y, pos.z));
		}
		if (showFps.isEnabled()) {
			if (!top.isEmpty()) top.append("  •  ");
			top.append(mc.getCurrentFps()).append(" FPS");
		}

		StringBuilder sub = new StringBuilder();
		if (showBps.isEnabled()) {
			double dx = pos.x - mc.player.lastRenderX;
			double dz = pos.z - mc.player.lastRenderZ;
			double bps = Math.hypot(dx, dz) * 20.0;
			sub.append(String.format(Locale.US, "%.1f b/s", bps));
		}
		if (showNether.isEnabled()) {
			if (!sub.isEmpty()) sub.append("  •  ");
			boolean inNether = mc.world.getRegistryKey().getValue().getPath().contains("nether");
			double nx = inNether ? pos.x * 8.0 : pos.x / 8.0;
			double nz = inNether ? pos.z * 8.0 : pos.z / 8.0;
			sub.append(inNether ? "OW " : "Nether ").append(String.format(Locale.US, "%.0f, %.0f", nx, nz));
		}
		if (showBiome.isEnabled()) {
			Optional<RegistryKey<Biome>> bKey = mc.world.getBiome(mc.player.getBlockPos()).getKey();
			if (bKey.isPresent()) {
				if (!sub.isEmpty()) sub.append("  •  ");
				sub.append(bKey.get().getValue().getPath().replace('_', ' '));
			}
		}

		if (top.isEmpty() && sub.isEmpty()) {
			bounds.setWidth(70.0f);
			bounds.setHeight(18.0f);
			return;
		}
		if (top.isEmpty()) {
			top.append(sub);
			sub.setLength(0);
		}

		String topStr = top.toString();
		String subStr = sub.toString();
		float w1 = FontRenderer2D.widthScaled(topStr, 0.84f, FontRenderer2D.Weight.SEMIBOLD);
		float w2 = subStr.isEmpty() ? 0.0f : FontRenderer2D.widthScaled(subStr, 0.72f, FontRenderer2D.Weight.MEDIUM);
		float width = Math.max(w1, w2) + 18.0f;
		float height = subStr.isEmpty() ? 20.0f : 31.0f;

		bounds.setWidth(width);
		bounds.setHeight(height);

		int accent = theme.getAccent(2);
		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 7.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(accent, 90),
			ColorUtils.withAlpha(accent, Math.round(35 * theme.getGlowIntensity())),
			7.0f
		);

		FontRenderer2D.drawScaled(ctx, topStr, x + 9.0f, y + 5.5f, 0.84f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
		if (!subStr.isEmpty()) {
			FontRenderer2D.drawScaled(ctx, subStr, x + 9.0f, y + 17.0f, 0.72f, accent, FontRenderer2D.Weight.MEDIUM, false);
		}
	}
}
