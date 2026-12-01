package dev.pupsvisuals.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import dev.pupsvisuals.PupsVisuals;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.UniformType;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.Identifier;

public final class PupsPipelines {
	private PupsPipelines() {}

	public static final VertexFormat SDF_FORMAT = VertexFormat.builder()
		.add("Position", VertexFormatElement.POSITION)
		.add("Color", VertexFormatElement.COLOR)
		.add("UV0", VertexFormatElement.UV0)
		.add("UV1", VertexFormatElement.UV1)
		.add("UV2", VertexFormatElement.UV2)
		.build();

	public static RenderPipeline SDF_RECT;
	public static RenderPipeline SDF_CIRCLE;
	public static RenderPipeline IOS_WALLPAPER;
	public static RenderPipeline CINE_SKY;
	public static RenderPipeline WORLD_POST;
	public static RenderPipeline WORLD_QUADS;
	public static RenderPipeline WORLD_QUADS_THROUGH;

	public static RenderLayer WORLD_QUADS_LAYER;
	public static RenderLayer WORLD_QUADS_THROUGH_LAYER;

	private static boolean registered = false;

	public static void init() {
		if (registered) return;
		registered = true;

		SDF_RECT = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/sdf_rect"))
				.withVertexShader(Identifier.of(PupsVisuals.MOD_ID, "core/sdf_rect"))
				.withFragmentShader(Identifier.of(PupsVisuals.MOD_ID, "core/sdf_rect"))
				.withBlend(BlendFunction.TRANSLUCENT)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false)
				.withCull(false)
				.withVertexFormat(SDF_FORMAT, VertexFormat.DrawMode.QUADS)
				.build()
		);

		SDF_CIRCLE = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/sdf_circle"))
				.withVertexShader(Identifier.of(PupsVisuals.MOD_ID, "core/sdf_circle"))
				.withFragmentShader(Identifier.of(PupsVisuals.MOD_ID, "core/sdf_circle"))
				.withBlend(BlendFunction.TRANSLUCENT)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false)
				.withCull(false)
				.withVertexFormat(SDF_FORMAT, VertexFormat.DrawMode.QUADS)
				.build()
		);

		IOS_WALLPAPER = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.TRANSFORMS_AND_PROJECTION_SNIPPET)
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/ios_wallpaper"))
				.withVertexShader(Identifier.of(PupsVisuals.MOD_ID, "core/ios_wallpaper"))
				.withFragmentShader(Identifier.of(PupsVisuals.MOD_ID, "core/ios_wallpaper"))
				.withBlend(BlendFunction.TRANSLUCENT)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false)
				.withCull(false)
				.withVertexFormat(SDF_FORMAT, VertexFormat.DrawMode.QUADS)
				.build()
		);

		CINE_SKY = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.TRANSFORMS_PROJECTION_FOG_SNIPPET)
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/cine_sky"))
				.withVertexShader(Identifier.of(PupsVisuals.MOD_ID, "core/cine_sky"))
				.withFragmentShader(Identifier.of(PupsVisuals.MOD_ID, "core/cine_sky"))
				.withDepthWrite(false)
				.withCull(false)
				.withVertexFormat(VertexFormats.POSITION, VertexFormat.DrawMode.TRIANGLES)
				.build()
		);

		WORLD_POST = RenderPipelines.register(
			RenderPipeline.builder()
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/world_post"))
				.withVertexShader(Identifier.of(PupsVisuals.MOD_ID, "core/world_post"))
				.withFragmentShader(Identifier.of(PupsVisuals.MOD_ID, "core/world_post"))
				.withSampler("InSampler")
				.withUniform("PostConfig", UniformType.UNIFORM_BUFFER)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false)
				.withCull(false)
				.withoutBlend()
				.withVertexFormat(VertexFormats.EMPTY, VertexFormat.DrawMode.TRIANGLES)
				.build()
		);

		WORLD_QUADS = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/world_quads"))
				.withBlend(BlendFunction.TRANSLUCENT)
				.withDepthWrite(false)
				.withCull(false)
				.withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS)
				.build()
		);

		WORLD_QUADS_THROUGH = RenderPipelines.register(
			RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
				.withLocation(Identifier.of(PupsVisuals.MOD_ID, "pipeline/world_quads_through"))
				.withBlend(BlendFunction.TRANSLUCENT)
				.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
				.withDepthWrite(false)
				.withCull(false)
				.withVertexFormat(VertexFormats.POSITION_COLOR, VertexFormat.DrawMode.QUADS)
				.build()
		);

		WORLD_QUADS_LAYER = RenderLayer.of(
			"pupsvisuals_world_quads",
			RenderSetup.builder(WORLD_QUADS).translucent().expectedBufferSize(65536).build()
		);

		WORLD_QUADS_THROUGH_LAYER = RenderLayer.of(
			"pupsvisuals_world_quads_through",
			RenderSetup.builder(WORLD_QUADS_THROUGH).translucent().expectedBufferSize(32768).build()
		);
	}
}
