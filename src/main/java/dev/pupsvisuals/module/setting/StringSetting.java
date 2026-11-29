package dev.pupsvisuals.module.setting;

public class StringSetting extends Setting<String> {
	private final String placeholder;
	private final int maxLength;

	public StringSetting(String name, String description, String defaultValue, String placeholder, int maxLength) {
		super(name, description, defaultValue != null ? defaultValue : "");
		this.placeholder = placeholder != null ? placeholder : "";
		this.maxLength = Math.max(8, maxLength);
	}

	@Override
	public void setValue(String value) {
		if (value == null) value = "";
		if (value.length() > maxLength) {
			value = value.substring(0, maxLength);
		}
		super.setValue(value);
	}

	public String getPlaceholder() {
		return placeholder;
	}

	public int getMaxLength() {
		return maxLength;
	}
}
