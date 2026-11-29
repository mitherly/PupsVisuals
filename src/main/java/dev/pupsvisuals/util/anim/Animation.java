package dev.pupsvisuals.util.anim;

public class Animation {
	private double value;
	private double target;
	private double speed;
	private long lastNanos;

	public Animation(double initialValue, double speed) {
		this.value = initialValue;
		this.target = initialValue;
		this.speed = speed;
		this.lastNanos = System.nanoTime();
	}

	public void setTarget(double target) {
		this.target = target;
	}

	public void setSpeed(double speed) {
		this.speed = speed;
	}

	public void snap(double value) {
		this.value = value;
		this.target = value;
		this.lastNanos = System.nanoTime();
	}

	public double update() {
		long now = System.nanoTime();
		double dt = Math.min((now - lastNanos) / 1_000_000_000.0, 0.1);
		lastNanos = now;
		double factor = 1.0 - Math.exp(-speed * dt);
		value += (target - value) * factor;
		if (Math.abs(target - value) < 0.0005) {
			value = target;
		}
		return value;
	}

	public double getValue() {
		return value;
	}

	public float getFloat() {
		return (float) value;
	}

	public double getTarget() {
		return target;
	}

	public static float lerp(float a, float b, float t) {
		return a + (b - a) * clamp01(t);
	}

	public static double lerp(double a, double b, double t) {
		return a + (b - a) * Math.max(0.0, Math.min(1.0, t));
	}

	public static float clamp01(float v) {
		return Math.max(0.0f, Math.min(1.0f, v));
	}
}
