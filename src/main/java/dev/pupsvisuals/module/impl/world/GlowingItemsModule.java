package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.item.Item;

public class GlowingItemsModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting("Стиль", "Способ подсветки лута", "Aura Ring", "Aura + Box", "Aura Ring", "Outline Box"));
	public final ModeSetting colorMode = addSetting(new ModeSetting("Цвет", "Принцип окраски лута", "By Rarity", "By Rarity", "Theme", "Custom"));
	public final ColorSetting customColor = addSetting(new ColorSetting("Свой цвет", "Цвет подсветки предметов", 0xFF38BDF8));
	public final BooleanSetting onlyValuable = addSetting(new BooleanSetting("Только ценные", "Скрывать булыжник, землю и мусор", false));
	public final BooleanSetting showLabels = addSetting(new BooleanSetting("Подпись лута", "Название и количество рядом с лутом", false));
	public final NumberSetting range = addSetting(new NumberSetting("Дальность", "Дистанция поиска предметов", 28.0, 8.0, 64.0, 4.0, "м"));
	public final NumberSetting auraSize = addSetting(new NumberSetting("Размер ауры", "Радиус кольца на земле", 0.40, 0.20, 0.85, 0.03));

	private final Map<Item, String> pathCache = new IdentityHashMap<>();
	private final Map<Item, Boolean> valuableCache = new IdentityHashMap<>();

	public GlowingItemsModule() {
		super("GlowingItems", "Подсветка выброшенных предметов с фильтром по ценности", Category.WORLD, true);
		customColor.visibleWhen(() -> colorMode.is("Custom"));
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot, float tickDelta) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		float maxDist = range.getFloat();
		double maxDistSq = maxDist * maxDist;
		float rad = auraSize.getFloat();
		boolean drawAura = style.is("Aura + Box") || style.is("Aura Ring");
		boolean drawBox = style.is("Aura + Box") || style.is("Outline Box");
		boolean wallhack = false;
		double time = (System.currentTimeMillis() % 10000L) * 0.004;

		ThemeManager theme = PupsVisuals.get().getThemeManager();

		for (Entity e : mc.world.getEntities()) {
			if (!(e instanceof ItemEntity item) || !e.isAlive()) continue;
			if (e.squaredDistanceTo(mc.player) > maxDistSq) continue;

			ItemStack stack = item.getStack();
			if (stack.isEmpty()) continue;

			Item rawItem = stack.getItem();
			String itemPath = pathCache.computeIfAbsent(rawItem, k -> Registries.ITEM.getId(k).getPath().toLowerCase(Locale.ROOT));
			boolean valuable = valuableCache.computeIfAbsent(rawItem, k -> isValuable(stack, itemPath));
			if (onlyValuable.isEnabled() && !valuable) continue;

			int col;
			if (colorMode.is("Custom")) {
				col = customColor.getEffectiveColor();
			} else if (colorMode.is("Theme")) {
				col = valuable ? theme.getSecondary() : theme.getAccent(item.getId());
			} else {
				col = resolveItemColor(stack, itemPath, theme, item.getId());
			}

			Vec3d lerped = item.getLerpedPos(tickDelta);
			float pulse = (float) (0.78 + 0.22 * Math.sin(time + item.getId() * 0.7));

			if (drawAura) {
				float curR = rad * (0.92f + 0.12f * pulse);
				Render3D.drawHorizontalGlowRing(
					matrices, consumers, camPos,
					lerped.x, lerped.y + 0.03, lerped.z,
					Math.max(0.05f, curR * 0.35f), curR,
					ColorUtils.withAlpha(col, 0),
					ColorUtils.withAlpha(col, Math.round(185 * pulse)),
					24, wallhack
				);
			}

			if (drawBox) {
				Box box = new Box(
					lerped.x - 0.17, lerped.y + 0.02, lerped.z - 0.17,
					lerped.x + 0.17, lerped.y + 0.36, lerped.z + 0.17
				);
				Render3D.drawFilledBox(matrices, consumers, camPos, box, ColorUtils.withAlpha(col, 42), wallhack);
				Render3D.drawBoxOutline(matrices, consumers, camPos, box, ColorUtils.withAlpha(col, 225), 1.4f);
			}

			if (showLabels.isEnabled() && mc.textRenderer != null) {
				double d = lerped.distanceTo(camPos);
				if (d <= 18.0) {
					String text = stack.getName().getString() + (stack.getCount() > 1 ? " x" + stack.getCount() : "");
					if (text.length() > 24) text = text.substring(0, 23) + "…";
					float s = (float) Math.max(0.015, d * 0.0020);
					Text styled = FontRenderer2D.styled(text, FontRenderer2D.Weight.SEMIBOLD);
					TextRenderer tr = mc.textRenderer;
					int tw = tr.getWidth(styled);

					Render3D.drawBillboardRect(
						matrices, consumers, camPos, camRot,
						lerped.x, lerped.y + 0.56 + 5.5f * s, lerped.z,
						(tw + 8.0f) * 0.5f * s, 5.5f * s,
						ColorUtils.withAlpha(theme.getSurfaceDark(), 185),
						ColorUtils.withAlpha(theme.getSurfaceCard(), 195)
					);

					matrices.push();
					matrices.translate(lerped.x - camPos.x, lerped.y + 0.56 - camPos.y, lerped.z - camPos.z);
					matrices.multiply(camRot);
					matrices.scale(s, -s, s);
					Matrix4f mat = matrices.peek().getPositionMatrix();
					tr.draw(styled, -tw * 0.5f, -9.0f, ColorUtils.withAlpha(col, 255), false, mat, consumers, TextRenderer.TextLayerType.NORMAL, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
					matrices.pop();
				}
			}
		}
	}

	private static boolean isValuable(ItemStack stack, String path) {
		if (stack.getRarity() != Rarity.COMMON || !stack.getEnchantments().isEmpty()) return true;
		return path.contains("netherite") || path.contains("diamond") || path.contains("emerald")
			|| path.contains("gold") || path.contains("totem") || path.contains("elytra")
			|| path.contains("ender_pearl") || path.contains("ender_eye") || path.contains("beacon")
			|| path.contains("nether_star") || path.contains("shulker") || path.contains("trident")
			|| path.contains("mace") || path.contains("sword") || path.contains("apple")
			|| path.contains("potion") || path.contains("ancient_debris");
	}

	private static int resolveItemColor(ItemStack stack, String path, ThemeManager theme, int id) {
		if (path.contains("netherite") || path.contains("ancient_debris")) return 0xFFC084FC;
		if (path.contains("diamond")) return 0xFF22D3EE;
		if (path.contains("totem") || path.contains("enchanted_golden_apple")) return 0xFFFACC15;
		if (path.contains("emerald")) return 0xFF22C55E;
		if (path.contains("gold") || path.contains("golden")) return 0xFFF59E0B;
		if (path.contains("ender_pearl") || path.contains("ender_eye")) return 0xFF10B981;
		if (path.contains("elytra") || stack.getRarity() == Rarity.EPIC) return 0xFFE879F9;
		if (stack.getRarity() == Rarity.RARE) return 0xFF38BDF8;
		if (stack.getRarity() == Rarity.UNCOMMON || !stack.getEnchantments().isEmpty()) return 0xFFFACC15;
		return theme.getAccent(id);
	}
}
