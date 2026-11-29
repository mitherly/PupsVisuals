package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public class CameraTiltModule extends Module {
	public final NumberSetting strafeTilt = addSetting(new NumberSetting("Наклон при стрейфе", "Угол крена камеры при движении A/D", 2.2, 0.0, 6.0, 0.2));
	public final NumberSetting landingDip = addSetting(new NumberSetting("Смягчение посадки", "Лёгкий кивок камеры при приземлении", 1.0, 0.0, 2.5, 0.1));
	public final NumberSetting smoothness = addSetting(new NumberSetting("Плавность", "Скорость стабилизации камеры", 14.0, 4.0, 28.0, 1.0));

	private float currentRoll = 0.0f;
	private float landingImpulse = 0.0f;
	private float landingPitchOffset = 0.0f;
	private boolean wasOnGround = true;
	private double lastVy = 0.0;
	private long lastNanos = System.nanoTime();

	public CameraTiltModule() {
		super("CamTilt", "Лёгкий крен камеры при стрейфе и мягкая посадка после прыжка", Category.PLAYER, false);
	}

	@Override
	protected void onDisable() {
		currentRoll = 0.0f;
		landingImpulse = 0.0f;
		landingPitchOffset = 0.0f;
		wasOnGround = true;
	}

	public void applyCameraRoll(MatrixStack matrices) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.options.getPerspective() != net.minecraft.client.option.Perspective.FIRST_PERSON) return;

		long now = System.nanoTime();
		float dt = Math.min((now - lastNanos) / 1_000_000_000.0f, 0.05f);
		lastNanos = now;

		float targetRoll = 0.0f;
		boolean left = mc.options.leftKey.isPressed();
		boolean right = mc.options.rightKey.isPressed();
		if (left && !right) targetRoll = -strafeTilt.getFloat();
		else if (right && !left) targetRoll = strafeTilt.getFloat();

		boolean onGround = mc.player.isOnGround();
		double vy = mc.player.getVelocity().y;
		if (!wasOnGround && onGround && lastVy < -0.25 && landingDip.getValue() > 0.0) {
			float impact = MathHelper.clamp((float) (-lastVy * 2.4), 0.35f, 3.2f) * landingDip.getFloat();
			landingImpulse = Math.max(landingImpulse, impact);
		}
		wasOnGround = onGround;
		lastVy = vy;

		float k = 1.0f - (float) Math.exp(-smoothness.getValue() * dt);
		currentRoll = MathHelper.lerp(k, currentRoll, targetRoll);

		landingPitchOffset = MathHelper.lerp(Math.min(1.0f, dt * 16.0f), landingPitchOffset, landingImpulse);
		landingImpulse = MathHelper.lerp(Math.min(1.0f, dt * 7.5f), landingImpulse, 0.0f);

		if (Math.abs(currentRoll) > 0.01f) {
			matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(currentRoll));
		}
		if (Math.abs(landingPitchOffset) > 0.01f) {
			matrices.translate(0.0f, -landingPitchOffset * 0.032f, 0.0f);
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(landingPitchOffset * 0.85f));
		}
	}
}
