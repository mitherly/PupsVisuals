package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.anim.Easing;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class BlockPopModule extends Module {
	public final BooleanSetting popPlace = addSetting(new BooleanSetting("Анимация постановки", "Плавное появление поставленного блока", true));
	public final BooleanSetting breakDust = addSetting(new BooleanSetting("Пыль при поломке", "Облачко осколков в цвет сломанного блока", true));
	public final NumberSetting durationMs = addSetting(new NumberSetting("Длительность (мс)", "Время анимации появления", 230.0, 120.0, 450.0, 15.0));

	private static class PopFx {
		final double x, y, z;
		final long startMs;

		PopFx(BlockPos pos) {
			this.x = pos.getX();
			this.y = pos.getY();
			this.z = pos.getZ();
			this.startMs = System.currentTimeMillis();
		}
	}

	private static class DustMote {
		double x, y, z;
		double vx, vy, vz;
		final int color;
		final float size;
		final long startMs, lifeMs;

		DustMote(double x, double y, double z, int color) {
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			this.x = x + rng.nextDouble(-0.35, 0.35);
			this.y = y + rng.nextDouble(-0.35, 0.35);
			this.z = z + rng.nextDouble(-0.35, 0.35);
			this.vx = rng.nextDouble(-1.4, 1.4);
			this.vy = rng.nextDouble(0.5, 2.2);
			this.vz = rng.nextDouble(-1.4, 1.4);
			this.color = color;
			this.size = (float) rng.nextDouble(0.05, 0.11);
			this.startMs = System.currentTimeMillis();
			this.lifeMs = rng.nextLong(380L, 620L);
		}
	}

	private final List<PopFx> pops = new ArrayList<>(24);
	private final List<DustMote> dust = new ArrayList<>(64);
	private long lastNanos = System.nanoTime();

	public BlockPopModule() {
		super("BlockPop", "Плавная анимация постановки блоков и цветная пыль при разрушении", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		pops.clear();
		dust.clear();
	}

	public void onBlockPlaced(BlockPos pos) {
		if (!isEnabled() || !popPlace.isEnabled() || pos == null) return;
		if (pops.size() > 36) pops.remove(0);
		pops.add(new PopFx(pos));
	}

	public void onBlockBroken(BlockPos pos, BlockState oldState) {
		if (!isEnabled() || !breakDust.isEnabled() || pos == null || oldState == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;
		int mapCol = oldState.getMapColor(mc.world, pos).color;
		int rgb = mapCol != 0 ? (0xFF000000 | mapCol) : 0xFFCBD5E1;
		for (int i = 0; i < 11; i++) {
			if (dust.size() > 120) dust.remove(0);
			dust.add(new DustMote(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, rgb));
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || (pops.isEmpty() && dust.isEmpty())) {
			lastNanos = System.nanoTime();
			return;
		}
		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastNanos) / 1_000_000_000.0, 0.05);
		lastNanos = nowNanos;
		long now = System.currentTimeMillis();

		PupsVisuals app = PupsVisuals.get();
		ThemeManager tm = app != null ? app.getThemeManager() : null;
		int accent = tm != null ? tm.getPrimary() : 0xFF38BDF8;
		long dur = durationMs.getInt();

		for (int i = pops.size() - 1; i >= 0; i--) {
			PopFx fx = pops.get(i);
			long age = now - fx.startMs;
			if (age >= dur) {
				pops.remove(i);
				continue;
			}
			double p = age / (double) dur;
			float eased = (float) Easing.EASE_OUT_BACK.apply(p);
			float half = Math.min(0.56f, 0.24f + 0.268f * eased);
			float alpha = (float) (1.0 - p);

			double cx = fx.x + 0.5;
			double cy = fx.y + 0.5;
			double cz = fx.z + 0.5;
			Box box = new Box(cx - half, cy - half, cz - half, cx + half, cy + half, cz + half);
			Render3D.drawFilledBox(matrices, consumers, camPos, box, ColorUtils.withAlpha(accent, Math.round(62 * alpha)), false);
			Render3D.drawBoxOutline(matrices, consumers, camPos, box, ColorUtils.withAlpha(accent, Math.round(185 * alpha)), 1.6f);
		}

		for (int i = dust.size() - 1; i >= 0; i--) {
			DustMote m = dust.get(i);
			long age = now - m.startMs;
			if (age >= m.lifeMs) {
				dust.remove(i);
				continue;
			}
			m.vy -= 5.8 * dt;
			m.x += m.vx * dt;
			m.y += m.vy * dt;
			m.z += m.vz * dt;
			float alpha = 1.0f - (age / (float) m.lifeMs);
			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				m.x, m.y, m.z,
				m.size * (0.4f + 0.6f * alpha),
				age * 0.004f,
				ColorUtils.withAlpha(m.color, Math.round(230 * alpha)),
				ColorUtils.withAlpha(m.color, Math.round(35 * alpha))
			);
		}
	}
}
