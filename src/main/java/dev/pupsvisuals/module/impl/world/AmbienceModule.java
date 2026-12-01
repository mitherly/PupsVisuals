package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ColorSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeavesBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class AmbienceModule extends Module {
	public final ModeSetting timePreset = addSetting(new ModeSetting("Время суток", "Фиксация времени на клиенте", "Night", "Night", "Sunset", "Noon", "Sunrise", "Custom"));
	public final NumberSetting customTime = addSetting(new NumberSetting("Тик времени", "Ручной выбор времени суток", 18000.0, 0.0, 24000.0, 250.0));
	public final ModeSetting weather = addSetting(new ModeSetting("Погода", "Погода и осадки на клиенте", "Clear", "Vanilla", "Clear", "Rain", "Thunder", "Snow"));
	public final BooleanSetting winterGround = addSetting(new BooleanSetting("Снежный покров", "Мягкий слой снега и инея на открытых блоках", true));
	public final NumberSetting snowRadius = addSetting(new NumberSetting("Радиус снега", "Дальность снежного покрова вокруг игрока", 18.0, 10.0, 28.0, 2.0));
	public final ModeSetting skyPreset = addSetting(new ModeSetting("Атмосфера неба", "Готовая цветовая схема неба и горизонта", "Theme Sync", "Theme Sync", "Neon Night", "Cyber Sunset", "Sakura Dawn", "Obsidian Deep", "Custom", "Vanilla"));
	public final ColorSetting skyColor = addSetting(new ColorSetting("Цвет неба", "Свой верхний цвет неба", 0xFF281854));
	public final ColorSetting horizonColor = addSetting(new ColorSetting("Цвет горизонта", "Свой цвет заката и горизонта", 0xFF5B21B6));
	public final BooleanSetting syncFogWithSky = addSetting(new BooleanSetting("Слияние с туманом", "Убирает резкий шов между небом и туманом", true));
	public final BooleanSetting boostStars = addSetting(new BooleanSetting("Яркие звёзды", "Усиливает видимость звёздного неба", true));
	public final BooleanSetting auroraSky = addSetting(new BooleanSetting("Северное сияние", "Высокая небесная аврора (не задевает блоки)", true));
	public final BooleanSetting shootingStars = addSetting(new BooleanSetting("Падающие звёзды", "Красивые метеоры высоко в ночном небе", true));
	public final NumberSetting sunScale = addSetting(new NumberSetting("Размер солнца", "Масштаб солнца на небе", 1.0, 0.4, 3.0, 0.1));
	public final NumberSetting moonScale = addSetting(new NumberSetting("Размер луны", "Масштаб луны на небе", 1.0, 0.4, 3.0, 0.1));
	public final BooleanSetting celestialTint = addSetting(new BooleanSetting("Оттенок светил", "Мягко подкрашивает солнце и луну под тему неба", false));

	private static final float[] STAR_AZIMUTH = new float[36];
	private static final float[] STAR_ELEV = new float[36];

	static {
		for (int i = 0; i < STAR_AZIMUTH.length; i++) {
			STAR_AZIMUTH[i] = (float) ((i * 2.399963) % (Math.PI * 2.0));
			STAR_ELEV[i] = 56.0f + ((i * 17) % 44);
		}
	}

	private static class Meteor {
		double x, y, z;
		double vx, vy, vz;
		int color;
		long bornMs, lifeMs;
	}

	private final List<Meteor> meteors = new ArrayList<>();
	private long nextMeteorAtMs = 0L;

	private record SnowCap(int x, int y, int z, boolean leaves) {}
	private final List<SnowCap> cachedSnowCaps = new ArrayList<>();
	private long lastSnowScanMs = 0L;
	private BlockPos lastSnowScanOrigin = null;

	public AmbienceModule() {
		super("Ambience", "Время суток, атмосфера неба, снегопад со снежным покровом и северное сияние", Category.WORLD, false);
		customTime.visibleWhen(() -> timePreset.is("Custom"));
		winterGround.visibleWhen(() -> weather.is("Snow"));
		snowRadius.visibleWhen(() -> weather.is("Snow") && winterGround.isEnabled());
		skyColor.visibleWhen(() -> skyPreset.is("Custom"));
		horizonColor.visibleWhen(() -> skyPreset.is("Custom"));
	}

	public long getTargetTimeOfDay() {
		return switch (timePreset.getValue()) {
			case "Sunrise" -> 23000L;
			case "Noon" -> 6000L;
			case "Sunset" -> 12650L;
			case "Night" -> 18000L;
			default -> Math.round(customTime.getValue());
		};
	}

	public int resolveTopSkyColor() {
		ThemeManager tm = PupsVisuals.get().getThemeManager();
		return switch (skyPreset.getValue()) {
			case "Neon Night" -> 0xFF0A0F28;
			case "Cyber Sunset" -> 0xFF2E1248;
			case "Sakura Dawn" -> 0xFF3E1E4A;
			case "Obsidian Deep" -> 0xFF060812;
			case "Custom" -> skyColor.getEffectiveColor();
			case "Theme Sync" -> ColorUtils.lerp(0xFF070B19, tm.getPrimary(), 0.28f);
			default -> 0xFF0D1426;
		};
	}

	public int resolveHorizonColor() {
		ThemeManager tm = PupsVisuals.get().getThemeManager();
		return switch (skyPreset.getValue()) {
			case "Neon Night" -> 0xFF1D245A;
			case "Cyber Sunset" -> 0xFF9333EA;
			case "Sakura Dawn" -> 0xFFF472B6;
			case "Obsidian Deep" -> 0xFF14182E;
			case "Custom" -> horizonColor.getEffectiveColor();
			case "Theme Sync" -> ColorUtils.lerp(resolveTopSkyColor(), tm.getSecondary(), 0.36f);
			default -> 0xFF1B2748;
		};
	}

	public void renderSkyAurora(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) return;

		double time = (System.currentTimeMillis() % 120000L) * 0.001;
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getPrimary();
		int c2 = theme.getSecondary();

		if (auroraSky.isEnabled()) {
			VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
			Matrix4f mat = matrices.peek().getPositionMatrix();

			// High-altitude celestial aurora ribbons drawn above horizon fade
			for (int ribbon = 0; ribbon < 2; ribbon++) {
				double radius = 148.0 + ribbon * 22.0;
				double baseY = 92.0 + ribbon * 14.0;
				int segs = 28;
				for (int i = 0; i < segs; i++) {
					double a0 = -1.1 + (i / (double) segs) * 2.8 + ribbon * 0.55;
					double a1 = -1.1 + ((i + 1) / (double) segs) * 2.8 + ribbon * 0.55;

					float wave0 = (float) Math.sin(a0 * 3.6 + time * 0.55 + ribbon * 1.9) * 7.5f;
					float wave1 = (float) Math.sin(a1 * 3.6 + time * 0.55 + ribbon * 1.9) * 7.5f;

					float x0 = (float) (Math.cos(a0) * radius);
					float z0 = (float) (Math.sin(a0) * radius);
					float x1 = (float) (Math.cos(a1) * radius);
					float z1 = (float) (Math.sin(a1) * radius);

					float y0 = (float) baseY + wave0;
					float y1 = (float) baseY + wave1;

					float edgeFade = (float) Math.pow(Math.sin((i + 0.5) / segs * Math.PI), 0.75);
					int colBot = ColorUtils.withAlpha(ColorUtils.lerp(c1, c2, (float) (0.5 + 0.5 * Math.sin(a0 * 2.0 + time))), Math.round(78 * edgeFade));
					int colTop = ColorUtils.withAlpha(colBot, 0);

					vc.vertex(mat, x0, y0, z0).color(colBot);
					vc.vertex(mat, x1, y1, z1).color(colBot);
					vc.vertex(mat, x1, y1 + 28.0f, z1).color(colTop);
					vc.vertex(mat, x0, y0 + 28.0f, z0).color(colTop);
				}
			}

			// High sky constellation sparkles
			for (int i = 0; i < STAR_AZIMUTH.length; i++) {
				double sx = camPos.x + Math.cos(STAR_AZIMUTH[i]) * 142.0;
				double sz = camPos.z + Math.sin(STAR_AZIMUTH[i]) * 142.0;
				double sy = camPos.y + STAR_ELEV[i];
				float twinkle = (float) (0.40 + 0.60 * Math.sin(time * 2.0 + i * 1.15));
				int starCol = ColorUtils.lerp(0xFFFFFFFF, i % 2 == 0 ? c1 : c2, 0.32f);
				Render3D.drawBillboardStar(
					matrices, consumers, camPos, camRot,
					sx, sy, sz,
					0.55f + 0.35f * twinkle, (float) (time * 0.25 + i),
					ColorUtils.withAlpha(starCol, Math.round(210 * twinkle)),
					ColorUtils.withAlpha(starCol, 0)
				);
			}
		}

		if (shootingStars.isEnabled()) {
			long now = System.currentTimeMillis();
			if (now >= nextMeteorAtMs && meteors.size() < 4) {
				ThreadLocalRandom rng = ThreadLocalRandom.current();
				nextMeteorAtMs = now + rng.nextLong(1600L, 4200L);
				double angle = rng.nextDouble(0, Math.PI * 2.0);
				double r = rng.nextDouble(115.0, 155.0);
				Meteor m = new Meteor();
				m.x = camPos.x + Math.cos(angle) * r;
				m.y = camPos.y + rng.nextDouble(78.0, 118.0);
				m.z = camPos.z + Math.sin(angle) * r;
				double dir = angle + Math.PI * 0.5 + rng.nextDouble(-0.4, 0.4);
				double spd = rng.nextDouble(34.0, 56.0);
				m.vx = Math.cos(dir) * spd;
				m.vy = -rng.nextDouble(14.0, 26.0);
				m.vz = Math.sin(dir) * spd;
				m.color = ColorUtils.lerp(0xFFFFFFFF, rng.nextBoolean() ? c1 : c2, 0.45f);
				m.bornMs = now;
				m.lifeMs = rng.nextLong(950L, 1450L);
				meteors.add(m);
			}

			VertexConsumer lineVc = consumers.getBuffer(net.minecraft.client.render.RenderLayers.lines());
			Matrix4f mat = matrices.peek().getPositionMatrix();
			for (int i = meteors.size() - 1; i >= 0; i--) {
				Meteor m = meteors.get(i);
				long age = now - m.bornMs;
				if (age >= m.lifeMs) {
					meteors.remove(i);
					continue;
				}
				float t = age / (float) m.lifeMs;
				float alpha = (float) Math.sin(t * Math.PI);
				double px = m.x + m.vx * (age * 0.001);
				double py = m.y + m.vy * (age * 0.001);
				double pz = m.z + m.vz * (age * 0.001);

				double tailAge = Math.max(0.0, age * 0.001 - 0.18);
				double tx = m.x + m.vx * tailAge;
				double ty = m.y + m.vy * tailAge;
				double tz = m.z + m.vz * tailAge;

				Render3D.line(
					lineVc, mat,
					(float) (tx - camPos.x), (float) (ty - camPos.y), (float) (tz - camPos.z),
					(float) (px - camPos.x), (float) (py - camPos.y), (float) (pz - camPos.z),
					ColorUtils.withAlpha(m.color, Math.round(220 * alpha)),
					2.2f
				);
				Render3D.drawBillboardStar(
					matrices, consumers, camPos, camRot,
					px, py, pz, 0.85f * alpha, t * 2.0f,
					ColorUtils.withAlpha(0xFFFFFFFF, Math.round(240 * alpha)),
					ColorUtils.withAlpha(m.color, 0)
				);
			}
		}

		if (weather.is("Snow") && winterGround.isEnabled()) {
			renderWinterGround(matrices, consumers, camPos);
		} else if (!cachedSnowCaps.isEmpty()) {
			cachedSnowCaps.clear();
		}
	}

	private void renderWinterGround(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		BlockPos playerBlock = mc.player.getBlockPos();
		long now = System.currentTimeMillis();
		int rad = Math.max(8, snowRadius.getInt());

		if (lastSnowScanOrigin == null
			|| now - lastSnowScanMs > 180L
			|| playerBlock.getSquaredDistance(lastSnowScanOrigin) > 3.5) {
			lastSnowScanMs = now;
			lastSnowScanOrigin = playerBlock;
			cachedSnowCaps.clear();

			int minY = Math.max(mc.world.getBottomY(), playerBlock.getY() - 10);
			int maxY = Math.min(mc.world.getTopYInclusive(), playerBlock.getY() + 14);
			BlockPos.Mutable scan = new BlockPos.Mutable();
			BlockPos.Mutable up = new BlockPos.Mutable();

			for (int dx = -rad; dx <= rad; dx++) {
				for (int dz = -rad; dz <= rad; dz++) {
					if (dx * dx + dz * dz > rad * rad) continue;
					int bx = playerBlock.getX() + dx;
					int bz = playerBlock.getZ() + dz;
					for (int y = maxY; y >= minY; y--) {
						scan.set(bx, y, bz);
						BlockState st = mc.world.getBlockState(scan);
						if (st.isAir() || !st.getFluidState().isEmpty()) continue;

						boolean leaves = st.getBlock() instanceof LeavesBlock;
						if (!leaves && !st.isSideSolidFullSquare(mc.world, scan, Direction.UP)) {
							continue;
						}
						if (st.isOf(Blocks.SNOW) || st.isOf(Blocks.SNOW_BLOCK) || st.isOf(Blocks.ICE) || st.isOf(Blocks.PACKED_ICE)) {
							break;
						}

						up.set(bx, y + 1, bz);
						BlockState above = mc.world.getBlockState(up);
						boolean openTop = above.isAir() || above.isReplaceable();
						if (openTop && above.getFluidState().isEmpty() && !above.isOf(Blocks.SNOW) && mc.world.isSkyVisible(up)) {
							cachedSnowCaps.add(new SnowCap(bx, y, bz, leaves));
						}
						break;
					}
				}
			}
		}

		if (cachedSnowCaps.isEmpty()) return;

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		float maxR = Math.max(6.0f, rad);

		for (SnowCap cap : cachedSnowCaps) {
			float rx = (float) (cap.x - camPos.x);
			float rz = (float) (cap.z - camPos.z);
			float distSq = rx * rx + rz * rz;
			float fade = MathHelper.clamp(1.0f - (float) Math.sqrt(distSq) / maxR, 0.0f, 1.0f);
			if (fade <= 0.04f) continue;

			float yTop = (float) (cap.y + 1.012 - camPos.y);
			int a = Math.round((cap.leaves ? 135 : 195) * fade);
			int col = cap.leaves ? ColorUtils.rgba(222, 240, 255, a) : ColorUtils.rgba(242, 247, 255, a);

			vc.vertex(mat, rx, yTop, rz).color(col);
			vc.vertex(mat, rx, yTop, rz + 1.0f).color(col);
			vc.vertex(mat, rx + 1.0f, yTop, rz + 1.0f).color(col);
			vc.vertex(mat, rx + 1.0f, yTop, rz).color(col);
		}
	}
}
