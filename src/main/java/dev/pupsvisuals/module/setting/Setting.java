package dev.pupsvisuals.module.setting;

import java.util.function.BooleanSupplier;

public abstract class Setting<T> {
	private final String name;
	private final String description;
	protected T value;
	private BooleanSupplier visibility = () -> true;

	protected Setting(String name, String description, T defaultValue) {
		this.name = name;
		this.description = description;
		this.value = defaultValue;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public T getValue() {
		return value;
	}

	public void setValue(T value) {
		this.value = value;
	}

	public Setting<T> visibleWhen(BooleanSupplier visibility) {
		this.visibility = visibility;
		return this;
	}

	public boolean isVisible() {
		return visibility.getAsBoolean();
	}
}
