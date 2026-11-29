package dev.pupsvisuals.render;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FontRenderer2D {
	public enum Weight {
		MEDIUM(new StyleSpriteSource.Font(Identifier.of(PupsVisuals.MOD_ID, "ui_medium"))),
		SEMIBOLD(new StyleSpriteSource.Font(Identifier.of(PupsVisuals.MOD_ID, "ui_semibold"))),
		BOLD(new StyleSpriteSource.Font(Identifier.of(PupsVisuals.MOD_ID, "ui_bold"))),
		HERO(new StyleSpriteSource.Font(Identifier.of(PupsVisuals.MOD_ID, "ui_hero")));

		public final Style style;

		Weight(StyleSpriteSource.Font font) {
			this.style = Style.EMPTY.withFont(font);
		}
	}

	private static final int MAX_CACHE = 1024;
	private static final Map<Weight, Map<String, Text>> STYLED_CACHE = new EnumMap<>(Weight.class);
	private static final Map<Weight, Map<String, Integer>> WIDTH_CACHE = new EnumMap<>(Weight.class);
	private static final Map<GradientKey, Text> GRADIENT_CACHE = lruMap(512);
	private static ThemeManager.FontStyle cachedFontStyle = ThemeManager.FontStyle.MONTSERRAT;

	private record GradientKey(String text, int c1Rgb, int c2Rgb, Weight weight) {}

	private static <K, V> Map<K, V> lruMap(int maxEntries) {
		return new LinkedHashMap<>(Math.min(maxEntries, 256), 0.75f, true) {
			@Override
			protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
				return size() > maxEntries;
			}
		};
	}

	static {
		for (Weight w : Weight.values()) {
			STYLED_CACHE.put(w, lruMap(MAX_CACHE));
			WIDTH_CACHE.put(w, lruMap(MAX_CACHE));
		}
	}

	private FontRenderer2D() {}

	private static ThemeManager.FontStyle activeFontStyle() {
		PupsVisuals app = PupsVisuals.get();
		ThemeManager.FontStyle current = app != null ? app.getThemeManager().getFontStyle() : ThemeManager.FontStyle.MONTSERRAT;
		if (current != cachedFontStyle) {
			cachedFontStyle = current;
			for (Weight w : Weight.values()) {
				STYLED_CACHE.get(w).clear();
				WIDTH_CACHE.get(w).clear();
			}
			GRADIENT_CACHE.clear();
		}
		return current;
	}

	private static Style resolveStyle(Weight weight) {
		if (weight == Weight.HERO) {
			return activeFontStyle() == ThemeManager.FontStyle.VANILLA ? Style.EMPTY : Weight.HERO.style;
		}
		return switch (activeFontStyle()) {
			case VANILLA -> Style.EMPTY;
			case BOLD -> (weight == Weight.MEDIUM ? Weight.SEMIBOLD : Weight.BOLD).style;
			default -> weight.style;
		};
	}

	public static Text styled(String text, Weight weight) {
		if (text == null) return Text.empty();
		activeFontStyle();
		Map<String, Text> cache = STYLED_CACHE.get(weight);
		Text cached = cache.get(text);
		if (cached != null) return cached;
		Text created = Text.literal(text).setStyle(resolveStyle(weight));
		cache.put(text, created);
		return created;
	}

	public static int width(String text, Weight weight) {
		if (text == null || text.isEmpty()) return 0;
		activeFontStyle();
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		if (tr == null) return text.length() * 6;
		Map<String, Integer> cache = WIDTH_CACHE.get(weight);
		Integer cached = cache.get(text);
		if (cached != null) return cached;
		int w = tr.getWidth(styled(text, weight));
		cache.put(text, w);
		return w;
	}

	public static float widthScaled(String text, float scale, Weight weight) {
		return width(text, weight) * effectiveScale(scale);
	}

	public static float lineHeight(float scale) {
		return 9.0f * effectiveScale(scale);
	}

	public static void draw(DrawContext ctx, String text, float x, float y, int color, Weight weight, boolean shadow) {
		drawScaled(ctx, text, x, y, 1.0f, color, weight, shadow);
	}

	public static void drawScaled(DrawContext ctx, String text, float x, float y, float scale, int color, Weight weight, boolean shadow) {
		if (ColorUtils.alpha(color) <= 2 || text == null || text.isEmpty()) return;
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		if (tr == null) return;

		drawAlignedText(ctx, tr, styled(text, weight), x, y, effectiveScale(scale), color, shadow);
	}

	public static void drawCentered(DrawContext ctx, String text, float centerX, float y, float scale, int color, Weight weight, boolean shadow) {
		float w = widthScaled(text, scale, weight);
		drawScaled(ctx, text, centerX - w * 0.5f, y, scale, color, weight, shadow);
	}

	public static void draw(DrawContext ctx, String text, float x, float y, int color, Weight weight) {
		draw(ctx, text, x, y, color, weight, false);
	}

	public static void drawScaled(DrawContext ctx, String text, float x, float y, int color, float scale, Weight weight) {
		drawScaled(ctx, text, x, y, scale, color, weight, false);
	}

	public static void drawCentered(DrawContext ctx, String text, float centerX, float y, int color, Weight weight) {
		drawCentered(ctx, text, centerX, y, 1.0f, color, weight, false);
	}

	public static void drawCenteredScaled(DrawContext ctx, String text, float centerX, float y, int color, float scale, Weight weight) {
		drawCentered(ctx, text, centerX, y, scale, color, weight, false);
	}

	public static void drawGradient(DrawContext ctx, String text, float x, float y, float scale, int c1, int c2, Weight weight, boolean shadow) {
		if (text == null || text.isEmpty()) return;
		int alpha = ColorUtils.alpha(c1);
		if (alpha <= 2) return;
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		if (tr == null) return;

		int len = text.length();
		if (len == 1) {
			drawScaled(ctx, text, x, y, scale, c1, weight, shadow);
			return;
		}

		activeFontStyle();
		int c1q = (c1 & 0x00F8F8F8);
		int c2q = (c2 & 0x00F8F8F8);
		GradientKey key = new GradientKey(text, c1q, c2q, weight);
		Text built = GRADIENT_CACHE.get(key);
		if (built == null) {
			if (GRADIENT_CACHE.size() >= MAX_CACHE) GRADIENT_CACHE.clear();
			Style baseStyle = resolveStyle(weight);
			MutableText mt = Text.empty();
			for (int i = 0; i < len; i++) {
				float t = i / (float) (len - 1);
				int col = ColorUtils.lerp(c1, c2, t) & 0x00FFFFFF;
				mt.append(Text.literal(String.valueOf(text.charAt(i))).setStyle(baseStyle.withColor(col)));
			}
			built = mt;
			GRADIENT_CACHE.put(key, built);
		}

		int baseAlpha = (alpha << 24) | 0x00FFFFFF;
		drawAlignedText(ctx, tr, built, x, y, effectiveScale(scale), baseAlpha, shadow);
	}

	private static float effectiveScale(float requested) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return requested;
		return requested * app.getThemeManager().getFontScale();
	}

	private static void drawAlignedText(DrawContext ctx, TextRenderer tr, Text text, float x, float y, float scale, int color, boolean shadow) {
		PupsVisuals app = PupsVisuals.get();
		boolean forceShadow = shadow || (app != null && app.getThemeManager().isTextShadow());

		int guiScale = Math.max(1, MinecraftClient.getInstance().getWindow().getScaleFactor());
		float sx = Math.round(x * guiScale) / (float) guiScale;
		float sy = Math.round(y * guiScale) / (float) guiScale;

		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(sx, sy);
		if (scale != 1.0f) {
			ctx.getMatrices().scale(scale, scale);
		}
		ctx.drawText(tr, text, 0, 0, color, forceShadow);
		ctx.getMatrices().popMatrix();
	}
}
