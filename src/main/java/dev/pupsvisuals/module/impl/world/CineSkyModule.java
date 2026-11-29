package dev.pupsvisuals.module.impl.world;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.BufferAllocator;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;

public class CineSkyModule extends Module {
	public final ModeSetting preset = addSetting(new ModeSetting("Пресет", "Атмосфера шейдерного неба", "Shader Day", "Shader Day", "Golden Dusk", "Aurora Sky", "Sakura Dusk", "Galaxy Night", "Stormfront"));
	public final NumberSetting clouds = addSetting(new NumberSetting("Облака", "Плотность объёмных FBM облаков", 1.0, 0.0, 2.0, 0.1));
	public final NumberSetting stars = addSetting(new NumberSetting("Звёзды / Галактика", "Яркость ночного неба и Млечного пути", 1.1, 0.0, 2.0, 0.1));
	public final NumberSetting sunGlow = addSetting(new NumberSetting("Корона солнца", "Рассеяние и свечение вокруг светил", 1.1, 0.2, 2.0, 0.1));
	public final NumberSetting fogBlend = addSetting(new NumberSetting("Слияние", "Плавность перехода горизонта в туман", 0.85, 0.0, 1.0, 0.05));
	public final BooleanSetting replaceVanillaStars = addSetting(new BooleanSetting("Заменить ваниль-звёзды", "Скрывать квадратные ванильные звёзды ради шейдерных", true));

	private static final int YAW_SEGS = 32;
	private static final int PITCH_SEGS = 16;
	private static final int VERTEX_COUNT = YAW_SEGS * PITCH_SEGS * 6;

	private GpuBuffer skyDomeBuffer;

	public CineSkyModule() {
		super("CineSky", "Шейдерное GLSL-небо: объёмные облака, корона солнца, Млечный путь и аврора", Category.WORLD, false);
	}

	@Override
	protected void onDisable() {
		releaseBuffer();
	}

	private void releaseBuffer() {
		if (skyDomeBuffer != null) {
			try {
				skyDomeBuffer.close();
			} catch (Exception ignored) {}
			skyDomeBuffer = null;
		}
	}

	private void ensureSkyDomeBuffer() {
		if (skyDomeBuffer != null && !skyDomeBuffer.isClosed()) return;
		int byteSize = VERTEX_COUNT * VertexFormats.POSITION.getVertexSize();
		float radius = 380.0f;
		try (BufferAllocator alloc = BufferAllocator.fixedSized(byteSize)) {
			BufferBuilder bb = new BufferBuilder(alloc, VertexFormat.DrawMode.TRIANGLES, VertexFormats.POSITION);
			for (int j = 0; j < PITCH_SEGS; j++) {
				double p0 = -Math.PI * 0.5 + Math.PI * (j / (double) PITCH_SEGS);
				double p1 = -Math.PI * 0.5 + Math.PI * ((j + 1) / (double) PITCH_SEGS);
				float y0 = (float) Math.sin(p0) * radius;
				float y1 = (float) Math.sin(p1) * radius;
				float r0 = (float) Math.cos(p0) * radius;
				float r1 = (float) Math.cos(p1) * radius;

				for (int i = 0; i < YAW_SEGS; i++) {
					double a0 = Math.PI * 2.0 * (i / (double) YAW_SEGS);
					double a1 = Math.PI * 2.0 * ((i + 1) / (double) YAW_SEGS);
					float c0 = (float) Math.cos(a0);
					float s0 = (float) Math.sin(a0);
					float c1 = (float) Math.cos(a1);
					float s1 = (float) Math.sin(a1);

					float x00 = c0 * r0, z00 = s0 * r0;
					float x10 = c1 * r0, z10 = s1 * r0;
					float x01 = c0 * r1, z01 = s0 * r1;
					float x11 = c1 * r1, z11 = s1 * r1;

					bb.vertex(x00, y0, z00);
					bb.vertex(x01, y1, z01);
					bb.vertex(x11, y1, z11);

					bb.vertex(x00, y0, z00);
					bb.vertex(x11, y1, z11);
					bb.vertex(x10, y0, z10);
				}
			}
			try (BuiltBuffer built = bb.end()) {
				skyDomeBuffer = RenderSystem.getDevice().createBuffer(
					() -> "pupsvisuals_cine_sky_dome",
					GpuBuffer.USAGE_VERTEX,
					built.getBuffer()
				);
			}
		}
	}

	private int resolvePresetIndex() {
		return switch (preset.getValue()) {
			case "Golden Dusk" -> 1;
			case "Aurora Sky" -> 2;
			case "Sakura Dusk" -> 3;
			case "Galaxy Night" -> 4;
			case "Stormfront" -> 5;
			default -> 0;
		};
	}

	public boolean renderShaderSky(float sunAngleRad, float rainGradient) {
		if (!isEnabled() || PupsPipelines.CINE_SKY == null) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || mc.world == null) return false;
		if (mc.world.getRegistryKey() != net.minecraft.world.World.OVERWORLD) return false;

		ensureSkyDomeBuffer();
		if (skyDomeBuffer == null || skyDomeBuffer.isClosed()) return false;

		// Align solar corona direction identically to SkyRendering.renderCelestialBodies
		Vector3f sunDir = new Vector3f(0.0f, 1.0f, 0.0f)
			.rotateX(sunAngleRad)
			.rotateY((float) (-Math.PI * 0.5))
			.normalize();

		float timeSec = (System.currentTimeMillis() % 3600000L) * 0.001f;
		Matrix4f params = new Matrix4f().zero();
		params.m00(timeSec);
		params.m01((float) resolvePresetIndex());
		params.m02(clouds.getFloat());
		params.m03(stars.getFloat());
		params.m10(sunGlow.getFloat());
		params.m11(Math.max(0.0f, Math.min(1.0f, rainGradient)));
		params.m12(fogBlend.getFloat());

		GpuBufferSlice dynUniforms = RenderSystem.getDynamicUniforms().write(
			RenderSystem.getModelViewMatrix(),
			new Vector4f(1.0f, 1.0f, 1.0f, 1.0f),
			sunDir,
			params
		);

		Framebuffer fb = mc.getFramebuffer();
		GpuTextureView colorView = fb.getColorAttachmentView();
		GpuTextureView depthView = fb.getDepthAttachmentView();
		if (colorView == null) return false;

		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
			() -> "pupsvisuals_cine_sky",
			colorView,
			OptionalInt.empty(),
			depthView,
			OptionalDouble.empty()
		)) {
			pass.setPipeline(PupsPipelines.CINE_SKY);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", dynUniforms);
			pass.setVertexBuffer(0, skyDomeBuffer);
			pass.draw(0, VERTEX_COUNT);
		}
		return true;
	}
}
