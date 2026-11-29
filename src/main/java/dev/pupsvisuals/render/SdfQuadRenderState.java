package dev.pupsvisuals.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.TextureSetup;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;

public record SdfQuadRenderState(
	RenderPipeline pipeline,
	Matrix3x2fc pose,
	float x0,
	float y0,
	float x1,
	float y1,
	float uvX0,
	float uvY0,
	float uvX1,
	float uvY1,
	int colTopLeft,
	int colBottomLeft,
	int colBottomRight,
	int colTopRight,
	int uv1u,
	int uv1v,
	int uv2u,
	int uv2v,
	ScreenRect scissorArea,
	ScreenRect bounds
) implements SimpleGuiElementRenderState {

	public static SdfQuadRenderState create(
		RenderPipeline pipeline,
		Matrix3x2fc pose,
		float x0,
		float y0,
		float x1,
		float y1,
		float uvX0,
		float uvY0,
		float uvX1,
		float uvY1,
		int colTopLeft,
		int colBottomLeft,
		int colBottomRight,
		int colTopRight,
		int uv1u,
		int uv1v,
		int uv2u,
		int uv2v,
		ScreenRect scissorArea
	) {
		Matrix3x2f snapshot = new Matrix3x2f(pose);
		int bx = (int) Math.floor(Math.min(x0, x1));
		int by = (int) Math.floor(Math.min(y0, y1));
		int bw = (int) Math.ceil(Math.abs(x1 - x0)) + 1;
		int bh = (int) Math.ceil(Math.abs(y1 - y0)) + 1;
		ScreenRect transformed = new ScreenRect(bx, by, bw, bh).transformEachVertex(snapshot);
		ScreenRect bounds = scissorArea != null ? scissorArea.intersection(transformed) : transformed;
		return new SdfQuadRenderState(
			pipeline,
			snapshot,
			x0, y0, x1, y1,
			uvX0, uvY0, uvX1, uvY1,
			colTopLeft, colBottomLeft, colBottomRight, colTopRight,
			uv1u, uv1v, uv2u, uv2v,
			scissorArea,
			bounds
		);
	}

	@Override
	public TextureSetup textureSetup() {
		return TextureSetup.empty();
	}

	@Override
	public void setupVertices(VertexConsumer vertices) {
		vertices.vertex(pose, x0, y0).color(colTopLeft).texture(uvX0, uvY0).overlay(uv1u, uv1v).light(uv2u, uv2v);
		vertices.vertex(pose, x0, y1).color(colBottomLeft).texture(uvX0, uvY1).overlay(uv1u, uv1v).light(uv2u, uv2v);
		vertices.vertex(pose, x1, y1).color(colBottomRight).texture(uvX1, uvY1).overlay(uv1u, uv1v).light(uv2u, uv2v);
		vertices.vertex(pose, x1, y0).color(colTopRight).texture(uvX1, uvY0).overlay(uv1u, uv1v).light(uv2u, uv2v);
	}
}
