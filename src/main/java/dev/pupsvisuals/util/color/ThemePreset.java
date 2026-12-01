package dev.pupsvisuals.util.color;

public enum ThemePreset {
	MIDNIGHT_PULSE("Midnight Pulse", 0xFF7B5CFF, 0xFF5B6BFF, 0xF2101016, 0xF6171721, 0xFF262634),
	PURE_DARK("Pure Dark", 0xFFE4E4E7, 0xFF71717A, 0xEB0B0C10, 0xF213151B, 0xFF262832),
	DARK_AZURE("Dark Azure", 0xFF60A5FA, 0xFF3B82F6, 0xEB090B10, 0xF211141C, 0xFF222836),
	AMOLED("AMOLED", 0xFFFFFFFF, 0xFF9CA3AF, 0xF4050507, 0xF60C0D12, 0xFF1D1F27),
	PULSE_VIOLET("Pulse Violet", 0xFF8B5CF6, 0xFF38BDF8, 0xE60B0D14, 0xEB121521, 0xFF1F2438),
	IOS_ICE("iOS Ice", 0xFF38BDF8, 0xFFE0F2FE, 0xCC0D1626, 0xD9152236, 0xFF56C2F6),
	RIVAL_CRIMSON("Rival Crimson", 0xFFF43F5E, 0xFFFB923C, 0xE60F0B0E, 0xEB191217, 0xFF331D24),
	CYBER_MINT("Cyber Mint", 0xFF10B981, 0xFF22D3EE, 0xE6091112, 0xEB0E1A1D, 0xFF193236),
	FROST_BLUE("Frost Blue", 0xFF60A5FA, 0xFFA78BFA, 0xE6090E17, 0xEB101726, 0xFF1E2B45),
	SUNSET_GOLD("Sunset Gold", 0xFFF59E0B, 0xFFEC4899, 0xE6130D12, 0xEB1C141A, 0xFF382430),
	MONO_OBSIDIAN("Obsidian", 0xFFE2E8F0, 0xFF94A3B8, 0xE60B0C10, 0xEB14161D, 0xFF282C38);

	public final String displayName;
	public final int primary;
	public final int secondary;
	public final int surfaceDark;
	public final int surfaceCard;
	public final int border;

	ThemePreset(String displayName, int primary, int secondary, int surfaceDark, int surfaceCard, int border) {
		this.displayName = displayName;
		this.primary = primary;
		this.secondary = secondary;
		this.surfaceDark = surfaceDark;
		this.surfaceCard = surfaceCard;
		this.border = border;
	}
}
