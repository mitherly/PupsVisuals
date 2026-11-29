package dev.pupsvisuals.util.color;

public final class ColorUtils {
	private ColorUtils() {}

	public static int rgba(int r, int g, int b, int a) {
		return ((clamp255(a) & 0xFF) << 24)
			| ((clamp255(r) & 0xFF) << 16)
			| ((clamp255(g) & 0xFF) << 8)
			| (clamp255(b) & 0xFF);
	}

	public static int rgb(int r, int g, int b) {
		return rgba(r, g, b, 255);
	}

	public static int alpha(int argb) {
		return (argb >>> 24) & 0xFF;
	}

	public static int red(int argb) {
		return (argb >>> 16) & 0xFF;
	}

	public static int green(int argb) {
		return (argb >>> 8) & 0xFF;
	}

	public static int blue(int argb) {
		return argb & 0xFF;
	}

	public static float alphaF(int argb) {
		return alpha(argb) / 255.0f;
	}

	public static float redF(int argb) {
		return red(argb) / 255.0f;
	}

	public static float greenF(int argb) {
		return green(argb) / 255.0f;
	}

	public static float blueF(int argb) {
		return blue(argb) / 255.0f;
	}

	public static int withAlpha(int argb, int newAlpha) {
		return (argb & 0x00FFFFFF) | ((clamp255(newAlpha) & 0xFF) << 24);
	}

	public static int withAlpha(int argb, float alpha01) {
		return withAlpha(argb, Math.round(clamp01(alpha01) * 255.0f));
	}

	public static int mulAlpha(int argb, float multiplier) {
		int a = Math.round(alpha(argb) * clamp01(multiplier));
		return withAlpha(argb, a);
	}

	public static int lerp(int c1, int c2, float t) {
		float k = clamp01(t);
		int a = Math.round(alpha(c1) + (alpha(c2) - alpha(c1)) * k);
		int r = Math.round(red(c1) + (red(c2) - red(c1)) * k);
		int g = Math.round(green(c1) + (green(c2) - green(c1)) * k);
		int b = Math.round(blue(c1) + (blue(c2) - blue(c1)) * k);
		return rgba(r, g, b, a);
	}

	public static int wave(int c1, int c2, double speed, int offset) {
		double time = (System.currentTimeMillis() * 0.001 * speed) + offset * 0.08;
		float factor = (float) (0.5 + 0.5 * Math.sin(time));
		return lerp(c1, c2, factor);
	}

	public static int hsbToRgb(float hue, float saturation, float brightness, int alpha) {
		int rgb = java.awt.Color.HSBtoRGB(hue, clamp01(saturation), clamp01(brightness));
		return withAlpha(rgb, alpha);
	}

	public static int clamp255(int v) {
		return Math.max(0, Math.min(255, v));
	}

	public static float clamp01(float v) {
		return Math.max(0.0f, Math.min(1.0f, v));
	}

	public static int brighten(int argb, float amount) {
		return lerp(argb, rgba(255, 255, 255, alpha(argb)), clamp01(amount));
	}
}
