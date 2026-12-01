package dev.pupsvisuals.module.setting;

import java.util.Locale;

public class NumberSetting extends Setting<Double> {
	private final double min;
	private final double max;
	private final double step;
	private final String suffix;

	public NumberSetting(String name, String description, double defaultValue, double min, double max, double step) {
		this(name, description, defaultValue, min, max, step, "");
	}

	public NumberSetting(String name, String description, double defaultValue, double min, double max, double step, String suffix) {
		super(name, description, clampAndSnap(defaultValue, min, max, step));
		this.min = min;
		this.max = max;
		this.step = step;
		this.suffix = suffix;
	}

	@Override
	public void setValue(Double value) {
		super.setValue(clampAndSnap(value, min, max, step));
	}

	public double getMin() {
		return min;
	}

	public double getMax() {
		return max;
	}

	public double getStep() {
		return step;
	}

	public String getSuffix() {
		return suffix;
	}

	public float getFloat() {
		return value.floatValue();
	}

	public int getInt() {
		return (int) Math.round(value);
	}

	public double getNormalized() {
		if (max <= min) return 0.0;
		return (value - min) / (max - min);
	}

	public void setFromNormalized(double t) {
		double clamped = Math.max(0.0, Math.min(1.0, t));
		setValue(min + (max - min) * clamped);
	}

	public String format() {
		String displaySuffix = dev.pupsvisuals.util.i18n.Lang.suffix(suffix);
		if (step >= 1.0 && Math.abs(value - Math.round(value)) < 1e-6) {
			return Math.round(value) + displaySuffix;
		}
		if (step >= 0.1) {
			return String.format(Locale.US, "%.1f%s", value, displaySuffix);
		}
		return String.format(Locale.US, "%.2f%s", value, displaySuffix);
	}

	private static double clampAndSnap(double v, double min, double max, double step) {
		double clamped = Math.max(min, Math.min(max, v));
		if (step > 0) {
			clamped = Math.round(clamped / step) * step;
			clamped = Math.max(min, Math.min(max, clamped));
		}
		return clamped;
	}
}
