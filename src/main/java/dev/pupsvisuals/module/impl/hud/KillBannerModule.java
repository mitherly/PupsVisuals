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
	public final NumberSetting holdSeconds = addSetting(new NumberSetting("Длительность", "Сколько секунд держится баннер килла", 2.2, 1.0, 5.0, 0.2, "с"));
	public final BooleanSetting showVictim = addSetting(new BooleanSetting("Имя цели", "Показывать ник побеждённого игрока под надписью", false));
	public final BooleanSetting voiceAnnouncer = addSetting(new BooleanSetting("Голосовая озвучка", "Озвучка First Blood / Double / Triple / Rampage", true));
	public final BooleanSetting voiceOnFirstKill = addSetting(new BooleanSetting("Озвучивать 1-й килл", "Проигрывать First Blood на первом убийстве", true));
	public final NumberSetting voiceVolume = addSetting(new NumberSetting("Громкость голоса", "Громкость анонсера", 0.85, 0.1, 1.5, 0.05));

	private int streak = 0;
	private long lastKillMs = 0L;
	private String lastVictim = "";
	private final Animation openAnim = new Animation(0.0, 12.0);

	public KillBannerModule() {
		super("KillBanner", "Минималистичный баннер и голосовая озвучка серий убийств", Category.HUD, true);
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
		lastVictim = victimName != null ? victimName : "";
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
			case 1 -> "First Blood";
			case 2 -> "Double Kill";
			case 3 -> "Triple Kill";
			case 4 -> "Mega Kill";
			case 5 -> "Rampage";
			case 6 -> "Dominating";
			default -> "Godlike";
		};

		boolean showSub = showVictim.isEnabled() && !lastVictim.isEmpty();
		float eased = (float) Easing.EASE_OUT_BACK.apply(Math.min(1.0, t));
		int c1 = streak >= 3 ? 0xFFF43F5E : theme.getPrimary();

		float mainW = FontRenderer2D.widthScaled(banner, 0.84f, FontRenderer2D.Weight.SEMIBOLD);
		float subW = showSub ? FontRenderer2D.widthScaled(lastVictim, 0.68f, FontRenderer2D.Weight.MEDIUM) : 0.0f;
		float w = Math.max(88.0f, Math.max(mainW, subW) + 26.0f);
		float h = showSub ? 27.0f : 20.0f;
		float x = sw * 0.5f - w * 0.5f;
		float y = 42.0f - (1.0f - eased) * 10.0f;

		Render2D.glassCard(
			ctx, x, y, w, h, Math.min(7.0f, theme.getCornerRadius()),
			ColorUtils.mulAlpha(theme.getSurfaceDark(), t),
			ColorUtils.mulAlpha(theme.getSurfaceCard(), t),
			ColorUtils.withAlpha(c1, Math.round(95 * t)),
			0, 0.0f
		);

		Render2D.circle(ctx, x + 9.5f, y + h * 0.5f, 2.1f, ColorUtils.withAlpha(c1, Math.round(230 * t)));

		float textCenter = x + 6.0f + (w - 6.0f) * 0.5f;
		if (showSub) {
			FontRenderer2D.drawCentered(ctx, banner, textCenter, y + 4.5f, 0.84f, ColorUtils.withAlpha(0xFFF3F4F8, t), FontRenderer2D.Weight.SEMIBOLD, false);
			FontRenderer2D.drawCentered(ctx, lastVictim, textCenter, y + 15.5f, 0.68f, ColorUtils.mulAlpha(theme.getTextMuted(), t), FontRenderer2D.Weight.MEDIUM, false);
		} else {
			FontRenderer2D.drawCentered(ctx, banner, textCenter, y + 6.2f, 0.84f, ColorUtils.withAlpha(0xFFF3F4F8, t), FontRenderer2D.Weight.SEMIBOLD, false);
		}
	}
}
