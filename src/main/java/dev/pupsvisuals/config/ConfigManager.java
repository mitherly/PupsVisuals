package dev.pupsvisuals.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.ModuleManager;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.module.setting.Setting;
import dev.pupsvisuals.module.setting.StringSetting;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.color.ThemePreset;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final String SHARE_PREFIX = "PUPSCFG:";

	private final Path configDir;
	private final ModuleManager moduleManager;
	private final ThemeManager themeManager;
	private final Map<String, HudBounds> hudPositions;

	public record ProfileMeta(String name, int enabledCount, long lastModifiedMs) {}

	public ConfigManager(Path configDir, ModuleManager moduleManager, ThemeManager themeManager, Map<String, HudBounds> hudPositions) {
		this.configDir = configDir;
		this.moduleManager = moduleManager;
		this.themeManager = themeManager;
		this.hudPositions = hudPositions;
	}

	public Path getConfigDir() {
		return configDir;
	}

	public void openFolder() {
		try {
			Files.createDirectories(configDir);
			net.minecraft.util.Util.getOperatingSystem().open(configDir);
		} catch (Exception e) {
			PupsVisuals.LOGGER.error("Failed to open config directory {}", configDir, e);
		}
	}

	public JsonObject serializeCurrent() {
		JsonObject root = new JsonObject();

		JsonObject themeObj = new JsonObject();
		themeObj.addProperty("preset", themeManager.getPreset().name());
		themeObj.addProperty("hudStyle", themeManager.getHudStyle().name());
		themeObj.addProperty("fontStyle", themeManager.getFontStyle().name());
		themeObj.addProperty("useCustomAccent", themeManager.isUseCustomAccent());
		themeObj.addProperty("customPrimary", themeManager.getCustomPrimary());
		themeObj.addProperty("customSecondary", themeManager.getCustomSecondary());
		themeObj.addProperty("panelAlpha", themeManager.getPanelAlpha());
		themeObj.addProperty("cornerRadius", themeManager.getCornerRadius());
		themeObj.addProperty("glowIntensity", themeManager.getGlowIntensity());
		themeObj.addProperty("animatedGradient", themeManager.isAnimatedGradient());
		themeObj.addProperty("animatedBorders", themeManager.isAnimatedBorders());
		themeObj.addProperty("fontScale", themeManager.getFontScale());
		themeObj.addProperty("textShadow", themeManager.isTextShadow());
		themeObj.addProperty("wallpaperPreset", themeManager.getWallpaperPreset());
		themeObj.addProperty("language", themeManager.getLanguage().code);
		root.add("theme", themeObj);

		JsonObject hudObj = new JsonObject();
		for (Map.Entry<String, HudBounds> entry : hudPositions.entrySet()) {
			JsonObject pos = new JsonObject();
			pos.addProperty("x", entry.getValue().getX());
			pos.addProperty("y", entry.getValue().getY());
			pos.addProperty("scale", entry.getValue().getScale());
			hudObj.add(entry.getKey(), pos);
		}
		root.add("hud", hudObj);

		JsonObject modulesObj = new JsonObject();
		for (Module m : moduleManager.getModules()) {
			JsonObject mObj = new JsonObject();
			mObj.addProperty("enabled", m.isEnabled());
			mObj.addProperty("key", m.getKeyCode());

			JsonObject settingsObj = new JsonObject();
			for (Setting<?> s : m.getSettings()) {
				if (s instanceof BooleanSetting bs) {
					settingsObj.addProperty(s.getName(), bs.isEnabled());
				} else if (s instanceof NumberSetting ns) {
					settingsObj.addProperty(s.getName(), ns.getValue());
				} else if (s instanceof ModeSetting ms) {
					settingsObj.addProperty(s.getName(), ms.getValue());
				} else if (s instanceof StringSetting ss) {
					settingsObj.addProperty(s.getName(), ss.getValue());
				} else if (s instanceof ColorSetting cs) {
					JsonObject cObj = new JsonObject();
					cObj.addProperty("value", cs.getValue());
					cObj.addProperty("rainbow", cs.isRainbow());
					settingsObj.add(s.getName(), cObj);
				} else if (s instanceof BindSetting bs) {
					settingsObj.addProperty(s.getName(), bs.getKey());
				}
			}
			mObj.add("settings", settingsObj);
			modulesObj.add(m.getName(), mObj);
		}
		root.add("modules", modulesObj);
		return root;
	}

	public boolean applyJson(JsonObject root) {
		try {
			if (root.has("theme") && root.get("theme").isJsonObject()) {
				JsonObject t = root.getAsJsonObject("theme");
				if (t.has("preset")) {
					try {
						themeManager.setPreset(ThemePreset.valueOf(t.get("preset").getAsString()));
					} catch (IllegalArgumentException ignored) {}
				}
				if (t.has("hudStyle")) {
					try {
						themeManager.setHudStyle(ThemeManager.HudStyle.valueOf(t.get("hudStyle").getAsString()));
					} catch (IllegalArgumentException ignored) {}
				}
				if (t.has("fontStyle")) {
					try {
						themeManager.setFontStyle(ThemeManager.FontStyle.valueOf(t.get("fontStyle").getAsString()));
					} catch (IllegalArgumentException ignored) {}
				}
				if (t.has("useCustomAccent")) themeManager.setUseCustomAccent(t.get("useCustomAccent").getAsBoolean());
				if (t.has("customPrimary")) themeManager.setCustomPrimary(t.get("customPrimary").getAsInt());
				if (t.has("customSecondary")) themeManager.setCustomSecondary(t.get("customSecondary").getAsInt());
				if (t.has("panelAlpha")) themeManager.setPanelAlpha(t.get("panelAlpha").getAsFloat());
				if (t.has("cornerRadius")) themeManager.setCornerRadius(t.get("cornerRadius").getAsFloat());
				if (t.has("glowIntensity")) themeManager.setGlowIntensity(t.get("glowIntensity").getAsFloat());
				if (t.has("animatedGradient")) themeManager.setAnimatedGradient(t.get("animatedGradient").getAsBoolean());
				if (t.has("animatedBorders")) themeManager.setAnimatedBorders(t.get("animatedBorders").getAsBoolean());
				if (t.has("fontScale")) themeManager.setFontScale(t.get("fontScale").getAsFloat());
				if (t.has("textShadow")) themeManager.setTextShadow(t.get("textShadow").getAsBoolean());
				if (t.has("wallpaperPreset")) themeManager.setWallpaperPreset(t.get("wallpaperPreset").getAsInt());
				if (t.has("language")) {
					themeManager.setLanguage("EN".equalsIgnoreCase(t.get("language").getAsString())
						? dev.pupsvisuals.util.i18n.Lang.Language.EN
						: dev.pupsvisuals.util.i18n.Lang.Language.RU);
				}
			}

			if (root.has("hud") && root.get("hud").isJsonObject()) {
				JsonObject hudObj = root.getAsJsonObject("hud");
				for (Map.Entry<String, HudBounds> entry : hudPositions.entrySet()) {
					if (hudObj.has(entry.getKey()) && hudObj.get(entry.getKey()).isJsonObject()) {
						JsonObject pos = hudObj.getAsJsonObject(entry.getKey());
						if (pos.has("x")) entry.getValue().setX(pos.get("x").getAsFloat());
						if (pos.has("y")) entry.getValue().setY(pos.get("y").getAsFloat());
						if (pos.has("scale")) entry.getValue().setScale(pos.get("scale").getAsFloat());
					}
				}
			}

			if (root.has("modules") && root.get("modules").isJsonObject()) {
				JsonObject modulesObj = root.getAsJsonObject("modules");
				for (Module m : moduleManager.getModules()) {
					if (!modulesObj.has(m.getName())) continue;
					JsonObject mObj = modulesObj.getAsJsonObject(m.getName());
					if (mObj.has("enabled")) {
						m.setEnabledSilent(mObj.get("enabled").getAsBoolean());
					}
					if (mObj.has("key")) {
						m.setKeyCode(mObj.get("key").getAsInt());
					}
					if (mObj.has("settings") && mObj.get("settings").isJsonObject()) {
						JsonObject sObj = mObj.getAsJsonObject("settings");
						for (Setting<?> s : m.getSettings()) {
							if (!sObj.has(s.getName())) continue;
							JsonElement el = sObj.get(s.getName());
							if (s instanceof BooleanSetting bs) {
								bs.setValue(el.getAsBoolean());
							} else if (s instanceof NumberSetting ns) {
								ns.setValue(el.getAsDouble());
							} else if (s instanceof ModeSetting ms) {
								ms.setValue(el.getAsString());
							} else if (s instanceof StringSetting ss) {
								ss.setValue(el.getAsString());
							} else if (s instanceof ColorSetting cs && el.isJsonObject()) {
								JsonObject cObj = el.getAsJsonObject();
								if (cObj.has("value")) cs.setValue(cObj.get("value").getAsInt());
								if (cObj.has("rainbow")) cs.setRainbow(cObj.get("rainbow").getAsBoolean());
							} else if (s instanceof BindSetting bs) {
								bs.setKey(el.getAsInt());
							}
						}
					}
				}
			}
			return true;
		} catch (Exception e) {
			PupsVisuals.LOGGER.error("Failed to apply config JSON", e);
			return false;
		}
	}

	public void save(String profileName) {
		try {
			Files.createDirectories(configDir);
			Path file = configDir.resolve(sanitize(profileName) + ".json");
			Files.writeString(file, GSON.toJson(serializeCurrent()), StandardCharsets.UTF_8);
		} catch (IOException e) {
			PupsVisuals.LOGGER.error("Failed to save config {}", profileName, e);
		}
	}

	public boolean load(String profileName) {
		Path file = configDir.resolve(sanitize(profileName) + ".json");
		if (!Files.exists(file)) {
			return false;
		}
		try {
			String raw = Files.readString(file, StandardCharsets.UTF_8);
			JsonObject root = JsonParser.parseString(raw).getAsJsonObject();
			return applyJson(root);
		} catch (Exception e) {
			PupsVisuals.LOGGER.error("Failed to load config {}", profileName, e);
			return false;
		}
	}

	public boolean deleteProfile(String profileName) {
		String clean = sanitize(profileName);
		if ("default".equalsIgnoreCase(clean)) return false;
		try {
			return Files.deleteIfExists(configDir.resolve(clean + ".json"));
		} catch (IOException e) {
			return false;
		}
	}

	public boolean duplicateProfile(String sourceName, String targetName) {
		Path src = configDir.resolve(sanitize(sourceName) + ".json");
		Path dst = configDir.resolve(sanitize(targetName) + ".json");
		if (!Files.exists(src)) return false;
		try {
			Files.createDirectories(configDir);
			Files.writeString(dst, Files.readString(src, StandardCharsets.UTF_8), StandardCharsets.UTF_8);
			return true;
		} catch (IOException e) {
			return false;
		}
	}

	public String exportShareCode(String profileName) {
		try {
			String json;
			Path file = configDir.resolve(sanitize(profileName) + ".json");
			if (Files.exists(file)) {
				json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).toString();
			} else {
				json = serializeCurrent().toString();
			}
			return SHARE_PREFIX + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
		} catch (Exception e) {
			return null;
		}
	}

	public String importShareCode(String targetName, String rawInput) {
		if (rawInput == null || rawInput.isBlank()) return null;
		try {
			String trimmed = rawInput.trim();
			String jsonStr;
			if (trimmed.startsWith(SHARE_PREFIX)) {
				byte[] decoded = Base64.getDecoder().decode(trimmed.substring(SHARE_PREFIX.length()).trim());
				jsonStr = new String(decoded, StandardCharsets.UTF_8);
			} else if (trimmed.startsWith("{")) {
				jsonStr = trimmed;
			} else {
				return null;
			}
			JsonObject root = JsonParser.parseString(jsonStr).getAsJsonObject();
			if (!root.has("modules") && !root.has("theme")) return null;

			String cleanName = sanitize(targetName);
			Files.createDirectories(configDir);
			Files.writeString(configDir.resolve(cleanName + ".json"), GSON.toJson(root), StandardCharsets.UTF_8);
			return cleanName;
		} catch (Exception e) {
			return null;
		}
	}

	public List<String> listProfiles() {
		List<String> names = new ArrayList<>();
		if (!Files.exists(configDir)) return names;
		try (Stream<Path> stream = Files.list(configDir)) {
			stream.filter(p -> p.getFileName().toString().endsWith(".json"))
				.forEach(p -> {
					String f = p.getFileName().toString();
					names.add(f.substring(0, f.length() - 5));
				});
		} catch (IOException ignored) {}
		Collections.sort(names);
		return names;
	}

	public List<ProfileMeta> listProfileMeta() {
		List<ProfileMeta> list = new ArrayList<>();
		for (String name : listProfiles()) {
			Path p = configDir.resolve(name + ".json");
			int enabled = 0;
			long modTime = 0L;
			try {
				modTime = Files.getLastModifiedTime(p).toMillis();
				JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
				if (root.has("modules") && root.get("modules").isJsonObject()) {
					JsonObject mods = root.getAsJsonObject("modules");
					for (Map.Entry<String, JsonElement> e : mods.entrySet()) {
						if (e.getValue().isJsonObject() && e.getValue().getAsJsonObject().has("enabled")
							&& e.getValue().getAsJsonObject().get("enabled").getAsBoolean()) {
							enabled++;
						}
					}
				}
			} catch (Exception ignored) {}
			list.add(new ProfileMeta(name, enabled, modTime));
		}
		return list;
	}

	public static String sanitize(String name) {
		if (name == null) return "default";
		String cleaned = name.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
		return cleaned.isEmpty() ? "custom" : cleaned;
	}
}
