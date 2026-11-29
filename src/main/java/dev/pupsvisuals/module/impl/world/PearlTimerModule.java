package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PearlTimerModule extends Module {
	public final BooleanSetting showTrajectory = addSetting(new BooleanSetting("Траектория", "Показывать прогнозируемую дугу полёта жемчуга", true));
	public final BooleanSetting showCountdown = addSetting(new BooleanSetting("Таймер", "Показывать секунды до приземления и владельца", true));
	public final NumberSetting ringSize = addSetting(new NumberSetting("Размер кольца", "Радиус кольца в точке падения", 0.75, 0.35, 1.6, 0.05));

	public PearlTimerModule() {
		super("PearlTimer", "Траектория, точка приземления и таймер полёта эндер-жемчуга", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		float rSize = ringSize.getFloat();
		double pulse = (System.currentTimeMillis() % 1200L) / 1200.0;

		for (Entity e : mc.world.getEntities()) {
			if (!(e instanceof EnderPearlEntity pearl)) continue;

			Vec3d pos = pearl.getEntityPos();
			Vec3d vel = pearl.getVelocity();
			List<Vec3d> path = new ArrayList<>(48);
			path.add(pos);

			double x = pos.x, y = pos.y, z = pos.z;
			double vx = vel.x, vy = vel.y, vz = vel.z;
			int hitTicks = 60;
			boolean hit = false;

			for (int t = 1; t <= 75; t++) {
				x += vx;
				y += vy;
				z += vz;
				vx *= 0.99;
				vy = vy * 0.99 - 0.03;
				vz *= 0.99;
				Vec3d next = new Vec3d(x, y, z);
				path.add(next);

				BlockPos bp = BlockPos.ofFloored(x, y, z);
				BlockState bs = mc.world.getBlockState(bp);
				if (!bs.isAir() && !bs.getCollisionShape(mc.world, bp).isEmpty()) {
					hitTicks = t;
					hit = true;
					break;
				}
				if (y < mc.world.getBottomY()) break;
			}

			Vec3d landing = path.get(path.size() - 1);
			int accent = pearl.getOwner() == mc.player ? theme.getPrimary() : 0xFF38BDF8;

			if (showTrajectory.isEnabled() && path.size() > 1) {
				VertexConsumer vc = consumers.getBuffer(RenderLayers.lines());
				Matrix4f mat = matrices.peek().getPositionMatrix();
				for (int i = 0; i < path.size() - 1; i++) {
					Vec3d a = path.get(i);
					Vec3d b = path.get(i + 1);
					float alpha = 1.0f - (i / (float) path.size()) * 0.45f;
					Render3D.line(
						vc, mat,
						(float) (a.x - camPos.x), (float) (a.y - camPos.y), (float) (a.z - camPos.z),
						(float) (b.x - camPos.x), (float) (b.y - camPos.y), (float) (b.z - camPos.z),
						ColorUtils.withAlpha(accent, Math.round(215 * alpha)),
						2.0f
					);
				}
			}

			float ringR = (float) (rSize * (0.78 + 0.25 * Math.sin(pulse * Math.PI * 2.0)));
			Render3D.drawHorizontalGlowRing(
				matrices, consumers, camPos,
				landing.x, landing.y + 0.04, landing.z,
				ringR * 0.72f, ringR,
				ColorUtils.withAlpha(accent, 210),
				ColorUtils.withAlpha(accent, 15),
				28, false
			);

			if (showCountdown.isEnabled() && mc.textRenderer != null) {
				float sec = hitTicks / 20.0f;
				String owner = pearl.getOwner() != null ? pearl.getOwner().getName().getString() : "Pearl";
				String text = String.format(Locale.ROOT, "%s %.1fs%s", owner, sec, hit ? "" : "+");
				double dist = camPos.distanceTo(landing);
				float scale = (float) Math.max(0.02, dist * 0.0036);

				matrices.push();
				matrices.translate((float) (landing.x - camPos.x), (float) (landing.y + 0.45 - camPos.y), (float) (landing.z - camPos.z));
				matrices.multiply(camRot);
				matrices.scale(-scale, -scale, scale);
				int tw = mc.textRenderer.getWidth(text);
				mc.textRenderer.draw(
					Text.literal(text),
					-tw * 0.5f, -4.0f,
					0xFFFFFFFF,
					true,
					matrices.peek().getPositionMatrix(),
					consumers,
					TextRenderer.TextLayerType.NORMAL,
					ColorUtils.rgba(10, 14, 24, 155),
					LightmapTextureManager.MAX_LIGHT_COORDINATE
				);
				matrices.pop();
			}
		}
	}
}
