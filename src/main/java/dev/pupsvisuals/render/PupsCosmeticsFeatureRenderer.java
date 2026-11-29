package dev.pupsvisuals.render;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.CosmeticsModule;
import dev.pupsvisuals.util.CapeManager;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class PupsCosmeticsFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
	private static final Identifier COSMETICS_TEX = Identifier.of(PupsVisuals.MOD_ID, "textures/cosmetics.png");
	private static final int[] CAPE_SEG_Y = { 0, 3, 6, 9, 12 };
	private static final int[] CAPE_SEG_H = { 3, 3, 3, 3, 4 };

	private final ModelPart leftWingMain, leftWingAccent, rightWingMain, rightWingAccent;
	private final ModelPart demonHornsBase, demonHornsTip;
	private final ModelPart catEarsOuter, catEarsInner;
	private final ModelPart cyberCrownRing, cyberCrownSpires;
	private final ModelPart samuraiHatBrim, samuraiHatTop;
	private final ModelPart haloOuterRing, haloInnerRing;
	private final ModelPart oniMaskPlate, oniMaskFangs;
	private final ModelPart katanaScabbard, katanaHilt;
	private final ModelPart[] pvCapeSegs = new ModelPart[5];
	private final ModelPart capeTrim, capeLogoPlate;
	private final ModelPart[] mcCapeSegs = new ModelPart[5];
	private final ModelPart[] fullArtCapeSegs = new ModelPart[5];
	private final ModelPart droneCore, droneRing;
	private final ModelPart orbitBlade, orbitHilt;
	private final ModelPart claudeBadgeBacking, claudeStarburst, claudeCore;

	public PupsCosmeticsFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
		super(context);
		ModelPart wings = TexturedModelData.of(buildWingsModel(), 64, 64).createModel();
		this.leftWingMain = wings.getChild("left_main");
		this.leftWingAccent = wings.getChild("left_accent");
		this.rightWingMain = wings.getChild("right_main");
		this.rightWingAccent = wings.getChild("right_accent");

		ModelPart horns = TexturedModelData.of(buildDemonHornsModel(), 64, 64).createModel();
		this.demonHornsBase = horns.getChild("base");
		this.demonHornsTip = horns.getChild("tips");

		ModelPart ears = TexturedModelData.of(buildCatEarsModel(), 64, 64).createModel();
		this.catEarsOuter = ears.getChild("outer");
		this.catEarsInner = ears.getChild("inner");

		ModelPart crown = TexturedModelData.of(buildCyberCrownModel(), 64, 64).createModel();
		this.cyberCrownRing = crown.getChild("ring");
		this.cyberCrownSpires = crown.getChild("spires");

		ModelPart samurai = TexturedModelData.of(buildSamuraiHatModel(), 64, 64).createModel();
		this.samuraiHatBrim = samurai.getChild("brim");
		this.samuraiHatTop = samurai.getChild("top");

		ModelPart halo = TexturedModelData.of(buildHaloModel(), 64, 64).createModel();
		this.haloOuterRing = halo.getChild("outer_ring");
		this.haloInnerRing = halo.getChild("inner_ring");

		ModelPart oni = TexturedModelData.of(buildOniMaskModel(), 64, 64).createModel();
		this.oniMaskPlate = oni.getChild("plate");
		this.oniMaskFangs = oni.getChild("fangs");

		ModelPart claude = TexturedModelData.of(buildClaudeBackModel(), 64, 64).createModel();
		this.claudeBadgeBacking = claude.getChild("backing");
		this.claudeStarburst = claude.getChild("starburst");
		this.claudeCore = claude.getChild("core");

		ModelPart katana = TexturedModelData.of(buildKatanaModel(), 64, 64).createModel();
		this.katanaScabbard = katana.getChild("scabbard");
		this.katanaHilt = katana.getChild("hilt");

		ModelPart cape = TexturedModelData.of(buildCapeModel(), 64, 64).createModel();
		for (int i = 0; i < 5; i++) {
			this.pvCapeSegs[i] = cape.getChild("seg_" + i);
		}
		this.capeTrim = cape.getChild("trim");
		this.capeLogoPlate = cape.getChild("logo_plate");

		ModelPart mcCape = TexturedModelData.of(buildSegmentedTexturedCape(1, 1), 64, 32).createModel();
		ModelPart artCape = TexturedModelData.of(buildSegmentedTexturedCape(0, 0), 10, 16).createModel();
		for (int i = 0; i < 5; i++) {
			this.mcCapeSegs[i] = mcCape.getChild("seg_" + i);
			this.fullArtCapeSegs[i] = artCape.getChild("seg_" + i);
		}

		ModelPart drone = TexturedModelData.of(buildDroneModel(), 64, 64).createModel();
		this.droneCore = drone.getChild("core");
		this.droneRing = drone.getChild("ring");

		ModelPart blade = TexturedModelData.of(buildOrbitBladeModel(), 64, 64).createModel();
		this.orbitBlade = blade.getChild("blade");
		this.orbitHilt = blade.getChild("hilt");
	}

	@Override
	public void render(
		MatrixStack matrices,
		OrderedRenderCommandQueue queue,
		int light,
		PlayerEntityRenderState state,
		float limbAngle,
		float limbDistance
	) {
		if (state.invisible || state.spectator) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CosmeticsModule mod = app.getModuleManager().get(CosmeticsModule.class);
		if (mod == null || !mod.isEnabled()) return;

		MinecraftClient mc = MinecraftClient.getInstance();
		if (!mod.firstPerson.isEnabled() && (mc.player == null || state.id != mc.player.getId())) {
			return;
		}

		ThemeManager theme = app.getThemeManager();
		int c1 = mod.syncTheme.isEnabled() ? theme.getPrimary() : mod.customColor.getEffectiveColor();
		int c2 = mod.syncTheme.isEnabled() ? theme.getSecondary() : ColorUtils.lerp(c1, 0xFFFFFFFF, 0.35f);
		float s = mod.scale.getFloat();
		int finalLight = mod.emissive.isEnabled() ? LightmapTextureManager.MAX_LIGHT_COORDINATE : light;
		RenderLayer layer = mod.emissive.isEnabled()
			? RenderLayers.entityTranslucentEmissive(COSMETICS_TEX)
			: RenderLayers.entityCutoutNoCull(COSMETICS_TEX);

		double time = (System.currentTimeMillis() % 120000L) * 0.001;
		float wave = (float) (0.5 + 0.5 * Math.sin(time * 1.8));
		int colPrimary = ColorUtils.withAlpha(ColorUtils.lerp(c1, c2, wave * 0.4f), 245);
		int colAccent = ColorUtils.withAlpha(ColorUtils.lerp(c2, 0xFFFFFFFF, 0.20f), 255);
		boolean capeWave = mod.capeWavePhysics.isEnabled();

		switch (mod.mode.getValue()) {
			case "Angel Wings" -> renderWings(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, time);
			case "Demon Horns" -> renderHeadDual(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, demonHornsBase, demonHornsTip, 0.0f);
			case "Cat Ears" -> renderHeadDual(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, catEarsOuter, catEarsInner, 0.0f);
			case "Cyber Crown" -> renderHeadDual(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, cyberCrownRing, cyberCrownSpires, (float) (time * 0.85));
			case "Samurai Hat" -> renderHeadDual(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, samuraiHatBrim, samuraiHatTop, 0.0f);
			case "Angel Halo" -> renderHalo(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, time);
			case "Oni Mask" -> renderHeadDual(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, oniMaskPlate, oniMaskFangs, 0.0f);
			case "Claude Back" -> renderClaudeBack(matrices, queue, finalLight, state, layer, s, mod, colPrimary, colAccent, wave, time);
			case "Katana Back" -> renderKatanaBack(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent);
			case "PV Glass Cape" -> renderPvCape(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, capeWave, time);
			case "Custom Cape" -> renderCustomCape(matrices, queue, finalLight, state, s, mod, capeWave, time);
			case "Orbiting Blades" -> renderOrbitingBlades(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, time);
			case "Companion Drone" -> renderCompanionDrone(matrices, queue, finalLight, state, layer, s, colPrimary, colAccent, time);
			default -> {}
		}
	}

	private void applyCapeRootTransform(MatrixStack matrices, PlayerEntityRenderState state, float scale) {
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().body.applyTransform(matrices);
		matrices.translate(0.0f, 0.0f, 0.145f);
		if (state.sneaking) {
			matrices.translate(0.0f, 0.08f, 0.0f);
		}
		float rotX = (6.0f + state.field_53537 * 0.5f + state.field_53536) * (float) (Math.PI / 180.0);
		float rotZ = (state.field_53538 * 0.5f) * (float) (Math.PI / 180.0);
		matrices.multiply(RotationAxis.POSITIVE_X.rotation(rotX));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotation(rotZ));
		if (Math.abs(scale - 1.0f) > 0.005f) {
			matrices.scale(scale, scale, scale);
		}
	}

	private void renderHeadDual(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colMain, int colAccent, ModelPart mainPart, ModelPart accentPart, float spinRad
	) {
		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().head.applyTransform(matrices);
		if (Math.abs(scale - 1.0f) > 0.005f) {
			matrices.scale(scale, scale, scale);
		}
		if (spinRad != 0.0f) {
			matrices.multiply(RotationAxis.POSITIVE_Y.rotation(spinRad));
		}
		queue.submitModelPart(mainPart, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colMain, null, state.outlineColor);
		queue.submitModelPart(accentPart, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		matrices.pop();
	}

	private void renderHalo(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colMain, int colAccent, double time
	) {
		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().head.applyTransform(matrices);
		float bob = (float) Math.sin(time * 2.4) * 0.025f;
		matrices.translate(0.0f, -0.68f + bob, 0.0f);
		if (Math.abs(scale - 1.0f) > 0.005f) {
			matrices.scale(scale, scale, scale);
		}
		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) (time * 1.1)));
		matrices.multiply(RotationAxis.POSITIVE_X.rotation(0.08f));
		queue.submitModelPart(this.haloOuterRing, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colMain, null, state.outlineColor);
		matrices.pop();

		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) (-time * 1.65)));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotation(-0.10f));
		queue.submitModelPart(this.haloInnerRing, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		matrices.pop();
		matrices.pop();
	}

	private void renderKatanaBack(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colMain, int colAccent
	) {
		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().body.applyTransform(matrices);
		matrices.translate(0.0f, 0.34f, 0.165f);
		if (Math.abs(scale - 1.0f) > 0.005f) {
			matrices.scale(scale, scale, scale);
		}
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(38.0f));
		queue.submitModelPart(this.katanaScabbard, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, ColorUtils.lerp(colMain, 0xFF111827, 0.55f), null, state.outlineColor);
		queue.submitModelPart(this.katanaHilt, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		matrices.pop();
	}

	private void renderPvCape(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colMain, int colAccent, boolean capeWave, double time
	) {
		matrices.push();
		applyCapeRootTransform(matrices, state, scale);

		int cloakBg = ColorUtils.withAlpha(ColorUtils.lerp(0xFF0A0E1A, colMain, 0.42f), 220);
		if (capeWave) {
			matrices.push();
			for (int i = 0; i < 5; i++) {
				float speedAmp = 1.0f + Math.min(2.2f, Math.abs(state.field_53537) * 0.05f);
				float segWave = (float) Math.sin(time * 3.8 * speedAmp - i * 0.85) * (2.6f * speedAmp);
				if (i > 0) {
					matrices.translate(0.0f, CAPE_SEG_H[i - 1] / 16.0f, 0.0f);
				}
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(segWave));
				queue.submitModelPart(this.pvCapeSegs[i], matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, cloakBg, null, state.outlineColor);
			}
			matrices.pop();
		} else {
			for (int i = 0; i < 5; i++) {
				matrices.push();
				matrices.translate(0.0f, CAPE_SEG_Y[i] / 16.0f, 0.0f);
				queue.submitModelPart(this.pvCapeSegs[i], matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, cloakBg, null, state.outlineColor);
				matrices.pop();
			}
		}

		queue.submitModelPart(this.capeTrim, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		RenderLayer logoLayer = RenderLayers.entityTranslucentEmissive(Render2D.LOGO_TEX);
		queue.submitModelPart(this.capeLogoPlate, matrices, logoLayer, light, OverlayTexture.DEFAULT_UV, null, false, false, 0xFFFFFFFF, null, 0);
		matrices.pop();
	}

	private void renderCustomCape(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		float scale, CosmeticsModule mod, boolean capeWave, double time
	) {
		CapeManager.LoadedCape cape = CapeManager.resolve(mod.customCapeFile.getValue());
		if (cape == null) return;

		RenderLayer layer = mod.emissive.isEnabled()
			? RenderLayers.entityTranslucentEmissive(cape.textureId())
			: RenderLayers.entityCutoutNoCull(cape.textureId());
		ModelPart[] segs = cape.mcCapeLayout() ? this.mcCapeSegs : this.fullArtCapeSegs;

		matrices.push();
		applyCapeRootTransform(matrices, state, scale);

		if (capeWave) {
			float speedAmp = 1.0f + Math.min(2.4f, Math.abs(state.field_53537) * 0.055f);
			for (int i = 0; i < 5; i++) {
				float segWave = (float) Math.sin(time * 4.1 * speedAmp - i * 0.85) * (2.8f * speedAmp);
				if (i > 0) {
					matrices.translate(0.0f, CAPE_SEG_H[i - 1] / 16.0f, 0.0f);
				}
				matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(segWave));
				queue.submitModelPart(segs[i], matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, 0xFFFFFFFF, null, state.outlineColor);
			}
		} else {
			for (int i = 0; i < 5; i++) {
				matrices.push();
				matrices.translate(0.0f, CAPE_SEG_Y[i] / 16.0f, 0.0f);
				queue.submitModelPart(segs[i], matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, 0xFFFFFFFF, null, state.outlineColor);
				matrices.pop();
			}
		}
		matrices.pop();
	}

	private void renderOrbitingBlades(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colMain, int colAccent, double time
	) {
		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().body.applyTransform(matrices);
		for (int i = 0; i < 3; i++) {
			double a = time * 2.1 + i * (Math.PI * 2.0 / 3.0);
			float radius = 0.62f * scale;
			float bob = (float) Math.sin(time * 3.0 + i * 2.0) * 0.08f;
			matrices.push();
			matrices.translate((float) Math.cos(a) * radius, 0.25f + bob, (float) Math.sin(a) * radius);
			matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) -a + 1.57f));
			matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(15.0f));
			float bs = 0.85f * scale;
			matrices.scale(bs, bs, bs);
			queue.submitModelPart(this.orbitBlade, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, i % 2 == 0 ? colMain : colAccent, null, state.outlineColor);
			queue.submitModelPart(this.orbitHilt, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, 0xFFE2E8F0, null, state.outlineColor);
			matrices.pop();
		}
		matrices.pop();
	}

	private void renderClaudeBack(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, CosmeticsModule mod, int colPrimary, int colAccent, float wave, double time
	) {
		boolean brand = mod.claudeBrandColors.isEnabled();
		int badgeCol = brand ? 0xFF1F1C1A : ColorUtils.lerp(colPrimary, 0xFF0F172A, 0.65f);
		int raysCol = brand ? ColorUtils.withAlpha(ColorUtils.lerp(0xFFD97757, 0xFFF29A76, wave * 0.65f), 255) : colAccent;
		int coreCol = brand ? ColorUtils.withAlpha(ColorUtils.lerp(0xFFF5B89E, 0xFFFFE4D6, wave), 255) : ColorUtils.withAlpha(ColorUtils.lerp(colAccent, 0xFFFFFFFF, 0.5f), 255);

		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().body.applyTransform(matrices);

		float floatZ = (float) Math.sin(time * 2.2) * 0.012f;
		matrices.translate(0.0f, 0.30f, 0.165f + floatZ);
		if (Math.abs(scale - 1.0f) > 0.005f) {
			matrices.scale(scale, scale, scale);
		}

		queue.submitModelPart(this.claudeBadgeBacking, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, badgeCol, null, state.outlineColor);

		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) (time * 0.55)));
		float pulse = 0.94f + 0.09f * (float) Math.sin(time * 3.1);
		matrices.scale(pulse, pulse, 1.0f);
		queue.submitModelPart(this.claudeStarburst, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, raysCol, null, state.outlineColor);
		matrices.pop();

		queue.submitModelPart(this.claudeCore, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, coreCol, null, state.outlineColor);
		matrices.pop();
	}

	private void renderWings(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colPrimary, int colAccent, double time
	) {
		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().body.applyTransform(matrices);

		float flap = (float) Math.sin(time * 2.6 + (state.field_53537 * 0.04)) * 0.14f;
		matrices.translate(0.0f, 0.08f, 0.16f);
		if (Math.abs(scale - 1.0f) > 0.005f) {
			matrices.scale(scale, scale, scale);
		}

		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Y.rotation(0.32f + flap));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotation(-0.08f));
		queue.submitModelPart(this.leftWingMain, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colPrimary, null, state.outlineColor);
		queue.submitModelPart(this.leftWingAccent, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		matrices.pop();

		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Y.rotation(-0.32f - flap));
		matrices.multiply(RotationAxis.POSITIVE_Z.rotation(0.08f));
		queue.submitModelPart(this.rightWingMain, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colPrimary, null, state.outlineColor);
		queue.submitModelPart(this.rightWingAccent, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		matrices.pop();

		matrices.pop();
	}

	private void renderCompanionDrone(
		MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
		RenderLayer layer, float scale, int colPrimary, int colAccent, double time
	) {
		matrices.push();
		this.getContextModel().getRootPart().applyTransform(matrices);
		this.getContextModel().body.applyTransform(matrices);

		double orbit = time * 1.45;
		float ox = 0.56f * scale + (float) Math.cos(orbit) * 0.09f;
		float oy = -0.22f + (float) Math.sin(time * 3.2) * 0.07f;
		float oz = 0.08f + (float) Math.sin(orbit) * 0.09f;

		matrices.translate(ox, oy, oz);
		if (Math.abs(scale - 1.0f) > 0.005f) {
			float ds = 0.85f * scale;
			matrices.scale(ds, ds, ds);
		}
		matrices.multiply(RotationAxis.POSITIVE_Y.rotation((float) (time * 1.2)));
		queue.submitModelPart(this.droneCore, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colPrimary, null, state.outlineColor);
		matrices.multiply(RotationAxis.POSITIVE_X.rotation(0.35f));
		queue.submitModelPart(this.droneRing, matrices, layer, light, OverlayTexture.DEFAULT_UV, null, false, false, colAccent, null, state.outlineColor);
		matrices.pop();
	}

	private static ModelData buildWingsModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("left_main", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-11.0f, 0.0f, -0.5f, 10.0f, 2.5f, 1.0f)
			.uv(0, 4).cuboid(-14.5f, 2.3f, -0.5f, 12.0f, 2.4f, 1.0f)
			.uv(0, 8).cuboid(-13.0f, 4.7f, -0.5f, 10.0f, 2.4f, 1.0f)
			.uv(0, 12).cuboid(-10.0f, 7.1f, -0.5f, 7.0f, 2.6f, 1.0f),
			ModelTransform.NONE);
		root.addChild("left_accent", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-12.5f, -0.35f, -0.6f, 11.5f, 0.7f, 1.2f)
			.uv(36, 36).cuboid(-15.5f, 2.2f, -0.55f, 2.0f, 2.5f, 1.1f),
			ModelTransform.NONE);
		root.addChild("right_main", ModelPartBuilder.create()
			.uv(0, 0).cuboid(1.0f, 0.0f, -0.5f, 10.0f, 2.5f, 1.0f)
			.uv(0, 4).cuboid(2.5f, 2.3f, -0.5f, 12.0f, 2.4f, 1.0f)
			.uv(0, 8).cuboid(3.0f, 4.7f, -0.5f, 10.0f, 2.4f, 1.0f)
			.uv(0, 12).cuboid(3.0f, 7.1f, -0.5f, 7.0f, 2.6f, 1.0f),
			ModelTransform.NONE);
		root.addChild("right_accent", ModelPartBuilder.create()
			.uv(36, 36).cuboid(1.0f, -0.35f, -0.6f, 11.5f, 0.7f, 1.2f)
			.uv(36, 36).cuboid(13.5f, 2.2f, -0.55f, 2.0f, 2.5f, 1.1f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildDemonHornsModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("base", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.6f, -9.2f, -2.5f, 1.6f, 2.4f, 1.6f)
			.uv(0, 0).cuboid(-5.6f, -11.4f, -3.4f, 1.4f, 2.4f, 1.4f)
			.uv(0, 0).cuboid(3.0f, -9.2f, -2.5f, 1.6f, 2.4f, 1.6f)
			.uv(0, 0).cuboid(4.2f, -11.4f, -3.4f, 1.4f, 2.4f, 1.4f),
			ModelTransform.NONE);
		root.addChild("tips", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-5.9f, -13.6f, -4.4f, 1.1f, 2.4f, 1.1f)
			.uv(36, 36).cuboid(4.8f, -13.6f, -4.4f, 1.1f, 2.4f, 1.1f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildCatEarsModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("outer", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.3f, -10.8f, -1.2f, 2.6f, 2.8f, 1.0f)
			.uv(0, 0).cuboid(-3.8f, -12.0f, -1.2f, 1.6f, 1.2f, 1.0f)
			.uv(0, 0).cuboid(1.7f, -10.8f, -1.2f, 2.6f, 2.8f, 1.0f)
			.uv(0, 0).cuboid(2.2f, -12.0f, -1.2f, 1.6f, 1.2f, 1.0f),
			ModelTransform.NONE);
		root.addChild("inner", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-3.7f, -10.4f, -1.35f, 1.4f, 2.0f, 0.4f)
			.uv(36, 36).cuboid(2.3f, -10.4f, -1.35f, 1.4f, 2.0f, 0.4f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildCyberCrownModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("ring", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.5f, -9.2f, -4.5f, 9.0f, 0.9f, 0.8f)
			.uv(0, 0).cuboid(-4.5f, -9.2f, 3.7f, 9.0f, 0.9f, 0.8f)
			.uv(0, 0).cuboid(-4.5f, -9.2f, -3.7f, 0.8f, 0.9f, 7.4f)
			.uv(0, 0).cuboid(3.7f, -9.2f, -3.7f, 0.8f, 0.9f, 7.4f),
			ModelTransform.NONE);
		root.addChild("spires", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-0.6f, -11.9f, -4.5f, 1.2f, 2.7f, 0.8f)
			.uv(36, 36).cuboid(-3.8f, -10.8f, -4.5f, 1.0f, 1.6f, 0.8f)
			.uv(36, 36).cuboid(2.8f, -10.8f, -4.5f, 1.0f, 1.6f, 0.8f)
			.uv(36, 36).cuboid(-0.6f, -11.4f, 3.7f, 1.2f, 2.2f, 0.8f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildSamuraiHatModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("brim", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-8.2f, -8.3f, -8.2f, 16.4f, 0.9f, 16.4f)
			.uv(0, 4).cuboid(-6.0f, -9.3f, -6.0f, 12.0f, 1.0f, 12.0f),
			ModelTransform.NONE);
		root.addChild("top", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-3.6f, -10.3f, -3.6f, 7.2f, 1.0f, 7.2f)
			.uv(36, 36).cuboid(-1.5f, -11.1f, -1.5f, 3.0f, 0.9f, 3.0f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildHaloModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		ModelPartData outer = root.addChild("outer_ring", ModelPartBuilder.create(), ModelTransform.NONE);
		for (int i = 0; i < 8; i++) {
			float angle = (float) (i * (Math.PI * 2.0 / 8.0));
			outer.addChild("o_" + i,
				ModelPartBuilder.create().uv(36, 36).cuboid(-1.6f, -0.35f, 3.6f, 3.2f, 0.7f, 0.75f),
				ModelTransform.of(0.0f, 0.0f, 0.0f, 0.0f, angle, 0.0f));
		}
		ModelPartData inner = root.addChild("inner_ring", ModelPartBuilder.create(), ModelTransform.NONE);
		for (int i = 0; i < 6; i++) {
			float angle = (float) (i * (Math.PI * 2.0 / 6.0));
			inner.addChild("i_" + i,
				ModelPartBuilder.create().uv(36, 36).cuboid(-1.2f, -0.25f, 2.5f, 2.4f, 0.5f, 0.55f),
				ModelTransform.of(0.0f, 0.0f, 0.0f, 0.0f, angle, 0.0f));
		}
		return data;
	}

	private static ModelData buildOniMaskModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("plate", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-4.3f, -4.4f, -4.6f, 8.6f, 4.1f, 0.8f)
			.uv(0, 6).cuboid(-4.5f, -4.2f, -4.1f, 0.6f, 3.6f, 3.2f)
			.uv(0, 6).cuboid(3.9f, -4.2f, -4.1f, 0.6f, 3.6f, 3.2f),
			ModelTransform.NONE);
		root.addChild("fangs", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-3.0f, -2.9f, -5.0f, 1.0f, 2.2f, 0.65f)
			.uv(36, 36).cuboid(2.0f, -2.9f, -5.0f, 1.0f, 2.2f, 0.65f)
			.uv(36, 36).cuboid(-1.4f, -3.5f, -4.85f, 2.8f, 0.7f, 0.45f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildKatanaModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("scabbard", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-0.75f, -3.5f, -0.55f, 1.5f, 15.5f, 1.1f),
			ModelTransform.NONE);
		root.addChild("hilt", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-1.8f, -4.2f, -1.3f, 3.6f, 0.8f, 2.6f)
			.uv(36, 36).cuboid(-0.6f, -8.8f, -0.55f, 1.2f, 4.6f, 1.1f)
			.uv(36, 36).cuboid(-0.85f, -9.4f, -0.75f, 1.7f, 0.8f, 1.5f)
			.uv(36, 36).cuboid(-0.9f, 11.6f, -0.7f, 1.8f, 1.0f, 1.4f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildCapeModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		for (int i = 0; i < 5; i++) {
			root.addChild("seg_" + i, ModelPartBuilder.create()
				.uv(0, i * 2).cuboid(-5.0f, 0.0f, -0.4f, 10.0f, CAPE_SEG_H[i], 0.7f),
				ModelTransform.NONE);
		}
		root.addChild("trim", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-5.25f, 0.0f, -0.48f, 0.55f, 16.2f, 0.85f)
			.uv(36, 36).cuboid(4.7f, 0.0f, -0.48f, 0.55f, 16.2f, 0.85f)
			.uv(36, 36).cuboid(-5.25f, 15.6f, -0.48f, 10.5f, 0.65f, 0.85f),
			ModelTransform.NONE);
		root.addChild("logo_plate", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-3.8f, 3.4f, 0.36f, 7.6f, 7.6f, 0.05f, new Dilation(0.0f), 1.0f / 8.4f, 1.0f / 8.4f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildSegmentedTexturedCape(int uOffset, int vOffset) {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		for (int i = 0; i < 5; i++) {
			root.addChild("seg_" + i, ModelPartBuilder.create()
				.uv(uOffset, vOffset + CAPE_SEG_Y[i]).cuboid(-5.0f, 0.0f, -0.4f, 10.0f, CAPE_SEG_H[i], 0.7f),
				ModelTransform.NONE);
		}
		return data;
	}

	private static ModelData buildOrbitBladeModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("blade", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-0.55f, -4.8f, -0.25f, 1.1f, 5.2f, 0.5f)
			.uv(36, 36).cuboid(-0.32f, -6.0f, -0.2f, 0.64f, 1.2f, 0.4f),
			ModelTransform.NONE);
		root.addChild("hilt", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-1.3f, 0.4f, -0.4f, 2.6f, 0.65f, 0.8f)
			.uv(0, 8).cuboid(-0.4f, 1.05f, -0.35f, 0.8f, 1.6f, 0.7f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildClaudeBackModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("backing", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-3.2f, -3.2f, -0.45f, 6.4f, 6.4f, 0.9f)
			.uv(0, 8).cuboid(-4.0f, -2.0f, -0.40f, 8.0f, 4.0f, 0.8f)
			.uv(0, 14).cuboid(-2.0f, -4.0f, -0.40f, 4.0f, 8.0f, 0.8f),
			ModelTransform.NONE);

		ModelPartData starburst = root.addChild("starburst", ModelPartBuilder.create(), ModelTransform.origin(0.0f, 0.0f, 0.42f));
		int rayCount = 10;
		for (int i = 0; i < rayCount; i++) {
			float angle = (float) (i * (Math.PI * 2.0 / rayCount) + 0.18);
			float rayLen = (i % 2 == 0) ? 2.85f : 2.15f;
			float rayW = (i % 2 == 0) ? 0.82f : 0.68f;
			starburst.addChild("ray_" + i,
				ModelPartBuilder.create().uv(36, 36).cuboid(-rayW * 0.5f, 0.15f, -0.35f, rayW, rayLen, 0.7f),
				ModelTransform.of(0.0f, 0.0f, 0.0f, 0.0f, 0.0f, angle));
		}
		root.addChild("core", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-1.1f, -1.1f, 0.25f, 2.2f, 2.2f, 0.72f),
			ModelTransform.NONE);
		return data;
	}

	private static ModelData buildDroneModel() {
		ModelData data = new ModelData();
		ModelPartData root = data.getRoot();
		root.addChild("core", ModelPartBuilder.create()
			.uv(0, 0).cuboid(-2.0f, -2.0f, -2.0f, 4.0f, 4.0f, 4.0f),
			ModelTransform.NONE);
		root.addChild("ring", ModelPartBuilder.create()
			.uv(36, 36).cuboid(-2.7f, -0.55f, -2.7f, 5.4f, 1.1f, 5.4f)
			.uv(36, 36).cuboid(2.8f, -1.6f, -0.6f, 0.8f, 3.2f, 1.2f)
			.uv(36, 36).cuboid(-3.6f, -1.6f, -0.6f, 0.8f, 3.2f, 1.2f),
			ModelTransform.NONE);
		return data;
	}
}
