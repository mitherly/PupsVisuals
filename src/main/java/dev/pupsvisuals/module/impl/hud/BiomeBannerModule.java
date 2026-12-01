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
import net.minecraft.world.biome.Biome;

import java.util.Map;
import java.util.Optional;

public class BiomeBannerModule extends Module {
	public final BooleanSetting showDimension = addSetting(new BooleanSetting("Измерение", "Показывать мир под названием биома", true));

	private static final Map<String, String> BIOME_NAMES = Map.ofEntries(
		Map.entry("plains", "Равнины"),
		Map.entry("sunflower_plains", "Долина подсолнухов"),
		Map.entry("forest", "Лес"),
		Map.entry("flower_forest", "Цветочный лес"),
		Map.entry("birch_forest", "Берёзовый лес"),
		Map.entry("dark_forest", "Тёмный лес"),
		Map.entry("cherry_grove", "Сакуровая роща"),
		Map.entry("pale_garden", "Бледный сад"),
		Map.entry("taiga", "Тайга"),
		Map.entry("snowy_plains", "Снежные равнины"),
		Map.entry("desert", "Пустыня"),
		Map.entry("savanna", "Саванна"),
		Map.entry("jungle", "Джунгли"),
		Map.entry("swamp", "Болото"),
		Map.entry("mangrove_swamp", "Мангровое болото"),
		Map.entry("ocean", "Океан"),
		Map.entry("deep_ocean", "Глубокий океан"),
		Map.entry("mushroom_fields", "Грибные поля"),
		Map.entry("deep_dark", "Глубокая тьма"),
		Map.entry("nether_wastes", "Пустоши Незера"),
		Map.entry("crimson_forest", "Багровый лес"),
		Map.entry("warped_forest", "Искажённый лес"),
		Map.entry("soul_sand_valley", "Долина песка душ"),
		Map.entry("basalt_deltas", "Базальтовые дельты"),
		Map.entry("the_end", "Край"),
		Map.entry("end_highlands", "Высокогорье Края")
	);

	private String lastBiomeKey = null;
	private String activeTitle = "Сакуровая роща";
	private String activeDim = "Обычный мир";
	private long bannerStartMs = 0L;

	public BiomeBannerModule() {
		super("BiomeBanner", "Баннер при входе в новый биом", Category.HUD, false);
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) {
			lastBiomeKey = null;
			return;
		}
		Optional<RegistryKey<Biome>> keyOpt = mc.world.getBiome(mc.player.getBlockPos()).getKey();
		if (keyOpt.isEmpty()) return;

		String path = keyOpt.get().getValue().getPath();
		String dim = mc.world.getRegistryKey().getValue().getPath();
		if (lastBiomeKey == null) {
			lastBiomeKey = path;
			activeTitle = formatBiome(path);
			activeDim = formatDimension(dim);
			return;
		}
		if (!lastBiomeKey.equals(path)) {
			lastBiomeKey = path;
			activeTitle = formatBiome(path);
			activeDim = formatDimension(dim);
			bannerStartMs = System.currentTimeMillis();
		}
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.textRenderer == null) return;

		long now = System.currentTimeMillis();
		long elapsed = now - bannerStartMs;
		long duration = 2900L;

		float alpha = 1.0f;
		float slideY = 0.0f;
		if (!editorMode) {
			if (bannerStartMs == 0L || elapsed >= duration) {
				bounds.setWidth(148.0f);
				bounds.setHeight(30.0f);
				return;
			}
			float inP = Math.min(1.0f, elapsed / 260.0f);
			float outP = elapsed > duration - 420L ? Math.max(0.0f, (duration - elapsed) / 420.0f) : 1.0f;
			alpha = Math.min(inP, outP);
			slideY = (1.0f - inP) * -10.0f;
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		String dispTitle = dev.pupsvisuals.util.i18n.Lang.tr(activeTitle);
		String dispDim = dev.pupsvisuals.util.i18n.Lang.tr(activeDim);
		float titleW = FontRenderer2D.width(dispTitle, FontRenderer2D.Weight.SEMIBOLD);
		float subW = showDimension.isEnabled() ? FontRenderer2D.widthScaled(dispDim, 0.78f, FontRenderer2D.Weight.MEDIUM) : 0.0f;
		float w = Math.max(120.0f, Math.max(titleW, subW) + 32.0f);
		float h = showDimension.isEnabled() ? 31.0f : 22.0f;
		bounds.setWidth(w);
		bounds.setHeight(h);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(18);
		float drawY = y + slideY;

		Render2D.glassCard(
			ctx, x, drawY, w, h, Math.min(theme.getCornerRadius(), 11.0f),
			ColorUtils.mulAlpha(theme.getSurfaceDark(), alpha),
			ColorUtils.mulAlpha(theme.getSurfaceCard(), alpha),
			ColorUtils.withAlpha(c1, Math.round(115 * alpha)),
			ColorUtils.withAlpha(c1, Math.round(45 * alpha * theme.getGlowIntensity())),
			7.0f
		);
		Render2D.roundedRectVertical(ctx, x + 5.0f, drawY + 5.5f, 2.2f, h - 11.0f, 1.1f,
			ColorUtils.withAlpha(c1, Math.round(240 * alpha)),
			ColorUtils.withAlpha(c2, Math.round(240 * alpha))
		);

		FontRenderer2D.draw(ctx, dispTitle, x + 13.0f, drawY + (showDimension.isEnabled() ? 6.0f : 6.5f),
			ColorUtils.withAlpha(theme.getTextPrimary(), Math.round(255 * alpha)), FontRenderer2D.Weight.SEMIBOLD);
		if (showDimension.isEnabled()) {
			FontRenderer2D.drawScaled(ctx, dispDim, x + 13.0f, drawY + 17.5f,
				ColorUtils.withAlpha(theme.getTextMuted(), Math.round(220 * alpha)), 0.78f, FontRenderer2D.Weight.MEDIUM);
		}
	}

	private static String formatBiome(String path) {
		String known = BIOME_NAMES.get(path);
		if (known != null) return known;
		String[] parts = path.split("_");
		StringBuilder sb = new StringBuilder();
		for (String part : parts) {
			if (part.isEmpty()) continue;
			if (!sb.isEmpty()) sb.append(' ');
			sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
		}
		return sb.toString();
	}

	private static String formatDimension(String path) {
		return switch (path) {
			case "overworld" -> "Обычный мир";
			case "the_nether" -> "Незер";
			case "the_end" -> "Край";
			default -> path;
		};
	}
}
