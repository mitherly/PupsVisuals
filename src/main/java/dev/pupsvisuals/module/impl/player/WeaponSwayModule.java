package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

public class WeaponSwayModule extends Module {
	public final NumberSetting swayAmount = addSetting(new NumberSetting("Амплитуда", "Сила инерции предмета при поворотах", 1.0, 0.2, 2.5, 0.05));
	public final NumberSetting smoothSpeed = addSetting(new NumberSetting("Плавность", "Скорость возврата руки в центр", 14.0, 4.0, 28.0, 1.0));
	public final NumberSetting stepBob = addSetting(new NumberSetting("Отдача шага", "Мягкое покачивание от скорости движения", 1.0, 0.0, 2.0, 0.1));

	private boolean initialized = false;
	private float prevYaw;
	private float prevPitch;
	private float swayYaw;
	private float swayPitch;
	private float swayVert;
	private long lastNanos = System.nanoTime();

	public WeaponSwayModule() {
		super("ItemSway", "Плавная инерция и вес предметов в руке при повороте камеры", Category.PLAYER, false);
	}

	@Override
	protected void onDisable() {
		initialized = false;
		swayYaw = 0.0f;
		swayPitch = 0.0f;
		swayVert = 0.0f;
	}

	private void updateState() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) {
			initialized = false;
			return;
		}
		long now = System.nanoTime();
		float dt = Math.min((now - lastNanos) / 1_000_000_000.0f, 0.05f);
		lastNanos = now;

		float yaw = mc.player.getYaw();
		float pitch = mc.player.getPitch();
		if (!initialized) {
			prevYaw = yaw;
			prevPitch = pitch;
			initialized = true;
			return;
		}

		float dYaw = MathHelper.wrapDegrees(yaw - prevYaw);
		float dPitch = pitch - prevPitch;
		prevYaw = yaw;
		prevPitch = pitch;

		swayYaw = MathHelper.clamp(swayYaw - dYaw * 0.45f, -10.0f, 10.0f);
		swayPitch = MathHelper.clamp(swayPitch - dPitch * 0.45f, -8.0f, 8.0f);

		Vec3d vel = mc.player.getVelocity();
		float targetVert = MathHelper.clamp((float) -vel.y * 0.055f * stepBob.getFloat(), -0.05f, 0.05f);

		float lerp = 1.0f - (float) Math.exp(-smoothSpeed.getValue() * dt);
		swayYaw = MathHelper.lerp(lerp, swayYaw, 0.0f);
		swayPitch = MathHelper.lerp(lerp, swayPitch, 0.0f);
		swayVert = MathHelper.lerp(lerp, swayVert, targetVert);
	}

	public void applyFirstPersonSway(MatrixStack matrices, boolean mainHand) {
		if (!isEnabled()) return;
		if (mainHand) {
			updateState();
		}
		if (!initialized) return;

		float amt = swayAmount.getFloat() * (mainHand ? 1.0f : 0.85f);
		float ox = swayYaw * 0.0055f * amt;
		float oy = (swayPitch * 0.0045f * amt) + swayVert;

		matrices.translate(ox, oy, 0.0f);
		matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(swayYaw * 0.75f * amt));
		matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-swayPitch * 0.75f * amt));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(swayYaw * 0.40f * amt));
	}
}
