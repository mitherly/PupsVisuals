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
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public class TargetHudModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting("Стиль", "Дизайн окна цели", "Compact", "Compact", "Pulse Glass", "Rival Ring", "Neon Split"));
	public final ModeSetting openStyle = addSetting(new ModeSetting("Анимация", "Анимация появления окна цели", "Slide", "Slide", "Bounce", "Pop", "Flip", "Rotate", "Zoom"));
	public final ModeSetting deathAnim = addSetting(new ModeSetting("Анимация смерти", "Эффект при гибели цели", "Fade", "Fade", "Explosion", "None"));
	public final BooleanSetting dynamicHpColor = addSetting(new BooleanSetting("Фазы цвета HP", "Менять цвет полоски при среднем и низком HP", true));
	public final BooleanSetting pulseLowHp = addSetting(new BooleanSetting("Пульс Low-HP", "Тревожное свечение, когда у цели < 30% HP", false));
	public final BooleanSetting shakeOnHit = addSetting(new BooleanSetting("Тряска при ударе", "Живая отдача панели при попаданиях", false));
	public final BooleanSetting showAvatar = addSetting(new BooleanSetting("Аватар", "Показывать голову или иконку цели", true));
	public final BooleanSetting showHpText = addSetting(new BooleanSetting("Цифры HP", "Показывать точное значение здоровья", true));
	public final BooleanSetting showArmor = addSetting(new BooleanSetting("Броня и рука", "Показывать экипировку цели", true));
	public final BooleanSetting showStatus = addSetting(new BooleanSetting("Статус WIN/LOSE", "Сравнение HP с вашим", true));
	public final BooleanSetting showKillCount = addSetting(new BooleanSetting("Счётчик убийств", "Показывать фраги за сессию в панели", false));
	public final BooleanSetting hitSparks = addSetting(new BooleanSetting("Искры при ударе", "Частицы внутри панели при попадании", false));
	public final BooleanSetting glow = addSetting(new BooleanSetting("Свечение", "Мягкий ореол под окном", false));
	public final NumberSetting holdSeconds = addSetting(new NumberSetting("Таймер цели", "Время отображения после удара", 4.5, 1.5, 10.0, 0.5, "с"));

	private static class Spark {
		float x, y, vx, vy, size;
		int color;
		long createdAt;
	}

	private LivingEntity currentTarget;
	private LivingEntity lastRenderedTarget;
	private long lastHitTimeMs;
	private long dyingUntilMs = 0L;
	private long shakeStartMs = 0L;
	private float shakeAmplitude = 0.0f;
	private int lastTargetHurtTime = 0;
	private int lastPlayerHurtTime = 0;
	private int lastCountedKillId = -1;
	private int sessionKills = 0;

	private final Animation openAnim = new Animation(0.0, 12.0);
	private final Animation hpAnim = new Animation(1.0, 11.0);
	private final Animation ghostHpAnim = new Animation(1.0, 3.6);
	private final Animation absAnim = new Animation(0.0, 10.0);
	private final Animation hurtAnim = new Animation(0.0, 14.0);
	private final Animation deathFlashAnim = new Animation(0.0, 14.0);
	private final List<Spark> sparks = new ArrayList<>();

	public TargetHudModule() {
		super("TargetHUD", "Продвинутая панель цели с анимациями, фазами HP, отдачей и искрами", Category.HUD, true);
	}

	public void setAttackTarget(LivingEntity target) {
		if (target == null) return;
		this.currentTarget = target;
		this.lastRenderedTarget = target;
		this.lastHitTimeMs = System.currentTimeMillis();
		this.dyingUntilMs = 0L;
		this.hurtAnim.snap(1.0);
		if (shakeOnHit.isEnabled()) {
			triggerShake(2.8f);
		}
		spawnHudSparks(10, false);
	}

	private void triggerShake(float amplitude) {
		this.shakeStartMs = System.currentTimeMillis();
		this.shakeAmplitude = amplitude;
	}

	private void spawnHudSparks(int amount, boolean wideExplosion) {
		if (!hitSparks.isEnabled() && !wideExplosion) return;
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		long now = System.currentTimeMillis();
		for (int i = 0; i < amount; i++) {
			Spark s = new Spark();
			s.x = wideExplosion ? (20.0f + rng.nextFloat() * 125.0f) : (24.0f + rng.nextFloat() * 14.0f);
			s.y = wideExplosion ? (12.0f + rng.nextFloat() * 30.0f) : (24.0f + rng.nextFloat() * 14.0f);
			double a = rng.nextDouble(0, Math.PI * 2.0);
			float spd = (wideExplosion ? 42.0f : 28.0f) + rng.nextFloat() * 52.0f;
			s.vx = (float) Math.cos(a) * spd;
			s.vy = (float) Math.sin(a) * spd;
			s.size = (wideExplosion ? 2.0f : 1.6f) + rng.nextFloat() * 1.7f;
			s.color = wideExplosion
				? (rng.nextBoolean() ? 0xFFF43F5E : ColorUtils.lerp(theme.getPrimary(), 0xFFFACC15, rng.nextFloat()))
				: ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), rng.nextFloat());
			s.createdAt = now;
			sparks.add(s);
		}
		if (sparks.size() > 54) {
			sparks.subList(0, sparks.size() - 54).clear();
		}
	}

	public LivingEntity getActiveTarget() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return null;

		if (mc.targetedEntity instanceof LivingEntity looked && looked.isAlive() && looked != mc.player) {
			currentTarget = looked;
			lastRenderedTarget = looked;
			lastHitTimeMs = System.currentTimeMillis();
			dyingUntilMs = 0L;
		}

		if (currentTarget != null) {
			boolean expired = System.currentTimeMillis() - lastHitTimeMs > (long) (holdSeconds.getValue() * 1000.0);
			if (!currentTarget.isAlive()) {
				onTargetKilled(currentTarget);
				currentTarget = null;
			} else if (currentTarget.isRemoved() || expired || currentTarget.distanceTo(mc.player) > 32.0f) {
				currentTarget = null;
			}
		}
		return currentTarget;
	}

	private void onTargetKilled(LivingEntity deadTarget) {
		if (deadTarget.getId() != lastCountedKillId) {
			lastCountedKillId = deadTarget.getId();
			sessionKills++;
			if (!deathAnim.is("None")) {
				lastRenderedTarget = deadTarget;
				dyingUntilMs = System.currentTimeMillis() + 620L;
				deathFlashAnim.snap(1.0);
				deathFlashAnim.setTarget(0.0);
				if (deathAnim.is("Explosion")) {
					spawnHudSparks(22, true);
					if (shakeOnHit.isEnabled()) triggerShake(4.2f);
				}
			}
		}
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		long now = System.currentTimeMillis();
		LivingEntity target = getActiveTarget();
		boolean playingDeath = false;
		if (target == null && lastRenderedTarget != null && now < dyingUntilMs) {
			target = lastRenderedTarget;
			playingDeath = true;
		} else if (target == null && editorMode) {
			target = mc.player;
		}

		boolean shouldBeVisible = target != null && (!playingDeath || now < dyingUntilMs - 140L);
		openAnim.setTarget(shouldBeVisible ? 1.0 : 0.0);
		float open = (float) openAnim.update();

		boolean compact = style.is("Compact");
		boolean rivalRing = style.is("Rival Ring");
		boolean neonSplit = style.is("Neon Split");
		float width = compact ? 140.0f : (neonSplit ? 184.0f : 172.0f);
		float height = compact ? 37.0f : 52.0f;
		bounds.setWidth(width);
		bounds.setHeight(height);

		if (open <= 0.02f || target == null) {
			sparks.clear();
			if (now >= dyingUntilMs) {
				lastRenderedTarget = null;
			}
			lastPlayerHurtTime = mc.player.hurtTime;
			return;
		}

		if (target.hurtTime > lastTargetHurtTime && target.hurtTime >= 7) {
			spawnHudSparks(8, false);
			if (shakeOnHit.isEnabled()) triggerShake(2.4f);
		}
		lastTargetHurtTime = target.hurtTime;

		if (mc.player.hurtTime > lastPlayerHurtTime && mc.player.hurtTime >= 7 && shakeOnHit.isEnabled()) {
			triggerShake(3.2f);
		}
		lastPlayerHurtTime = mc.player.hurtTime;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float maxHp = Math.max(1.0f, target.getMaxHealth());
		float hp = target.isAlive() ? Math.max(0.0f, target.getHealth()) : 0.0f;
		float absorption = Math.max(0.0f, target.getAbsorptionAmount());
		float targetFrac = Math.min(1.0f, hp / maxHp);

		hpAnim.setTarget(targetFrac);
		ghostHpAnim.setTarget(targetFrac);
		absAnim.setTarget(Math.min(1.0f, absorption / maxHp));
		float smoothHp = (float) hpAnim.update();
		float ghostHp = Math.max(smoothHp, (float) ghostHpAnim.update());
		float smoothAbs = (float) absAnim.update();

		hurtAnim.setTarget(target.hurtTime > 0 ? 1.0 : 0.0);
		float hurt = (float) hurtAnim.update();
		float deathFlash = playingDeath ? (float) deathFlashAnim.update() : 0.0f;

		// Damped impact shake offset
		float shakeX = 0.0f;
		float shakeY = 0.0f;
		if (shakeOnHit.isEnabled() && shakeStartMs > 0L) {
			float shakeAge = (now - shakeStartMs) * 0.001f;
			if (shakeAge < 0.28f) {
				float decay = 1.0f - shakeAge / 0.28f;
				shakeX = (float) Math.sin(shakeAge * 52.0) * shakeAmplitude * decay;
				shakeY = (float) Math.cos(shakeAge * 44.0) * (shakeAmplitude * 0.35f) * decay;
			}
		}

		// Compute opening transform based on selected animation mode
		float cx = x + width * 0.5f;
		float cy = y + height * 0.5f;
		float clampedOpen = Math.max(0.0f, Math.min(1.0f, open));
		float easedBack = (float) Easing.EASE_OUT_BACK.apply(clampedOpen);
		float scaleX = 1.0f;
		float scaleY = 1.0f;
		float offsetY = 0.0f;
		float offsetX = 0.0f;
		float rotRad = 0.0f;

		switch (openStyle.getValue()) {
			case "Bounce" -> {
				float bounce = clampedOpen > 0.78f
					? 1.0f + (float) Math.sin((clampedOpen - 0.78f) / 0.22f * Math.PI) * 0.09f
					: 0.65f + 0.35f * (clampedOpen / 0.78f);
				scaleX = bounce;
				scaleY = bounce;
				offsetY = (1.0f - clampedOpen) * 8.0f;
			}
			case "Rotate" -> {
				float cubic = (float) Easing.EASE_OUT_CUBIC.apply(clampedOpen);
				scaleX = 0.72f + 0.28f * cubic;
				scaleY = scaleX;
				offsetX = (1.0f - cubic) * 20.0f;
				rotRad = (1.0f - cubic) * 0.14f;
			}
			case "Pop" -> {
				scaleX = 0.80f + 0.20f * easedBack;
				scaleY = scaleX;
			}
			case "Slide" -> {
				offsetY = (1.0f - clampedOpen) * 18.0f;
				scaleX = 0.96f + 0.04f * clampedOpen;
				scaleY = scaleX;
			}
			case "Flip" -> {
				scaleX = 0.92f + 0.08f * clampedOpen;
				scaleY = 0.15f + 0.85f * (float) Easing.EASE_OUT_CUBIC.apply(clampedOpen);
			}
			default -> {
				scaleX = 0.55f + 0.45f * clampedOpen;
				scaleY = scaleX;
			}
		}

		ctx.getMatrices().pushMatrix();
		ctx.getMatrices().translate(cx + offsetX + shakeX, cy + offsetY + shakeY);
		if (Math.abs(rotRad) > 0.002f) {
			ctx.getMatrices().rotate(rotRad);
		}
		ctx.getMatrices().scale(scaleX, scaleY);
		ctx.getMatrices().translate(-cx, -cy);

		float alphaOpen = Math.min(1.0f, open * 1.1f);
		int themeC1 = ColorUtils.mulAlpha(theme.getAccent(0), alphaOpen);
		int themeC2 = ColorUtils.mulAlpha(theme.getAccent(10), alphaOpen);

		// Dynamic HP color phase
		int hpC1 = themeC1;
		int hpC2 = themeC2;
		if (dynamicHpColor.isEnabled()) {
			if (smoothHp < 0.30f) {
				hpC1 = ColorUtils.withAlpha(0xFFEF4444, alphaOpen);
				hpC2 = ColorUtils.withAlpha(0xFFF43F5E, alphaOpen);
			} else if (smoothHp < 0.60f) {
				hpC1 = ColorUtils.withAlpha(0xFFFACC15, alphaOpen);
				hpC2 = ColorUtils.withAlpha(0xFFF97316, alphaOpen);
			}
		}

		float lowPulse = (pulseLowHp.isEnabled() && smoothHp < 0.30f && !editorMode)
			? (float) (0.5 + 0.5 * Math.sin(now * 0.009))
			: 0.0f;
		float dangerMix = Math.max(hurt * 0.7f, Math.max(deathFlash, lowPulse * 0.55f));

		int bgTop = ColorUtils.mulAlpha(theme.getSurfaceDark(), alphaOpen);
		int bgBot = ColorUtils.mulAlpha(theme.getSurfaceCard(), alphaOpen);
		int borderCol = ColorUtils.mulAlpha(ColorUtils.lerp(hpC1, 0xFFF43F5E, dangerMix), alphaOpen * (0.65f + lowPulse * 0.25f));
		int glowCol = glow.isEnabled()
			? ColorUtils.mulAlpha(ColorUtils.lerp(hpC1, 0xFFF43F5E, Math.max(hurt * 0.55f, lowPulse * 0.75f)), alphaOpen * (0.35f + lowPulse * 0.25f) * theme.getGlowIntensity())
			: 0;

		float radius = Math.min(theme.getCornerRadius(), 10.0f);
		Render2D.glassCard(ctx, x, y, width, height, radius, bgTop, bgBot, borderCol, glowCol, glow.isEnabled() ? 11.0f + lowPulse * 4.0f : 0.0f);

		if (deathFlash > 0.03f) {
			Render2D.roundedRect(ctx, x, y, width, height, radius, ColorUtils.withAlpha(0xFFF43F5E, Math.round(95 * deathFlash * alphaOpen)));
		}

		if (neonSplit) {
			Render2D.roundedRectVertical(ctx, x + 3.0f, y + 6.0f, 2.6f, height - 12.0f, 1.3f, hpC1, hpC2);
		}

		int headSize = showAvatar.isEnabled() ? (compact ? 24 : 30) : 0;
		float headX = x + (neonSplit ? 10.0f : 7.5f);
		float headY = y + (height - headSize) * 0.5f;

		if (showAvatar.isEnabled()) {
			if (rivalRing) {
				float ringR = headSize * 0.5f + 4.5f;
				float rcx = headX + headSize * 0.5f;
				float rcy = headY + headSize * 0.5f;
				Render2D.ring(ctx, rcx, rcy, ringR, 2.4f, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(35 * alphaOpen)));
				Render2D.arc(ctx, rcx, rcy, ringR, 2.4f, -90.0f, 360.0f * smoothHp, hpC1, hpC2);
			}

			float hurtScale = 1.0f - hurt * 0.08f;
			float hcx = headX + headSize * 0.5f;
			float hcy = headY + headSize * 0.5f;
			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(hcx, hcy);
			if (hurt > 0.03f) {
				ctx.getMatrices().rotate(-hurt * 0.07f);
			}
			ctx.getMatrices().scale(hurtScale, hurtScale);
			ctx.getMatrices().translate(-hcx, -hcy);

			Render2D.roundedRect(ctx, headX - 1.5f, headY - 1.5f, headSize + 3.0f, headSize + 3.0f, 5.0f, ColorUtils.withAlpha(0xFF000000, Math.round(115 * alphaOpen)));
			int headTint = ColorUtils.lerp(ColorUtils.withAlpha(0xFFFFFFFF, alphaOpen), ColorUtils.withAlpha(0xFFFF6B7A, alphaOpen), Math.max(hurt * 0.72f, deathFlash * 0.8f));
			if (target instanceof AbstractClientPlayerEntity playerTarget) {
				PlayerSkinDrawer.draw(ctx, playerTarget.getSkin(), Math.round(headX), Math.round(headY), headSize, headTint);
			} else {
				String initial = target.getName().getString().isEmpty() ? "?" : target.getName().getString().substring(0, 1).toUpperCase(Locale.ROOT);
				Render2D.roundedRectVertical(ctx, headX, headY, headSize, headSize, 4.0f, ColorUtils.mulAlpha(hpC1, 0.35f), ColorUtils.mulAlpha(hpC2, 0.25f));
				FontRenderer2D.drawCentered(ctx, initial, hcx, hcy - 5.0f, 1.1f, ColorUtils.mulAlpha(0xFFFFFFFF, alphaOpen), FontRenderer2D.Weight.BOLD, false);
			}
			ctx.getMatrices().popMatrix();
		}

		// Hit / Death sparks inside TargetHUD
		if (!sparks.isEmpty()) {
			for (int i = sparks.size() - 1; i >= 0; i--) {
				Spark sp = sparks.get(i);
				float ageSec = (now - sp.createdAt) * 0.001f;
				if (ageSec >= 0.55f) {
					sparks.remove(i);
					continue;
				}
				float life = 1.0f - ageSec / 0.55f;
				float sx = x + sp.x + sp.vx * ageSec;
				float sy = y + sp.y + sp.vy * ageSec;
				Render2D.circle(ctx, sx, sy, sp.size * life, ColorUtils.mulAlpha(sp.color, life * alphaOpen));
			}
		}

		float infoX = showAvatar.isEnabled() ? (headX + headSize + (rivalRing ? 10.5f : 8.5f)) : (headX + 2.0f);
		float rightEdge = x + width - 9.0f;
		float infoW = rightEdge - infoX;

		String name = target.getName().getString();
		if (name.length() > 13) name = name.substring(0, 12) + "…";
		FontRenderer2D.drawScaled(ctx, name, infoX, y + (compact ? 7.5f : 9.0f), 0.90f, ColorUtils.mulAlpha(theme.getTextPrimary(), alphaOpen), FontRenderer2D.Weight.SEMIBOLD, false);

		if (showHpText.isEnabled()) {
			String hpText = playingDeath
				? "DEAD"
				: String.format(Locale.US, compact ? "%.0fhp" : "%.1f HP", hp)
					+ (!compact && absorption > 0.05f ? String.format(Locale.US, "+%.0f", absorption) : "");
			float hpTw = FontRenderer2D.widthScaled(hpText, compact ? 0.68f : 0.74f, FontRenderer2D.Weight.BOLD);
			int hpTextCol = playingDeath
				? ColorUtils.withAlpha(0xFFF43F5E, alphaOpen)
				: (compact ? ColorUtils.mulAlpha(hpC1, alphaOpen) : ColorUtils.mulAlpha(theme.getTextMuted(), alphaOpen));
			FontRenderer2D.drawScaled(ctx, hpText, rightEdge - hpTw, y + (compact ? 25.0f : 9.5f),
				compact ? 0.68f : 0.74f, hpTextCol, playingDeath || compact ? FontRenderer2D.Weight.BOLD : FontRenderer2D.Weight.MEDIUM, false);
		}

		if (showStatus.isEnabled() && compact) {
			float myTotal = mc.player.getHealth() + mc.player.getAbsorptionAmount();
			float tgtTotal = hp + absorption;
			String badge = Math.abs(myTotal - tgtTotal) < 0.5f ? "DRAW" : (myTotal > tgtTotal ? "WIN" : "LOSE");
			int badgeCol = badge.equals("WIN") ? 0xFF22C55E : (badge.equals("LOSE") ? 0xFFF43F5E : 0xFFF59E0B);
			float bw = FontRenderer2D.widthScaled(badge, 0.58f, FontRenderer2D.Weight.BOLD) + 6.0f;
			float bx = rightEdge - bw;
			Render2D.roundedRect(ctx, bx, y + 6.8f, bw, 9.5f, 3.0f, ColorUtils.withAlpha(badgeCol, Math.round(42 * alphaOpen)));
			FontRenderer2D.drawCenteredScaled(ctx, badge, bx + bw * 0.5f, y + 8.6f, ColorUtils.mulAlpha(badgeCol, alphaOpen), 0.58f, FontRenderer2D.Weight.BOLD);
		} else if (showStatus.isEnabled()) {
			float myTotal = mc.player.getHealth() + mc.player.getAbsorptionAmount();
			float tgtTotal = hp + absorption;
			String badge = Math.abs(myTotal - tgtTotal) < 0.5f ? "DRAW" : (myTotal > tgtTotal ? "WIN" : "LOSE");
			int badgeCol = badge.equals("WIN") ? 0xFF22C55E : (badge.equals("LOSE") ? 0xFFF43F5E : 0xFFF59E0B);
			FontRenderer2D.drawScaled(ctx, badge, infoX, y + 20.5f, 0.70f, ColorUtils.mulAlpha(badgeCol, alphaOpen), FontRenderer2D.Weight.BOLD, false);

			if (showKillCount.isEnabled()) {
				String kTxt = "K:" + sessionKills;
				float bw = FontRenderer2D.widthScaled(badge, 0.70f, FontRenderer2D.Weight.BOLD);
				FontRenderer2D.drawScaled(ctx, kTxt, infoX + bw + 5.0f, y + 20.8f, 0.64f, ColorUtils.mulAlpha(theme.getTextMuted(), alphaOpen), FontRenderer2D.Weight.SEMIBOLD, false);
			}
		} else if (showKillCount.isEnabled() && !compact) {
			FontRenderer2D.drawScaled(ctx, dev.pupsvisuals.util.i18n.Lang.t("Убийств: ", "Kills: ") + sessionKills, infoX, y + 20.5f, 0.66f, ColorUtils.mulAlpha(theme.getTextMuted(), alphaOpen), FontRenderer2D.Weight.SEMIBOLD, false);
		}

		if (showArmor.isEnabled()) {
			ItemStack[] gear = new ItemStack[] {
				target.getEquippedStack(EquipmentSlot.HEAD),
				target.getEquippedStack(EquipmentSlot.CHEST),
				target.getEquippedStack(EquipmentSlot.LEGS),
				target.getEquippedStack(EquipmentSlot.FEET),
				target.getMainHandStack()
			};
			if (!compact) {
				float itemX = rightEdge - 5 * 13.0f;
				float itemY = y + 18.0f;
				for (ItemStack stack : gear) {
					if (!stack.isEmpty()) {
						ctx.getMatrices().pushMatrix();
						ctx.getMatrices().translate(itemX, itemY);
						ctx.getMatrices().scale(0.68f, 0.68f);
						ctx.drawItem(stack, 0, 0);
						ctx.getMatrices().popMatrix();
					}
					itemX += 13.0f;
				}
			} else {
				int nonEmpty = 0;
				for (ItemStack s : gear) if (!s.isEmpty()) nonEmpty++;
				if (nonEmpty > 0) {
					float trayW = Math.max(40.0f, nonEmpty * 11.5f + 10.0f);
					float trayH = 14.5f;
					float trayX = x + (width - trayW) * 0.5f;
					float trayY = y + height + 3.0f;
					Render2D.glassCard(ctx, trayX, trayY, trayW, trayH, 4.5f, bgTop, bgBot, borderCol, 0, 0.0f);
					float itemX = trayX + 5.0f;
					float itemY = trayY + 2.2f;
					for (ItemStack stack : gear) {
						if (!stack.isEmpty()) {
							ctx.getMatrices().pushMatrix();
							ctx.getMatrices().translate(itemX, itemY);
							ctx.getMatrices().scale(0.58f, 0.58f);
							ctx.drawItem(stack, 0, 0);
							ctx.getMatrices().popMatrix();
							itemX += 11.5f;
						}
					}
				}
			}
		}

		if (!rivalRing || !compact) {
			float barY = compact ? (y + height - 11.5f) : (y + height - 15.0f);
			float barH = compact ? 3.8f : 6.0f;
			float barR = barH * 0.5f;
			float barW = compact && showHpText.isEnabled() ? Math.max(36.0f, infoW - 28.0f) : infoW;

			Render2D.roundedRect(ctx, infoX, barY, barW, barH, barR, ColorUtils.withAlpha(0xFF000000, Math.round(110 * alphaOpen)));

			if (ghostHp > 0.01f) {
				Render2D.roundedRect(ctx, infoX, barY, Math.max(barH, barW * ghostHp), barH, barR, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(95 * alphaOpen)));
			}

			if (smoothHp > 0.01f) {
				float fillW = Math.max(barH, barW * smoothHp);
				Render2D.roundedRectHorizontal(ctx, infoX, barY, fillW, barH, barR, hpC1, hpC2);

				if (!compact) {
					float shimmerCycle = (now % 1800L) / 1800.0f;
					float shimmerW = Math.min(26.0f, fillW * 0.5f);
					float shimmerX = infoX + (fillW - shimmerW) * shimmerCycle;
					Render2D.roundedRectHorizontal(
						ctx, shimmerX, barY + 0.5f, shimmerW, barH - 1.0f, barR,
						ColorUtils.withAlpha(0xFFFFFFFF, 0),
						ColorUtils.withAlpha(0xFFFFFFFF, Math.round(65 * alphaOpen))
					);
				}

				if (glow.isEnabled()) {
					Render2D.glow(ctx, infoX, barY, fillW, barH, barR, 4.5f, ColorUtils.mulAlpha(hpC1, 0.28f));
				}
			}

			if (smoothAbs > 0.01f) {
				float absW = Math.max(barH, barW * smoothAbs);
				Render2D.roundedRectHorizontal(
					ctx, infoX, barY, absW, barH * 0.55f, barR * 0.5f,
					ColorUtils.withAlpha(0xFFFACC15, alphaOpen),
					ColorUtils.withAlpha(0xFFF59E0B, alphaOpen)
				);
			}
		}

		ctx.getMatrices().popMatrix();
	}
}
