package dev.pupsvisuals.render;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2fc;

public final class Render2D {
	public static final Identifier LOGO_TEX = Identifier.of(PupsVisuals.MOD_ID, "textures/logo.png");

	private Render2D() {}

	public static void drawLogo(DrawContext ctx, float x, float y, float size, int tintColor) {
		if (size <= 1.0f || ColorUtils.alpha(tintColor) <= 2) return;
		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(x, y);
		float s = size / 256.0f;
		ctx.getMatrices().scale(s, s);
		ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO_TEX, 0, 0, 0.0f, 0.0f, 256, 256, 256, 256, tintColor);
		ctx.getMatrices().popMatrix();
	}

	public static void roundedRect(DrawContext ctx, float x, float y, float w, float h, float radius, int color) {
		roundedRectGradient(ctx, x, y, w, h, radius, color, color, color, color);
	}

	public static void roundedRectHorizontal(DrawContext ctx, float x, float y, float w, float h, float radius, int leftColor, int rightColor) {
		roundedRectGradient(ctx, x, y, w, h, radius, leftColor, leftColor, rightColor, rightColor);
	}

	public static void roundedRectVertical(DrawContext ctx, float x, float y, float w, float h, float radius, int topColor, int bottomColor) {
		roundedRectGradient(ctx, x, y, w, h, radius, topColor, bottomColor, bottomColor, topColor);
	}

	public static void roundedRectGradient(
		DrawContext ctx,
		float x, float y, float w, float h,
		float radius,
		int colTL, int colBL, int colBR, int colTR
	) {
		submitRectMode(ctx, x, y, w, h, radius, 1.0f, colTL, colBL, colBR, colTR, 0);
	}

	public static void liquidGlassFill(
		DrawContext ctx,
		float x, float y, float w, float h,
		float radius,
		int colTL, int colBL, int colBR, int colTR
	) {
		submitRectMode(ctx, x, y, w, h, radius, 1.0f, colTL, colBL, colBR, colTR, -1);
	}

	public static void glow(DrawContext ctx, float x, float y, float w, float h, float radius, float spread, int color) {
		glowGradient(ctx, x, y, w, h, radius, spread, color, color, color, color);
	}

	public static void glowGradient(
		DrawContext ctx,
		float x, float y, float w, float h,
		float radius, float spread,
		int colTL, int colBL, int colBR, int colTR
	) {
		if (spread <= 0.5f) return;
		submitRectMode(ctx, x, y, w, h, radius, spread + 1.0f, colTL, colBL, colBR, colTR, encode16(Math.max(0.5f, spread)));
	}

	public static void roundedOutline(DrawContext ctx, float x, float y, float w, float h, float radius, float thickness, int color) {
		roundedOutlineGradient(ctx, x, y, w, h, radius, thickness, color, color, color, color);
	}

	public static void roundedOutlineGradient(
		DrawContext ctx,
		float x, float y, float w, float h,
		float radius, float thickness,
		int colTL, int colBL, int colBR, int colTR
	) {
		if (thickness <= 0.1f) return;
		submitRectMode(ctx, x, y, w, h, radius, 1.0f, colTL, colBL, colBR, colTR, -encode16(Math.max(0.5f, thickness)));
	}

	public static void animatedBorder(DrawContext ctx, float x, float y, float w, float h, float radius, float thickness, float alpha) {
		PupsVisuals app = PupsVisuals.get();
		ThemeManager theme = app != null ? app.getThemeManager() : null;
		int c1 = theme != null ? theme.getPrimary() : 0xFF8B5CF6;
		int c2 = theme != null ? theme.getSecondary() : 0xFF38BDF8;
		double t = (System.currentTimeMillis() % 4000L) / 4000.0 * Math.PI * 2.0;

		int tl = ColorUtils.mulAlpha(ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(t))), alpha);
		int bl = ColorUtils.mulAlpha(ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(t + 1.57))), alpha);
		int br = ColorUtils.mulAlpha(ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(t + 3.14))), alpha);
		int tr = ColorUtils.mulAlpha(ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(t + 4.71))), alpha);
		roundedOutlineGradient(ctx, x, y, w, h, radius, thickness, tl, bl, br, tr);
	}

	public static void liquidPill(DrawContext ctx, float x, float y, float w, float h, float alpha, int glowColor, float glowSpread) {
		float radius = h * 0.5f;
		PupsVisuals app = PupsVisuals.get();
		ThemeManager theme = app != null ? app.getThemeManager() : null;
		ThemeManager.HudStyle style = theme != null ? theme.getHudStyle() : ThemeManager.HudStyle.CLEAN_DARK;

		if (style == ThemeManager.HudStyle.CLEAN_DARK || style == ThemeManager.HudStyle.MINIMAL) {
			int baseTop = theme != null ? theme.getSurfaceDark() : 0xE00B0C10;
			int baseBot = theme != null ? theme.getSurfaceCard() : 0xEB13151B;
			roundedRectVertical(ctx, x, y, w, h, Math.min(radius, 9.0f),
				ColorUtils.mulAlpha(baseTop, alpha * 0.92f),
				ColorUtils.mulAlpha(baseBot, alpha * 0.95f));
			roundedOutline(ctx, x, y, w, h, Math.min(radius, 9.0f), 0.75f, 0x24FFFFFF);
			return;
		}

		if (glowSpread > 0.5f && ColorUtils.alpha(glowColor) > 0) {
			glow(ctx, x, y, w, h, radius, glowSpread, glowColor);
		}
		int top = ColorUtils.withAlpha(0xFF0A0D14, Math.round(230 * alpha));
		int bot = ColorUtils.withAlpha(0xFF05070B, Math.round(240 * alpha));
		liquidGlassFill(ctx, x, y, w, h, radius, top, bot, bot, top);
	}

	public static void glassCard(
		DrawContext ctx,
		float x, float y, float w, float h,
		float radius,
		int bgTop, int bgBottom,
		int borderColor,
		int glowColor, float glowSpread
	) {
		PupsVisuals app = PupsVisuals.get();
		ThemeManager theme = app != null ? app.getThemeManager() : null;
		ThemeManager.HudStyle style = theme != null ? theme.getHudStyle() : ThemeManager.HudStyle.CLEAN_DARK;
		boolean animBorders = theme != null && theme.isAnimatedBorders();

		if (style == ThemeManager.HudStyle.CLEAN_DARK) {
			float r = Math.min(radius, 7.5f);
			float masterA = Math.max(ColorUtils.alphaF(bgTop), ColorUtils.alphaF(bgBottom));
			int top = ColorUtils.withAlpha(ColorUtils.lerp(bgTop, 0xFF0D0F14, 0.30f), ColorUtils.clamp01(masterA * 0.86f));
			int bot = ColorUtils.withAlpha(ColorUtils.lerp(bgBottom, 0xFF13161E, 0.30f), ColorUtils.clamp01(masterA * 0.92f));
			roundedRectVertical(ctx, x, y, w, h, r, top, bot);
			int subtleBorder = ColorUtils.alpha(borderColor) > 0
				? ColorUtils.lerp(0x26FFFFFF, ColorUtils.withAlpha(borderColor, 85), 0.30f)
				: 0x22FFFFFF;
			roundedOutline(ctx, x, y, w, h, r, 0.75f, subtleBorder);
			return;
		}

		if (style == ThemeManager.HudStyle.MINIMAL) {
			roundedRectVertical(ctx, x, y, w, h, Math.min(radius, 5.0f), bgTop, bgBottom);
			if (ColorUtils.alpha(borderColor) > 0) {
				roundedOutline(ctx, x, y, w, h, Math.min(radius, 5.0f), 0.8f, ColorUtils.mulAlpha(borderColor, 0.55f));
			}
			return;
		}

		if (glowSpread > 0.5f && ColorUtils.alpha(glowColor) > 0) {
			glow(ctx, x, y, w, h, radius, glowSpread, glowColor);
		}

		if (style == ThemeManager.HudStyle.LIQUID_GLASS) {
			// Optical tinted frosted base + specular refraction bevel rendered in single shader pass
			float masterA = Math.max(ColorUtils.alphaF(bgTop), ColorUtils.alphaF(bgBottom));
			int icyTint = theme != null ? ColorUtils.lerp(0xFF10192B, theme.getPrimary(), 0.14f) : 0xFF121C2E;
			int icyBot = theme != null ? ColorUtils.lerp(0xFF090D16, theme.getSecondary(), 0.08f) : 0xFF0A0E18;
			int topCol = ColorUtils.lerp(bgTop, icyTint, 0.45f);
			int botCol = ColorUtils.lerp(bgBottom, icyBot, 0.40f);
			topCol = ColorUtils.withAlpha(topCol, ColorUtils.clamp01(masterA * 0.78f));
			botCol = ColorUtils.withAlpha(botCol, ColorUtils.clamp01(masterA * 0.84f));
			liquidGlassFill(ctx, x, y, w, h, radius, topCol, botCol, botCol, topCol);

			if (animBorders && ColorUtils.alpha(borderColor) > 0) {
				animatedBorder(ctx, x, y, w, h, radius, 0.9f, ColorUtils.alphaF(borderColor) * 0.45f);
			}
			return;
		}

		if (style == ThemeManager.HudStyle.NEON_OUTLINE) {
			roundedRectVertical(ctx, x, y, w, h, radius, ColorUtils.mulAlpha(bgTop, 0.92f), ColorUtils.mulAlpha(bgBottom, 0.96f));
			if (animBorders) {
				animatedBorder(ctx, x, y, w, h, radius, 1.3f, Math.max(0.65f, ColorUtils.alphaF(borderColor)));
			} else if (ColorUtils.alpha(borderColor) > 0) {
				roundedOutline(ctx, x, y, w, h, radius, 1.2f, borderColor);
			}
			return;
		}

		// Classic Pulse Glass
		roundedRectVertical(ctx, x, y, w, h, radius, bgTop, bgBottom);
		if (animBorders && ColorUtils.alpha(borderColor) > 0) {
			animatedBorder(ctx, x, y, w, h, radius, 1.0f, ColorUtils.alphaF(borderColor));
		} else if (ColorUtils.alpha(borderColor) > 0) {
			roundedOutline(ctx, x, y, w, h, radius, 1.0f, borderColor);
		}
	}

	public static void wallpaper(DrawContext ctx, int width, int height, int preset, double mouseX, double mouseY) {
		if (width <= 0 || height <= 0) return;
		Matrix3x2fc pose = ctx.getMatrices();
		ScreenRect scissor = ctx.scissorStack.peekLast();

		int timeCode = (int) ((System.currentTimeMillis() % 120000L) / 4L);
		int mx = Math.max(0, Math.min(4096, (int) ((mouseX / Math.max(1.0, width)) * 4096.0)));
		int my = Math.max(0, Math.min(4096, (int) ((mouseY / Math.max(1.0, height)) * 4096.0)));

		ctx.state.addSimpleElement(SdfQuadRenderState.create(
			PupsPipelines.IOS_WALLPAPER,
			pose,
			0.0f, 0.0f, (float) width, (float) height,
			0.0f, 0.0f, 1.0f, 1.0f,
			0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF,
			timeCode, preset,
			mx, my,
			scissor
		));
	}

	public static void circle(DrawContext ctx, float cx, float cy, float radius, int color) {
		if (radius <= 0.25f || ColorUtils.alpha(color) == 0) return;
		float pad = radius + 1.5f;
		Matrix3x2fc pose = ctx.getMatrices();
		ScreenRect scissor = ctx.scissorStack.peekLast();

		ctx.state.addSimpleElement(SdfQuadRenderState.create(
			PupsPipelines.SDF_CIRCLE,
			pose,
			cx - pad, cy - pad, cx + pad, cy + pad,
			-pad, -pad, pad, pad,
			color, color, color, color,
			encode16(radius), 0,
			0, encode16(360.0f),
			scissor
		));
	}

	public static void ring(DrawContext ctx, float cx, float cy, float radius, float thickness, int color) {
		arc(ctx, cx, cy, radius, thickness, 0.0f, 360.0f, color, color);
	}

	public static void arc(DrawContext ctx, float cx, float cy, float radius, float thickness, float startDeg, float sweepDeg, int colStart, int colEnd) {
		if (radius <= 0.5f || thickness <= 0.1f || sweepDeg <= 0.5f) return;
		if (ColorUtils.alpha(colStart) == 0 && ColorUtils.alpha(colEnd) == 0) return;

		float pad = radius + 1.5f;
		Matrix3x2fc pose = ctx.getMatrices();
		ScreenRect scissor = ctx.scissorStack.peekLast();

		ctx.state.addSimpleElement(SdfQuadRenderState.create(
			PupsPipelines.SDF_CIRCLE,
			pose,
			cx - pad, cy - pad, cx + pad, cy + pad,
			-pad, -pad, pad, pad,
			colStart, colEnd, colEnd, colStart,
			encode16(radius), encode16(Math.max(0.5f, thickness)),
			encodeSigned16(startDeg), encode16(Math.min(360.0f, Math.max(0.0f, sweepDeg))),
			scissor
		));
	}

	private static void submitRectMode(
		DrawContext ctx,
		float x, float y, float w, float h,
		float radius, float pad,
		int colTL, int colBL, int colBR, int colTR,
		int uv2v
	) {
		if (w <= 0.5f || h <= 0.5f) return;
		if (ColorUtils.alpha(colTL) == 0 && ColorUtils.alpha(colBL) == 0
			&& ColorUtils.alpha(colBR) == 0 && ColorUtils.alpha(colTR) == 0) return;

		Matrix3x2fc pose = ctx.getMatrices();
		ScreenRect scissor = ctx.scissorStack.peekLast();

		ctx.state.addSimpleElement(SdfQuadRenderState.create(
			PupsPipelines.SDF_RECT,
			pose,
			x - pad, y - pad, x + w + pad, y + h + pad,
			-pad, -pad, w + pad, h + pad,
			colTL, colBL, colBR, colTR,
			encode16(w), encode16(h),
			encode16(Math.max(0.0f, radius)), uv2v,
			scissor
		));
	}

	private static int encode16(float value) {
		return Math.max(0, Math.min(32750, Math.round(value * 16.0f)));
	}

	private static int encodeSigned16(float value) {
		return Math.max(-32750, Math.min(32750, Math.round(value * 16.0f)));
	}
}
