package dev.pupsvisuals.ui.gui;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import dev.pupsvisuals.util.i18n.Lang;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

public class ScreenshotViewerScreen extends Screen {
	private static final Identifier PREVIEW_TEX_ID = Identifier.of("pupsvisuals", "dynamic/screenshot_preview");

	private record ShotEntry(Path path, String name, long modifiedMs, long sizeKb) {}

	private final Screen parent;
	private final Path screenshotsDir;
	private final List<ShotEntry> entries = new ArrayList<>();
	private int selectedIndex = -1;
	private float listScroll = 0.0f;

	private boolean hasTexture = false;
	private int imgWidth = 1;
	private int imgHeight = 1;

	public ScreenshotViewerScreen(Screen parent) {
		super(Text.literal("Галерея скриншотов"));
		this.parent = parent;
		this.screenshotsDir = FabricLoader.getInstance().getGameDir().resolve("screenshots");
	}

	@Override
	protected void init() {
		refreshFiles();
	}

	private void refreshFiles() {
		entries.clear();
		if (Files.isDirectory(screenshotsDir)) {
			try (Stream<Path> s = Files.list(screenshotsDir)) {
				s.filter(Files::isRegularFile)
					.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
					.forEach(p -> {
						try {
							long mod = Files.getLastModifiedTime(p).toMillis();
							long kb = Math.max(1L, Files.size(p) / 1024L);
							entries.add(new ShotEntry(p, p.getFileName().toString(), mod, kb));
						} catch (IOException ignored) {
						}
					});
			} catch (IOException ignored) {
			}
		}
		entries.sort(Comparator.comparingLong(ShotEntry::modifiedMs).reversed());
		if (entries.isEmpty()) {
			selectIndex(-1);
		} else {
			selectIndex(MathHelper.clamp(selectedIndex < 0 ? 0 : selectedIndex, 0, entries.size() - 1));
		}
	}

