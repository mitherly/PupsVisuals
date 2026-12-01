package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.render.RenderStateBridge;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.joml.Vector3f;
import org.joml.Vector3fc;

public class SunFlareModule extends Module {
	public final NumberSetting intensity = addSetting(new NumberSetting("Яркость", "Интенсивность солнечного свечения", 0.90, 0.25, 1.80, 0.05));
	public final NumberSetting haloScale = addSetting(new NumberSetting("Размер ореола", "Масштаб короны и колец бликов", 1.0, 0.5, 2.0, 0.1));
	public final BooleanSetting lensRings = addSetting(new BooleanSetting("Блики линзы", "Кинематографичные оптические кольца на экране", true));
	public final BooleanSetting warmTint = addSetting(new BooleanSetting("Золотой свет", "Тёплое золотистое сияние вместо темы", true));

	private float smoothVisibility = 0.0f;
	private long lastUpdateNanos = System.nanoTime();

	public SunFlareModule() {
		super("SunFlare", "Мягкое солнечное гало и кинематографичные блики объектива с проверкой преград", Category.WORLD, false);
	}

	public void renderOverlay(DrawContext ctx, int sw, int sh) {
		if (!isEnabled()) {
			smoothVisibility = 0.0f;
			return;
		}
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null || mc.world.getRegistryKey() != World.OVERWORLD) return;

		long nowNanos = System.nanoTime();
		float dt = Math.min(0.05f, (nowNanos - lastUpdateNanos) / 1_000_000_000.0f);
		lastUpdateNanos = nowNanos;

		float sunAngle = RenderStateBridge.sunAngleRad;
		Vector3f sunDir = new Vector3f(0.0f, 1.0f, 0.0f)
			.rotateX(sunAngle)
			.rotateY((float) (-Math.PI * 0.5))
			.normalize();

		float rain = MathHelper.clamp(mc.world.getRainGradient(1.0f), 0.0f, 1.0f);
		float heightAlpha = MathHelper.clamp((sunDir.y + 0.12f) / 0.28f, 0.0f, 1.0f);

		Camera cam = mc.gameRenderer.getCamera();
		Vector3fc forward = cam.getHorizontalPlane();
		Vector3fc up = cam.getVerticalPlane();
		Vector3f right = new Vector3f(forward).cross(up).normalize();

		float dz = sunDir.dot(forward);
		float targetVis = 0.0f;
		if (dz > 0.15f && heightAlpha > 0.02f && rain < 0.92f) {
			Vec3d eye = mc.player.getEyePos();
			Vec3d rayEnd = eye.add(sunDir.x * 160.0, sunDir.y * 160.0, sunDir.z * 160.0);
			HitResult hit = mc.world.raycast(new RaycastContext(
				eye, rayEnd, RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, mc.player
			));
			if (hit.getType() == HitResult.Type.MISS) {
				targetVis = heightAlpha * (1.0f - rain * 0.85f) * MathHelper.clamp((dz - 0.15f) / 0.25f, 0.0f, 1.0f);
			}
		}

		smoothVisibility += (targetVis - smoothVisibility) * Math.min(1.0f, dt * 11.0f);
		if (smoothVisibility <= 0.01f || dz <= 0.05f) return;

		float fovDeg = MathHelper.clamp(RenderStateBridge.latestFovDeg, 25.0f, 120.0f);
		double tanY = Math.tan(Math.toRadians(fovDeg * 0.5));
		double aspect = sw / (double) Math.max(1, sh);
		double tanX = tanY * aspect;

		float dx = sunDir.dot(right);
		float dy = sunDir.dot(up);
		float sx = (float) (sw * (0.5 + 0.5 * (dx / (dz * tanX))));
		float sy = (float) (sh * (0.5 - 0.5 * (dy / (dz * tanY))));

		if (sx < -sw * 0.6f || sx > sw * 1.6f || sy < -sh * 0.6f || sy > sh * 1.6f) return;

		float str = intensity.getFloat() * smoothVisibility;
		float scale = haloScale.getFloat();
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int baseCol = warmTint.isEnabled() ? 0xFFFFD898 : theme.getAccent(0);
		int secCol = warmTint.isEnabled() ? 0xFFFFAE63 : theme.getAccent(16);

		// Primary multi-layered solar corona
		Render2D.circle(ctx, sx, sy, 68.0f * scale, ColorUtils.withAlpha(baseCol, Math.round(28 * str)));
		Render2D.circle(ctx, sx, sy, 34.0f * scale, ColorUtils.withAlpha(0xFFFFF4DC, Math.round(52 * str)));
		Render2D.circle(ctx, sx, sy, 13.0f * scale, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(85 * str)));

		if (lensRings.isEnabled()) {
			float cx = sw * 0.5f;
			float cy = sh * 0.5f;
			float vx = cx - sx;
			float vy = cy - sy;

			// Optical bokeh / flare chain across screen diagonal
			float[] tPos = {0.42f, 0.78f, 1.24f, 1.62f, 2.05f};
			float[] radii = {10.0f, 18.0f, 7.5f, 24.0f, 14.0f};
			int[] cols = {baseCol, secCol, 0xFF9DE6FF, baseCol, 0xFFE9BAFF};

			for (int i = 0; i < tPos.length; i++) {
				float fx = sx + vx * tPos[i];
				float fy = sy + vy * tPos[i];
				float r = radii[i] * scale;
				int a = Math.round((i % 2 == 0 ? 30 : 20) * str);
				Render2D.circle(ctx, fx, fy, r, ColorUtils.withAlpha(cols[i], a));
				if (i == 1 || i == 3) {
					Render2D.ring(ctx, fx, fy, r, 1.1f, ColorUtils.withAlpha(cols[i], Math.round(38 * str)));
				}
			}
		}
	}
}
