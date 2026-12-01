package dev.pupsvisuals.render;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.ColorGradingModule;
import dev.pupsvisuals.module.impl.world.MotionBlurModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalInt;

public final class PostShaderRenderer {
	private static final int UBO_SIZE = 48; // 3 * vec4 (std140)
	private static GpuTexture copyTexture;
	private static GpuTextureView copyView;
	private static int copyWidth = -1;
	private static int copyHeight = -1;
	private static GpuBuffer uniformBuffer;
	private static final ByteBuffer CPU_BUF = ByteBuffer.allocateDirect(UBO_SIZE).order(ByteOrder.nativeOrder());

	private PostShaderRenderer() {}

	public static void applyWorldPost() {
		if (PupsPipelines.WORLD_POST == null) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;

		MotionBlurModule mb = app.getModuleManager().get(MotionBlurModule.class);
		ColorGradingModule cg = app.getModuleManager().get(ColorGradingModule.class);

		boolean useMb = mb != null && mb.isEnabled();
		boolean useCg = cg != null && cg.isEnabled();
		if (!useMb && !useCg) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc == null || mc.world == null || mc.player == null) return;
		Framebuffer fb = mc.getFramebuffer();
		if (fb == null) return;
		GpuTexture mainColor = fb.getColorAttachment();
		GpuTextureView mainView = fb.getColorAttachmentView();
		if (mainColor == null || mainView == null || mainColor.isClosed()) return;

		int w = Math.max(1, mainColor.getWidth(0));
		int h = Math.max(1, mainColor.getHeight(0));
		ensureResources(w, h);
		if (copyTexture == null || copyView == null || uniformBuffer == null || uniformBuffer.isClosed()) return;

		float blurX = 0.0f;
		float blurY = 0.0f;
		float radial = 0.0f;
		float samples = 1.0f;
		if (useMb) {
			float[] blur = mb.computeFrameVelocity();
			blurX = blur[0];
			blurY = blur[1];
			radial = blur[2];
			samples = blur[3];
		}

		float sat = 1.0f;
		float contrast = 1.0f;
		float warmth = 0.0f;
		float aces = 0.0f;
		float vibrance = 0.0f;
		float vignette = 0.0f;
		float lift = 0.0f;
		if (useCg) {
			float[] g = cg.resolveShaderParams();
			sat = g[0];
			contrast = g[1];
			warmth = g[2];
			aces = g[3];
			vibrance = g[4];
			vignette = g[5];
			lift = g[6];
		}

		// Skip pass entirely if motion blur is enabled alone and velocity is near zero
		if (!useCg && Math.hypot(blurX, blurY) + Math.abs(radial) < 0.0003f) {
			return;
		}

		CPU_BUF.clear();
		CPU_BUF.putFloat(blurX).putFloat(blurY).putFloat(radial).putFloat(samples);
		CPU_BUF.putFloat(sat).putFloat(contrast).putFloat(warmth).putFloat(aces);
		CPU_BUF.putFloat(vibrance).putFloat(vignette).putFloat(lift).putFloat(useCg ? 1.0f : 0.0f);
		CPU_BUF.flip();

		CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
		encoder.copyTextureToTexture(mainColor, copyTexture, 0, 0, 0, 0, 0, w, h);
		encoder.writeToBuffer(uniformBuffer.slice(), CPU_BUF);

		try (RenderPass pass = encoder.createRenderPass(() -> "pupsvisuals_world_post", mainView, OptionalInt.empty())) {
			pass.setPipeline(PupsPipelines.WORLD_POST);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("PostConfig", uniformBuffer);
			pass.bindTexture("InSampler", copyView, RenderSystem.getSamplerCache().get(FilterMode.LINEAR));
			pass.draw(0, 3);
		}
	}

	private static void ensureResources(int w, int h) {
		GpuDevice device = RenderSystem.getDevice();
		if (uniformBuffer == null || uniformBuffer.isClosed()) {
			uniformBuffer = device.createBuffer(
				() -> "pupsvisuals_post_ubo",
				GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
				UBO_SIZE
			);
		}
		if (copyTexture == null || copyTexture.isClosed() || copyWidth != w || copyHeight != h) {
			if (copyView != null) {
				try { copyView.close(); } catch (Exception ignored) {}
				copyView = null;
			}
			if (copyTexture != null) {
				try { copyTexture.close(); } catch (Exception ignored) {}
				copyTexture = null;
			}
			copyWidth = w;
			copyHeight = h;
			copyTexture = device.createTexture(
				() -> "pupsvisuals_post_copy",
				GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
				TextureFormat.RGBA8,
				w, h, 1, 1
			);
			copyView = device.createTextureView(copyTexture);
		}
	}
}
