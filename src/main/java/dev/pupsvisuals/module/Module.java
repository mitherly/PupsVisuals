package dev.pupsvisuals.module;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.setting.Setting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.anim.Animation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
	private final String name;
	private final String description;
	private final Category category;
	private boolean enabled;
	private int keyCode = -1;
	private final List<Setting<?>> settings = new ArrayList<>();
	private final Animation toggleAnimation = new Animation(0.0, 12.0);
	private final Animation hoverAnimation = new Animation(0.0, 14.0);

	protected Module(String name, String description, Category category, boolean defaultEnabled) {
		this.name = name;
		this.description = description;
		this.category = category;
		this.enabled = defaultEnabled;
		this.toggleAnimation.snap(defaultEnabled ? 1.0 : 0.0);
	}

	protected Module(String name, String description, Category category) {
		this(name, description, category, false);
	}

	protected <S extends Setting<?>> S addSetting(S setting) {
		settings.add(setting);
		return setting;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Category getCategory() {
		return category;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		if (this.enabled == enabled) return;
		this.enabled = enabled;
		this.toggleAnimation.setTarget(enabled ? 1.0 : 0.0);
		if (enabled) {
			onEnable();
		} else {
			onDisable();
		}
		PupsVisuals app = PupsVisuals.get();
		if (app != null && category != Category.THEME) {
			app.getNotificationManager().push(
				name,
				enabled
					? dev.pupsvisuals.util.i18n.Lang.t("Модуль включён", "Module enabled")
					: dev.pupsvisuals.util.i18n.Lang.t("Модуль выключен", "Module disabled"),
				enabled ? NotificationManager.Type.ENABLE : NotificationManager.Type.DISABLE,
				1800L
			);
		}
	}

	public void setEnabledSilent(boolean enabled) {
		this.enabled = enabled;
		this.toggleAnimation.snap(enabled ? 1.0 : 0.0);
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public int getKeyCode() {
		return keyCode;
	}

	public void setKeyCode(int keyCode) {
		this.keyCode = keyCode;
	}

	public List<Setting<?>> getSettings() {
		return Collections.unmodifiableList(settings);
	}

	public float getToggleProgress() {
		toggleAnimation.setTarget(enabled ? 1.0 : 0.0);
		return toggleAnimation.getFloat();
	}

	public float updateToggleProgress() {
		toggleAnimation.setTarget(enabled ? 1.0 : 0.0);
		return (float) toggleAnimation.update();
	}

	public Animation getHoverAnimation() {
		return hoverAnimation;
	}

	protected void onEnable() {}

	protected void onDisable() {}

	public void onTick() {}
}
