package dev.pupsvisuals.ui.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.gui.ClickGuiScreen;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.i18n.Lang;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Map;

public class HudEditorScreen extends Screen {
	private final Screen parent;
	private String draggingId = null;
	private String resizingId = null;
	private float dragOffsetX = 0.0f;
	private float dragOffsetY = 0.0f;
	private boolean snapX = false;
	private boolean snapY = false;

	public HudEditorScreen(Screen parent) {
		super(Text.literal("PupsVisuals HUD Editor"));
		this.parent = parent;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
		context.fill(0, 0, this.width, this.height, 0x45000000);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float cx = this.width * 0.5f;
		float cy = this.height * 0.5f;

		Render2D.roundedRect(context, cx - 0.5f, 0, 1.0f, this.height, 0.0f, ColorUtils.withAlpha(theme.getPrimary(), snapX ? 195 : 28));
		Render2D.roundedRect(context, 0, cy - 0.5f, this.width, 1.0f, 0.0f, ColorUtils.withAlpha(theme.getSecondary(), snapY ? 195 : 28));

		String hoveredId = findHoveredWidget(mouseX, mouseY);
		String activeId = resizingId != null ? resizingId : (draggingId != null ? draggingId : hoveredId);
		PupsVisuals.get().getHudManager().renderAll(context, true, hoveredId, activeId);

		if (snapX) {
			HudBounds db = draggingId != null ? PupsVisuals.get().getHudManager().getBounds(draggingId) : null;
			float dotY = db != null ? (db.getY() + db.getScaledHeight() * 0.5f) : cy;
			Render2D.circle(context, cx, dotY, 4.0f, theme.getPrimary());
		}
		if (snapY) {
			HudBounds db = draggingId != null ? PupsVisuals.get().getHudManager().getBounds(draggingId) : null;
			float dotX = db != null ? (db.getX() + db.getScaledWidth() * 0.5f) : cx;
			Render2D.circle(context, dotX, cy, 4.0f, theme.getSecondary());
		}

		// Floating control bar positioned cleanly below Dynamic Island
		float barW = 412.0f;
		float barH = 24.0f;
		float bx = cx - barW * 0.5f;
		float by = 46.0f;

		Render2D.glassCard(
			context, bx, by, barW, barH, 8.0f,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(theme.getPrimary(), 115),
			0, 0
		);
		FontRenderer2D.drawScaled(context, Lang.t("ЛКМ: двигать • ПКМ: вкл/выкл • Колесо: 0.1x–2.5x", "LMB: move • RMB: toggle • Wheel: 0.1x–2.5x"), bx + 10.0f, by + 7.5f, 0.72f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);

		float resetW = 54.0f;
		float resetX = bx + barW - resetW - 64.0f;
		float btnY = by + 4.0f;
		boolean hoverReset = mouseX >= resetX && mouseX <= resetX + resetW && mouseY >= btnY && mouseY <= btnY + 16.0f;
		Render2D.roundedRect(context, resetX, btnY, resetW, 16.0f, 5.0f, ColorUtils.withAlpha(0xFFFFFFFF, hoverReset ? 36 : 18));
		FontRenderer2D.drawCentered(context, Lang.t("Сброс", "Reset"), resetX + resetW * 0.5f, btnY + 4.0f, 0.74f, theme.getTextPrimary(), FontRenderer2D.Weight.SEMIBOLD, false);

		float btnW = 54.0f;
		float btnX = bx + barW - btnW - 5.0f;
		boolean hoverBack = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + 16.0f;
		Render2D.roundedRectHorizontal(
			context, btnX, btnY, btnW, 16.0f, 5.0f,
			ColorUtils.withAlpha(theme.getPrimary(), hoverBack ? 240 : 185),
			ColorUtils.withAlpha(theme.getSecondary(), hoverBack ? 240 : 185)
		);
		FontRenderer2D.drawCentered(context, Lang.t("Назад", "Back"), btnX + btnW * 0.5f, btnY + 4.0f, 0.74f, 0xFFFFFFFF, FontRenderer2D.Weight.BOLD, false);
	}

