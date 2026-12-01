package dev.pupsvisuals.ui.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;

public class HudManager {
	private static final class WidgetMeta {
		final String displayName;
		final BooleanSupplier activeCheck;
		final boolean needsWorld;
		Runnable toggleHandler;

		WidgetMeta(String displayName, BooleanSupplier activeCheck, boolean needsWorld) {
			this.displayName = displayName;
			this.activeCheck = activeCheck;
			this.needsWorld = needsWorld;
		}
	}

	private final Map<String, HudBounds> boundsMap = new LinkedHashMap<>();
	private final Map<String, HudBounds> defaultsMap = new LinkedHashMap<>();
	private final Map<String, HudWidgetRenderer> renderers = new LinkedHashMap<>();
	private final Map<String, WidgetMeta> metaMap = new LinkedHashMap<>();

	public void setToggleHandler(String id, Runnable handler) {
		WidgetMeta meta = metaMap.get(id);
		if (meta != null) meta.toggleHandler = handler;
	}

	public boolean toggleWidget(String id) {
		WidgetMeta meta = metaMap.get(id);
		if (meta != null && meta.toggleHandler != null) {
			meta.toggleHandler.run();
			return true;
		}
		return false;
	}

	public boolean isWidgetEnabled(String id) {
		WidgetMeta meta = metaMap.get(id);
		return meta == null || meta.activeCheck.getAsBoolean();
	}

	@FunctionalInterface
	public interface HudWidgetRenderer {
		void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds);
	}

	public void register(String id, HudBounds defaultBounds, HudWidgetRenderer renderer) {
		register(id, id, defaultBounds, () -> true, false, renderer);
	}

	public void register(
		String id,
		String displayName,
		HudBounds defaultBounds,
		BooleanSupplier activeCheck,
		boolean needsWorld,
		HudWidgetRenderer renderer
	) {
		defaultsMap.put(id, new HudBounds(defaultBounds.getX(), defaultBounds.getY(), defaultBounds.getWidth(), defaultBounds.getHeight()));
		boundsMap.put(id, defaultBounds);
		renderers.put(id, renderer);
		metaMap.put(id, new WidgetMeta(displayName, activeCheck != null ? activeCheck : () -> true, needsWorld));
	}

	public Map<String, HudBounds> getBoundsMap() {
		return boundsMap;
	}

	public HudBounds getBounds(String id) {
		return boundsMap.get(id);
	}

	public void resetAllPositions() {
		for (Map.Entry<String, HudBounds> entry : defaultsMap.entrySet()) {
			HudBounds target = boundsMap.get(entry.getKey());
			if (target != null) {
				target.setX(entry.getValue().getX());
				target.setY(entry.getValue().getY());
				target.setScale(1.0f);
			}
		}
	}

	public void renderAll(DrawContext ctx, boolean editorMode, String hoveredId, String draggingId) {
		MinecraftClient mc = MinecraftClient.getInstance();
		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		for (Map.Entry<String, HudWidgetRenderer> entry : renderers.entrySet()) {
			String id = entry.getKey();
			HudBounds b = boundsMap.get(id);
			if (b == null) continue;
			b.clampToScreen(sw, sh);

			WidgetMeta meta = metaMap.get(id);
			float bx = b.getX();
			float by = b.getY();
			float s = b.getScale();

			ctx.getMatrices().pushMatrix();
			if (Math.abs(s - 1.0f) > 0.005f) {
				ctx.getMatrices().translate(bx, by);
				ctx.getMatrices().scale(s, s);
				ctx.getMatrices().translate(-bx, -by);
			}

			boolean moduleEnabled = meta == null || meta.activeCheck.getAsBoolean();
			boolean missingWorld = meta != null && meta.needsWorld && mc.player == null;
			if (editorMode && (!moduleEnabled || missingWorld)) {
				float pw = Math.max(56.0f, b.getWidth());
				float ph = Math.max(18.0f, b.getHeight());
				Render2D.roundedRect(ctx, bx, by, pw, ph, 6.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), moduleEnabled ? 175 : 115));
				String title = meta != null ? meta.displayName : id;
				float textY = ph >= 28.0f ? by + ph * 0.5f - 8.5f : by + ph * 0.5f - 4.0f;
				FontRenderer2D.drawCentered(ctx, title, bx + pw * 0.5f, textY, 0.72f, moduleEnabled ? theme.getTextPrimary() : theme.getTextMuted(), FontRenderer2D.Weight.SEMIBOLD, false);
				if (ph >= 28.0f) {
					String sub = !moduleEnabled
						? dev.pupsvisuals.util.i18n.Lang.t("выкл (ПКМ — вкл)", "off (RMB — toggle)")
						: dev.pupsvisuals.util.i18n.Lang.t("только в мире", "world only");
					FontRenderer2D.drawCentered(ctx, sub, bx + pw * 0.5f, textY + 10.5f, 0.60f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM, false);
				}
			} else {
				entry.getValue().render(ctx, bx, by, editorMode, b);
			}
			ctx.getMatrices().popMatrix();

			float scaledW = Math.max(12.0f, b.getScaledWidth());
			float scaledH = Math.max(10.0f, b.getScaledHeight());
			if (editorMode && scaledW > 2 && scaledH > 2) {
				boolean active = id.equals(draggingId) || id.equals(hoveredId);
				boolean scaled = Math.abs(s - 1.0f) > 0.01f;
				int col = active ? theme.getPrimary() : ColorUtils.withAlpha(0xFFFFFFFF, moduleEnabled ? 88 : 48);
				Render2D.roundedOutline(
					ctx,
					bx - 2, by - 2,
					scaledW + 4, scaledH + 4,
					6.0f, active ? 1.4f : 0.9f,
					col
				);

				// Resize handle
				float hx = bx + scaledW + 1.5f;
				float hy = by + scaledH + 1.5f;
				Render2D.circle(ctx, hx, hy, active ? 4.0f : 2.5f, active ? theme.getSecondary() : ColorUtils.withAlpha(theme.getPrimary(), 190));
				Render2D.circle(ctx, hx, hy, active ? 1.9f : 1.0f, 0xFFFFFFFF);

				if (active || scaled) {
					String label = meta != null ? meta.displayName : id;
					String tag = label + String.format(Locale.US, " %.2fx", s) + (moduleEnabled ? "" : dev.pupsvisuals.util.i18n.Lang.t(" [ВЫКЛ]", " [OFF]"));
					float tagW = FontRenderer2D.widthScaled(tag, 0.65f, FontRenderer2D.Weight.BOLD) + 8.0f;
					float tagY = by > 16.0f ? by - 13.0f : by + scaledH + 3.0f;
					Render2D.roundedRect(ctx, bx, tagY, tagW, 11.0f, 3.5f, ColorUtils.withAlpha(theme.getSurfaceDark(), 235));
					FontRenderer2D.drawScaled(ctx, tag, bx + 4.0f, tagY + 2.2f, 0.65f, moduleEnabled ? theme.getPrimary() : 0xFF94A3B8, FontRenderer2D.Weight.BOLD, false);
				}
			}
		}
	}
}
