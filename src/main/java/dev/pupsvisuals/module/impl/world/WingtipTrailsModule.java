package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class WingtipTrailsModule extends Module {
	public final BooleanSetting wingTrails = addSetting(new BooleanSetting("Шлейф элитр", "Воздушный след от кончиков крыльев при полёте", true));
	public final BooleanSetting rainDrops = addSetting(new BooleanSetting("Капли на экране", "Небольшие капли дождя на линзе при взгляде вверх", true));
	public final NumberSetting trailLength = addSetting(new NumberSetting("Длина шлейфа", "Число сегментов следа", 28.0, 12.0, 60.0, 2.0));
	public final NumberSetting rainIntensity = addSetting(new NumberSetting("Интенсивность капель", "Количество капель во время дождя", 1.0, 0.3, 2.0, 0.1));

	private record WingSample(Vec3d left, Vec3d right, long timeMs) {}

	private static class LensDrop {
		float nx, ny;
		float radius;
		float vy;
		long bornMs, lifeMs;
	}

	private final Deque<WingSample> wingSamples = new ArrayDeque<>();
	private final List<LensDrop> drops = new ArrayList<>(24);
	private long lastTickMs = 0L;
	private long lastFrameNanos = System.nanoTime();

	public WingtipTrailsModule() {
		super("FlightFX", "Шлейфы от крыльев элитр и капли дождя на камере", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		wingSamples.clear();
		drops.clear();
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled() || !wingTrails.isEnabled()) {
			wingSamples.clear();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		long now = System.currentTimeMillis();
		if (mc.player.isGliding()) {
			if (now - lastTickMs >= 16L) {
				lastTickMs = now;
				double yawRad = Math.toRadians(mc.player.getYaw());
				Vec3d pos = mc.player.getEntityPos();
				double rx = Math.cos(yawRad) * 0.88;
				double rz = Math.sin(yawRad) * 0.88;
				double bx = -Math.sin(yawRad) * 0.35;
				double bz = Math.cos(yawRad) * 0.35;
				double yMid = pos.y + 0.55;
				Vec3d left = new Vec3d(pos.x - rx - bx, yMid, pos.z - rz - bz);
				Vec3d right = new Vec3d(pos.x + rx - bx, yMid, pos.z + rz - bz);
				wingSamples.addLast(new WingSample(left, right, now));
				int max = trailLength.getInt();
				while (wingSamples.size() > max) wingSamples.removeFirst();
			}
		} else {
			while (!wingSamples.isEmpty() && now - wingSamples.peekFirst().timeMs() > 900L) {
				wingSamples.removeFirst();
			}
		}

		while (!wingSamples.isEmpty() && now - wingSamples.peekFirst().timeMs() > 1100L) {
			wingSamples.removeFirst();
		}

		if (wingSamples.size() < 2) return;

		PupsVisuals app = PupsVisuals.get();
		ThemeManager tm = app != null ? app.getThemeManager() : null;
		int c1 = tm != null ? tm.getPrimary() : 0xFF38BDF8;
		int c2 = tm != null ? tm.getSecondary() : 0xFFE2E8F0;

		VertexConsumer vc = consumers.getBuffer(RenderLayers.lines());
		Matrix4f mat = matrices.peek().getPositionMatrix();

		int count = wingSamples.size();
		int idx = 0;
		WingSample prev = null;
		for (WingSample cur : wingSamples) {
			if (prev != null) {
				float frac = idx / (float) count;
				long age = now - cur.timeMs();
				float fade = MathHelper.clamp(1.0f - age / 1100.0f, 0.0f, 1.0f) * frac;
				int col = ColorUtils.withAlpha(ColorUtils.lerp(c2, c1, frac), Math.round(185 * fade));
				float width = 1.4f + 1.5f * fade;
				Render3D.line(vc, mat,
					(float) (prev.left().x - camPos.x), (float) (prev.left().y - camPos.y), (float) (prev.left().z - camPos.z),
					(float) (cur.left().x - camPos.x), (float) (cur.left().y - camPos.y), (float) (cur.left().z - camPos.z),
					col, width);
				Render3D.line(vc, mat,
					(float) (prev.right().x - camPos.x), (float) (prev.right().y - camPos.y), (float) (prev.right().z - camPos.z),
					(float) (cur.right().x - camPos.x), (float) (cur.right().y - camPos.y), (float) (cur.right().z - camPos.z),
					col, width);
			}
			prev = cur;
			idx++;
		}
	}

	public void renderRainHud(DrawContext ctx, int sw, int sh) {
		if (!isEnabled() || !rainDrops.isEnabled()) {
			drops.clear();
			lastFrameNanos = System.nanoTime();
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) return;

		long nowNanos = System.nanoTime();
		float dt = Math.min((nowNanos - lastFrameNanos) / 1_000_000_000.0f, 0.05f);
		lastFrameNanos = nowNanos;
		long now = System.currentTimeMillis();

		BlockPos headPos = mc.player.getBlockPos().up();
		boolean exposedRain = !mc.player.isSubmergedInWater()
			&& mc.world.isRaining()
			&& mc.world.hasRain(headPos)
			&& mc.player.getPitch() < 22.0f;

		if (exposedRain) {
			float lookFactor = MathHelper.clamp((22.0f - mc.player.getPitch()) / 65.0f, 0.15f, 1.0f);
			int cap = Math.min(26, Math.round(16 * rainIntensity.getFloat() * lookFactor));
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			if (drops.size() < cap && rng.nextFloat() < 0.28f * rainIntensity.getFloat()) {
				LensDrop d = new LensDrop();
				d.nx = rng.nextFloat() * 0.92f + 0.04f;
				d.ny = rng.nextFloat() * 0.72f + 0.04f;
				d.radius = (float) rng.nextDouble(2.6, 5.4);
				d.vy = (float) rng.nextDouble(0.015, 0.045);
				d.bornMs = now;
				d.lifeMs = rng.nextLong(1400L, 2600L);
				drops.add(d);
			}
		}

		for (int i = drops.size() - 1; i >= 0; i--) {
			LensDrop d = drops.get(i);
			long age = now - d.bornMs;
			if (age >= d.lifeMs || d.ny > 1.02f) {
				drops.remove(i);
				continue;
			}
			d.ny += d.vy * dt;
			float t = age / (float) d.lifeMs;
			float alpha = (float) Math.sin(t * Math.PI);
			float x = d.nx * sw;
			float y = d.ny * sh;

			Render2D.circle(ctx, x, y, d.radius, ColorUtils.withAlpha(0xFFC8E4FF, Math.round(32 * alpha)));
			Render2D.ring(ctx, x, y, d.radius, 1.0f, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(64 * alpha)));
			Render2D.circle(ctx, x - d.radius * 0.28f, y - d.radius * 0.28f, d.radius * 0.22f, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(85 * alpha)));
		}
	}
}
