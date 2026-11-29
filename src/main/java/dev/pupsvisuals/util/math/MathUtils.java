package dev.pupsvisuals.util.math;

public final class MathUtils {
	private MathUtils() {}

	public static float clamp(float val, float min, float max) {
		return Math.max(min, Math.min(max, val));
	}

	public static double clamp(double val, double min, double max) {
		return Math.max(min, Math.min(max, val));
	}

	public static int clamp(int val, int min, int max) {
		return Math.max(min, Math.min(max, val));
	}

	public static double lerp(double a, double b, double t) {
		return a + (b - a) * clamp(t, 0.0, 1.0);
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * clamp(t, 0.0f, 1.0f);
	}

	public static float smoothstep(float edge0, float edge1, float x) {
		float t = clamp((x - edge0) / (edge1 - edge0), 0.0f, 1.0f);
		return t * t * (3.0f - 2.0f * t);
	}
}
