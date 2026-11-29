package dev.pupsvisuals.util.color;

public final class ThemeManager {
	public enum HudStyle {
		LIQUID_GLASS("Liquid Glass"),
		PULSE_GLASS("Pulse Glass"),
		NEON_OUTLINE("Neon Outline"),
		MINIMAL("Minimal Solid");

		public final String displayName;

		HudStyle(String displayName) {
			this.displayName = displayName;
		}
	}

	public enum FontStyle {
		MONTSERRAT("Montserrat"),
		BOLD("Montserrat Bold"),
		VANILLA("Vanilla Clean");

		public final String displayName;

		FontStyle(String displayName) {
			this.displayName = displayName;
		}
	}

	private ThemePreset currentPreset = ThemePreset.PULSE_VIOLET;
	private HudStyle hudStyle = HudStyle.LIQUID_GLASS;
	private FontStyle fontStyle = FontStyle.MONTSERRAT;
	private boolean useCustomAccent = false;
	private int customPrimary = 0xFF8B5CF6;
	private int customSecondary = 0xFF38BDF8;
	private float panelAlpha = 0.88f;
	private float cornerRadius = 9.0f;
	private float glowIntensity = 0.75f;
	private boolean animatedGradient = true;
	private boolean animatedBorders = true;
	private float fontScale = 1.0f;
	private boolean textShadow = false;
	private int wallpaperPreset = 0;

	public ThemePreset getPreset() {
		return currentPreset;
	}

	public void setPreset(ThemePreset preset) {
		if (preset != null) {
			this.currentPreset = preset;
		}
	}

	public HudStyle getHudStyle() {
		return hudStyle;
	}

	public void setHudStyle(HudStyle hudStyle) {
		if (hudStyle != null) {
			this.hudStyle = hudStyle;
		}
	}

	public FontStyle getFontStyle() {
		return fontStyle;
	}

	public void setFontStyle(FontStyle fontStyle) {
		if (fontStyle != null) {
			this.fontStyle = fontStyle;
		}
	}

	public boolean isUseCustomAccent() {
		return useCustomAccent;
	}

	public void setUseCustomAccent(boolean useCustomAccent) {
		this.useCustomAccent = useCustomAccent;
	}

	public int getCustomPrimary() {
		return customPrimary;
	}

	public void setCustomPrimary(int customPrimary) {
		this.customPrimary = customPrimary;
	}

	public int getCustomSecondary() {
		return customSecondary;
	}

	public void setCustomSecondary(int customSecondary) {
		this.customSecondary = customSecondary;
	}

	public float getPanelAlpha() {
		return panelAlpha;
	}

	public void setPanelAlpha(float panelAlpha) {
		this.panelAlpha = Math.max(0.25f, Math.min(1.0f, panelAlpha));
	}

	public float getCornerRadius() {
		return cornerRadius;
	}

	public void setCornerRadius(float cornerRadius) {
		this.cornerRadius = Math.max(2.0f, Math.min(16.0f, cornerRadius));
	}

	public float getGlowIntensity() {
		return glowIntensity;
	}

	public void setGlowIntensity(float glowIntensity) {
		this.glowIntensity = Math.max(0.0f, Math.min(1.5f, glowIntensity));
	}

	public boolean isAnimatedGradient() {
		return animatedGradient;
	}

	public void setAnimatedGradient(boolean animatedGradient) {
		this.animatedGradient = animatedGradient;
	}

	public boolean isAnimatedBorders() {
		return animatedBorders;
	}

	public void setAnimatedBorders(boolean animatedBorders) {
		this.animatedBorders = animatedBorders;
	}

	public float getFontScale() {
		return fontScale;
	}

	public void setFontScale(float fontScale) {
		this.fontScale = Math.max(0.85f, Math.min(1.20f, fontScale));
	}

	public boolean isTextShadow() {
		return textShadow;
	}

	public void setTextShadow(boolean textShadow) {
		this.textShadow = textShadow;
	}

	public int getWallpaperPreset() {
		return wallpaperPreset;
	}

	public void setWallpaperPreset(int wallpaperPreset) {
		this.wallpaperPreset = ((wallpaperPreset % 4) + 4) % 4;
	}

	public int getPrimary() {
		return useCustomAccent ? customPrimary : currentPreset.primary;
	}

	public int getSecondary() {
		return useCustomAccent ? customSecondary : currentPreset.secondary;
	}

	public int getAccent(int indexOffset) {
		if (!animatedGradient) return getPrimary();
		return ColorUtils.wave(getPrimary(), getSecondary(), 1.8, indexOffset);
	}

	public int getSurfaceDark() {
		return ColorUtils.withAlpha(currentPreset.surfaceDark, panelAlpha);
	}

	public int getSurfaceCard() {
		return ColorUtils.withAlpha(currentPreset.surfaceCard, Math.min(1.0f, panelAlpha + 0.04f));
	}

	public int getBorder() {
		return currentPreset.border;
	}

	public int getTextPrimary() {
		return 0xFFF1F5F9;
	}

	public int getTextMuted() {
		return 0xFF94A3B8;
	}
}
