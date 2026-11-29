package dev.pupsvisuals.module.setting;

public class BindSetting extends Setting<Integer> {
	public BindSetting(String name, String description, int keyCode) {
		super(name, description, keyCode);
	}

	public int getKey() {
		return value;
	}

	public void setKey(int key) {
		setValue(key);
	}
}
