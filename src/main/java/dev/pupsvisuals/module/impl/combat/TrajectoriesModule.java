package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.EggItem;
import net.minecraft.item.EnderPearlItem;
import net.minecraft.item.ExperienceBottleItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SnowballItem;
import net.minecraft.item.ThrowablePotionItem;
import net.minecraft.item.TridentItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.joml.Matrix4f;

public class TrajectoriesModule extends Module {
	public final NumberSetting lineWidth = addSetting(new NumberSetting("Толщина линии", "Толщина дуги полёта", 2.2, 1.0, 5.0, 0.2));
	public final BooleanSetting landingRing = addSetting(new BooleanSetting("Кольцо падения", "Светящееся кольцо в точке попадания", true));
	public final BooleanSetting onlyWhenAiming = addSetting(new BooleanSetting("Только при натяжении", "Для лука/трезубца показывать при натяжении", true));

	public TrajectoriesModule() {
		super("Trajectories", "Траектория полёта пёрлов, стрел и зелий", Category.COMBAT, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		ItemStack stack = mc.player.getMainHandStack();
		if (!isProjectile(stack, mc)) {
			stack = mc.player.getOffHandStack();
			if (!isProjectile(stack, mc)) return;
		}

		Item item = stack.getItem();
		float speed;
		float gravity;
		if (item instanceof BowItem) {
			if (onlyWhenAiming.isEnabled() && (!mc.player.isUsingItem() || mc.player.getActiveItem() != stack)) return;
			float pull = mc.player.isUsingItem() ? BowItem.getPullProgress(mc.player.getItemUseTime()) : 1.0f;
			if (pull < 0.1f) return;
			speed = pull * 3.0f;
			gravity = 0.05f;
		} else if (item instanceof CrossbowItem) {
			if (!CrossbowItem.isCharged(stack)) return;
			speed = 3.15f;
			gravity = 0.05f;
		} else if (item instanceof TridentItem) {
			if (onlyWhenAiming.isEnabled() && (!mc.player.isUsingItem() || mc.player.getActiveItem() != stack)) return;
			speed = 2.5f;
			gravity = 0.05f;
		} else if (item instanceof ThrowablePotionItem || item instanceof ExperienceBottleItem) {
			speed = 0.5f;
			gravity = 0.05f;
		} else {
			speed = 1.5f;
			gravity = 0.03f;
		}

		float yaw = mc.player.getYaw(tickDelta);
		float pitch = mc.player.getPitch(tickDelta);
		double yawRad = Math.toRadians(yaw);
		double pitchRad = Math.toRadians(pitch);

		Vec3d eye = mc.player.getCameraPosVec(tickDelta);
		double px = eye.x - Math.cos(yawRad) * 0.16;
		double py = eye.y - 0.10;
		double pz = eye.z - Math.sin(yawRad) * 0.16;

		double vx = -Math.sin(yawRad) * Math.cos(pitchRad) * speed;
		double vy = -Math.sin(pitchRad) * speed;
		double vz = Math.cos(yawRad) * Math.cos(pitchRad) * speed;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getPrimary();
		int c2 = theme.getSecondary();
		float lw = lineWidth.getFloat();

		VertexConsumer lineVc = consumers.getBuffer(RenderLayers.lines());
		Matrix4f mat = matrices.peek().getPositionMatrix();

		Vec3d hitPos = null;
		int maxSteps = 90;

		for (int i = 0; i < maxSteps; i++) {
			Vec3d start = new Vec3d(px, py, pz);
			double nx = px + vx;
			double ny = py + vy;
			double nz = pz + vz;
			Vec3d end = new Vec3d(nx, ny, nz);

			BlockHitResult hit = mc.world.raycast(new RaycastContext(start, end, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, mc.player));
			if (hit.getType() != HitResult.Type.MISS) {
				hitPos = hit.getPos();
				int col = ColorUtils.lerp(c1, c2, i / 45.0f);
				Render3D.line(
					lineVc, mat,
					(float) (px - camPos.x), (float) (py - camPos.y), (float) (pz - camPos.z),
					(float) (hitPos.x - camPos.x), (float) (hitPos.y - camPos.y), (float) (hitPos.z - camPos.z),
					ColorUtils.withAlpha(col, 235), lw
				);
				break;
			}

			int col = ColorUtils.lerp(c1, c2, Math.min(1.0f, i / 45.0f));
			Render3D.line(
				lineVc, mat,
				(float) (px - camPos.x), (float) (py - camPos.y), (float) (pz - camPos.z),
				(float) (nx - camPos.x), (float) (ny - camPos.y), (float) (nz - camPos.z),
				ColorUtils.withAlpha(col, 220), lw
			);

			px = nx;
			py = ny;
			pz = nz;
			vx *= 0.99;
			vy = vy * 0.99 - gravity;
			vz *= 0.99;
			if (py < mc.world.getBottomY()) break;
		}

		if (hitPos != null && landingRing.isEnabled()) {
			float pulse = 0.24f + 0.05f * (float) Math.sin(System.currentTimeMillis() * 0.008);
			Render3D.drawHorizontalGlowRing(
				matrices, consumers, camPos,
				hitPos.x, hitPos.y + 0.03, hitPos.z,
				pulse * 0.5f, pulse,
				ColorUtils.withAlpha(c2, 220), ColorUtils.withAlpha(c1, 0),
				28, false
			);
			Box box = new Box(hitPos.x - 0.14, hitPos.y - 0.14, hitPos.z - 0.14, hitPos.x + 0.14, hitPos.y + 0.14, hitPos.z + 0.14);
			Render3D.drawFilledBox(matrices, consumers, camPos, box, ColorUtils.withAlpha(c1, 80), false);
		}
	}

	private static boolean isProjectile(ItemStack stack, MinecraftClient mc) {
		if (stack.isEmpty()) return false;
		Item item = stack.getItem();
		return item instanceof EnderPearlItem
			|| item instanceof BowItem
			|| item instanceof CrossbowItem
			|| item instanceof TridentItem
			|| item instanceof ThrowablePotionItem
			|| item instanceof SnowballItem
			|| item instanceof EggItem
			|| item instanceof ExperienceBottleItem;
	}
}
