package dev.pupsvisuals.render;

import com.mojang.blaze3d.textures.GpuTexture;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

public final class CustomFontTracker {
	private static final Set<GpuTexture> ATLAS_TEXTURES = Collections.synchronizedSet(
		Collections.newSetFromMap(new WeakHashMap<>())
	);

	private CustomFontTracker() {}

	public static void register(GpuTexture texture) {
		if (texture != null) {
			ATLAS_TEXTURES.add(texture);
		}
	}

	public static boolean isTracked(GpuTexture texture) {
		if (texture == null) return false;
		if (ATLAS_TEXTURES.contains(texture)) return true;
		String label = texture.getLabel();
		return label != null && label.startsWith("pupsvisuals:");
	}
}
