package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.theme.ClickGuiModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudEditorScreen;
import dev.pupsvisuals.util.anim.Animation;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.i18n.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.OpenToLanScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.StatsScreen;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class CustomPauseScreen extends Screen {
	private record PauseBtn(String label, float x, float y, float w, float h, boolean accent, boolean danger, Runnable action) {}

	private final Animation openAnim = new Animation(0.0, 18.0);
	private final List<PauseBtn> buttons = new ArrayList<>();
	private float panelX, panelY, panelW, panelH;

	public CustomPauseScreen() {
		super(Text.literal("Пауза"));
		openAnim.setTarget(1.0);
	}

	@Override
	public boolean shouldPause() {
		return true;
	}

	@Override
	protected void init() {
		rebuildButtons();
	}

	private void rebuildButtons() {
		buttons.clear();
		panelW = 296.0f;
		panelH = 228.0f;
		panelX = (width - panelW) * 0.5f;
		panelY = (height - panelH) * 0.5f;

		MinecraftClient mc = MinecraftClient.getInstance();
		float pad = 14.0f;
		float fullW = panelW - pad * 2.0f;
		float halfW = (fullW - 8.0f) * 0.5f;
		float curY = panelY + 54.0f;

		buttons.add(new PauseBtn("Продолжить игру", panelX + pad, curY, fullW, 24.0f, true, false, () -> {
			mc.setScreen(null);
			mc.mouse.lockCursor();
		}));
		curY += 30.0f;

		buttons.add(new PauseBtn("Модули и конфиги (GUI)", panelX + pad, curY, halfW, 22.0f, false, false,
			() -> mc.setScreen(new ClickGuiScreen())));
		buttons.add(new PauseBtn("Редактор HUD", panelX + pad + halfW + 8.0f, curY, halfW, 22.0f, false, false,
			() -> mc.setScreen(new HudEditorScreen(this))));
		curY += 27.0f;

		buttons.add(new PauseBtn("Скриншоты", panelX + pad, curY, halfW, 22.0f, false, false,
			() -> mc.setScreen(new ScreenshotViewerScreen(this))));
		buttons.add(new PauseBtn("Настройки игры", panelX + pad + halfW + 8.0f, curY, halfW, 22.0f, false, false,
			() -> mc.setScreen(new OptionsScreen(this, mc.options))));
		curY += 27.0f;

		buttons.add(new PauseBtn("Достижения", panelX + pad, curY, halfW, 22.0f, false, false, () -> {
			if (mc.player != null) {
				mc.setScreen(new AdvancementsScreen(mc.player.networkHandler.getAdvancementHandler(), this));
			}
		}));
		buttons.add(new PauseBtn("Статистика", panelX + pad + halfW + 8.0f, curY, halfW, 22.0f, false, false, () -> {
			if (mc.player != null) {
				mc.setScreen(new StatsScreen(this, mc.player.getStatHandler()));
			}
		}));
		curY += 27.0f;

		if (mc.isInSingleplayer()) {
			buttons.add(new PauseBtn("Открыть для сети (LAN)", panelX + pad, curY, halfW, 22.0f, false, false,
				() -> mc.setScreen(new OpenToLanScreen(this))));
		} else {
			buttons.add(new PauseBtn("Быстрое колесо (G)", panelX + pad, curY, halfW, 22.0f, false, false,
				() -> mc.setScreen(new QuickWheelScreen())));
		}
		buttons.add(new PauseBtn("Темы и стиль", panelX + pad + halfW + 8.0f, curY, halfW, 22.0f, false, false, () -> {
			ClickGuiScreen gui = new ClickGuiScreen();
			gui.selectCategory(dev.pupsvisuals.module.Category.THEME);
			mc.setScreen(gui);
		}));
		curY += 29.0f;

		String quitLabel = mc.isInSingleplayer() ? "Сохранить и выйти в меню" : "Отключиться от сервера";
		buttons.add(new PauseBtn(quitLabel, panelX + pad, curY, fullW, 23.0f, false, true, () -> {
			mc.getAbuseReportContext().tryShowDraftScreen(mc, this,
				() -> mc.disconnect(ClientWorld.QUITTING_MULTIPLAYER_TEXT), true);
		}));
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		if (buttons.isEmpty() || Math.abs(panelX - (width - panelW) * 0.5f) > 1.0f) {
			rebuildButtons();
		}
		float p = Math.max(0.2f, (float) openAnim.update());
		Render2D.roundedRect(ctx, 0, 0, width, height, 0, ColorUtils.rgba(6, 8, 16, Math.round(135 * p)));

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(22);

		Render2D.glassCard(
			ctx, panelX, panelY, panelW, panelH, 15.0f,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 120),
			ColorUtils.withAlpha(c1, Math.round(50 * theme.getGlowIntensity())),
			12.0f
		);
		Render2D.roundedRectHorizontal(ctx, panelX + 28.0f, panelY + 2.0f, panelW - 56.0f, 1.8f, 0.9f, c1, c2);

		// Header with logo and live status
		Render2D.drawLogo(ctx, panelX + 14.0f, panelY + 12.0f, 22.0f, 0xFFFFFFFF);
		FontRenderer2D.draw(ctx, "PupsVisuals", panelX + 42.0f, panelY + 13.0f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD);

		MinecraftClient mc = MinecraftClient.getInstance();
		ServerInfo srv = mc.getCurrentServerEntry();
		String worldInfo = mc.isInSingleplayer() ? Lang.t("Одиночная игра", "Singleplayer") : (srv != null ? srv.address : Lang.t("Мультиплеер", "Multiplayer"));
		String subLine = worldInfo + "  •  " + mc.getCurrentFps() + " FPS  •  " + PupsVisuals.get().getActiveProfile();
		FontRenderer2D.drawScaled(ctx, subLine, panelX + 42.0f, panelY + 27.0f, theme.getTextMuted(), 0.78f, FontRenderer2D.Weight.MEDIUM);

		float langW = 26.0f;
		float langH = 16.0f;
		float langX = panelX + panelW - 14.0f - langW;
		float langY = panelY + 14.0f;
		boolean hovLang = mouseX >= langX && mouseX <= langX + langW && mouseY >= langY && mouseY <= langY + langH;
		Render2D.roundedRect(ctx, langX, langY, langW, langH, 5.0f, ColorUtils.withAlpha(theme.getSurfaceCard(), hovLang ? 240 : 170));
		Render2D.roundedOutline(ctx, langX, langY, langW, langH, 5.0f, 0.8f, hovLang ? c1 : ColorUtils.withAlpha(theme.getBorder(), 145));
		FontRenderer2D.drawCenteredScaled(ctx, Lang.get().code, langX + langW * 0.5f, langY + 4.5f,
			hovLang ? 0xFFFFFFFF : theme.getTextPrimary(), 0.70f, FontRenderer2D.Weight.BOLD);

		for (PauseBtn btn : buttons) {
			String btnLabel = Lang.tr(btn.label());
			boolean hover = mouseX >= btn.x() && mouseX <= btn.x() + btn.w()
				&& mouseY >= btn.y() && mouseY <= btn.y() + btn.h();
			if (btn.accent()) {
				Render2D.roundedRectHorizontal(ctx, btn.x(), btn.y(), btn.w(), btn.h(), 8.0f,
					hover ? ColorUtils.brighten(c1, 0.1f) : c1, hover ? ColorUtils.brighten(c2, 0.1f) : c2);
				FontRenderer2D.drawCentered(ctx, btnLabel, btn.x() + btn.w() * 0.5f, btn.y() + btn.h() * 0.5f - 4.0f, 0xFFFFFFFF, FontRenderer2D.Weight.BOLD);
			} else if (btn.danger()) {
				Render2D.roundedRect(ctx, btn.x(), btn.y(), btn.w(), btn.h(), 8.0f,
					ColorUtils.withAlpha(0xFFE11D48, hover ? 175 : 85));
				Render2D.roundedOutline(ctx, btn.x(), btn.y(), btn.w(), btn.h(), 8.0f, 0.8f, ColorUtils.withAlpha(0xFFFB7185, hover ? 220 : 120));
				FontRenderer2D.drawCenteredScaled(ctx, btnLabel, btn.x() + btn.w() * 0.5f, btn.y() + btn.h() * 0.5f - 3.5f, 0xFFFFFFFF, 0.86f, FontRenderer2D.Weight.SEMIBOLD);
			} else {
				Render2D.roundedRect(ctx, btn.x(), btn.y(), btn.w(), btn.h(), 7.5f,
					ColorUtils.withAlpha(theme.getSurfaceCard(), hover ? 235 : 160));
				Render2D.roundedOutline(ctx, btn.x(), btn.y(), btn.w(), btn.h(), 7.5f, 0.8f,
					hover ? c1 : ColorUtils.withAlpha(theme.getBorder(), 135));
				FontRenderer2D.drawCenteredScaled(ctx, btnLabel, btn.x() + btn.w() * 0.5f, btn.y() + btn.h() * 0.5f - 3.5f,
					hover ? 0xFFFFFFFF : theme.getTextPrimary(), 0.84f, FontRenderer2D.Weight.SEMIBOLD);
			}
		}
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() == 0) {
			float langW = 26.0f;
			float langH = 16.0f;
			float langX = panelX + panelW - 14.0f - langW;
			float langY = panelY + 14.0f;
			if (click.x() >= langX && click.x() <= langX + langW && click.y() >= langY && click.y() <= langY + langH) {
				Lang.toggle();
				return true;
			}
			for (PauseBtn btn : buttons) {
				if (click.x() >= btn.x() && click.x() <= btn.x() + btn.w()
					&& click.y() >= btn.y() && click.y() <= btn.y() + btn.h()) {
					btn.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
			MinecraftClient mc = MinecraftClient.getInstance();
			mc.setScreen(null);
			mc.mouse.lockCursor();
			return true;
		}
		ClickGuiModule gui = PupsVisuals.get().getModuleManager().get(ClickGuiModule.class);
		if (gui != null && input.key() == gui.getKeyCode()) {
			MinecraftClient.getInstance().setScreen(new ClickGuiScreen());
			return true;
		}
		return super.keyPressed(input);
	}
}
