package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.RenderStateBridge;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public class HorizonRaysModule extends Module {
	public final NumberSetting intensity = addSetting(new NumberSetting("Яркость", "Плотность солнечных лучей на горизонте", 0.85, 0.2, 1.8, 0.05));
	public final NumberSetting shafts = addSetting(new NumberSetting("Число лучей", "Количество объёмных световых лучей", 7.0, 3.0, 12.0, 1.0));
	public final BooleanSetting goldenDuskBoost = addSetting(new BooleanSetting("Акцент заката", "Усиливать золотые лучи на закате и рассвете", true));

	private float skyVisibility = 0.0f;

	public HorizonRaysModule() {
		super("HorizonRays", "Мягкие объёмные лучи света и дымка у горизонта со стороны солнца", Category.WORLD, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null || mc.world.getRegistryKey() != World.OVERWORLD) return;

		BlockPos eyeBlock = BlockPos.ofFloored(mc.player.getEyePos());
		boolean openSky = mc.world.isSkyVisible(eyeBlock) || mc.world.isSkyVisible(eyeBlock.up(2));
		skyVisibility += ((openSky ? 1.0f : 0.0f) - skyVisibility) * 0.08f;
		if (skyVisibility <= 0.02f) return;

		float sunAngle = RenderStateBridge.sunAngleRad;
		Vector3f sunDir = new Vector3f(0.0f, 1.0f, 0.0f)
			.rotateX(sunAngle)
			.rotateY((float) (-Math.PI * 0.5))
			.normalize();

		float sunAbove = MathHelper.clamp((sunDir.y + 0.18f) / 0.35f, 0.0f, 1.0f);
		float rain = MathHelper.clamp(mc.world.getRainGradient(1.0f), 0.0f, 1.0f);
		float vis = skyVisibility * sunAbove * (1.0f - rain * 0.82f);
		if (vis <= 0.03f) return;

		// Golden hour multiplier near horizon
		float dusk = 1.0f - MathHelper.clamp(Math.abs(sunDir.y - 0.12f) / 0.48f, 0.0f, 1.0f);
		float boost = goldenDuskBoost.isEnabled() ? (1.0f + dusk * 0.75f) : 1.0f;
		float strength = intensity.getFloat() * vis * boost;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int horizonCol = goldenDuskBoost.isEnabled()
			? ColorUtils.lerp(theme.getAccent(8), 0xFFFFC978, 0.72f)
			: theme.getAccent(0);

		VertexConsumer vc = consumers.getBuffer(PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();

		Vector3f horiz = new Vector3f(sunDir.x, 0.0f, sunDir.z);
		if (horiz.lengthSquared() < 1e-4f) horiz.set(1.0f, 0.0f, 0.0f);
		horiz.normalize();
		Vector3f side = new Vector3f(-horiz.z, 0.0f, horiz.x).normalize();

		float dist = 96.0f;
		int count = shafts.getInt();
		double time = (System.currentTimeMillis() % 60000L) * 0.001;

		for (int i = 0; i < count; i++) {
			float norm = count <= 1 ? 0.0f : (i / (float) (count - 1) - 0.5f) * 2.0f;
			float wave = (float) Math.sin(time * 0.55 + i * 1.37) * 0.08f;
			float lateral = (norm * 42.0f) + wave * 12.0f;
			float topW = 5.5f + (i % 3) * 1.4f;
			float botW = topW * 2.35f;

			float cx = horiz.x * dist + side.x * lateral;
			float cz = horiz.z * dist + side.z * lateral;
			float topY = MathHelper.clamp(sunDir.y, 0.06f, 0.85f) * dist + 14.0f;
			float botY = -12.0f;

			// Slight diagonal tilt away from zenith
			float botShift = norm * 16.0f;
			float bx = cx + side.x * botShift;
			float bz = cz + side.z * botShift;

			int topAlpha = Math.round(MathHelper.clamp(28 * strength * (1.0f - Math.abs(norm) * 0.45f), 0.0f, 65.0f));
			int topC = ColorUtils.withAlpha(ColorUtils.brighten(horizonCol, 0.45f), topAlpha);
			int botC = ColorUtils.withAlpha(horizonCol, 0);

			vc.vertex(mat, cx - side.x * topW, topY, cz - side.z * topW).color(topC);
			vc.vertex(mat, bx - side.x * botW, botY, bz - side.z * botW).color(botC);
			vc.vertex(mat, bx + side.x * botW, botY, bz + side.z * botW).color(botC);
			vc.vertex(mat, cx + side.x * topW, topY, cz + side.z * topW).color(topC);
		}
	}
}
