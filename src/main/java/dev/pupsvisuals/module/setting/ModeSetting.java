package dev.pupsvisuals.module.setting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

public class ModeSetting extends Setting<String> {
	private final List<String> modes;

	public ModeSetting(String name, String description, String defaultMode, String... modes) {
		super(name, description, defaultMode);
		this.modes = new ArrayList<>(Arrays.asList(modes));
	}

	public List<String> getModes() {
		return modes;
	}

	public void setModes(Collection<String> newModes) {
		modes.clear();
		if (newModes != null) {
			modes.addAll(newModes);
		}
		if (!modes.isEmpty()) {
			for (String m : modes) {
				if (m.equalsIgnoreCase(value)) {
					super.setValue(m);
					return;
				}
			}
			super.setValue(modes.get(0));
		}
	}

	public boolean is(String mode) {
		return value.equalsIgnoreCase(mode);
	}

	public void cycle(int dir) {
		if (modes.isEmpty()) return;
		int idx = modes.indexOf(value);
		if (idx < 0) idx = 0;
		int next = (idx + dir % modes.size() + modes.size()) % modes.size();
		setValue(modes.get(next));
	}

	@Override
	public void setValue(String value) {
		if (value == null) return;
		for (String m : modes) {
			if (m.equalsIgnoreCase(value)) {
				super.setValue(m);
				return;
			}
		}
	}
}
