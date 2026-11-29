package dev.pupsvisuals.module.setting;

import dev.pupsvisuals.util.anim.Animation;

public class BooleanSetting extends Setting<Boolean> {
	private final Animation toggleAnim;

	public BooleanSetting(String name, String description, boolean defaultValue) {
		super(name, description, defaultValue);
		this.toggleAnim = new Animation(defaultValue ? 1.0 : 0.0, 14.0);
	}

	public boolean isEnabled() {
		return Boolean.TRUE.equals(value);
	}

	public void toggle() {
		setValue(!isEnabled());
	}

	@Override
	public void setValue(Boolean value) {
		super.setValue(value);
		toggleAnim.setTarget(Boolean.TRUE.equals(value) ? 1.0 : 0.0);
	}

	public float getAnimationProgress() {
		toggleAnim.setTarget(isEnabled() ? 1.0 : 0.0);
		return (float) toggleAnim.update();
	}
}
