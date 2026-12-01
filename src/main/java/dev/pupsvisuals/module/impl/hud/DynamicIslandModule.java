package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.ItemCooldownManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class DynamicIslandModule extends Module {
	private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
	private static final ItemStack PEARL = new ItemStack(Items.ENDER_PEARL);
	private static final ItemStack SHIELD = new ItemStack(Items.SHIELD);
	private static final ItemStack WIND = new ItemStack(Items.WIND_CHARGE);

	public final BooleanSetting showLogo = addSetting(new BooleanSetting("Логотип", "Показывать значок PupsVisuals в панели", true));
	public final BooleanSetting showHead = addSetting(new BooleanSetting("Аватар игрока", "Показывать голову игрока в компактной панели", true));
	public final BooleanSetting showUsername = addSetting(new BooleanSetting("Ник игрока", "Показывать ваш ник в верхней панели", true));
	public final BooleanSetting showBrand = addSetting(new BooleanSetting("Название PupsVisuals", "Показывать текстовое название в панели", false));
	public final BooleanSetting showTime = addSetting(new BooleanSetting("Часы", "Показывать текущее время", false));
	public final BooleanSetting showFps = addSetting(new BooleanSetting("FPS", "Показывать счётчик FPS", true));
	public final BooleanSetting showPing = addSetting(new BooleanSetting("Пинг", "Показывать пинг в мс", true));
	public final BooleanSetting showServer = addSetting(new BooleanSetting("Сервер", "Показывать адрес сервера", false));
	public final BooleanSetting showMedia = addSetting(new BooleanSetting("Музыка", "Показывать трек из Windows Media", true));
	public final BooleanSetting showAlbumArt = addSetting(new BooleanSetting("Обложка трека", "Отображать обложку альбома", true));
	public final BooleanSetting chatMediaControls = addSetting(new BooleanSetting("Плеер в чате", "Раскрывать управление треками при открытом чате", true));
	public final BooleanSetting showTarget = addSetting(new BooleanSetting("Цель боя", "Отображать цель во время ПвП", true));
	public final BooleanSetting showCooldowns = addSetting(new BooleanSetting("Перезарядки", "Показывать КД пёрла, щита и ветра", true));
	public final BooleanSetting showNotifies = addSetting(new BooleanSetting("Уведомления", "Разворачивать пилл при уведомлениях", true));
	public final BooleanSetting centered = addSetting(new BooleanSetting("Авто-центр X", "Держать панель по центру сверху", true));

	private final Animation widthAnim = new Animation(140.0, 14.0);
	private final Animation heightAnim = new Animation(22.0, 14.0);
	private final Animation hpAnim = new Animation(1.0, 12.0);

	private String cachedIdleMeta = "";
	private long lastMetaUpdateMs = 0L;

	// Hitboxes in scaled screen space for direct click inside ChatScreen
	private static float prevBtnX, prevBtnY, prevBtnW, prevBtnH;
	private static float playBtnX, playBtnY, playBtnW, playBtnH;
	private static float nextBtnX, nextBtnY, nextBtnW, nextBtnH;
	private static boolean chatControlsVisible = false;

	public DynamicIslandModule() {
		super("DynamicIsland", "Верхняя панель статуса, цели, уведомлений и музыки", Category.HUD, true);
	}

	public static boolean handleChatClick(double mouseX, double mouseY) {
		if (!chatControlsVisible) return false;
		if (inRect(mouseX, mouseY, prevBtnX, prevBtnY, prevBtnW, prevBtnH)) {
			MediaHudModule.previousTrack();
			return true;
		}
		if (inRect(mouseX, mouseY, playBtnX, playBtnY, playBtnW, playBtnH)) {
			MediaHudModule.togglePlayPause();
			return true;
		}
		if (inRect(mouseX, mouseY, nextBtnX, nextBtnY, nextBtnW, nextBtnH)) {
			MediaHudModule.nextTrack();
			return true;
		}
		return false;
	}

	private static boolean inRect(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) {
			chatControlsVisible = false;
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		if (showMedia.isEnabled()) {
			MediaHudModule.pollIfNeeded();
		}

		List<NotificationManager.Notification> notifs = showNotifies.isEnabled()
			? PupsVisuals.get().getNotificationManager().getActiveAndPrune()
			: List.of();
		NotificationManager.Notification activeNotif = notifs.isEmpty() ? null : notifs.get(notifs.size() - 1);

		TargetHudModule th = PupsVisuals.get().getModuleManager().get(TargetHudModule.class);
		LivingEntity target = (showTarget.isEnabled() && th != null) ? th.getActiveTarget() : null;

		ItemStack cdItem = null;
		float cdProg = 0.0f;
		if (showCooldowns.isEnabled() && mc.player != null) {
			ItemCooldownManager mgr = mc.player.getItemCooldownManager();
			float td = mc.getRenderTickCounter().getTickProgress(false);
			float p1 = mgr.getCooldownProgress(PEARL, td);
			float p2 = mgr.getCooldownProgress(SHIELD, td);
			float p3 = mgr.getCooldownProgress(WIND, td);
			if (p1 > 0.01f) { cdItem = PEARL; cdProg = p1; }
			else if (p2 > 0.01f) { cdItem = SHIELD; cdProg = p2; }
			else if (p3 > 0.01f) { cdItem = WIND; cdProg = p3; }
		}

		boolean inChat = mc.currentScreen instanceof ChatScreen;
		boolean hasMedia = showMedia.isEnabled() && MediaHudModule.hasActiveTrack();
		boolean showChatPlayer = inChat && showMedia.isEnabled() && chatMediaControls.isEnabled()
			&& (MediaHudModule.hasTrackMetadata() || hasMedia);

		long now = System.currentTimeMillis();
		if (now - lastMetaUpdateMs >= 250L) {
			lastMetaUpdateMs = now;
			StringBuilder mb = new StringBuilder();
			if (showTime.isEnabled()) {
				mb.append(LocalTime.now().format(TIME_FMT));
			}
			if (showFps.isEnabled()) {
				if (!mb.isEmpty()) mb.append(" • ");
				mb.append(mc.getCurrentFps()).append(" fps");
			}
			if (showPing.isEnabled()) {
				int ping = 0;
				if (mc.getNetworkHandler() != null && mc.player != null) {
					PlayerListEntry entry = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
					if (entry != null) ping = entry.getLatency();
				}
				if (!mb.isEmpty()) mb.append(" • ");
				mb.append(ping).append(" ms");
			}
			if (showServer.isEnabled()) {
				if (!mb.isEmpty()) mb.append(" • ");
				String srv = mc.isInSingleplayer() ? "Single"
					: (mc.getCurrentServerEntry() != null ? mc.getCurrentServerEntry().address : "Multi");
				mb.append(srv);
			}
			cachedIdleMeta = mb.toString();
		}

		float targetW;
		float targetH;

		if (showChatPlayer) {
			String mt = trimText(MediaHudModule.getMediaTitle(), 19);
			String ma = trimText(MediaHudModule.getMediaArtist().isEmpty() ? "Windows Media" : MediaHudModule.getMediaArtist(), 22);
			float mw = Math.max(
				FontRenderer2D.widthScaled(mt, 0.78f, FontRenderer2D.Weight.BOLD),
				FontRenderer2D.widthScaled(ma, 0.66f, FontRenderer2D.Weight.MEDIUM)
			);
			targetW = Math.max(220.0f, 38.0f + mw + 68.0f);
			targetH = 38.0f;
		} else if (activeNotif != null) {
			float mw = Math.max(
				FontRenderer2D.widthScaled(activeNotif.title, 0.78f, FontRenderer2D.Weight.BOLD),
				FontRenderer2D.widthScaled(activeNotif.message, 0.70f, FontRenderer2D.Weight.MEDIUM)
			);
			targetW = Math.max(176.0f, mw + 44.0f);
			targetH = 31.0f;
		} else if (target != null) {
			String name = trimText(target.getName().getString(), 13);
			String hpTxt = String.format(Locale.US, "%.1f HP", Math.max(0.0f, target.getHealth()));
			float rowW = FontRenderer2D.widthScaled(name, 0.78f, FontRenderer2D.Weight.BOLD)
				+ FontRenderer2D.widthScaled(hpTxt, 0.70f, FontRenderer2D.Weight.SEMIBOLD);
			targetW = Math.max(168.0f, rowW + 54.0f);
			targetH = 30.0f;
		} else if (cdItem != null) {
			targetW = 152.0f;
			targetH = 26.0f;
		} else if (hasMedia) {
			String mt = trimText(MediaHudModule.getMediaTitle(), 18);
			float mw = FontRenderer2D.widthScaled(mt, 0.76f, FontRenderer2D.Weight.SEMIBOLD);
			float tw = showTime.isEnabled() ? FontRenderer2D.widthScaled("00:00", 0.72f, FontRenderer2D.Weight.MEDIUM) + 12.0f : 0.0f;
			targetW = Math.max(146.0f, 30.0f + mw + tw + 16.0f);
			targetH = 24.0f;
		} else {
			float contentW = 0.0f;
			if (showLogo.isEnabled()) contentW += 15.0f;
			if (showHead.isEnabled() && mc.player != null) contentW += 14.0f;
			if (showUsername.isEnabled() && mc.player != null) {
				contentW += FontRenderer2D.widthScaled(mc.player.getName().getString(), 0.74f, FontRenderer2D.Weight.SEMIBOLD) + 7.0f;
			}
			if (showBrand.isEnabled()) contentW += FontRenderer2D.widthScaled("PupsVisuals", 0.74f, FontRenderer2D.Weight.BOLD) + 7.0f;
			if (!cachedIdleMeta.isEmpty()) contentW += FontRenderer2D.widthScaled(cachedIdleMeta, 0.72f, FontRenderer2D.Weight.MEDIUM) + 4.0f;
			targetW = Math.max(44.0f, contentW + 13.0f);
			targetH = 18.5f;
		}

		widthAnim.setTarget(targetW);
		heightAnim.setTarget(targetH);
		float curW = (float) widthAnim.update();
		float curH = (float) heightAnim.update();

		float drawX = x;
		if (centered.isEnabled() && !editorMode) {
			drawX = (mc.getWindow().getScaledWidth() - curW * bounds.getScale()) * 0.5f;
			bounds.setX(drawX);
		}
		bounds.setWidth(curW);
		bounds.setHeight(curH);

		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(12);
		Render2D.liquidPill(ctx, drawX, y, curW, curH, 0.94f, ColorUtils.withAlpha(c1, Math.round(28 * theme.getGlowIntensity())), 7.0f);

		chatControlsVisible = false;

		if (showChatPlayer) {
			renderChatPlayer(ctx, mc, drawX, y, curW, curH, bounds.getScale(), theme, c1);
			return;
		}

		if (activeNotif != null) {
			int ac = activeNotif.type.accentColor;
			Render2D.circle(ctx, drawX + 12.0f, y + curH * 0.5f, 3.2f, ac);
			FontRenderer2D.drawScaled(ctx, activeNotif.title, drawX + 21.0f, y + 5.5f, 0.78f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
			FontRenderer2D.drawScaled(ctx, activeNotif.message, drawX + 21.0f, y + 16.5f, 0.68f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
			float rem = activeNotif.getRemainingFraction();
			Render2D.roundedRect(ctx, drawX + 14.0f, y + curH - 3.0f, Math.max(4.0f, (curW - 28.0f) * rem), 1.5f, 0.7f, ac);
			return;
		}

		if (target != null) {
			float maxHp = Math.max(1.0f, target.getMaxHealth());
			float hp = Math.max(0.0f, target.getHealth());
			hpAnim.setTarget(Math.min(1.0, hp / maxHp));
			float frac = (float) hpAnim.update();

			if (target instanceof AbstractClientPlayerEntity p) {
				PlayerSkinDrawer.draw(ctx, p.getSkin(), Math.round(drawX + 7.0f), Math.round(y + 5.0f), 20, 0xFFFFFFFF);
			} else {
				Render2D.circle(ctx, drawX + 17.0f, y + curH * 0.5f, 7.5f, c1);
			}
			String name = trimText(target.getName().getString(), 13);
			FontRenderer2D.drawScaled(ctx, name, drawX + 32.0f, y + 5.5f, 0.78f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);

			String hpTxt = String.format(Locale.US, "%.1f HP", hp);
			float hpW = FontRenderer2D.widthScaled(hpTxt, 0.70f, FontRenderer2D.Weight.SEMIBOLD);
			FontRenderer2D.drawScaled(ctx, hpTxt, drawX + curW - 11.0f - hpW, y + 6.0f, 0.70f, c2, FontRenderer2D.Weight.SEMIBOLD, false);

			float barX = drawX + 32.0f;
			float barY = y + 18.0f;
			float barW = curW - 44.0f;
			Render2D.roundedRect(ctx, barX, barY, barW, 4.0f, 2.0f, ColorUtils.withAlpha(0xFFFFFFFF, 32));
			Render2D.roundedRectHorizontal(ctx, barX, barY, Math.max(4.0f, barW * frac), 4.0f, 2.0f, c1, c2);
			return;
		}

		if (cdItem != null) {
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(drawX + 8.0f, y + 5.5f);
			ctx.getMatrices().scale(0.85f, 0.85f);
			ctx.drawItem(cdItem, 0, 0);
			ctx.getMatrices().popMatrix();

			FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.t("КД", "CD"), drawX + 26.0f, y + 4.5f, 0.72f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
			String pct = Math.round(cdProg * 100.0f) + "%";
			float pw = FontRenderer2D.widthScaled(pct, 0.70f, FontRenderer2D.Weight.BOLD);
			FontRenderer2D.drawScaled(ctx, pct, drawX + curW - 11.0f - pw, y + 4.5f, 0.70f, c1, FontRenderer2D.Weight.BOLD, false);
			Render2D.roundedRect(ctx, drawX + 26.0f, y + 16.5f, curW - 38.0f, 3.0f, 1.5f, ColorUtils.withAlpha(0xFFFFFFFF, 35));
			Render2D.roundedRectHorizontal(ctx, drawX + 26.0f, y + 16.5f, Math.max(3.0f, (curW - 38.0f) * cdProg), 3.0f, 1.5f, c1, c2);
			return;
		}

		if (hasMedia) {
			float textLeft = drawX + 28.0f;
			if (showAlbumArt.isEnabled() && MediaHudModule.hasAlbumArt()) {
				MediaHudModule.drawAlbumArt(ctx, drawX + 7.0f, y + (curH - 16.0f) * 0.5f, 16.0f, 0xFFFFFFFF);
				Render2D.roundedOutline(ctx, drawX + 7.0f, y + (curH - 16.0f) * 0.5f, 16.0f, 16.0f, 3.0f, 0.7f, ColorUtils.withAlpha(theme.getBorder(), 140));
			} else {
				double t = (now % 4000L) * 0.008;
				for (int i = 0; i < 3; i++) {
					float bh = 4.0f + 6.0f * (float) (0.5 + 0.5 * Math.sin(t * 2.0 + i * 1.6));
					Render2D.roundedRectVertical(ctx, drawX + 10.0f + i * 3.2f, y + 17.0f - bh, 2.0f, bh, 1.0f, c1, c2);
				}
				textLeft = drawX + 24.0f;
			}
			String mt = trimText(MediaHudModule.getMediaTitle(), 18);
			FontRenderer2D.drawScaled(ctx, mt, textLeft, y + 7.5f, 0.76f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
			if (showTime.isEnabled()) {
				String tStr = LocalTime.now().format(TIME_FMT);
				float tw = FontRenderer2D.widthScaled(tStr, 0.72f, FontRenderer2D.Weight.MEDIUM);
				FontRenderer2D.drawScaled(ctx, tStr, drawX + curW - 11.0f - tw, y + 7.8f, 0.72f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
			}
			return;
		}

		// Idle mode assembled cleanly from active parts
		float cursor = drawX + 7.0f;
		if (showLogo.isEnabled()) {
			float logoSize = 11.5f;
			Render2D.drawLogo(ctx, cursor, y + (curH - logoSize) * 0.5f, logoSize, c1);
			cursor += 15.0f;
		}
		if (showHead.isEnabled() && mc.player != null) {
			float headY = y + (curH - 11.0f) * 0.5f;
			PlayerSkinDrawer.draw(ctx, mc.player.getSkin(), Math.round(cursor), Math.round(headY), 11, 0xFFFFFFFF);
			cursor += 14.5f;
		}
		float ty = y + (curH - FontRenderer2D.lineHeight(0.72f)) * 0.5f;
		if (showUsername.isEnabled() && mc.player != null) {
			String uname = mc.player.getName().getString();
			FontRenderer2D.drawScaled(ctx, uname, cursor, ty, 0.74f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);
			cursor += FontRenderer2D.widthScaled(uname, 0.74f, FontRenderer2D.Weight.SEMIBOLD) + 7.0f;
		}
		if (showBrand.isEnabled()) {
			FontRenderer2D.drawScaled(ctx, "PupsVisuals", cursor, ty, 0.74f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
			cursor += FontRenderer2D.widthScaled("PupsVisuals", 0.74f, FontRenderer2D.Weight.BOLD) + 7.0f;
		}
		if (!cachedIdleMeta.isEmpty()) {
			FontRenderer2D.drawScaled(ctx, cachedIdleMeta, cursor, ty + 0.1f, 0.72f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
		}
	}

	private void renderChatPlayer(
		DrawContext ctx,
		MinecraftClient mc,
		float drawX, float y,
		float curW, float curH,
		float scale,
		ThemeManager theme,
		int c1
	) {
		chatControlsVisible = true;
		float artSize = 26.0f;
		float artX = drawX + 7.0f;
		float artY = y + (curH - artSize) * 0.5f;

		if (showAlbumArt.isEnabled() && MediaHudModule.hasAlbumArt()) {
			MediaHudModule.drawAlbumArt(ctx, artX, artY, artSize, 0xFFFFFFFF);
			Render2D.roundedOutline(ctx, artX, artY, artSize, artSize, 4.0f, 0.8f, ColorUtils.withAlpha(theme.getBorder(), 150));
		} else {
			Render2D.roundedRect(ctx, artX, artY, artSize, artSize, 5.0f, ColorUtils.withAlpha(c1, 48));
			Render2D.drawLogo(ctx, artX + 5.0f, artY + 5.0f, 16.0f, 0xFFFFFFFF);
		}

		String mt = trimText(MediaHudModule.getMediaTitle(), 19);
		String ma = trimText(MediaHudModule.getMediaArtist().isEmpty() ? "Windows Media" : MediaHudModule.getMediaArtist(), 22);
		float textX = artX + artSize + 8.0f;
		FontRenderer2D.drawScaled(ctx, mt, textX, y + 8.0f, 0.78f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD, false);
		FontRenderer2D.drawScaled(ctx, ma, textX, y + 20.5f, 0.66f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);

		// 3 clickable media buttons on the right
		float bw = 17.0f;
		float bh = 18.0f;
		float gap = 4.0f;
		float btnY = y + (curH - bh) * 0.5f;
		float rightEdge = drawX + curW - 9.0f;

		float nx = rightEdge - bw;
		float px = nx - bw - gap;
		float rx = px - bw - gap;

		double mx = mc.mouse.getScaledX(mc.getWindow());
		double my = mc.mouse.getScaledY(mc.getWindow());

		// Convert button rects to un-transformed screen coords matching HudManager scaling pivot (drawX, y)
		prevBtnX = drawX + (rx - drawX) * scale;
		prevBtnY = y + (btnY - y) * scale;
		prevBtnW = bw * scale;
		prevBtnH = bh * scale;

		playBtnX = drawX + (px - drawX) * scale;
		playBtnY = y + (btnY - y) * scale;
		playBtnW = bw * scale;
		playBtnH = bh * scale;

		nextBtnX = drawX + (nx - drawX) * scale;
		nextBtnY = y + (btnY - y) * scale;
		nextBtnW = bw * scale;
		nextBtnH = bh * scale;

		drawMediaButton(ctx, rx, btnY, bw, bh, "|<", inRect(mx, my, prevBtnX, prevBtnY, prevBtnW, prevBtnH), false, theme, c1);
		drawMediaButton(ctx, px, btnY, bw, bh, MediaHudModule.isPlaying() ? "||" : ">", inRect(mx, my, playBtnX, playBtnY, playBtnW, playBtnH), true, theme, c1);
		drawMediaButton(ctx, nx, btnY, bw, bh, ">|", inRect(mx, my, nextBtnX, nextBtnY, nextBtnW, nextBtnH), false, theme, c1);
	}

	private void drawMediaButton(DrawContext ctx, float x, float y, float w, float h, String sym, boolean hovered, boolean primary, ThemeManager theme, int c1) {
		int bg = primary
			? ColorUtils.withAlpha(c1, hovered ? 220 : 165)
			: ColorUtils.withAlpha(theme.getSurfaceCard(), hovered ? 240 : 170);
		Render2D.roundedRect(ctx, x, y, w, h, 5.5f, bg);
		Render2D.roundedOutline(ctx, x, y, w, h, 5.5f, 0.7f, hovered ? c1 : ColorUtils.withAlpha(theme.getBorder(), 115));
		FontRenderer2D.drawCenteredScaled(ctx, sym, x + w * 0.5f, y + 5.5f, 0xFFFFFFFF, 0.70f, FontRenderer2D.Weight.BOLD);
	}

	private static String trimText(String s, int maxLen) {
		if (s == null) return "";
		return s.length() > maxLen ? s.substring(0, maxLen - 1) + "…" : s;
	}
}
