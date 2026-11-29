package dev.pupsvisuals.render;

import dev.pupsvisuals.util.color.ColorUtils;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class Render3D {
	private Render3D() {}

	public static void drawHorizontalGlowRing(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		double wx, double wy, double wz,
		float innerRadius, float outerRadius,
		int innerColor, int outerColor,
		int segments,
		boolean throughWalls
	) {
		RenderLayer layer = throughWalls ? PupsPipelines.WORLD_QUADS_THROUGH_LAYER : PupsPipelines.WORLD_QUADS_LAYER;
		VertexConsumer vc = consumers.getBuffer(layer);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		double step = (Math.PI * 2.0) / segments;
		for (int i = 0; i < segments; i++) {
			double a0 = i * step;
			double a1 = (i + 1) * step;

			float c0 = (float) Math.cos(a0);
			float s0 = (float) Math.sin(a0);
			float c1 = (float) Math.cos(a1);
			float s1 = (float) Math.sin(a1);

			vc.vertex(mat, cx + c0 * innerRadius, cy, cz + s0 * innerRadius).color(innerColor);
			vc.vertex(mat, cx + c0 * outerRadius, cy, cz + s0 * outerRadius).color(outerColor);
			vc.vertex(mat, cx + c1 * outerRadius, cy, cz + s1 * outerRadius).color(outerColor);
			vc.vertex(mat, cx + c1 * innerRadius, cy, cz + s1 * innerRadius).color(innerColor);
		}
	}

	public static void drawCone(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		double apexX, double apexY, double apexZ,
		float radius, float height,
		int topColor, int bottomColor,
		int segments
	) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float ax = (float) (apexX - camPos.x);
		float ay = (float) (apexY - camPos.y);
		float az = (float) (apexZ - camPos.z);
		float by = ay - height;

		double step = (Math.PI * 2.0) / segments;
		for (int i = 0; i < segments; i++) {
			double a0 = i * step;
			double a1 = (i + 1) * step;

			float x0 = ax + (float) Math.cos(a0) * radius;
			float z0 = az + (float) Math.sin(a0) * radius;
			float x1 = ax + (float) Math.cos(a1) * radius;
			float z1 = az + (float) Math.sin(a1) * radius;

			int segCol0 = ColorUtils.lerp(bottomColor, topColor, (float) (0.5 + 0.5 * Math.sin(a0)));
			int segCol1 = ColorUtils.lerp(bottomColor, topColor, (float) (0.5 + 0.5 * Math.sin(a1)));

			vc.vertex(mat, ax, ay, az).color(topColor);
			vc.vertex(mat, x0, by, z0).color(segCol0);
			vc.vertex(mat, x1, by, z1).color(segCol1);
			vc.vertex(mat, ax, ay, az).color(topColor);
		}
	}

	public static void drawBillboardDiamond(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float size,
		float spinRad,
		int coreColor,
		int outerColor
	) {
		drawBillboardDiamond(matrices, consumers, camPos, camRot, wx, wy, wz, size, spinRad, coreColor, outerColor, false);
	}

	public static void drawBillboardDiamond(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float size,
		float spinRad,
		int coreColor,
		int outerColor,
		boolean throughWalls
	) {
		VertexConsumer vc = consumers.getBuffer(throughWalls ? PupsPipelines.WORLD_QUADS_THROUGH_LAYER : PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		float qx = camRot.x, qy = camRot.y, qz = camRot.z, qw = camRot.w;
		float rx = 1.0f - 2.0f * (qy * qy + qz * qz);
		float ry = 2.0f * (qx * qy + qw * qz);
		float rz = 2.0f * (qx * qz - qw * qy);

		float ux = 2.0f * (qx * qy - qw * qz);
		float uy = 1.0f - 2.0f * (qx * qx + qz * qz);
		float uz = 2.0f * (qy * qz + qw * qx);

		float cos = (float) Math.cos(spinRad);
		float sin = (float) Math.sin(spinRad);

		float rRotX = (rx * cos - ux * sin) * size;
		float rRotY = (ry * cos - uy * sin) * size;
		float rRotZ = (rz * cos - uz * sin) * size;

		float uRotX = (rx * sin + ux * cos) * size;
		float uRotY = (ry * sin + uy * cos) * size;
		float uRotZ = (rz * sin + uz * cos) * size;

		vc.vertex(mat, cx, cy, cz).color(coreColor);
		vc.vertex(mat, cx + uRotX, cy + uRotY, cz + uRotZ).color(outerColor);
		vc.vertex(mat, cx + rRotX, cy + rRotY, cz + rRotZ).color(outerColor);
		vc.vertex(mat, cx - uRotX, cy - uRotY, cz - uRotZ).color(outerColor);

		vc.vertex(mat, cx, cy, cz).color(coreColor);
		vc.vertex(mat, cx - uRotX, cy - uRotY, cz - uRotZ).color(outerColor);
		vc.vertex(mat, cx - rRotX, cy - rRotY, cz - rRotZ).color(outerColor);
		vc.vertex(mat, cx + uRotX, cy + uRotY, cz + uRotZ).color(outerColor);
	}

	/** Draws a 4-point anime sparkle star facing the camera without allocations. */
	public static void drawBillboardStar(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float size,
		float spinRad,
		int coreColor,
		int tipColor
	) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		float qx = camRot.x, qy = camRot.y, qz = camRot.z, qw = camRot.w;
		float rx = 1.0f - 2.0f * (qy * qy + qz * qz);
		float ry = 2.0f * (qx * qy + qw * qz);
		float rz = 2.0f * (qx * qz - qw * qy);

		float ux = 2.0f * (qx * qy - qw * qz);
		float uy = 1.0f - 2.0f * (qx * qx + qz * qz);
		float uz = 2.0f * (qy * qz + qw * qx);

		float cos = (float) Math.cos(spinRad);
		float sin = (float) Math.sin(spinRad);

		float bx = rx * cos - ux * sin;
		float by = ry * cos - uy * sin;
		float bz = rz * cos - uz * sin;

		float vx = rx * sin + ux * cos;
		float vy = ry * sin + uy * cos;
		float vz = rz * sin + uz * cos;

		float tip = size * 1.45f;
		float waist = size * 0.24f;

		// Vertical spike
		vc.vertex(mat, cx + vx * tip, cy + vy * tip, cz + vz * tip).color(tipColor);
		vc.vertex(mat, cx - bx * waist, cy - by * waist, cz - bz * waist).color(coreColor);
		vc.vertex(mat, cx - vx * tip, cy - vy * tip, cz - vz * tip).color(tipColor);
		vc.vertex(mat, cx + bx * waist, cy + by * waist, cz + bz * waist).color(coreColor);

		// Horizontal spike
		vc.vertex(mat, cx + bx * tip, cy + by * tip, cz + bz * tip).color(tipColor);
		vc.vertex(mat, cx + vx * waist, cy + vy * waist, cz + vz * waist).color(coreColor);
		vc.vertex(mat, cx - bx * tip, cy - by * tip, cz - bz * tip).color(tipColor);
		vc.vertex(mat, cx - vx * waist, cy - vy * waist, cz - vz * waist).color(coreColor);
	}

	/** Draws a stylized heart billboard made from 2 overlapping rotated lobes + tip. */
	public static void drawBillboardHeart(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float size,
		float tiltRad,
		int colTop,
		int colBot
	) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		float qx = camRot.x, qy = camRot.y, qz = camRot.z, qw = camRot.w;
		float rx = 1.0f - 2.0f * (qy * qy + qz * qz);
		float ry = 2.0f * (qx * qy + qw * qz);
		float rz = 2.0f * (qx * qz - qw * qy);
		float ux = 2.0f * (qx * qy - qw * qz);
		float uy = 1.0f - 2.0f * (qx * qx + qz * qz);
		float uz = 2.0f * (qy * qz + qw * qx);

		float cos = (float) Math.cos(tiltRad);
		float sin = (float) Math.sin(tiltRad);
		float bx = (rx * cos - ux * sin) * size;
		float by = (ry * cos - uy * sin) * size;
		float bz = (rz * cos - uz * sin) * size;
		float vx = (rx * sin + ux * cos) * size;
		float vy = (ry * sin + uy * cos) * size;
		float vz = (rz * sin + uz * cos) * size;

		// Lower V-cone of heart
		vc.vertex(mat, cx, cy - vy * 0.95f, cz - vz * 0.95f).color(colBot);
		vc.vertex(mat, cx - bx * 1.0f + vx * 0.15f, cy - by * 1.0f + vy * 0.15f, cz - bz * 1.0f + vz * 0.15f).color(colTop);
		vc.vertex(mat, cx + vx * 0.35f, cy + vy * 0.35f, cz + vz * 0.35f).color(colTop);
		vc.vertex(mat, cx + bx * 1.0f + vx * 0.15f, cy + by * 1.0f + vy * 0.15f, cz + bz * 1.0f + vz * 0.15f).color(colTop);

		// Left lobe
		vc.vertex(mat, cx - bx * 1.0f + vx * 0.15f, cy - by * 1.0f + vy * 0.15f, cz - bz * 1.0f + vz * 0.15f).color(colTop);
		vc.vertex(mat, cx - bx * 0.78f + vx * 0.80f, cy - by * 0.78f + vy * 0.80f, cz - bz * 0.78f + vz * 0.80f).color(colTop);
		vc.vertex(mat, cx - bx * 0.22f + vx * 0.82f, cy - by * 0.22f + vy * 0.82f, cz - bz * 0.22f + vz * 0.82f).color(colTop);
		vc.vertex(mat, cx + vx * 0.32f, cy + vy * 0.32f, cz + vz * 0.32f).color(colTop);

		// Right lobe
		vc.vertex(mat, cx + vx * 0.32f, cy + vy * 0.32f, cz + vz * 0.32f).color(colTop);
		vc.vertex(mat, cx + bx * 0.22f + vx * 0.82f, cy + by * 0.22f + vy * 0.82f, cz + bz * 0.22f + vz * 0.82f).color(colTop);
		vc.vertex(mat, cx + bx * 0.78f + vx * 0.80f, cy + by * 0.78f + vy * 0.80f, cz + bz * 0.78f + vz * 0.80f).color(colTop);
		vc.vertex(mat, cx + bx * 1.0f + vx * 0.15f, cy + by * 1.0f + vy * 0.15f, cz + bz * 1.0f + vz * 0.15f).color(colTop);
	}

	/** Draws a sharp rotating triangular shard. */
	public static void drawBillboardTriangle(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float size,
		float spinRad,
		int colTip,
		int colBase
	) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		float qx = camRot.x, qy = camRot.y, qz = camRot.z, qw = camRot.w;
		float rx = 1.0f - 2.0f * (qy * qy + qz * qz);
		float ry = 2.0f * (qx * qy + qw * qz);
		float rz = 2.0f * (qx * qz - qw * qy);
		float ux = 2.0f * (qx * qy - qw * qz);
		float uy = 1.0f - 2.0f * (qx * qx + qz * qz);
		float uz = 2.0f * (qy * qz + qw * qx);

		float cos = (float) Math.cos(spinRad);
		float sin = (float) Math.sin(spinRad);
		float bx = (rx * cos - ux * sin) * size;
		float by = (ry * cos - uy * sin) * size;
		float bz = (rz * cos - uz * sin) * size;
		float vx = (rx * sin + ux * cos) * size;
		float vy = (ry * sin + uy * cos) * size;
		float vz = (rz * sin + uz * cos) * size;

		vc.vertex(mat, cx + vx * 1.2f, cy + vy * 1.2f, cz + vz * 1.2f).color(colTip);
		vc.vertex(mat, cx - bx * 0.85f - vx * 0.65f, cy - by * 0.85f - vy * 0.65f, cz - bz * 0.85f - vz * 0.65f).color(colBase);
		vc.vertex(mat, cx + bx * 0.85f - vx * 0.65f, cy + by * 0.85f - vy * 0.65f, cz + bz * 0.85f - vz * 0.65f).color(colBase);
		vc.vertex(mat, cx + vx * 1.2f, cy + vy * 1.2f, cz + vz * 1.2f).color(colTip);
	}

	/** Draws an elongated tapered sakura petal. */
	public static void drawBillboardPetal(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float size,
		float spinRad,
		int colA,
		int colB
	) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		float qx = camRot.x, qy = camRot.y, qz = camRot.z, qw = camRot.w;
		float rx = 1.0f - 2.0f * (qy * qy + qz * qz);
		float ry = 2.0f * (qx * qy + qw * qz);
		float rz = 2.0f * (qx * qz - qw * qy);
		float ux = 2.0f * (qx * qy - qw * qz);
		float uy = 1.0f - 2.0f * (qx * qx + qz * qz);
		float uz = 2.0f * (qy * qz + qw * qx);

		float cos = (float) Math.cos(spinRad);
		float sin = (float) Math.sin(spinRad);
		float bx = (rx * cos - ux * sin) * size * 0.55f;
		float by = (ry * cos - uy * sin) * size * 0.55f;
		float bz = (rz * cos - uz * sin) * size * 0.55f;
		float vx = (rx * sin + ux * cos) * size * 1.15f;
		float vy = (ry * sin + uy * cos) * size * 1.15f;
		float vz = (rz * sin + uz * cos) * size * 1.15f;

		vc.vertex(mat, cx + vx, cy + vy, cz + vz).color(colA);
		vc.vertex(mat, cx - bx, cy - by, cz - bz).color(colB);
		vc.vertex(mat, cx - vx * 0.9f, cy - vy * 0.9f, cz - vz * 0.9f).color(colB);
		vc.vertex(mat, cx + bx, cy + by, cz + bz).color(colA);
	}

	public static void drawBillboardRect(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Quaternionf camRot,
		double wx, double wy, double wz,
		float halfW, float halfH,
		int topColor, int bottomColor
	) {
		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float cx = (float) (wx - camPos.x);
		float cy = (float) (wy - camPos.y);
		float cz = (float) (wz - camPos.z);

		float qx = camRot.x, qy = camRot.y, qz = camRot.z, qw = camRot.w;
		float rx = (1.0f - 2.0f * (qy * qy + qz * qz)) * halfW;
		float ry = (2.0f * (qx * qy + qw * qz)) * halfW;
		float rz = (2.0f * (qx * qz - qw * qy)) * halfW;

		float ux = (2.0f * (qx * qy - qw * qz)) * halfH;
		float uy = (1.0f - 2.0f * (qx * qx + qz * qz)) * halfH;
		float uz = (2.0f * (qy * qz + qw * qx)) * halfH;

		vc.vertex(mat, cx - rx + ux, cy - ry + uy, cz - rz + uz).color(topColor);
		vc.vertex(mat, cx - rx - ux, cy - ry - uy, cz - rz - uz).color(bottomColor);
		vc.vertex(mat, cx + rx - ux, cy + ry - uy, cz + rz - uz).color(bottomColor);
		vc.vertex(mat, cx + rx + ux, cy + ry + uy, cz + rz + uz).color(topColor);
	}

	public static void drawFilledBox(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Box box,
		int color,
		boolean throughWalls
	) {
		RenderLayer layer = throughWalls ? PupsPipelines.WORLD_QUADS_THROUGH_LAYER : PupsPipelines.WORLD_QUADS_LAYER;
		VertexConsumer vc = consumers.getBuffer(layer);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float x0 = (float) (box.minX - camPos.x);
		float y0 = (float) (box.minY - camPos.y);
		float z0 = (float) (box.minZ - camPos.z);
		float x1 = (float) (box.maxX - camPos.x);
		float y1 = (float) (box.maxY - camPos.y);
		float z1 = (float) (box.maxZ - camPos.z);

		vc.vertex(mat, x0, y0, z0).color(color);
		vc.vertex(mat, x1, y0, z0).color(color);
		vc.vertex(mat, x1, y0, z1).color(color);
		vc.vertex(mat, x0, y0, z1).color(color);

		vc.vertex(mat, x0, y1, z1).color(color);
		vc.vertex(mat, x1, y1, z1).color(color);
		vc.vertex(mat, x1, y1, z0).color(color);
		vc.vertex(mat, x0, y1, z0).color(color);

		vc.vertex(mat, x0, y0, z0).color(color);
		vc.vertex(mat, x0, y1, z0).color(color);
		vc.vertex(mat, x1, y1, z0).color(color);
		vc.vertex(mat, x1, y0, z0).color(color);

		vc.vertex(mat, x1, y0, z1).color(color);
		vc.vertex(mat, x1, y1, z1).color(color);
		vc.vertex(mat, x0, y1, z1).color(color);
		vc.vertex(mat, x0, y0, z1).color(color);

		vc.vertex(mat, x0, y0, z1).color(color);
		vc.vertex(mat, x0, y1, z1).color(color);
		vc.vertex(mat, x0, y1, z0).color(color);
		vc.vertex(mat, x0, y0, z0).color(color);

		vc.vertex(mat, x1, y0, z0).color(color);
		vc.vertex(mat, x1, y1, z0).color(color);
		vc.vertex(mat, x1, y1, z1).color(color);
		vc.vertex(mat, x1, y0, z1).color(color);
	}

	public static void drawBoxOutline(
		MatrixStack matrices,
		VertexConsumerProvider consumers,
		Vec3d camPos,
		Box box,
		int color,
		float lineWidth
	) {
		VertexConsumer vc = consumers.getBuffer(RenderLayers.lines());
		Matrix4f mat = matrices.peek().getPositionMatrix();

		float x0 = (float) (box.minX - camPos.x);
		float y0 = (float) (box.minY - camPos.y);
		float z0 = (float) (box.minZ - camPos.z);
		float x1 = (float) (box.maxX - camPos.x);
		float y1 = (float) (box.maxY - camPos.y);
		float z1 = (float) (box.maxZ - camPos.z);

		line(vc, mat, x0, y0, z0, x1, y0, z0, color, lineWidth);
		line(vc, mat, x1, y0, z0, x1, y0, z1, color, lineWidth);
		line(vc, mat, x1, y0, z1, x0, y0, z1, color, lineWidth);
		line(vc, mat, x0, y0, z1, x0, y0, z0, color, lineWidth);

		line(vc, mat, x0, y1, z0, x1, y1, z0, color, lineWidth);
		line(vc, mat, x1, y1, z0, x1, y1, z1, color, lineWidth);
		line(vc, mat, x1, y1, z1, x0, y1, z1, color, lineWidth);
		line(vc, mat, x0, y1, z1, x0, y1, z0, color, lineWidth);

		line(vc, mat, x0, y0, z0, x0, y1, z0, color, lineWidth);
		line(vc, mat, x1, y0, z0, x1, y1, z0, color, lineWidth);
		line(vc, mat, x1, y0, z1, x1, y1, z1, color, lineWidth);
		line(vc, mat, x0, y0, z1, x0, y1, z1, color, lineWidth);
	}

	public static void line(
		VertexConsumer vc,
		Matrix4f mat,
		float x0, float y0, float z0,
		float x1, float y1, float z1,
		int color,
		float lineWidth
	) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float dz = z1 - z0;
		float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (len < 1e-5f) return;
		float inv = 1.0f / len;
		float nx = dx * inv;
		float ny = dy * inv;
		float nz = dz * inv;
		vc.vertex(mat, x0, y0, z0).color(color).normal(nx, ny, nz).lineWidth(lineWidth);
		vc.vertex(mat, x1, y1, z1).color(color).normal(nx, ny, nz).lineWidth(lineWidth);
	}
}
