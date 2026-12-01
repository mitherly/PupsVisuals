package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class FirefliesModule extends Module {
	public final NumberSetting count = addSetting(new NumberSetting("Количество", "Максимум светлячков рядом с игроком", 24.0, 8.0, 48.0, 2.0));
	public final NumberSetting radius = addSetting(new NumberSetting("Радиус", "Дальность появления светлячков", 18.0, 10.0, 28.0, 2.0));
	public final BooleanSetting nightOnly = addSetting(new BooleanSetting("Только в сумерках/ночью", "Светятся с заката до рассвета", true));
	public final ModeSetting palette = addSetting(new ModeSetting("Палитра", "Оттенок свечения светлячков", "Meadow Lime", "Meadow Lime", "Warm Amber", "Theme Sync"));

	private static class Firefly {
		double x, y, z;
		double vx, vy, vz;
		float phase, speed, size;
		int color;
		long bornMs, lifeMs;
	}

	private final List<Firefly> list = new ArrayList<>();
	private long lastFrameNanos = System.nanoTime();

	public FirefliesModule() {
		super("Fireflies", "Живые мерцающие светлячки над травой, цветами и водой в сумерках", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) {
			list.clear();
			lastFrameNanos = System.nanoTime();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		long nowNanos = System.nanoTime();
		float dt = Math.min(0.05f, (nowNanos - lastFrameNanos) / 1_000_000_000.0f);
		lastFrameNanos = nowNanos;
		long now = System.currentTimeMillis();

		if (nightOnly.isEnabled()) {
			long tod = Math.floorMod(mc.world.getTimeOfDay(), 24000L);
			if (tod >= 500L && tod <= 11800L) {
				list.clear();
				return;
			}
		}

		if (mc.world.getRainGradient(1.0f) > 0.65f) {
			list.clear();
			return;
		}

		ThreadLocalRandom rng = ThreadLocalRandom.current();
		int cap = count.getInt();
		double rad = radius.getValue();

		for (int tries = 0; tries < 2 && list.size() < cap; tries++) {
			double angle = rng.nextDouble(0.0, Math.PI * 2.0);
			double dist = rng.nextDouble(2.5, rad);
			double sx = mc.player.getX() + Math.cos(angle) * dist;
			double sz = mc.player.getZ() + Math.sin(angle) * dist;
			double sy = mc.player.getY() + rng.nextDouble(-1.5, 4.5);

			BlockPos bp = BlockPos.ofFloored(sx, sy, sz);
			if (!mc.world.isAir(bp)) continue;
			BlockState below = mc.world.getBlockState(bp.down());
			BlockState below2 = mc.world.getBlockState(bp.down(2));
			if (below.isAir() && below2.isAir()) continue;
			if (!mc.world.isSkyVisible(bp)) continue;

			Firefly f = new Firefly();
			f.x = sx;
			f.y = sy;
			f.z = sz;
			f.vx = rng.nextDouble(-0.22, 0.22);
			f.vy = rng.nextDouble(0.03, 0.14);
			f.vz = rng.nextDouble(-0.22, 0.22);
			f.phase = rng.nextFloat() * 6.28f;
			f.speed = (float) rng.nextDouble(2.4, 4.8);
			f.size = (float) rng.nextDouble(0.065, 0.115);
			f.color = resolveColor(rng.nextBoolean());
			f.bornMs = now;
			f.lifeMs = rng.nextLong(3800L, 6500L);
			list.add(f);
		}

		for (int i = list.size() - 1; i >= 0; i--) {
			Firefly f = list.get(i);
			long age = now - f.bornMs;
			if (age >= f.lifeMs) {
				list.remove(i);
				continue;
			}
			double ageSec = age * 0.001;
			f.x += (f.vx + Math.sin(ageSec * 1.4 + f.phase) * 0.16) * dt;
			f.y += (f.vy * 0.4 + Math.cos(ageSec * 2.1 + f.phase) * 0.11) * dt;
			f.z += (f.vz + Math.cos(ageSec * 1.3 + f.phase) * 0.16) * dt;

			float lifeFade = (float) Math.sin((age / (double) f.lifeMs) * Math.PI);
			float blink = 0.25f + 0.75f * (float) Math.pow(0.5 + 0.5 * Math.sin(ageSec * f.speed + f.phase), 2.0);
			float alpha = MathHelper.clamp(lifeFade * blink, 0.0f, 1.0f);
			if (alpha <= 0.03f) continue;

			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				f.x, f.y, f.z,
				f.size * (0.9f + blink * 0.35f),
				0.0f,
				ColorUtils.withAlpha(ColorUtils.brighten(f.color, 0.65f), Math.round(235 * alpha)),
				ColorUtils.withAlpha(f.color, 0),
				false
			);
			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				f.x, f.y, f.z,
				f.size * 2.1f,
				0.785f,
				ColorUtils.withAlpha(f.color, Math.round(85 * alpha)),
				ColorUtils.withAlpha(f.color, 0),
				false
			);
		}
	}

	private int resolveColor(boolean alt) {
		return switch (palette.getValue()) {
			case "Warm Amber" -> alt ? 0xFFFDE047 : 0xFFFB923C;
			case "Theme Sync" -> PupsVisuals.get().getThemeManager().getAccent(alt ? 0 : 12);
			default -> alt ? 0xFFBEF264 : 0xFFFACC15;
		};
	}
}
