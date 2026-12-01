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
		float elongation;
		float vx, vy;
		long bornMs, lifeMs;
	}

	private final Deque<WingSample> wingSamples = new ArrayDeque<>();
	private final List<LensDrop> drops = new ArrayList<>(36);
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
		AmbienceModule amb = PupsVisuals.get().getModuleManager().get(AmbienceModule.class);
		boolean snowOnly = amb != null && amb.isEnabled() && amb.weather.is("Snow");
		boolean exposedRain = !mc.player.isSubmergedInWater()
			&& !snowOnly
			&& mc.world.getRainGradient(1.0f) > 0.18f
			&& mc.world.isSkyVisible(headPos)
			&& mc.player.getPitch() < 54.0f;

		if (exposedRain) {
			float lookFactor = MathHelper.clamp((54.0f - mc.player.getPitch()) / 85.0f, 0.25f, 1.15f);
			double speed = mc.player.getVelocity().horizontalLength();
			float speedFactor = (float) MathHelper.clamp(1.0 + speed * 1.4, 1.0, 1.65);
			int cap = Math.min(36, Math.round(22 * rainIntensity.getFloat() * lookFactor * speedFactor));
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			if (drops.size() < cap && rng.nextFloat() < 0.38f * rainIntensity.getFloat() * speedFactor) {
				LensDrop d = new LensDrop();
				d.nx = rng.nextFloat() * 0.94f + 0.03f;
				d.ny = rng.nextFloat() * 0.68f + 0.03f;
				d.radius = (float) rng.nextDouble(2.2, 5.2);
				d.elongation = (float) rng.nextDouble(0.25, 0.85);
				d.vx = (float) rng.nextDouble(-0.004, 0.004);
				d.vy = (float) rng.nextDouble(0.018, 0.068) * speedFactor;
				d.bornMs = now;
				d.lifeMs = rng.nextLong(1250L, 2500L);
				drops.add(d);
			}
		}

		for (int i = drops.size() - 1; i >= 0; i--) {
			LensDrop d = drops.get(i);
			long age = now - d.bornMs;
			if (age >= d.lifeMs || d.ny > 1.03f) {
				drops.remove(i);
				continue;
			}
			d.vy = Math.min(0.14f, d.vy + dt * 0.024f);
			d.nx += d.vx * dt;
			d.ny += d.vy * dt;

			float t = age / (float) d.lifeMs;
			float alpha = (float) Math.sin(t * Math.PI);
			float x = d.nx * sw;
			float y = d.ny * sh;
			float w = d.radius * 1.65f;
			float h = d.radius * (1.95f + d.elongation);

			// Thin wet streak left behind sliding droplet
			float trailLen = MathHelper.clamp(d.vy * 195.0f, 3.5f, 19.0f);
			Render2D.roundedRectVertical(
				ctx, x - w * 0.22f, y - h * 0.45f - trailLen, w * 0.44f, trailLen, w * 0.22f,
				ColorUtils.withAlpha(0xFFCDE7FF, 0),
				ColorUtils.withAlpha(0xFFD6EEFF, Math.round(34 * alpha))
			);

			// Soft dark refractive edge silhouette + vertical glass droplet body
			Render2D.roundedOutline(ctx, x - w * 0.5f - 0.4f, y - h * 0.5f - 0.4f, w + 0.8f, h + 0.8f, w * 0.5f, 0.8f,
				ColorUtils.withAlpha(0xFF0A1424, Math.round(32 * alpha)));
			Render2D.roundedRectVertical(
				ctx, x - w * 0.5f, y - h * 0.5f, w, h, w * 0.5f,
				ColorUtils.withAlpha(0xFF9ACBFF, Math.round(24 * alpha)),
				ColorUtils.withAlpha(0xFFE5F4FF, Math.round(62 * alpha))
			);
			Render2D.roundedOutline(ctx, x - w * 0.5f, y - h * 0.5f, w, h, w * 0.5f, 0.7f,
				ColorUtils.withAlpha(0xFFFFFFFF, Math.round(72 * alpha)));

			// Upper-left crisp specular glint & tiny lower caustic bounce
			Render2D.circle(ctx, x - w * 0.16f, y - h * 0.22f, Math.max(0.8f, d.radius * 0.21f),
				ColorUtils.withAlpha(0xFFFFFFFF, Math.round(135 * alpha)));
			Render2D.circle(ctx, x + w * 0.11f, y + h * 0.23f, Math.max(0.55f, d.radius * 0.14f),
				ColorUtils.withAlpha(0xFFD8F0FF, Math.round(80 * alpha)));
		}
	}
}