	private void selectIndex(int idx) {
		clearPreviewTexture();
		this.selectedIndex = idx;
		if (idx < 0 || idx >= entries.size()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		Path path = entries.get(idx).path();
		try (InputStream is = Files.newInputStream(path)) {
			NativeImage img = NativeImage.read(is);
			this.imgWidth = Math.max(1, img.getWidth());
			this.imgHeight = Math.max(1, img.getHeight());
			NativeImageBackedTexture tex = new NativeImageBackedTexture(() -> "pupsvisuals_shot_preview", img);
			mc.getTextureManager().registerTexture(PREVIEW_TEX_ID, tex);
			hasTexture = true;
		} catch (Exception ignored) {
			hasTexture = false;
		}
	}

	private void clearPreviewTexture() {
		if (!hasTexture) return;
		hasTexture = false;
		MinecraftClient mc = MinecraftClient.getInstance();
		mc.getTextureManager().destroyTexture(PREVIEW_TEX_ID);
	}

	@Override
	public void close() {
		clearPreviewTexture();
		MinecraftClient.getInstance().setScreen(parent);
	}

	@Override
	public void removed() {
		clearPreviewTexture();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
		Render2D.roundedRect(ctx, 0, 0, width, height, 0, ColorUtils.rgba(8, 10, 18, 185));

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float winW = Math.min(540.0f, width - 36.0f);
		float winH = Math.min(340.0f, height - 32.0f);
		float winX = (width - winW) * 0.5f;
		float winY = (height - winH) * 0.5f;
		int c1 = theme.getAccent(0);
		int c2 = theme.getAccent(20);

		Render2D.glassCard(
			ctx, winX, winY, winW, winH, 14.0f,
			theme.getSurfaceDark(), theme.getSurfaceCard(),
			ColorUtils.withAlpha(c1, 115),
			ColorUtils.withAlpha(c1, Math.round(45 * theme.getGlowIntensity())),
			11.0f
		);
		Render2D.roundedRectHorizontal(ctx, winX + 24.0f, winY + 2.0f, winW - 48.0f, 1.8f, 0.9f, c1, c2);

		// Header
		Render2D.drawLogo(ctx, winX + 14.0f, winY + 11.0f, 16.0f, 0xFFFFFFFF);
		FontRenderer2D.draw(ctx, Lang.t("Галерея скриншотов", "Screenshot Gallery"), winX + 36.0f, winY + 15.0f, theme.getTextPrimary(), FontRenderer2D.Weight.BOLD);

		float backX = winX + winW - 68.0f;
		float backY = winY + 11.0f;
		boolean backHover = inRect(mouseX, mouseY, backX, backY, 56.0f, 18.0f);
		Render2D.roundedRect(ctx, backX, backY, 56.0f, 18.0f, 6.0f,
			ColorUtils.withAlpha(theme.getSurfaceCard(), backHover ? 235 : 165));
		Render2D.roundedOutline(ctx, backX, backY, 56.0f, 18.0f, 6.0f, 0.8f, ColorUtils.withAlpha(c1, backHover ? 200 : 85));
		FontRenderer2D.drawCenteredScaled(ctx, Lang.t("Закрыть", "Close"), backX + 28.0f, backY + 5.0f, theme.getTextPrimary(), 0.82f, FontRenderer2D.Weight.SEMIBOLD);

		// Left list
		float listX = winX + 12.0f;
		float listY = winY + 38.0f;
		float listW = 164.0f;
		float listH = winH - 50.0f;
		Render2D.roundedRect(ctx, listX, listY, listW, listH, 9.0f, ColorUtils.withAlpha(theme.getSurfaceDark(), 180));

		float rowH = 26.0f;
		float maxScroll = Math.max(0.0f, entries.size() * rowH - (listH - 8.0f));
		listScroll = MathHelper.clamp(listScroll, 0.0f, maxScroll);

		if (entries.isEmpty()) {
			FontRenderer2D.drawCentered(ctx, Lang.t("Нет скриншотов", "No screenshots"), listX + listW * 0.5f, listY + listH * 0.5f - 5.0f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM);
		} else {
			ctx.enableScissor(Math.round(listX), Math.round(listY + 2.0f), Math.round(listX + listW), Math.round(listY + listH - 2.0f));
			SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm");
			for (int i = 0; i < entries.size(); i++) {
				ShotEntry se = entries.get(i);
				float ry = listY + 4.0f + i * rowH - listScroll;
				if (ry + rowH < listY || ry > listY + listH) continue;

				boolean sel = i == selectedIndex;
				boolean hover = inRect(mouseX, mouseY, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f);
				Render2D.roundedRect(
					ctx, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f, 6.0f,
					sel ? ColorUtils.withAlpha(c1, 80) : ColorUtils.withAlpha(theme.getSurfaceCard(), hover ? 200 : 120)
				);
				if (sel) {
					Render2D.roundedOutline(ctx, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f, 6.0f, 1.0f, c1);
				}

				String shortName = se.name().length() > 21 ? se.name().substring(0, 19) + "…" : se.name();
				FontRenderer2D.drawScaled(ctx, shortName, listX + 10.0f, ry + 4.0f, theme.getTextPrimary(), 0.78f, FontRenderer2D.Weight.SEMIBOLD);
				String meta = fmt.format(new Date(se.modifiedMs())) + " • " + se.sizeKb() + " KB";
				FontRenderer2D.drawScaled(ctx, meta, listX + 10.0f, ry + 13.5f, theme.getTextMuted(), 0.68f, FontRenderer2D.Weight.MEDIUM);
			}
			ctx.disableScissor();
		}

		// Right preview pane
		float prevX = listX + listW + 10.0f;
		float prevY = listY;
		float prevW = winX + winW - 12.0f - prevX;
		float prevH = listH - 30.0f;
		Render2D.roundedRect(ctx, prevX, prevY, prevW, prevH, 9.0f, ColorUtils.rgba(10, 12, 20, 210));
		Render2D.roundedOutline(ctx, prevX, prevY, prevW, prevH, 9.0f, 0.8f, ColorUtils.withAlpha(theme.getBorder(), 130));

		if (hasTexture && selectedIndex >= 0 && selectedIndex < entries.size()) {
			float availW = prevW - 12.0f;
			float availH = prevH - 12.0f;
			float aspect = imgWidth / (float) imgHeight;
			float drawW = availW;
			float drawH = drawW / aspect;
			if (drawH > availH) {
				drawH = availH;
				drawW = drawH * aspect;
			}
			float dx = prevX + (prevW - drawW) * 0.5f;
			float dy = prevY + (prevH - drawH) * 0.5f;

			ctx.getMatrices().pushMatrix();
			ctx.getMatrices().translate(dx, dy);
			ctx.getMatrices().scale(drawW / imgWidth, drawH / imgHeight);
			ctx.drawTexture(RenderPipelines.GUI_TEXTURED, PREVIEW_TEX_ID, 0, 0, 0.0f, 0.0f, imgWidth, imgHeight, imgWidth, imgHeight, 0xFFFFFFFF);
			ctx.getMatrices().popMatrix();
		} else {
			FontRenderer2D.drawCentered(ctx, Lang.t("Выберите скриншот слева", "Select screenshot on the left"), prevX + prevW * 0.5f, prevY + prevH * 0.5f - 4.0f, theme.getTextMuted(), FontRenderer2D.Weight.MEDIUM);
		}

		// Action bar bottom right
		float barY = prevY + prevH + 6.0f;
		float btnW = 104.0f;
		boolean folderHover = inRect(mouseX, mouseY, prevX, barY, btnW, 22.0f);
		Render2D.roundedRectHorizontal(ctx, prevX, barY, btnW, 22.0f, 7.0f,
			folderHover ? ColorUtils.brighten(c1, 0.12f) : c1, c2);
		FontRenderer2D.drawCenteredScaled(ctx, Lang.t("Открыть папку", "Open Folder"), prevX + btnW * 0.5f, barY + 7.0f, 0xFFFFFFFF, 0.82f, FontRenderer2D.Weight.BOLD);

		float copyX = prevX + btnW + 8.0f;
		boolean copyHover = inRect(mouseX, mouseY, copyX, barY, 96.0f, 22.0f);
		Render2D.roundedRect(ctx, copyX, barY, 96.0f, 22.0f, 7.0f, ColorUtils.withAlpha(theme.getSurfaceCard(), copyHover ? 235 : 170));
		Render2D.roundedOutline(ctx, copyX, barY, 96.0f, 22.0f, 7.0f, 0.8f, ColorUtils.withAlpha(c1, 110));
		FontRenderer2D.drawCenteredScaled(ctx, Lang.t("Копировать путь", "Copy Path"), copyX + 48.0f, barY + 7.0f, theme.getTextPrimary(), 0.8f, FontRenderer2D.Weight.SEMIBOLD);

		float delX = prevX + prevW - 76.0f;
		boolean delHover = inRect(mouseX, mouseY, delX, barY, 76.0f, 22.0f);
		Render2D.roundedRect(ctx, delX, barY, 76.0f, 22.0f, 7.0f,
			ColorUtils.withAlpha(0xFFE11D48, delHover && selectedIndex >= 0 ? 190 : 95));
		FontRenderer2D.drawCenteredScaled(ctx, Lang.t("Удалить", "Delete"), delX + 38.0f, barY + 7.0f, 0xFFFFFFFF, 0.82f, FontRenderer2D.Weight.BOLD);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double hAmount, double vAmount) {
		listScroll -= (float) vAmount * 18.0f;
		return true;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return super.mouseClicked(click, doubled);
		double mx = click.x();
		double my = click.y();

		float winW = Math.min(540.0f, width - 36.0f);
		float winH = Math.min(340.0f, height - 32.0f);
		float winX = (width - winW) * 0.5f;
		float winY = (height - winH) * 0.5f;

		if (inRect(mx, my, winX + winW - 68.0f, winY + 11.0f, 56.0f, 18.0f)) {
			close();
			return true;
		}

		float listX = winX + 12.0f;
		float listY = winY + 38.0f;
		float listW = 164.0f;
		float listH = winH - 50.0f;
		float rowH = 26.0f;

		if (inRect(mx, my, listX, listY, listW, listH)) {
			for (int i = 0; i < entries.size(); i++) {
				float ry = listY + 4.0f + i * rowH - listScroll;
				if (inRect(mx, my, listX + 4.0f, ry, listW - 8.0f, rowH - 3.0f)) {
					selectIndex(i);
					return true;
				}
			}
		}

		float prevX = listX + listW + 10.0f;
		float prevW = winX + winW - 12.0f - prevX;
		float barY = listY + (listH - 30.0f) + 6.0f;

		if (inRect(mx, my, prevX, barY, 104.0f, 22.0f)) {
			try {
				Files.createDirectories(screenshotsDir);
				Util.getOperatingSystem().open(screenshotsDir);
			} catch (IOException ignored) {
			}
			return true;
		}

		float copyX = prevX + 112.0f;
		if (inRect(mx, my, copyX, barY, 96.0f, 22.0f) && selectedIndex >= 0 && selectedIndex < entries.size()) {
			MinecraftClient mc = MinecraftClient.getInstance();
			mc.keyboard.setClipboard(entries.get(selectedIndex).path().toAbsolutePath().toString());
			PupsVisuals.get().getNotificationManager().push(Lang.t("Галерея", "Gallery"), Lang.t("Путь скопирован в буфер", "Path copied to clipboard"), NotificationManager.Type.SUCCESS, 1800L);
			return true;
		}

		float delX = prevX + prevW - 76.0f;
		if (inRect(mx, my, delX, barY, 76.0f, 22.0f) && selectedIndex >= 0 && selectedIndex < entries.size()) {
			Path target = entries.get(selectedIndex).path();
			clearPreviewTexture();
			try {
				Files.deleteIfExists(target);
				PupsVisuals.get().getNotificationManager().push(Lang.t("Галерея", "Gallery"), Lang.t("Скриншот удалён", "Screenshot deleted"), NotificationManager.Type.INFO, 1800L);
			} catch (IOException ignored) {
			}
			refreshFiles();
			return true;
		}

		return super.mouseClicked(click, doubled);
	}

	@Override
	public boolean keyPressed(KeyInput input) {
		if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
			close();
			return true;
		}
		if (input.key() == GLFW.GLFW_KEY_DOWN && !entries.isEmpty()) {
			selectIndex(Math.min(entries.size() - 1, selectedIndex + 1));
			return true;
		}
		if (input.key() == GLFW.GLFW_KEY_UP && !entries.isEmpty()) {
			selectIndex(Math.max(0, selectedIndex - 1));
			return true;
		}
		return super.keyPressed(input);
	}

	private static boolean inRect(double mx, double my, float x, float y, float w, float h) {
		return mx >= x && mx <= x + w && my >= y && my <= y + h;
	}
}
