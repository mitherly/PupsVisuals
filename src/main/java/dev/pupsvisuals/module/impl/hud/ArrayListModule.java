package dev.pupsvisuals.module.impl.hud;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ArrayListModule extends Module {
	public final BooleanSetting hideHudModules = addSetting(new BooleanSetting("Скрывать HUD", "Не показывать HUD-модули в списке", true));
	public final BooleanSetting glow = addSetting(new BooleanSetting("Свечение полоски", "Подсветка боковой линии", false));

	private final List<Module> cachedList = new ArrayList<>();
	private int lastEnabledHash = -1;
	private boolean lastHideHud = true;

	public ArrayListModule() {
		super("ArrayList", "Список активных модулей на экране", Category.HUD, false);
	}

	public void render(DrawContext ctx, float x, float y, boolean editorMode, HudBounds bounds) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		int sw = mc.getWindow().getScaledWidth();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		int hash = 1;
		for (Module m : PupsVisuals.get().getModuleManager().getModules()) {
			float prog = m.updateToggleProgress();
			if (prog > 0.02f) hash = 31 * hash + m.getName().hashCode();
		}
		if (hash != lastEnabledHash || lastHideHud != hideHudModules.isEnabled()) {
			lastEnabledHash = hash;
			lastHideHud = hideHudModules.isEnabled();
			cachedList.clear();
			for (Module m : PupsVisuals.get().getModuleManager().getModules()) {
				if (hideHudModules.isEnabled() && (m.getCategory() == Category.HUD || m.getCategory() == Category.THEME)) {
					continue;
				}
				if (m.getToggleProgress() > 0.02f) {
					cachedList.add(m);
				}
			}
			cachedList.sort(Comparator.comparingDouble((Module m) -> FontRenderer2D.widthScaled(m.getName(), 0.85f, FontRenderer2D.Weight.SEMIBOLD)).reversed());
		}

		if (cachedList.isEmpty() && !editorMode) {
			bounds.setWidth(95.0f);
			bounds.setHeight(20.0f);
			return;
		}

		float maxW = 95.0f;
		for (Module m : cachedList) {
			float pw = FontRenderer2D.widthScaled(m.getName(), 0.85f, FontRenderer2D.Weight.SEMIBOLD) + 14.0f;
			if (pw > maxW) maxW = pw;
		}
		float totalH = Math.max(20.0f, cachedList.size() * 16.5f);
		bounds.setWidth(maxW);
		bounds.setHeight(totalH);

		boolean alignRight = (x + maxW * 0.5f) > sw * 0.5f;
		float curY = y;
		int idx = 0;

		for (Module m : cachedList) {
			float prog = m.getToggleProgress();
			String name = m.getName();
			float tw = FontRenderer2D.widthScaled(name, 0.85f, FontRenderer2D.Weight.SEMIBOLD);
			float pillW = tw + 14.0f;
			float pillH = 14.5f;

			float px = alignRight ? (x + maxW - pillW * prog) : x;
			int accent = theme.getAccent(idx * 2);

			Render2D.roundedRect(ctx, px, curY, pillW, pillH, 4.0f, ColorUtils.mulAlpha(theme.getSurfaceDark(), prog * 0.92f));
			float barX = alignRight ? (px + pillW - 2.5f) : px;
			Render2D.roundedRect(ctx, barX, curY + 2.0f, 2.5f, pillH - 4.0f, 1.2f, ColorUtils.mulAlpha(accent, prog));
			if (glow.isEnabled() && theme.getGlowIntensity() > 0.05f) {
				Render2D.glow(ctx, barX, curY + 2.0f, 3.0f, pillH - 4.0f, 1.5f, 4.5f, ColorUtils.mulAlpha(accent, 0.30f * prog * theme.getGlowIntensity()));
			}

			float txtX = alignRight ? (px + 6.0f) : (px + 6.5f);
			FontRenderer2D.drawScaled(ctx, name, txtX, curY + 3.2f, 0.85f, ColorUtils.mulAlpha(theme.getTextPrimary(), prog), FontRenderer2D.Weight.SEMIBOLD, false);
			curY += (pillH + 2.0f) * prog;
			idx++;
		}
	}
}
