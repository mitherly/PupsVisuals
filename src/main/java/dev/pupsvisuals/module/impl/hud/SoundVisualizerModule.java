package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;

import java.util.Locale;

public class SoundVisualizerModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting("Стиль", "Вид визуализатора", "Spectrum", "Spectrum", "Mirror", "Dots"));
	public final NumberSetting barCount = addSetting(new NumberSetting("Полосы", "Количество полос эквалайзера", 9.0, 5.0, 13.0, 2.0));
	public final NumberSetting sensitivity = addSetting(new NumberSetting("Чувствительность", "Усиление реакции на звуки", 1.35, 0.5, 3.0, 0.1));
	public final BooleanSetting ignoreUi = addSetting(new BooleanSetting("Игнор меню/музыки", "Не реагировать на клики интерфейса и фоновую музыку", true));
	public final BooleanSetting showHeader = addSetting(new BooleanSetting("Заголовок и dB", "Показывать подпись и текущий пик", true));

	private static final int MAX_BARS = 13;
	private final float[] barLevels = new float[MAX_BARS];
	private final float[] barPeaks = new float[MAX_BARS];
	private float peakEnergy = 0.0f;
	private String lastSoundTag = "IDLE";
	private long lastSoundMs = 0L;

	public SoundVisualizerModule() {
		super("SoundVisualizer", "Эквалайзер звуков игры", Category.HUD, false);
	}

	public void onSoundPlay(Identifier id, SoundCategory category, float volume, double sx, double sy, double sz) {
		if (!isEnabled() || id == null) return;
		if (ignoreUi.isEnabled() && (category == SoundCategory.MUSIC || category == SoundCategory.UI || id.getPath().startsWith("ui."))) {
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		float distGain = 1.0f;
		if (mc.player != null && (sx != 0.0 || sy != 0.0 || sz != 0.0)) {
			double dSq = mc.player.squaredDistanceTo(sx, sy, sz);
			distGain = (float) Math.max(0.15, 1.0 / (1.0 + dSq * 0.015));
		}

		String path = id.getPath().toLowerCase(Locale.ROOT);
		float energy = Math.min(1.6f, Math.max(0.25f, volume) * distGain * sensitivity.getFloat() * 0.68f);

		int centerBand;
		if (path.contains("explode") || path.contains("thunder") || path.contains("hurt") || path.contains("attack") || path.contains("damage")) {
			centerBand = 1 + (Math.abs(path.hashCode()) % 2);
			energy *= 1.35f;
			lastSoundTag = "COMBAT";
		} else if (path.contains("step") || path.contains("break") || path.contains("place") || path.contains("fall")) {
			centerBand = 3 + (Math.abs(path.hashCode()) % 3);
			energy *= 0.85f;
			lastSoundTag = "STEP";
		} else if (path.contains("xp") || path.contains("orb") || path.contains("arrow") || path.contains("chime") || path.contains("bell") || path.contains("totem")) {
			centerBand = 6 + (Math.abs(path.hashCode()) % Math.max(1, MAX_BARS - 6));
			energy *= 1.15f;
			lastSoundTag = "FX";
		} else {
			centerBand = Math.abs(path.hashCode()) % MAX_BARS;
			lastSoundTag = "WORLD";
		}

		for (int i = 0; i < MAX_BARS; i++) {
			int dist = Math.abs(i - centerBand);
			if (dist <= 3) {
				float falloff = 1.0f - dist * 0.27f;
				barPeaks[i] = Math.min(1.0f, Math.max(barPeaks[i], energy * falloff));
			}
		}
		peakEnergy = Math.min(1.0f, Math.max(peakEnergy, energy));
		lastSoundMs = System.currentTimeMillis();
	}

	@Override
	public void onTick() {
		for (int i = 0; i < MAX_BARS; i++) {
			barPeaks[i] *= 0.78f;
			if (barPeaks[i] < 0.01f) barPeaks[i] = 0.0f;
		}
		peakEnergy *= 0.86f;
		if (System.currentTimeMillis() - lastSoundMs > 1600L) {
			lastSoundTag = "IDLE";
		}
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int count = Math.max(5, Math.min(MAX_BARS, barCount.getInt()));
		boolean header = showHeader.isEnabled();

		float barW = 4.2f;
		float gap = 3.0f;
		float padX = 9.0f;
		float maxBarH = 19.0f;
		float topH = header ? 13.0f : 6.0f;
		float width = Math.max(header ? 92.0f : 54.0f, padX * 2.0f + count * barW + (count - 1) * gap);
		float height = topH + maxBarH + 7.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(12);
		Render2D.glassCard(
			ctx, x, y, width, height, Math.min(theme.getCornerRadius(), 10.0f),
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, Math.round(90 + peakEnergy * 85)),
			ColorUtils.withAlpha(c1, Math.round(45 * theme.getGlowIntensity())), 8.0f
		);

		if (header) {
			FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.tr("Sound"), x + 8.0f, y + 4.0f, 0.68f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
			String tag = editorMode ? "DEMO" : lastSoundTag;
			float tw = FontRenderer2D.widthScaled(tag, 0.60f, FontRenderer2D.Weight.BOLD);
			FontRenderer2D.drawScaled(ctx, tag, x + width - 8.0f - tw, y + 4.3f, 0.60f, peakEnergy > 0.25f ? c2 : theme.getTextMuted(), FontRenderer2D.Weight.BOLD, false);
		}

		double time = (System.currentTimeMillis() % 60000L) * 0.005;
		float barsStartX = x + (width - (count * barW + (count - 1) * gap)) * 0.5f;
		float barsBottomY = y + height - 6.0f;
		boolean mirror = style.is("Mirror");
		boolean dots = style.is("Dots");

		for (int i = 0; i < count; i++) {
			float idle = (float) (0.14 + 0.12 * Math.sin(time + i * 0.72));
			if (editorMode) {
				idle = (float) (0.28 + 0.55 * Math.abs(Math.sin(time * 1.4 + i * 0.58)));
			}
			float target = Math.max(idle, barPeaks[i]);
			barLevels[i] += (target - barLevels[i]) * 0.26f;

			float frac = i / (float) Math.max(1, count - 1);
			int colA = ColorUtils.lerp(c1, c2, frac);
			int colB = ColorUtils.lerp(c2, c1, frac * 0.6f);
			float bx = barsStartX + i * (barW + gap);
			float bh = Math.max(2.6f, maxBarH * Math.min(1.0f, barLevels[i]));

			if (mirror) {
				float midY = y + topH + maxBarH * 0.5f;
				Render2D.roundedRectVertical(ctx, bx, midY - bh * 0.5f, barW, bh, barW * 0.5f, colA, colB);
			} else if (dots) {
				int segs = Math.max(1, Math.round(bh / 3.8f));
				for (int s = 0; s < segs; s++) {
					float dy = barsBottomY - 2.0f - s * 3.8f;
					Render2D.circle(ctx, bx + barW * 0.5f, dy, 1.55f, ColorUtils.lerp(colA, colB, s / 5.0f));
				}
			} else {
				Render2D.roundedRectVertical(ctx, bx, barsBottomY - bh, barW, bh, barW * 0.5f, colB, colA);
			}
		}
	}
}
