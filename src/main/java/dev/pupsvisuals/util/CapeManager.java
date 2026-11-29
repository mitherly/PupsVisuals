package dev.pupsvisuals.util;

import dev.pupsvisuals.PupsVisuals;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

public final class CapeManager {
	public record LoadedCape(Identifier textureId, boolean mcCapeLayout) {}

	public static final String NONE_LABEL = "Нет (добавь .png в capes/)";
	private static final Map<String, LoadedCape> CACHE = new HashMap<>();
	private static final List<String> FILES = new ArrayList<>();

	private CapeManager() {}

	public static Path getCapesDir() {
		return FabricLoader.getInstance().getGameDir().resolve("capes");
	}

	public static void ensureDir() {
		try {
			Files.createDirectories(getCapesDir());
		} catch (Exception ignored) {}
	}

	public static List<String> refreshAndList() {
		ensureDir();
		List<String> found = new ArrayList<>();
		try (Stream<Path> s = Files.list(getCapesDir())) {
			s.filter(Files::isRegularFile)
				.map(p -> p.getFileName().toString())
				.filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".png"))
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.forEach(found::add);
		} catch (Exception ignored) {}

		FILES.clear();
		if (found.isEmpty()) {
			FILES.add(NONE_LABEL);
		} else {
			FILES.addAll(found);
		}
		return Collections.unmodifiableList(new ArrayList<>(FILES));
	}

	public static LoadedCape resolve(String fileName) {
		if (fileName == null || fileName.isBlank() || NONE_LABEL.equals(fileName)) return null;
		LoadedCape cached = CACHE.get(fileName);
		if (cached != null) return cached;

		if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
			return null;
		}
		Path file = getCapesDir().resolve(fileName);
		if (!Files.isRegularFile(file)) return null;

		try (InputStream in = Files.newInputStream(file)) {
			NativeImage img = NativeImage.read(in);
			boolean mcLayout = img.getWidth() == img.getHeight() * 2;
			String slug = fileName.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_");
			Identifier id = Identifier.of(PupsVisuals.MOD_ID, "dynamic_cape/" + slug);
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc != null && mc.getTextureManager() != null) {
				NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "pupsvisuals_cape_" + slug, img);
				mc.getTextureManager().registerTexture(id, tex);
				LoadedCape lc = new LoadedCape(id, mcLayout);
				CACHE.put(fileName, lc);
				return lc;
			}
			img.close();
		} catch (Exception ignored) {}
		return null;
	}

	public static void clearCache() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc != null && mc.getTextureManager() != null) {
			for (LoadedCape lc : CACHE.values()) {
				try {
					mc.getTextureManager().destroyTexture(lc.textureId());
				} catch (Exception ignored) {}
			}
		}
		CACHE.clear();
	}
}
