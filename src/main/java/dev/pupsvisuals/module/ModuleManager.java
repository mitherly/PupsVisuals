package dev.pupsvisuals.module;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModuleManager {
	private final List<Module> modules = new ArrayList<>();
	private final Map<Class<? extends Module>, Module> byClass = new LinkedHashMap<>();

	public void register(Module module) {
		modules.add(module);
		byClass.put(module.getClass(), module);
	}

	public List<Module> getModules() {
		return Collections.unmodifiableList(modules);
	}

	public List<Module> getByCategory(Category category) {
		List<Module> list = new ArrayList<>();
		for (Module m : modules) {
			if (m.getCategory() == category) {
				list.add(m);
			}
		}
		return list;
	}

	public List<Module> getEnabledModules() {
		List<Module> list = new ArrayList<>();
		for (Module m : modules) {
			if (m.isEnabled()) {
				list.add(m);
			}
		}
		return list;
	}

	public Module getByName(String name) {
		for (Module m : modules) {
			if (m.getName().equalsIgnoreCase(name)) {
				return m;
			}
		}
		return null;
	}

	@SuppressWarnings("unchecked")
	public <T extends Module> T get(Class<T> clazz) {
		return (T) byClass.get(clazz);
	}

	public void onTick() {
		for (Module m : modules) {
			if (m.isEnabled()) {
				m.onTick();
			}
		}
	}

	public void onKeyPress(int keyCode) {
		if (keyCode <= 0) return;
		for (Module m : modules) {
			if (m.getKeyCode() == keyCode) {
				m.toggle();
			}
		}
	}
}
