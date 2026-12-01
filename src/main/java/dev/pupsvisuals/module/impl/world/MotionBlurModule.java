package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

public class MotionBlurModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting("Режим", "Тип шейдерного размытия", "Directional", "Directional", "Radial+Dir"));
	public final NumberSetting strength = addSetting(new NumberSetting("Сила", "Интенсивность размытия при повороте", 0.55, 0.15, 1.25, 0.05));
	public final NumberSetting samples = addSetting(new NumberSetting("Качество", "Число выборок шейдера (больше = плавнее)", 10.0, 6.0, 16.0, 2.0));
	public final NumberSetting maxBlur = addSetting(new NumberSetting("Лимит", "Ограничение максимального сдвига", 0.038, 0.012, 0.065, 0.004));

	private float lastYaw = Float.NaN;
	private float lastPitch = Float.NaN;
	private long lastNanos = System.nanoTime();
	private float smoothVx = 0.0f;
	private float smoothVy = 0.0f;

	public MotionBlurModule() {
		super("MotionBlur", "Настоящий GLSL-шейдер плавного смазывания при движении камеры", Category.WORLD, false);
	}

	@Override
	protected void onEnable() {
		lastYaw = Float.NaN;
		lastPitch = Float.NaN;
		smoothVx = 0.0f;
		smoothVy = 0.0f;
		lastNanos = System.nanoTime();
	}

	public float[] computeFrameVelocity() {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = System.nanoTime();
		float dt = Math.max(0.001f, Math.min(0.05f, (now - lastNanos) / 1_000_000_000.0f));
		lastNanos = now;

		if (mc.player == null || mc.currentScreen != null) {
			smoothVx *= 0.65f;
			smoothVy *= 0.65f;
			return new float[] {smoothVx, smoothVy, 0.0f, samples.getFloat()};
		}

		float yaw = mc.gameRenderer.getCamera().getYaw();
		float pitch = mc.gameRenderer.getCamera().getPitch();
		if (Float.isNaN(lastYaw)) {
			lastYaw = yaw;
			lastPitch = pitch;
			return new float[] {0.0f, 0.0f, 0.0f, 1.0f};
		}

		float dyaw = MathHelper.wrapDegrees(yaw - lastYaw);
		float dpitch = pitch - lastPitch;
		lastYaw = yaw;
		lastPitch = pitch;

		float s = strength.getFloat() * 0.0022f / Math.max(0.006f, dt * 60.0f);
		float targetVx = -dyaw * s;
		float targetVy = dpitch * s;

		float damp = Math.min(1.0f, dt * 22.0f);
		smoothVx += (targetVx - smoothVx) * damp;
		smoothVy += (targetVy - smoothVy) * damp;

		float lim = maxBlur.getFloat();
		float mag = (float) Math.hypot(smoothVx, smoothVy);
		if (mag > lim) {
			float k = lim / mag;
			smoothVx *= k;
			smoothVy *= k;
		}

		float radial = 0.0f;
		if (mode.is("Radial+Dir")) {
			double speed = mc.player.getVelocity().horizontalLength();
			if (mc.player.isGliding() || mc.player.isSprinting() || speed > 0.22) {
				radial = (float) MathHelper.clamp((speed - 0.18) * 0.045 * strength.getFloat(), 0.0, lim * 0.85f);
			}
		}

		return new float[] {smoothVx, smoothVy, radial, samples.getFloat()};
	}
}
