package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.audio.KillSoundPlayer;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class KillBannerModule extends Module {
	public final NumberSetting holdSeconds = addSetting(new NumberSetting("Длительность", "Сколько секунд держится баннер килла", 2.4, 1.0, 5.0, 0.2, "с"));
	public final BooleanSetting voiceAnnouncer = addSetting(new BooleanSetting("Голосовая озвучка", "Озвучка First Blood / Double / Triple / Rampage", true));
	public final BooleanSetting voiceOnFirstKill = addSetting(new BooleanSetting("Озвучивать 1-й килл", "Проигрывать First Blood на первом убийстве", true));
	public final NumberSetting voiceVolume = addSetting(new NumberSetting("Громкость голоса", "Громкость анонсера", 0.85, 0.1, 1.5, 0.05));

	private int streak = 0;
	private long lastKillMs = 0L;
	private String lastVictim = "";
	private final Animation openAnim = new Animation(0.0, 12.0);

	public KillBannerModule() {
		super("KillBanner", "Баннер и голосовая озвучка серий убийств", Category.HUD, true);
		voiceOnFirstKill.visibleWhen(voiceAnnouncer::isEnabled);
		voiceVolume.visibleWhen(voiceAnnouncer::isEnabled);
	}

	public void onKill(String victimName) {
		if (!isEnabled()) return;
		long now = System.currentTimeMillis();
		if (now - lastKillMs > 12000L) {
			streak = 0;
		}
		streak++;
		lastKillMs = now;
		lastVictim = victimName != null ? victimName : "Target";
		openAnim.snap(0.0);
		openAnim.setTarget(1.0);

		if (voiceAnnouncer.isEnabled()) {
			KillSoundPlayer.playForStreak(streak, voiceVolume.getFloat(), voiceOnFirstKill.isEnabled());
		}
	}

	public void render(DrawContext ctx) {
		if (!isEnabled() || lastKillMs == 0L) return;
		long now = System.currentTimeMillis();
		long durMs = Math.round(holdSeconds.getValue() * 1000.0);
		boolean active = now - lastKillMs < durMs;
		openAnim.setTarget(active ? 1.0 : 0.0);
		float t = (float) openAnim.update();
		if (t <= 0.02f) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		int sw = mc.getWindow().getScaledWidth();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		String banner = switch (streak) {
			case 1 -> "FIRST BLOOD";
			case 2 -> "DOUBLE KILL";
			case 3 -> "TRIPLE KILL";
			case 4 -> "MEGA KILL";
			case 5 -> "RAMPAGE";
			case 6 -> "DOMINATING";
			default -> "GODLIKE x" + streak;
		};

		float eased = (float) Easing.EASE_OUT_BACK.apply(Math.min(1.0, t));
		int c1 = streak >= 3 ? 0xFFF43F5E : theme.getPrimary();
		int c2 = streak >= 3 ? 0xFFFACC15 : theme.getSecondary();

		float subW = FontRenderer2D.widthScaled(lastVictim, 0.70f, FontRenderer2D.Weight.MEDIUM);
		float mainW = FontRenderer2D.widthScaled(banner, 0.94f, FontRenderer2D.Weight.BOLD);
		float w = Math.max(120.0f, Math.max(mainW, subW) + 46.0f);
		float h = 28.0f;
		float x = sw * 0.5f - w * 0.5f;
		float y = 48.0f - (1.0f - eased) * 14.0f;

		Render2D.glassCard(
			ctx, x, y, w, h, 9.0f,
			ColorUtils.mulAlpha(theme.getSurfaceDark(), t),
			ColorUtils.mulAlpha(theme.getSurfaceCard(), t),
			ColorUtils.mulAlpha(c1, t * 0.75f),
			ColorUtils.mulAlpha(c1, t * 0.25f * theme.getGlowIntensity()), 8.0f
		);

		Render2D.circle(ctx, x + 14.0f, y + h * 0.5f, 7.5f, ColorUtils.mulAlpha(c1, t * 0.85f));
		FontRenderer2D.drawCentered(ctx, String.valueOf(streak), x + 14.0f, y + h * 0.5f - 4.0f, 0.72f, ColorUtils.withAlpha(0xFFFFFFFF, t), FontRenderer2D.Weight.BOLD, false);

		float textCenter = x + 24.0f + (w - 30.0f) * 0.5f;
		FontRenderer2D.drawCentered(ctx, banner, textCenter, y + 4.5f, 0.94f, ColorUtils.withAlpha(0xFFFFFFFF, t), FontRenderer2D.Weight.BOLD, false);
		FontRenderer2D.drawCentered(ctx, lastVictim, textCenter, y + 16.5f, 0.68f, ColorUtils.mulAlpha(theme.getTextMuted(), t), FontRenderer2D.Weight.MEDIUM, false);
	}
}
