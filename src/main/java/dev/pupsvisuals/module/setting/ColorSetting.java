package dev.pupsvisuals.module.setting;

import dev.pupsvisuals.util.color.ColorUtils;

public class ColorSetting extends Setting<Integer> {
	private boolean rainbow;

	public ColorSetting(String name, String description, int defaultArgb) {
		super(name, description, defaultArgb);
	}

	public boolean isRainbow() {
		return rainbow;
	}

	public void setRainbow(boolean rainbow) {
		this.rainbow = rainbow;
	}

	public int getEffectiveColor() {
		if (rainbow) {
			float hue = (System.currentTimeMillis() % 4000L) / 4000.0f;
			return ColorUtils.hsbToRgb(hue, 0.78f, 1.0f, ColorUtils.alpha(value));
		}
		return value;
	}
}
