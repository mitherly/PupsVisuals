package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.biome.Biome;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class WindStreamsModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting(
		"Стиль ветра", "Адаптивные лепестки, пылинки или пурга",
		"Auto Biome", "Auto Biome", "Sakura Petals", "Snow Flurry", "Desert Sand", "Wind Motes"
	));
	public final NumberSetting count = addSetting(new NumberSetting("Плотность", "Количество потоков и частиц ветра", 28.0, 10.0, 56.0, 2.0));
	public final NumberSetting speed = addSetting(new NumberSetting("Скорость", "Сила порывов ветра", 1.0, 0.4, 2.2, 0.1));

	private static class Mote {
		double x, y, z;
		double vx, vy, vz;
		float spin, size;
		boolean petal;
		int color;
		long bornMs, lifeMs;
	}

	private final List<Mote> motes = new ArrayList<>();
	private long lastFrameNanos = System.nanoTime();

	public WindStreamsModule() {
		super("WindStreams", "Плавные биомные потоки ветра: лепестки сакуры, позёмка, песчинки и воздух", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) {
			motes.clear();
			lastFrameNanos = System.nanoTime();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		long nowNanos = System.nanoTime();
		float dt = Math.min(0.05f, (nowNanos - lastFrameNanos) / 1_000_000_000.0f);
		lastFrameNanos = nowNanos;
		long now = System.currentTimeMillis();

		BlockPos playerPos = mc.player.getBlockPos();
		boolean sheltered = !mc.world.isSkyVisible(playerPos.up());
		if (sheltered) {
			motes.clear();
			return;
		}

		String resolved = resolveEffectiveStyle(mc, playerPos);
		float windAngle = (float) (Math.sin((now % 180000L) * 0.00015) * 0.65 + 0.85);
		double wx = Math.cos(windAngle);
		double wz = Math.sin(windAngle);

		ThreadLocalRandom rng = ThreadLocalRandom.current();
		int cap = count.getInt();
		float spd = speed.getFloat();

		for (int k = 0; k < 2 && motes.size() < cap; k++) {
			double spreadAngle = windAngle + Math.PI + rng.nextDouble(-1.1, 1.1);
			double dist = rng.nextDouble(4.0, 20.0);
			Mote m = new Mote();
			m.x = mc.player.getX() + Math.cos(spreadAngle) * dist;
			m.y = mc.player.getY() + rng.nextDouble(-0.5, 6.5);
			m.z = mc.player.getZ() + Math.sin(spreadAngle) * dist;
			BlockPos bp = BlockPos.ofFloored(m.x, m.y, m.z);
			if (!mc.world.isAir(bp)) continue;

			double baseVel = rng.nextDouble(1.8, 3.6) * spd;
			m.vx = wx * baseVel + rng.nextDouble(-0.35, 0.35);
			m.vz = wz * baseVel + rng.nextDouble(-0.35, 0.35);
			m.vy = "Snow Flurry".equals(resolved) ? -rng.nextDouble(0.35, 0.9) : rng.nextDouble(-0.22, 0.25);
			m.spin = rng.nextFloat() * 6.28f;
			m.petal = "Sakura Petals".equals(resolved);
			m.size = m.petal ? (float) rng.nextDouble(0.08, 0.14) : (float) rng.nextDouble(0.05, 0.10);
			m.color = resolveColor(resolved, rng.nextBoolean());
			m.bornMs = now;
			m.lifeMs = rng.nextLong(2200L, 4200L);
			motes.add(m);
		}

		VertexConsumer lineVc = consumers.getBuffer(RenderLayers.lines());
		Matrix4f mat = matrices.peek().getPositionMatrix();

		for (int i = motes.size() - 1; i >= 0; i--) {
			Mote m = motes.get(i);
			long age = now - m.bornMs;
			if (age >= m.lifeMs) {
				motes.remove(i);
				continue;
			}
			double ageSec = age * 0.001;
			double prevX = m.x;
			double prevY = m.y;
			double prevZ = m.z;

			m.x += m.vx * dt;
			m.y += (m.vy + Math.sin(ageSec * 2.8 + m.spin) * 0.22) * dt;
			m.z += m.vz * dt;
			m.spin += dt * 2.2f;

			float alpha = (float) Math.sin((age / (double) m.lifeMs) * Math.PI);
			int a = Math.round(165 * alpha);
			if (a <= 4) continue;

			if (m.petal) {
				Render3D.drawBillboardPetal(
					matrices, consumers, camPos, camRot,
					m.x, m.y, m.z, m.size, m.spin,
					ColorUtils.withAlpha(ColorUtils.brighten(m.color, 0.3f), a),
					ColorUtils.withAlpha(m.color, Math.round(a * 0.45f))
				);
			} else {
				Render3D.drawBillboardDiamond(
					matrices, consumers, camPos, camRot,
					m.x, m.y, m.z, m.size, m.spin,
					ColorUtils.withAlpha(m.color, a),
					ColorUtils.withAlpha(m.color, 0),
					false
				);
				if ("Wind Motes".equals(resolved) || "Snow Flurry".equals(resolved)) {
					double tail = 0.28 * spd;
					Render3D.line(
						lineVc, mat,
						(float) (prevX - m.vx * 0.09 * tail - camPos.x),
						(float) (prevY - m.vy * 0.09 * tail - camPos.y),
						(float) (prevZ - m.vz * 0.09 * tail - camPos.z),
						(float) (m.x - camPos.x), (float) (m.y - camPos.y), (float) (m.z - camPos.z),
						ColorUtils.withAlpha(m.color, Math.round(85 * alpha)),
						1.2f
					);
				}
			}
		}
	}

	private String resolveEffectiveStyle(MinecraftClient mc, BlockPos pos) {
		if (!style.is("Auto Biome")) return style.getValue();
		AmbienceModule amb = PupsVisuals.get().getModuleManager().get(AmbienceModule.class);
		if (amb != null && amb.isEnabled()) {
			if (amb.weather.is("Snow")) return "Snow Flurry";
			if (amb.skyPreset.is("Sakura Dawn")) return "Sakura Petals";
		}
		var biomeEntry = mc.world.getBiome(pos);
		var keyOpt = biomeEntry.getKey();
		if (keyOpt.isPresent()) {
			String id = keyOpt.get().getValue().getPath();
			if (id.contains("cherry")) return "Sakura Petals";
			if (id.contains("desert") || id.contains("badlands")) return "Desert Sand";
		}
		if (biomeEntry.value().getPrecipitation(pos, mc.world.getSeaLevel()) == Biome.Precipitation.SNOW) {
			return "Snow Flurry";
		}
		return "Wind Motes";
	}

	private static int resolveColor(String st, boolean alt) {
		return switch (st) {
			case "Sakura Petals" -> alt ? 0xFFF9A8D4 : 0xFFF472B6;
			case "Snow Flurry" -> alt ? 0xFFF1F7FF : 0xFFCFE6FF;
			case "Desert Sand" -> alt ? 0xFFFCD34D : 0xFFD97706;
			default -> ColorUtils.lerp(0xFFE0ECFF, PupsVisuals.get().getThemeManager().getAccent(alt ? 0 : 12), 0.35f);
		};
	}
}
