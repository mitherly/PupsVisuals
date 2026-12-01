package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.CosmeticsModule;
import dev.pupsvisuals.module.impl.world.AmbienceModule;
import dev.pupsvisuals.module.impl.world.CustomFogModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudEditorScreen;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.i18n.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class QuickWheelScreen extends Screen {
	private record WheelItem(String title, String subtitle, Runnable action) {}

	private final List<WheelItem> items;
	private final Animation openAnim = new Animation(0.0, 18.0);
	private int hoveredSector = -1;

	public QuickWheelScreen() {
		super(Text.literal("PupsVisuals QuickWheel"));
		PupsVisuals app = PupsVisuals.get();
		this.items = List.of(
			new WheelItem("Профиль Default", "Базовый пресет", () -> switchProfile("default")),
			new WheelItem("Профиль PvP", "Боевой режим", () -> switchProfile("pvp")),
			new WheelItem("Профиль Chill", "Атмосферный режим", () -> switchProfile("chill")),
			new WheelItem("Косметика 3D", "Вкл/Выкл крылья и модели", () -> {
				CosmeticsModule m = app.getModuleManager().get(CosmeticsModule.class);
				if (m != null) m.toggle();
			}),
			new WheelItem("Небо (Ambience)", "Сменить стиль неба", () -> {
				AmbienceModule m = app.getModuleManager().get(AmbienceModule.class);
				if (m != null) {
					m.setEnabled(true);
					m.skyPreset.cycle(1);
					app.getNotificationManager().push("Ambience", Lang.t("Небо: ", "Sky: ") + Lang.tr(m.skyPreset.getValue()), NotificationManager.Type.INFO, 1800L);
				}
			}),
			new WheelItem("Туман (CustomFog)", "Вкл/Выкл плавный горизонт", () -> {
				CustomFogModule m = app.getModuleManager().get(CustomFogModule.class);
				if (m != null) m.toggle();
			}),
			new WheelItem("Редактор HUD", "Позиции виджетов", () -> MinecraftClient.getInstance().setScreen(new HudEditorScreen(null))),
			new WheelItem("Открыть ClickGUI", "Все модули и конфиги", () -> MinecraftClient.getInstance().setScreen(new ClickGuiScreen()))
		);
		openAnim.setTarget(1.0);
	}

	private void switchProfile(String name) {
		PupsVisuals app = PupsVisuals.get();
		app.switchProfile(name);
		app.getNotificationManager().push(Lang.t("Конфиг", "Config"), Lang.t("Загружен профиль: ", "Loaded profile: ") + name, NotificationManager.Type.SUCCESS, 1800L);
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		float scale = Math.max(0.15f, (float) openAnim.update());
		float cx = width * 0.5f;
		float cy = height * 0.5f;
		float ringR = 96.0f * scale;

		double dx = mouseX - cx;
		double dy = mouseY - cy;
		double dist = Math.hypot(dx, dy);
		if (dist > 28.0 && dist < 175.0) {
			double ang = Math.atan2(dy, dx) + Math.PI * 0.5;
			if (ang < 0) ang += Math.PI * 2.0;
			hoveredSector = ((int) Math.round(ang / (Math.PI * 2.0 / items.size()))) % items.size();
		} else {
			hoveredSector = -1;
		}

		Render2D.roundedRect(ctx, 0, 0, width, height, 0, ColorUtils.rgba(6, 8, 16, Math.round(95 * scale)));

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(20);

		// Center hub
		Render2D.circle(ctx, cx, cy, 34.0f * scale, ColorUtils.withAlpha(theme.getSurfaceDark(), 230));
		Render2D.ring(ctx, cx, cy, 34.0f * scale, 1.4f, ColorUtils.withAlpha(c1, 180));
		Render2D.drawLogo(ctx, cx - 10.0f * scale, cy - 15.0f * scale, 20.0f * scale, 0xFFFFFFFF);
		String hint = hoveredSector >= 0 ? Lang.tr(items.get(hoveredSector).subtitle()) : PupsVisuals.get().getActiveProfile();
		FontRenderer2D.drawCenteredScaled(ctx, hint, cx, cy + 10.0f * scale, theme.getTextPrimary(), 0.72f * scale, FontRenderer2D.Weight.SEMIBOLD);

		// Radial pills
		for (int i = 0; i < items.size(); i++) {
			WheelItem item = items.get(i);
			double ang = -Math.PI * 0.5 + (i * Math.PI * 2.0 / items.size());
			float px = cx + (float) Math.cos(ang) * ringR;
			float py = cy + (float) Math.sin(ang) * ringR;

			boolean hovered = i == hoveredSector;
			float bw = hovered ? 96.0f : 88.0f;
			float bh = hovered ? 28.0f : 25.0f;
			float bx = px - bw * 0.5f;
			float by = py - bh * 0.5f;

			Render2D.glassCard(
				ctx, bx, by, bw, bh, 9.0f,
				theme.getSurfaceDark(), theme.getSurfaceCard(),
				hovered ? c1 : ColorUtils.withAlpha(theme.getBorder(), 135),
				hovered ? ColorUtils.withAlpha(c1, 70) : 0,
				hovered ? 8.0f : 0.0f
			);
			if (hovered) {
				Render2D.roundedRectHorizontal(ctx, bx + 12.0f, by + 1.5f, bw - 24.0f, 1.5f, 0.7f, c1, c2);
			}
			FontRenderer2D.drawCenteredScaled(
				ctx, Lang.tr(item.title()), px, by + bh * 0.5f - 3.5f,
				hovered ? 0xFFFFFFFF : theme.getTextPrimary(), 0.8f,
				hovered ? FontRenderer2D.Weight.BOLD : FontRenderer2D.Weight.SEMIBOLD
			);
		}
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0 && hoveredSector >= 0 && hoveredSector < items.size()) {
			WheelItem item = items.get(hoveredSector);
			MinecraftClient.getInstance().setScreen(null);
			item.action().run();
			return true;
		}
		if (click.button() == 1 || hoveredSector < 0) {
			close();
			return true;
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_G) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}
}