	private String findHoveredWidget(double mouseX, double mouseY) {
		String found = null;
		for (Map.Entry<String, HudBounds> entry : PupsVisuals.get().getHudManager().getBoundsMap().entrySet()) {
			HudBounds b = entry.getValue();
			if (b.contains(mouseX, mouseY) || b.containsResizeHandle(mouseX, mouseY)) {
				found = entry.getKey();
			}
		}
		return found;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		double mx = click.x();
		double my = click.y();

		float barW = 412.0f;
		float bx = this.width * 0.5f - barW * 0.5f;
		float by = 46.0f;
		float btnY = by + 4.0f;

		float resetW = 54.0f;
		float resetX = bx + barW - resetW - 64.0f;
		if (click.button() == 0 && mx >= resetX && mx <= resetX + resetW && my >= btnY && my <= btnY + 16.0f) {
			PupsVisuals.get().getHudManager().resetAllPositions();
			PupsVisuals.get().getNotificationManager().push("HUD", Lang.t("Позиции и размеры сброшены", "Positions & sizes reset"), NotificationManager.Type.INFO, 1600L);
			return true;
		}

		float btnW = 54.0f;
		float btnX = bx + barW - btnW - 5.0f;
		if (click.button() == 0 && mx >= btnX && mx <= btnX + btnW && my >= btnY && my <= btnY + 16.0f) {
			close();
			return true;
		}

		if (click.button() == 1) {
			String hovered = findHoveredWidget(mx, my);
			if (hovered != null && PupsVisuals.get().getHudManager().toggleWidget(hovered)) {
				return true;
			}
		}

		if (click.button() == 0) {
			// Prioritize resize handle click first
			String handlePick = null;
			for (Map.Entry<String, HudBounds> entry : PupsVisuals.get().getHudManager().getBoundsMap().entrySet()) {
				if (entry.getValue().containsResizeHandle(mx, my)) {
					handlePick = entry.getKey();
				}
			}
			if (handlePick != null) {
				resizingId = handlePick;
				draggingId = null;
				return true;
			}

			String picked = null;
			HudBounds pickedBounds = null;
			for (Map.Entry<String, HudBounds> entry : PupsVisuals.get().getHudManager().getBoundsMap().entrySet()) {
				HudBounds b = entry.getValue();
				if (b.contains(mx, my)) {
					picked = entry.getKey();
					pickedBounds = b;
				}
			}
			if (picked != null && pickedBounds != null) {
				draggingId = picked;
				dragOffsetX = (float) mx - pickedBounds.getX();
				dragOffsetY = (float) my - pickedBounds.getY();
				return true;
			}
		}
		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean mouseDragged(Click click, double deltaX, double deltaY) {
		if (resizingId != null && click.button() == 0) {
			HudBounds b = PupsVisuals.get().getHudManager().getBounds(resizingId);
			if (b != null && b.getWidth() > 4.0f && b.getHeight() > 4.0f) {
				float sx = ((float) click.x() - b.getX()) / b.getWidth();
				float sy = ((float) click.y() - b.getY()) / b.getHeight();
				b.setScale(Math.max(sx, sy));
				b.clampToScreen(this.width, this.height);
				return true;
			}
		}

		if (draggingId != null && click.button() == 0) {
			HudBounds b = PupsVisuals.get().getHudManager().getBounds(draggingId);
			if (b != null) {
				float nx = (float) click.x() - dragOffsetX;
				float ny = (float) click.y() - dragOffsetY;

				float screenCx = this.width * 0.5f;
				float screenCy = this.height * 0.5f;
				float scaledW = b.getScaledWidth();
				float scaledH = b.getScaledHeight();
				float widgetCx = nx + scaledW * 0.5f;
				float widgetCy = ny + scaledH * 0.5f;

				snapX = Math.abs(widgetCx - screenCx) < 5.0f;
				snapY = Math.abs(widgetCy - screenCy) < 5.0f;
				if (snapX) nx = screenCx - scaledW * 0.5f;
				if (snapY) ny = screenCy - scaledH * 0.5f;

				for (Map.Entry<String, HudBounds> other : PupsVisuals.get().getHudManager().getBoundsMap().entrySet()) {
					if (other.getKey().equals(draggingId)) continue;
					HudBounds ob = other.getValue();
					if (Math.abs(nx - ob.getX()) < 4.0f) nx = ob.getX();
					if (Math.abs(ny - ob.getY()) < 4.0f) ny = ob.getY();
				}

				b.setX(nx);
				b.setY(ny);
				b.clampToScreen(this.width, this.height);
				return true;
			}
		}
		return super.mouseDragged(click, deltaX, deltaY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		String hovered = findHoveredWidget(mouseX, mouseY);
		if (hovered != null) {
			HudBounds b = PupsVisuals.get().getHudManager().getBounds(hovered);
			if (b != null) {
				long win = net.minecraft.client.MinecraftClient.getInstance().getWindow().getHandle();
				boolean shift = GLFW.glfwGetKey(win, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS;
				float step = shift ? 0.01f : 0.05f;
				b.setScale(b.getScale() + (float) verticalAmount * step);
				b.clampToScreen(this.width, this.height);
				return true;
			}
		}
		return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
	}

	@Override
	public boolean mouseReleased(Click click) {
		if (click.button() == 0 && (draggingId != null || resizingId != null)) {
			draggingId = null;
			resizingId = null;
			snapX = false;
			snapY = false;
			return true;
		}
		return super.mouseReleased(click);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
			close();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public void close() {
		PupsVisuals.get().getConfigManager().save(PupsVisuals.get().getActiveProfile());
		PupsVisuals.get().getNotificationManager().push("HUD", Lang.t("Позиции и размеры сохранены", "Positions & sizes saved"), NotificationManager.Type.SUCCESS, 1800L);
		if (this.client != null) {
			this.client.setScreen(parent != null ? parent : new ClickGuiScreen());
		}
	}
}
