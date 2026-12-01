package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WaypointsModule extends Module {
	public final BooleanSetting deathWaypoint = addSetting(new BooleanSetting("Точка смерти", "Автоматическая 3D метка на месте смерти", true));
	public final BooleanSetting beam = addSetting(new BooleanSetting("Луч света", "Вертикальный неоновый луч до неба", true));

	public static class Waypoint {
		public final String name;
		public final double x, y, z;
		public final String dimension;
		public final int color;

		public Waypoint(String name, double x, double y, double z, String dimension, int color) {
			this.name = name;
			this.x = x;
			this.y = y;
			this.z = z;
			this.dimension = dimension;
			this.color = color;
		}
	}

	private final List<Waypoint> waypoints = new ArrayList<>();
	private boolean wasDead = false;

	public WaypointsModule() {
		super("Waypoints", "3D метки точек и места смерти (/wp add, /wp clear)", Category.WORLD, true);
	}

	public void addWaypoint(String name, Vec3d pos, String dim, int color) {
		waypoints.removeIf(w -> w.name.equalsIgnoreCase(name));
		waypoints.add(new Waypoint(name, pos.x, pos.y, pos.z, dim, color));
	}

	public boolean removeWaypoint(String name) {
		return waypoints.removeIf(w -> w.name.equalsIgnoreCase(name));
	}

	public void clearWaypoints() {
		waypoints.clear();
	}

	public List<Waypoint> getWaypoints() {
		return waypoints;
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;
		boolean dead = mc.player.isDead() || mc.player.getHealth() <= 0.0f;
		if (dead && !wasDead && deathWaypoint.isEnabled()) {
			String dim = mc.world.getRegistryKey().getValue().toString();
			addWaypoint(dev.pupsvisuals.util.i18n.Lang.t("Смерть", "Death"), new Vec3d(mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ()), dim, 0xFFF43F5E);
		}
		wasDead = dead;
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || waypoints.isEmpty()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.textRenderer == null) return;

		String currentDim = mc.world.getRegistryKey().getValue().toString();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		double time = (System.currentTimeMillis() % 100000L) * 0.001;
		TextRenderer tr = mc.textRenderer;

		for (Waypoint wp : waypoints) {
			if (!wp.dimension.equals(currentDim)) continue;
			double dist = Math.hypot(wp.x - camPos.x, Math.hypot(wp.y - camPos.y, wp.z - camPos.z));
			int col = wp.color != 0 ? wp.color : theme.getPrimary();

			if (beam.isEnabled()) {
				drawLightBeam(matrices, consumers, camPos, wp.x, wp.y, wp.z, col);
			}

			double bobY = wp.y + 1.2 + Math.sin(time * 2.5) * 0.14;
			Render3D.drawBillboardDiamond(
				matrices, consumers, camPos, camRot,
				wp.x, bobY, wp.z,
				0.34f, (float) (time * 1.8),
				ColorUtils.withAlpha(col, 240),
				ColorUtils.withAlpha(col, 30),
				true
			);

			// Keep label readable regardless of distance (clamp visual distance at 16m scale-wise)
			double clampedDist = Math.max(4.0, Math.min(dist, 90.0));
			float s = (float) (clampedDist * 0.0032);
			double dirX = (wp.x - camPos.x) / Math.max(1.0, dist);
			double dirY = (bobY + 0.55 - camPos.y) / Math.max(1.0, dist);
			double dirZ = (wp.z - camPos.z) / Math.max(1.0, dist);
			double lx = dist > 90.0 ? camPos.x + dirX * 90.0 : wp.x;
			double ly = dist > 90.0 ? camPos.y + dirY * 90.0 : bobY + 0.55;
			double lz = dist > 90.0 ? camPos.z + dirZ * 90.0 : wp.z;

			String label = wp.name + "  " + String.format(Locale.US, "%.0fm", dist);
			Text styled = FontRenderer2D.styled(label, FontRenderer2D.Weight.BOLD);
			int tw = tr.getWidth(styled);
			float boxW = tw + 10.0f;
			float boxH = 12.0f;

			Render3D.drawBillboardRect(
				matrices, consumers, camPos, camRot,
				lx, ly + 0.12, lz,
				boxW * 0.5f * s, boxH * 0.5f * s,
				ColorUtils.withAlpha(theme.getSurfaceDark(), 220),
				ColorUtils.withAlpha(theme.getSurfaceCard(), 220)
			);

			matrices.push();
			matrices.translate(lx - camPos.x, ly - camPos.y, lz - camPos.z);
			matrices.multiply(camRot);
			matrices.scale(s, -s, s);
			Matrix4f mat = matrices.peek().getPositionMatrix();
			tr.draw(styled, -tw * 0.5f, -4.5f, col, false, mat, consumers, TextRenderer.TextLayerType.SEE_THROUGH, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE);
			matrices.pop();
		}
	}

	private static void drawLightBeam(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, double wx, double wy, double wz, int color) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_THROUGH_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);
		float r = 0.18f;
		float topY = cy + 64.0f;
		int colBot = ColorUtils.withAlpha(color, 130);
		int colTop = ColorUtils.withAlpha(color, 0);

		vc.vertex(mat, cx - r, cy, cz).color(colBot);
		vc.vertex(mat, cx + r, cy, cz).color(colBot);
		vc.vertex(mat, cx + r, topY, cz).color(colTop);
		vc.vertex(mat, cx - r, topY, cz).color(colTop);

		vc.vertex(mat, cx, cy, cz - r).color(colBot);
		vc.vertex(mat, cx, cy, cz + r).color(colBot);
		vc.vertex(mat, cx, topY, cz + r).color(colTop);
		vc.vertex(mat, cx, topY, cz - r).color(colTop);
	}
}
