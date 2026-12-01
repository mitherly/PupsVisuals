package dev.pupsvisuals;

import dev.pupsvisuals.config.ConfigManager;
import dev.pupsvisuals.module.ModuleManager;
import dev.pupsvisuals.module.impl.combat.AttackRangeModule;
import dev.pupsvisuals.module.impl.combat.CombatAlertsModule;
import dev.pupsvisuals.module.impl.combat.CritParticlesModule;
import dev.pupsvisuals.module.impl.combat.DamageNumbersModule;
import dev.pupsvisuals.module.impl.combat.ExplosiveRadiusModule;
import dev.pupsvisuals.module.impl.combat.HitColorModule;
import dev.pupsvisuals.module.impl.combat.HitMarkersModule;
import dev.pupsvisuals.module.impl.combat.HitParticlesModule;
import dev.pupsvisuals.module.impl.combat.HitRing3DModule;
import dev.pupsvisuals.module.impl.combat.HitSoundsModule;
import dev.pupsvisuals.module.impl.combat.KillEffectsModule;
import dev.pupsvisuals.module.impl.combat.MaceSmashModule;
import dev.pupsvisuals.module.impl.combat.NoOverlayModule;
import dev.pupsvisuals.module.impl.combat.QuickHealModule;
import dev.pupsvisuals.module.impl.combat.QuickPearlModule;
import dev.pupsvisuals.module.impl.combat.ShieldBreakerModule;
import dev.pupsvisuals.module.impl.combat.SwordSlashModule;
import dev.pupsvisuals.module.impl.combat.TargetEspModule;
import dev.pupsvisuals.module.impl.combat.TotemPopModule;
import dev.pupsvisuals.module.impl.combat.TotemSwapModule;
import dev.pupsvisuals.module.impl.world.OptimizationModule;
import dev.pupsvisuals.module.impl.combat.TrajectoriesModule;
import dev.pupsvisuals.module.impl.combat.WTapCueModule;
import dev.pupsvisuals.module.impl.hud.ActionBarRestylerModule;
import dev.pupsvisuals.module.impl.hud.ArmorHudModule;
import dev.pupsvisuals.module.impl.hud.ArmorWarningModule;
import dev.pupsvisuals.module.impl.hud.ArrayListModule;
import dev.pupsvisuals.module.impl.hud.AutoScreenshotModule;
import dev.pupsvisuals.module.impl.hud.BiomeBannerModule;
import dev.pupsvisuals.module.impl.hud.BossBarRestylerModule;
import dev.pupsvisuals.module.impl.hud.ChatAnimationsModule;
import dev.pupsvisuals.module.impl.hud.ComboCounterModule;
import dev.pupsvisuals.module.impl.hud.CompassHudModule;
import dev.pupsvisuals.module.impl.hud.CooldownsModule;
import dev.pupsvisuals.module.impl.hud.CrosshairModule;
import dev.pupsvisuals.module.impl.hud.CustomBarsModule;
import dev.pupsvisuals.module.impl.hud.CustomDeathScreenModule;
import dev.pupsvisuals.module.impl.hud.CustomHotbarModule;
import dev.pupsvisuals.module.impl.hud.CustomTabListModule;
import dev.pupsvisuals.module.impl.hud.CustomTooltipModule;
import dev.pupsvisuals.module.impl.hud.DepthTintModule;
import dev.pupsvisuals.module.impl.hud.DynamicIslandModule;
import dev.pupsvisuals.module.impl.hud.InfoHudModule;
import dev.pupsvisuals.module.impl.hud.InventoryHudModule;
import dev.pupsvisuals.module.impl.hud.KeybindsHudModule;
import dev.pupsvisuals.module.impl.hud.KeystrokesModule;
import dev.pupsvisuals.module.impl.hud.KillBannerModule;
import dev.pupsvisuals.module.impl.hud.LowHealthPulseModule;
import dev.pupsvisuals.module.impl.hud.MediaHudModule;
import dev.pupsvisuals.module.impl.hud.MiniTotemModule;
import dev.pupsvisuals.module.impl.hud.NotificationsModule;
import dev.pupsvisuals.module.impl.hud.PaperDollModule;
import dev.pupsvisuals.module.impl.hud.PotionsModule;
import dev.pupsvisuals.module.impl.hud.SaturationBarModule;
import dev.pupsvisuals.module.impl.hud.ScoreboardModule;
import dev.pupsvisuals.module.impl.hud.ShieldHudModule;
import dev.pupsvisuals.module.impl.hud.SoundVisualizerModule;
import dev.pupsvisuals.module.impl.hud.SpeedLinesModule;
import dev.pupsvisuals.module.impl.hud.TargetHudModule;
import dev.pupsvisuals.module.impl.player.AspectRatioModule;
import dev.pupsvisuals.module.impl.player.AutoSprintModule;
import dev.pupsvisuals.module.impl.player.CameraTiltModule;
import dev.pupsvisuals.module.impl.player.ChestSwapModule;
import dev.pupsvisuals.module.impl.player.CosmeticsModule;
import dev.pupsvisuals.module.impl.player.CustomGlintModule;
import dev.pupsvisuals.module.impl.player.DiscordRpcModule;
import dev.pupsvisuals.module.impl.player.FreelookModule;
import dev.pupsvisuals.module.impl.player.InstantReplayModule;
import dev.pupsvisuals.module.impl.player.InventoryExtrasModule;
import dev.pupsvisuals.module.impl.player.NameTagsModule;
import dev.pupsvisuals.module.impl.player.NoHurtCamModule;
import dev.pupsvisuals.module.impl.player.ShaderHandsModule;
import dev.pupsvisuals.module.impl.player.SlotGuardModule;
import dev.pupsvisuals.module.impl.player.SmoothCameraModule;
import dev.pupsvisuals.module.impl.player.SwingAnimationModule;
import dev.pupsvisuals.module.impl.player.SwingTrailModule;
import dev.pupsvisuals.module.impl.player.ViewModelModule;
import dev.pupsvisuals.module.impl.player.WeaponSwayModule;
import dev.pupsvisuals.module.impl.player.ZoomModule;
import dev.pupsvisuals.module.impl.theme.CleanMenusModule;
import dev.pupsvisuals.module.impl.theme.ClickGuiModule;
import dev.pupsvisuals.module.impl.theme.CustomPauseMenuModule;
import dev.pupsvisuals.module.impl.theme.QuickWheelModule;
import dev.pupsvisuals.module.impl.world.AmbienceModule;
import dev.pupsvisuals.module.impl.world.BlockOverlayModule;
import dev.pupsvisuals.module.impl.world.BlockPopModule;
import dev.pupsvisuals.module.impl.world.BreakProgressModule;
import dev.pupsvisuals.module.impl.world.ChatBubblesModule;
import dev.pupsvisuals.module.impl.world.CineSkyModule;
import dev.pupsvisuals.module.impl.world.ColorGradingModule;
import dev.pupsvisuals.module.impl.world.CustomFogModule;
import dev.pupsvisuals.module.impl.world.EmberFloatModule;
import dev.pupsvisuals.module.impl.world.EntityTrailsModule;
import dev.pupsvisuals.module.impl.world.FirefliesModule;
import dev.pupsvisuals.module.impl.world.FootprintsModule;
import dev.pupsvisuals.module.impl.world.FullbrightModule;
import dev.pupsvisuals.module.impl.world.GlowingItemsModule;
import dev.pupsvisuals.module.impl.world.HorizonRaysModule;
import dev.pupsvisuals.module.impl.world.ItemPhysicsModule;
import dev.pupsvisuals.module.impl.world.JumpCirclesModule;
import dev.pupsvisuals.module.impl.world.LandDustModule;
import dev.pupsvisuals.module.impl.world.LightBloomModule;
import dev.pupsvisuals.module.impl.world.LowMistModule;
import dev.pupsvisuals.module.impl.world.MotionBlurModule;
import dev.pupsvisuals.module.impl.world.PearlTimerModule;
import dev.pupsvisuals.module.impl.world.SunFlareModule;
import dev.pupsvisuals.module.impl.world.TrailsModule;
import dev.pupsvisuals.module.impl.world.WaterCausticsModule;
import dev.pupsvisuals.module.impl.world.WaterRipplesModule;
import dev.pupsvisuals.module.impl.world.WaypointsModule;
import dev.pupsvisuals.module.impl.world.WetPuddlesModule;
import dev.pupsvisuals.module.impl.world.WindStreamsModule;
import dev.pupsvisuals.module.impl.world.WingtipTrailsModule;
import dev.pupsvisuals.module.impl.world.WorldParticlesModule;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.ui.gui.ClickGuiScreen;
import dev.pupsvisuals.ui.gui.ReplayViewerScreen;
import dev.pupsvisuals.ui.hud.HudBounds;
import dev.pupsvisuals.util.CapeManager;
import dev.pupsvisuals.ui.hud.HudEditorScreen;
import dev.pupsvisuals.ui.hud.HudManager;
import dev.pupsvisuals.ui.notify.NotificationManager;
import dev.pupsvisuals.util.color.ThemeManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public class PupsVisuals implements ClientModInitializer {
	public static final String MOD_ID = "pupsvisuals";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static PupsVisuals instance;

	private ThemeManager themeManager;
	private ModuleManager moduleManager;
	private HudManager hudManager;
	private NotificationManager notificationManager;
	private ConfigManager configManager;
	private KeyBinding menuKeyBinding;
	private boolean openMenuNextTick = false;
	private String activeProfile = "default";

	public static PupsVisuals get() {
		return instance;
	}

	@Override
	public void onInitializeClient() {
		instance = this;
		PupsPipelines.init();

		this.themeManager = new ThemeManager();
		this.moduleManager = new ModuleManager();
		this.hudManager = new HudManager();
		this.notificationManager = new NotificationManager();

		registerModules();
		registerHudWidgets();

		Path configDir = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
		this.configManager = new ConfigManager(configDir, moduleManager, themeManager, hudManager.getBoundsMap());
		if (!configManager.load("default")) {
			configManager.save("default");
		}
		ClickGuiModule guiMod = moduleManager.get(ClickGuiModule.class);
		if (guiMod != null) {
			guiMod.syncThemeToManager();
		}

		KeyBinding.Category keyCat = KeyBinding.Category.create(Identifier.of(MOD_ID, "category"));
		this.menuKeyBinding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.pupsvisuals.menu",
			InputUtil.Type.KEYSYM,
			GLFW.GLFW_KEY_RIGHT_SHIFT,
			keyCat
		));

		registerCallbacks();
		LOGGER.info("PupsVisuals initialized for Minecraft 1.21.11 ({} modules)", moduleManager.getModules().size());
	}

	private void registerModules() {
		// HUD
		moduleManager.register(new DynamicIslandModule());
		moduleManager.register(new TargetHudModule());
		moduleManager.register(new KeystrokesModule());
		moduleManager.register(new PotionsModule());
		moduleManager.register(new ArmorHudModule());
		moduleManager.register(new ArmorWarningModule());
		moduleManager.register(new KeybindsHudModule());
		moduleManager.register(new InfoHudModule());
		moduleManager.register(new CooldownsModule());
		moduleManager.register(new MediaHudModule());
		moduleManager.register(new InventoryHudModule());
		moduleManager.register(new ComboCounterModule());
		moduleManager.register(new CustomTooltipModule());
		moduleManager.register(new CustomHotbarModule());
		moduleManager.register(new ScoreboardModule());
		moduleManager.register(new ArrayListModule());
		moduleManager.register(new NotificationsModule());
		moduleManager.register(new ChatAnimationsModule());
		moduleManager.register(new CrosshairModule());
		moduleManager.register(new SoundVisualizerModule());
		moduleManager.register(new SaturationBarModule());
		moduleManager.register(new LowHealthPulseModule());
		moduleManager.register(new BossBarRestylerModule());
		moduleManager.register(new CustomDeathScreenModule());
		moduleManager.register(new AutoScreenshotModule());
		moduleManager.register(new KillBannerModule());
		moduleManager.register(new PaperDollModule());
		moduleManager.register(new CompassHudModule());
		moduleManager.register(new BiomeBannerModule());
		moduleManager.register(new SpeedLinesModule());
		moduleManager.register(new ActionBarRestylerModule());
		moduleManager.register(new CustomTabListModule());
		moduleManager.register(new CustomBarsModule());
		moduleManager.register(new DepthTintModule());
		moduleManager.register(new MiniTotemModule());
		moduleManager.register(new ShieldHudModule());

		// Combat
		moduleManager.register(new TargetEspModule());
		moduleManager.register(new AttackRangeModule());
		moduleManager.register(new HitMarkersModule());
		moduleManager.register(new TrajectoriesModule());
		moduleManager.register(new HitParticlesModule());
		moduleManager.register(new HitRing3DModule());
		moduleManager.register(new CritParticlesModule());
		moduleManager.register(new DamageNumbersModule());
		moduleManager.register(new TotemPopModule());
		moduleManager.register(new KillEffectsModule());
		moduleManager.register(new SwordSlashModule());
		moduleManager.register(new MaceSmashModule());
		moduleManager.register(new ShieldBreakerModule());
		moduleManager.register(new ExplosiveRadiusModule());
		moduleManager.register(new CombatAlertsModule());
		moduleManager.register(new HitColorModule());
		moduleManager.register(new HitSoundsModule());
		moduleManager.register(new NoOverlayModule());
		moduleManager.register(new TotemSwapModule());
		moduleManager.register(new QuickPearlModule());
		moduleManager.register(new WTapCueModule());
		moduleManager.register(new QuickHealModule());

		// World
		moduleManager.register(new OptimizationModule());
		moduleManager.register(new JumpCirclesModule());
		moduleManager.register(new FootprintsModule());
		moduleManager.register(new TrailsModule());
		moduleManager.register(new EntityTrailsModule());
		moduleManager.register(new WorldParticlesModule());
		moduleManager.register(new ItemPhysicsModule());
		moduleManager.register(new GlowingItemsModule());
		moduleManager.register(new ChatBubblesModule());
		moduleManager.register(new AmbienceModule());
		moduleManager.register(new CineSkyModule());
		moduleManager.register(new WaypointsModule());
		moduleManager.register(new CustomFogModule());
		moduleManager.register(new FullbrightModule());
		moduleManager.register(new BlockOverlayModule());
		moduleManager.register(new PearlTimerModule());
		moduleManager.register(new BreakProgressModule());
		moduleManager.register(new WaterRipplesModule());
		moduleManager.register(new WingtipTrailsModule());
		moduleManager.register(new BlockPopModule());
		moduleManager.register(new LandDustModule());
		moduleManager.register(new SunFlareModule());
		moduleManager.register(new HorizonRaysModule());
		moduleManager.register(new FirefliesModule());
		moduleManager.register(new WindStreamsModule());
		moduleManager.register(new WaterCausticsModule());
		moduleManager.register(new LightBloomModule());
		moduleManager.register(new ColorGradingModule());
		moduleManager.register(new MotionBlurModule());
		moduleManager.register(new WetPuddlesModule());
		moduleManager.register(new EmberFloatModule());
		moduleManager.register(new LowMistModule());

		// Player
		moduleManager.register(new NameTagsModule());
		moduleManager.register(new FreelookModule());
		moduleManager.register(new ShaderHandsModule());
		moduleManager.register(new SmoothCameraModule());
		moduleManager.register(new CosmeticsModule());
		moduleManager.register(new ViewModelModule());
		moduleManager.register(new SwingAnimationModule());
		moduleManager.register(new SwingTrailModule());
		moduleManager.register(new NoHurtCamModule());
		moduleManager.register(new AspectRatioModule());
		moduleManager.register(new ZoomModule());
		moduleManager.register(new DiscordRpcModule());
		moduleManager.register(new InstantReplayModule());
		moduleManager.register(new InventoryExtrasModule());
		moduleManager.register(new AutoSprintModule());
		moduleManager.register(new WeaponSwayModule());
		moduleManager.register(new CameraTiltModule());
		moduleManager.register(new CustomGlintModule());
		moduleManager.register(new SlotGuardModule());
		moduleManager.register(new ChestSwapModule());

		// Theme & Menu
		moduleManager.register(new ClickGuiModule());
		moduleManager.register(new CustomPauseMenuModule());
		moduleManager.register(new QuickWheelModule());
		moduleManager.register(new CleanMenusModule());
	}

	private void registerHudWidgets() {
		DynamicIslandModule island = moduleManager.get(DynamicIslandModule.class);
		TargetHudModule targetHud = moduleManager.get(TargetHudModule.class);
		KeystrokesModule keystrokes = moduleManager.get(KeystrokesModule.class);
		PotionsModule potions = moduleManager.get(PotionsModule.class);
		ArmorHudModule armor = moduleManager.get(ArmorHudModule.class);
		ArmorWarningModule armorWarning = moduleManager.get(ArmorWarningModule.class);
		KeybindsHudModule keybinds = moduleManager.get(KeybindsHudModule.class);
		InfoHudModule info = moduleManager.get(InfoHudModule.class);
		CooldownsModule cooldowns = moduleManager.get(CooldownsModule.class);
		MediaHudModule media = moduleManager.get(MediaHudModule.class);
		InventoryHudModule inventory = moduleManager.get(InventoryHudModule.class);
		ComboCounterModule combo = moduleManager.get(ComboCounterModule.class);
		CustomHotbarModule hotbar = moduleManager.get(CustomHotbarModule.class);
		ScoreboardModule scoreboard = moduleManager.get(ScoreboardModule.class);
		ArrayListModule arrayList = moduleManager.get(ArrayListModule.class);
		NotificationsModule notifications = moduleManager.get(NotificationsModule.class);
		SoundVisualizerModule soundViz = moduleManager.get(SoundVisualizerModule.class);
		SaturationBarModule saturationBar = moduleManager.get(SaturationBarModule.class);
		PaperDollModule paperDoll = moduleManager.get(PaperDollModule.class);
		CompassHudModule compassHud = moduleManager.get(CompassHudModule.class);
		BiomeBannerModule biomeBanner = moduleManager.get(BiomeBannerModule.class);
		CustomBarsModule customBars = moduleManager.get(CustomBarsModule.class);

		hudManager.register("island", "Dynamic Island", new HudBounds(230.0f, 6.0f, 180.0f, 22.0f),
			island::isEnabled, false, (ctx, x, y, editor, b) -> island.render(ctx, x, y, editor, b));

		hudManager.register("keystrokes", "Keystrokes", new HudBounds(8.0f, 8.0f, 75.0f, 88.0f),
			keystrokes::isEnabled, false, (ctx, x, y, editor, b) -> keystrokes.render(ctx, x, y, b));

		hudManager.register("potions", "PotionsHUD", new HudBounds(8.0f, 102.0f, 122.0f, 52.0f),
			potions::isEnabled, true, (ctx, x, y, editor, b) -> potions.render(ctx, x, y, editor, b));

		hudManager.register("cooldowns", "Cooldowns", new HudBounds(8.0f, 160.0f, 122.0f, 54.0f),
			cooldowns::isEnabled, true, (ctx, x, y, editor, b) -> cooldowns.render(ctx, x, y, editor, b));

		hudManager.register("keybinds", "Keybinds", new HudBounds(8.0f, 220.0f, 122.0f, 44.0f),
			keybinds::isEnabled, false, (ctx, x, y, editor, b) -> keybinds.render(ctx, x, y, editor, b));

		hudManager.register("info", "InfoHUD", new HudBounds(8.0f, 316.0f, 130.0f, 31.0f),
			info::isEnabled, true, (ctx, x, y, editor, b) -> info.render(ctx, x, y, b));

		hudManager.register("targethud", "TargetHUD", new HudBounds(140.0f, 82.0f, 176.0f, 56.0f),
			targetHud::isEnabled, true, (ctx, x, y, editor, b) -> targetHud.render(ctx, x, y, editor, b));

		hudManager.register("combo", "ComboCounter", new HudBounds(140.0f, 144.0f, 102.0f, 21.0f),
			combo::isEnabled, false, (ctx, x, y, editor, b) -> combo.render(ctx, x, y, editor, b));

		hudManager.register("media", "MediaHUD", new HudBounds(140.0f, 172.0f, 148.0f, 32.0f),
			media::isEnabled, false, (ctx, x, y, editor, b) -> media.render(ctx, x, y, editor, b));

		hudManager.register("armorwarn", "ArmorWarning", new HudBounds(140.0f, 212.0f, 154.0f, 24.0f),
			armorWarning::isEnabled, true, (ctx, x, y, editor, b) -> armorWarning.render(ctx, x, y, editor, b));

		hudManager.register("inventory", "InventoryHUD", new HudBounds(140.0f, 244.0f, 136.0f, 59.0f),
			inventory::isEnabled, true, (ctx, x, y, editor, b) -> inventory.render(ctx, x, y, editor, b));

		hudManager.register("armor", "ArmorHUD", new HudBounds(296.0f, 244.0f, 92.0f, 31.0f),
			armor::isEnabled, true, (ctx, x, y, editor, b) -> armor.render(ctx, x, y, editor, b));

		hudManager.register("hotbar", "CustomHotbar", new HudBounds(228.0f, 324.0f, 184.0f, 24.0f),
			hotbar::isEnabled, true, (ctx, x, y, editor, b) -> hotbar.render(ctx, x, y, editor, b));

		hudManager.register("arraylist", "ArrayList", new HudBounds(530.0f, 8.0f, 102.0f, 90.0f),
			arrayList::isEnabled, false, (ctx, x, y, editor, b) -> arrayList.render(ctx, x, y, editor, b));

		hudManager.register("scoreboard", "Scoreboard", new HudBounds(515.0f, 130.0f, 115.0f, 80.0f),
			scoreboard::isEnabled, false, (ctx, x, y, editor, b) -> scoreboard.render(ctx, x, y, editor, b));

		hudManager.register("notifications", "Notifications", new HudBounds(484.0f, 316.0f, 148.0f, 30.0f),
			notifications::isEnabled, false, (ctx, x, y, editor, b) -> notifications.render(ctx, x, y, editor, b));

		hudManager.register("soundviz", "SoundVisualizer", new HudBounds(510.0f, 222.0f, 84.0f, 39.0f),
			soundViz::isEnabled, false, (ctx, x, y, editor, b) -> soundViz.render(ctx, x, y, editor, b));

		hudManager.register("saturationbar", "SaturationBar", new HudBounds(264.0f, 294.0f, 112.0f, 24.0f),
			saturationBar::isEnabled, true, (ctx, x, y, editor, b) -> saturationBar.render(ctx, x, y, editor, b));

		hudManager.register("custombars", "CustomBars", new HudBounds(228.0f, 266.0f, 184.0f, 24.0f),
			customBars::isEnabled, false, (ctx, x, y, editor, b) -> customBars.render(ctx, x, y, editor, b));

		hudManager.register("paperdoll", "PaperDoll", new HudBounds(396.0f, 248.0f, 48.0f, 68.0f),
			paperDoll::isEnabled, false, (ctx, x, y, editor, b) -> paperDoll.render(ctx, x, y, editor, b));

		hudManager.register("compass", "CompassHUD", new HudBounds(215.0f, 32.0f, 210.0f, 22.0f),
			compassHud::isEnabled, false, (ctx, x, y, editor, b) -> compassHud.render(ctx, x, y, editor, b));

		hudManager.register("biomebanner", "BiomeBanner", new HudBounds(246.0f, 58.0f, 148.0f, 31.0f),
			biomeBanner::isEnabled, true, (ctx, x, y, editor, b) -> biomeBanner.render(ctx, x, y, editor, b));

		hudManager.setToggleHandler("island", island::toggle);
		hudManager.setToggleHandler("keystrokes", keystrokes::toggle);
		hudManager.setToggleHandler("potions", potions::toggle);
		hudManager.setToggleHandler("cooldowns", cooldowns::toggle);
		hudManager.setToggleHandler("keybinds", keybinds::toggle);
		hudManager.setToggleHandler("info", info::toggle);
		hudManager.setToggleHandler("targethud", targetHud::toggle);
		hudManager.setToggleHandler("combo", combo::toggle);
		hudManager.setToggleHandler("media", media::toggle);
		hudManager.setToggleHandler("armorwarn", armorWarning::toggle);
		hudManager.setToggleHandler("inventory", inventory::toggle);
		hudManager.setToggleHandler("armor", armor::toggle);
		hudManager.setToggleHandler("hotbar", hotbar::toggle);
		hudManager.setToggleHandler("arraylist", arrayList::toggle);
		hudManager.setToggleHandler("scoreboard", scoreboard::toggle);
		hudManager.setToggleHandler("notifications", notifications::toggle);
		hudManager.setToggleHandler("soundviz", soundViz::toggle);
		hudManager.setToggleHandler("saturationbar", saturationBar::toggle);
		hudManager.setToggleHandler("custombars", customBars::toggle);
		hudManager.setToggleHandler("paperdoll", paperDoll::toggle);
		hudManager.setToggleHandler("compass", compassHud::toggle);
		hudManager.setToggleHandler("biomebanner", biomeBanner::toggle);
	}

	private void registerCallbacks() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(ClientCommandManager.literal("pups").executes(ctx -> {
				openMenuNextTick = true;
				return 1;
			}).then(ClientCommandManager.literal("clip").executes(ctx -> {
				InstantReplayModule replay = moduleManager.get(InstantReplayModule.class);
				if (replay != null) replay.saveNow(dev.pupsvisuals.util.i18n.Lang.t("Команда", "Command"));
				return 1;
			})).then(ClientCommandManager.literal("replay").executes(ctx -> {
				MinecraftClient mc = MinecraftClient.getInstance();
				mc.execute(() -> mc.setScreen(new ReplayViewerScreen(null)));
				return 1;
			})).then(ClientCommandManager.literal("cfg")
				.then(ClientCommandManager.literal("list").executes(ctx -> {
					java.util.List<String> list = configManager.listProfiles();
					notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиги", "Configs"), list.isEmpty() ? dev.pupsvisuals.util.i18n.Lang.t("Нет профилей", "No profiles") : String.join(", ", list), NotificationManager.Type.INFO, 2800L);
					return 1;
				}))
				.then(ClientCommandManager.literal("folder").executes(ctx -> {
					configManager.openFolder();
					notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиги", "Configs"), dev.pupsvisuals.util.i18n.Lang.t("Папка config/pupsvisuals открыта", "Opened config/pupsvisuals folder"), NotificationManager.Type.INFO, 1800L);
					return 1;
				}))
				.then(ClientCommandManager.literal("save")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						String name = ConfigManager.sanitize(StringArgumentType.getString(ctx, "name"));
						switchProfile(name);
						configManager.save(name);
						notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиг", "Config"), dev.pupsvisuals.util.i18n.Lang.t("Сохранён: ", "Saved: ") + name, NotificationManager.Type.SUCCESS, 2000L);
						return 1;
					})))
				.then(ClientCommandManager.literal("load")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						String name = ConfigManager.sanitize(StringArgumentType.getString(ctx, "name"));
						switchProfile(name);
						notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиг", "Config"), dev.pupsvisuals.util.i18n.Lang.t("Загружен: ", "Loaded: ") + name, NotificationManager.Type.SUCCESS, 2000L);
						return 1;
					})))
				.then(ClientCommandManager.literal("del")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						String name = ConfigManager.sanitize(StringArgumentType.getString(ctx, "name"));
						if (name.equalsIgnoreCase(activeProfile)) switchProfile("default");
						boolean ok = configManager.deleteProfile(name);
						notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиг", "Config"), ok ? dev.pupsvisuals.util.i18n.Lang.t("Удалён: ", "Deleted: ") + name : dev.pupsvisuals.util.i18n.Lang.t("Не удалось удалить ", "Failed to delete ") + name, ok ? NotificationManager.Type.INFO : NotificationManager.Type.DISABLE, 2000L);
						return 1;
					})))
				.then(ClientCommandManager.literal("export").executes(ctx -> {
					String code = configManager.exportShareCode(activeProfile);
					if (code != null) {
						MinecraftClient.getInstance().keyboard.setClipboard(code);
						notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиг", "Config"), dev.pupsvisuals.util.i18n.Lang.t("Share-код скопирован в буфер (", "Share code copied (") + activeProfile + ")", NotificationManager.Type.SUCCESS, 2200L);
					}
					return 1;
				}))
				.then(ClientCommandManager.literal("import")
					.then(ClientCommandManager.argument("name", StringArgumentType.word())
						.then(ClientCommandManager.argument("code", StringArgumentType.greedyString()).executes(ctx -> {
							String name = StringArgumentType.getString(ctx, "name");
							String code = StringArgumentType.getString(ctx, "code");
							String imported = configManager.importShareCode(name, code);
							if (imported != null) {
								switchProfile(imported);
								notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиг", "Config"), dev.pupsvisuals.util.i18n.Lang.t("Импортирован: ", "Imported: ") + imported, NotificationManager.Type.SUCCESS, 2200L);
							} else {
								notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Конфиг", "Config"), dev.pupsvisuals.util.i18n.Lang.t("Неверный формат PUPSCFG", "Invalid PUPSCFG format"), NotificationManager.Type.DISABLE, 2200L);
							}
							return 1;
						}))))
			).then(ClientCommandManager.literal("cape")
				.then(ClientCommandManager.literal("list").executes(ctx -> {
					CosmeticsModule cos = moduleManager.get(CosmeticsModule.class);
					java.util.List<String> list = CapeManager.refreshAndList();
					if (cos != null) cos.refreshCapes();
					notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Плащи (capes/)", "Capes (capes/)"), String.join(", ", list), NotificationManager.Type.INFO, 3000L);
					return 1;
				}))
				.then(ClientCommandManager.literal("refresh").executes(ctx -> {
					CapeManager.clearCache();
					CosmeticsModule cos = moduleManager.get(CosmeticsModule.class);
					if (cos != null) cos.refreshCapes();
					notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Плащи", "Capes"), dev.pupsvisuals.util.i18n.Lang.t("Папка capes/ обновлена", "capes/ folder refreshed"), NotificationManager.Type.SUCCESS, 1800L);
					return 1;
				}))
				.then(ClientCommandManager.literal("set")
					.then(ClientCommandManager.argument("file", StringArgumentType.greedyString()).executes(ctx -> {
						String name = StringArgumentType.getString(ctx, "file");
						CosmeticsModule cos = moduleManager.get(CosmeticsModule.class);
						if (cos != null) {
							cos.refreshCapes();
							cos.mode.setValue("Custom Cape");
							cos.customCapeFile.setValue(name);
							cos.setEnabledSilent(true);
							notificationManager.push(dev.pupsvisuals.util.i18n.Lang.t("Плащ", "Cape"), dev.pupsvisuals.util.i18n.Lang.t("Выбран: ", "Selected: ") + dev.pupsvisuals.util.i18n.Lang.tr(cos.customCapeFile.getValue()), NotificationManager.Type.SUCCESS, 2000L);
						}
						return 1;
					})))
			));
			dispatcher.register(ClientCommandManager.literal("pupsgui").executes(ctx -> {
				openMenuNextTick = true;
				return 1;
			}));
			dispatcher.register(ClientCommandManager.literal("wp")
				.then(ClientCommandManager.literal("add")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						MinecraftClient mc = MinecraftClient.getInstance();
						WaypointsModule wp = moduleManager.get(WaypointsModule.class);
						if (wp != null && mc.player != null && mc.world != null) {
							String name = StringArgumentType.getString(ctx, "name");
							wp.addWaypoint(name, new Vec3d(mc.player.getX(), mc.player.getY() + 1.0, mc.player.getZ()), mc.world.getRegistryKey().getValue().toString(), themeManager.getPrimary());
							notificationManager.push("Waypoints", dev.pupsvisuals.util.i18n.Lang.t("Метка \"" + name + "\" создана", "Waypoint \"" + name + "\" created"), NotificationManager.Type.SUCCESS, 2000L);
						}
						return 1;
					})))
				.then(ClientCommandManager.literal("del")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						WaypointsModule wp = moduleManager.get(WaypointsModule.class);
						if (wp != null) {
							String name = StringArgumentType.getString(ctx, "name");
							boolean removed = wp.removeWaypoint(name);
							notificationManager.push("Waypoints", removed ? dev.pupsvisuals.util.i18n.Lang.t("Метка \"" + name + "\" удалена", "Waypoint \"" + name + "\" deleted") : dev.pupsvisuals.util.i18n.Lang.t("Метка не найдена", "Waypoint not found"), removed ? NotificationManager.Type.INFO : NotificationManager.Type.DISABLE, 1800L);
						}
						return 1;
					})))
				.then(ClientCommandManager.literal("clear").executes(ctx -> {
					WaypointsModule wp = moduleManager.get(WaypointsModule.class);
					if (wp != null) {
						wp.clearWaypoints();
						notificationManager.push("Waypoints", dev.pupsvisuals.util.i18n.Lang.t("Все метки очищены", "All waypoints cleared"), NotificationManager.Type.INFO, 1800L);
					}
					return 1;
				})));
		});

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (openMenuNextTick) {
				openMenuNextTick = false;
				client.setScreen(new ClickGuiScreen());
			}
			while (menuKeyBinding.wasPressed()) {
				if (client.currentScreen == null) {
					client.setScreen(new ClickGuiScreen());
				}
			}
			if (client.world != null && client.player != null) {
				moduleManager.onTick();
			}
		});

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
			if (world.isClient() && entity instanceof LivingEntity living && entity != player) {
				TargetHudModule th = moduleManager.get(TargetHudModule.class);
				if (th != null) th.setAttackTarget(living);

				HitParticlesModule hp = moduleManager.get(HitParticlesModule.class);
				if (hp != null) hp.spawnForEntity(living);

				DamageNumbersModule dn = moduleManager.get(DamageNumbersModule.class);
				if (dn != null) dn.trackEntity(living);

				HitSoundsModule hs = moduleManager.get(HitSoundsModule.class);
				if (hs != null) hs.playHitSound();

				ComboCounterModule cc = moduleManager.get(ComboCounterModule.class);
				if (cc != null) cc.onAttack(living);

				boolean isCrit = player.fallDistance > 0.0f && !player.isOnGround();
				HitMarkersModule hm = moduleManager.get(HitMarkersModule.class);
				if (hm != null) hm.triggerHit(isCrit);

				CritParticlesModule cp = moduleManager.get(CritParticlesModule.class);
				if (cp != null) cp.onHit(living, isCrit);

				HitRing3DModule hr = moduleManager.get(HitRing3DModule.class);
				if (hr != null) hr.onHit(living, isCrit);

				AutoScreenshotModule as = moduleManager.get(AutoScreenshotModule.class);
				if (as != null) as.trackAttack(living);

				KillEffectsModule ke = moduleManager.get(KillEffectsModule.class);
				if (ke != null) ke.trackTarget(living);

				ShieldBreakerModule sb = moduleManager.get(ShieldBreakerModule.class);
				if (sb != null) sb.onAttack(living);

				SwordSlashModule ss = moduleManager.get(SwordSlashModule.class);
				if (ss != null) ss.triggerSlash();

				CrosshairModule ch = moduleManager.get(CrosshairModule.class);
				if (ch != null) ch.onAttackPunch();

				WTapCueModule wtap = moduleManager.get(WTapCueModule.class);
				if (wtap != null) wtap.onAttackHit();
			}
			return ActionResult.PASS;
		});

		// Conditional vanilla HUD replacements
		CrosshairModule crosshair = moduleManager.get(CrosshairModule.class);
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, old -> (ctx, tickCounter) -> {
			if (crosshair != null && crosshair.isEnabled()) {
				crosshair.render(ctx);
			} else {
				old.render(ctx, tickCounter);
			}
		});

		CustomHotbarModule customHotbar = moduleManager.get(CustomHotbarModule.class);
		HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, old -> (ctx, tickCounter) -> {
			if (customHotbar == null || !customHotbar.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});

		SaturationBarModule saturationBar = moduleManager.get(SaturationBarModule.class);
		CustomBarsModule customBars = moduleManager.get(CustomBarsModule.class);
		HudElementRegistry.replaceElement(VanillaHudElements.FOOD_BAR, old -> (ctx, tickCounter) -> {
			boolean hideForSat = saturationBar != null && saturationBar.isEnabled() && saturationBar.hideVanillaFood.isEnabled();
			boolean hideForBars = customBars != null && customBars.isEnabled();
			if (!hideForSat && !hideForBars) {
				old.render(ctx, tickCounter);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, old -> (ctx, tickCounter) -> {
			if (customBars == null || !customBars.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.ARMOR_BAR, old -> (ctx, tickCounter) -> {
			if (customBars == null || !customBars.isEnabled() || !customBars.showArmor.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.AIR_BAR, old -> (ctx, tickCounter) -> {
			if (customBars == null || !customBars.isEnabled() || !customBars.showArmor.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.INFO_BAR, old -> (ctx, tickCounter) -> {
			if (customBars == null || !customBars.isEnabled() || !customBars.showXp.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});
		HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, old -> (ctx, tickCounter) -> {
			if (customBars == null || !customBars.isEnabled() || !customBars.showXp.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});

		ScoreboardModule customScoreboard = moduleManager.get(ScoreboardModule.class);
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, old -> (ctx, tickCounter) -> {
			if (customScoreboard == null || !customScoreboard.isEnabled()) {
				old.render(ctx, tickCounter);
			}
		});

		// Unified draggable HUD overlay + center combat HUD overlays
		HitMarkersModule hitMarkers = moduleManager.get(HitMarkersModule.class);
		LowHealthPulseModule lowHealthPulse = moduleManager.get(LowHealthPulseModule.class);
		KillBannerModule killBanner = moduleManager.get(KillBannerModule.class);
		MaceSmashModule maceSmash = moduleManager.get(MaceSmashModule.class);
		ShieldBreakerModule shieldBreaker = moduleManager.get(ShieldBreakerModule.class);
		SpeedLinesModule speedLines = moduleManager.get(SpeedLinesModule.class);
		ActionBarRestylerModule actionBarRestyler = moduleManager.get(ActionBarRestylerModule.class);
		InstantReplayModule instantReplay = moduleManager.get(InstantReplayModule.class);
		WingtipTrailsModule wingTrails = moduleManager.get(WingtipTrailsModule.class);
		SunFlareModule sunFlare = moduleManager.get(SunFlareModule.class);
		DepthTintModule depthTint = moduleManager.get(DepthTintModule.class);
		ShieldHudModule shieldHud = moduleManager.get(ShieldHudModule.class);
		WTapCueModule wTapCue = moduleManager.get(WTapCueModule.class);
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (screen instanceof ChatScreen) {
				ScreenMouseEvents.allowMouseClick(screen).register((s, click) ->
					!(click.button() == 0 && DynamicIslandModule.handleChatClick(click.x(), click.y()))
				);
			}
		});
		HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), (ctx, tickCounter) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player == null || mc.options.hudHidden) return;
			if (!(mc.currentScreen instanceof HudEditorScreen)) {
				int sw = mc.getWindow().getScaledWidth();
				int sh = mc.getWindow().getScaledHeight();
				if (depthTint != null) depthTint.renderOverlay(ctx, sw, sh);
				if (speedLines != null) speedLines.renderOverlay(ctx, sw, sh);
				if (lowHealthPulse != null) lowHealthPulse.renderOverlay(ctx, sw, sh);
				if (sunFlare != null) sunFlare.renderOverlay(ctx, sw, sh);
				if (wingTrails != null) wingTrails.renderRainHud(ctx, sw, sh);
				hudManager.renderAll(ctx, false, null, null);
				if (hitMarkers != null) hitMarkers.render(ctx);
				if (shieldHud != null) shieldHud.renderOverlay(ctx, sw, sh);
				if (wTapCue != null) wTapCue.renderOverlay(ctx, sw, sh);
				if (killBanner != null) killBanner.render(ctx);
				if (maceSmash != null) maceSmash.render(ctx);
				if (shieldBreaker != null) shieldBreaker.render(ctx);
				if (actionBarRestyler != null) actionBarRestyler.renderOverlay(ctx, sw, sh);
				if (instantReplay != null) instantReplay.onFrameEnd();
			}
		});

		// 3D World Visuals
		TargetEspModule targetEsp = moduleManager.get(TargetEspModule.class);
		AttackRangeModule attackRange = moduleManager.get(AttackRangeModule.class);
		TrajectoriesModule trajectories = moduleManager.get(TrajectoriesModule.class);
		HitParticlesModule hitParticles = moduleManager.get(HitParticlesModule.class);
		CritParticlesModule critParticles = moduleManager.get(CritParticlesModule.class);
		DamageNumbersModule damageNumbers = moduleManager.get(DamageNumbersModule.class);
		TotemPopModule totemPop = moduleManager.get(TotemPopModule.class);
		KillEffectsModule killEffects = moduleManager.get(KillEffectsModule.class);
		SwordSlashModule swordSlash = moduleManager.get(SwordSlashModule.class);
		ExplosiveRadiusModule explosiveRadius = moduleManager.get(ExplosiveRadiusModule.class);
		JumpCirclesModule jumpCircles = moduleManager.get(JumpCirclesModule.class);
		FootprintsModule footprints = moduleManager.get(FootprintsModule.class);
		TrailsModule trails = moduleManager.get(TrailsModule.class);
		EntityTrailsModule entityTrails = moduleManager.get(EntityTrailsModule.class);
		WorldParticlesModule worldParticles = moduleManager.get(WorldParticlesModule.class);
		GlowingItemsModule glowingItems = moduleManager.get(GlowingItemsModule.class);
		ChatBubblesModule chatBubbles = moduleManager.get(ChatBubblesModule.class);
		AmbienceModule ambience = moduleManager.get(AmbienceModule.class);
		WaypointsModule waypoints = moduleManager.get(WaypointsModule.class);
		NameTagsModule nameTags = moduleManager.get(NameTagsModule.class);
		BlockOverlayModule blockOverlay = moduleManager.get(BlockOverlayModule.class);
		PearlTimerModule pearlTimer = moduleManager.get(PearlTimerModule.class);
		BreakProgressModule breakProgress = moduleManager.get(BreakProgressModule.class);
		WaterRipplesModule waterRipples = moduleManager.get(WaterRipplesModule.class);
		BlockPopModule blockPop = moduleManager.get(BlockPopModule.class);
		LandDustModule landDust = moduleManager.get(LandDustModule.class);
		HorizonRaysModule horizonRays = moduleManager.get(HorizonRaysModule.class);
		FirefliesModule fireflies = moduleManager.get(FirefliesModule.class);
		WindStreamsModule windStreams = moduleManager.get(WindStreamsModule.class);
		WaterCausticsModule waterCaustics = moduleManager.get(WaterCausticsModule.class);
		LightBloomModule lightBloom = moduleManager.get(LightBloomModule.class);
		HitRing3DModule hitRing3d = moduleManager.get(HitRing3DModule.class);
		WetPuddlesModule wetPuddles = moduleManager.get(WetPuddlesModule.class);
		EmberFloatModule emberFloat = moduleManager.get(EmberFloatModule.class);
		LowMistModule lowMist = moduleManager.get(LowMistModule.class);

		WorldRenderEvents.AFTER_ENTITIES.register(context -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.world == null || mc.player == null) return;
			VertexConsumerProvider consumers = context.consumers();
			if (consumers == null) return;

			MatrixStack matrices = context.matrices();
			Vec3d camPos = context.worldState().cameraRenderState.pos;
			Quaternionf camRot = context.worldState().cameraRenderState.orientation;
			float tickDelta = mc.getRenderTickCounter().getTickProgress(false);

			if (ambience != null) ambience.renderSkyAurora(matrices, consumers, camPos, camRot);
			if (horizonRays != null) horizonRays.renderWorld(matrices, consumers, camPos);
			if (waterCaustics != null) waterCaustics.renderWorld(matrices, consumers, camPos);
			if (wetPuddles != null) wetPuddles.renderWorld(matrices, consumers, camPos);
			if (lowMist != null) lowMist.renderWorld(matrices, consumers, camPos);
			if (lightBloom != null) lightBloom.renderWorld(matrices, consumers, camPos, camRot);
			if (fireflies != null) fireflies.renderWorld(matrices, consumers, camPos, camRot);
			if (windStreams != null) windStreams.renderWorld(matrices, consumers, camPos, camRot);
			if (emberFloat != null) emberFloat.renderWorld(matrices, consumers, camPos, camRot);
			if (targetEsp != null) targetEsp.renderWorld(matrices, consumers, camPos, camRot, tickDelta);
			if (attackRange != null) attackRange.renderWorld(matrices, consumers, camPos, tickDelta);
			if (trajectories != null) trajectories.renderWorld(matrices, consumers, camPos, tickDelta);
			if (hitParticles != null) hitParticles.renderWorld(matrices, consumers, camPos, camRot);
			if (hitRing3d != null) hitRing3d.renderWorld(matrices, consumers, camPos, camRot);
			if (critParticles != null) critParticles.renderWorld(matrices, consumers, camPos, camRot);
			if (damageNumbers != null) damageNumbers.renderWorld(matrices, consumers, camPos, camRot);
			if (totemPop != null) totemPop.renderWorld(matrices, consumers, camPos, camRot);
			if (killEffects != null) killEffects.renderWorld(matrices, consumers, camPos, camRot);
			if (swordSlash != null) swordSlash.renderWorld(matrices, consumers, camPos);
			if (explosiveRadius != null) explosiveRadius.renderWorld(matrices, consumers, camPos, camRot, tickDelta);
			if (jumpCircles != null) jumpCircles.renderWorld(matrices, consumers, camPos);
			if (footprints != null) footprints.renderWorld(matrices, consumers, camPos, camRot);
			if (trails != null) trails.renderWorld(matrices, consumers, camPos, camRot, tickDelta);
			if (entityTrails != null) entityTrails.renderWorld(matrices, consumers, camPos, camRot);
			if (worldParticles != null) worldParticles.renderWorld(matrices, consumers, camPos, camRot);
			if (glowingItems != null) glowingItems.renderWorld(matrices, consumers, camPos, camRot, tickDelta);
			if (waypoints != null) waypoints.renderWorld(matrices, consumers, camPos, camRot);
			if (pearlTimer != null) pearlTimer.renderWorld(matrices, consumers, camPos, camRot);
			if (breakProgress != null) breakProgress.renderWorld(matrices, consumers, camPos, camRot);
			if (waterRipples != null) waterRipples.renderWorld(matrices, consumers, camPos);
			if (wingTrails != null) wingTrails.renderWorld(matrices, consumers, camPos);
			if (blockPop != null) blockPop.renderWorld(matrices, consumers, camPos, camRot);
			if (landDust != null) landDust.renderWorld(matrices, consumers, camPos, camRot);
			if (nameTags != null) nameTags.renderWorld(matrices, consumers, camPos, camRot, tickDelta);
			if (chatBubbles != null) chatBubbles.renderWorld(matrices, consumers, camPos, camRot, tickDelta);
		});

		WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outlineState) -> {
			if (blockOverlay == null || !blockOverlay.isEnabled()) return true;
			VertexConsumerProvider consumers = context.consumers();
			if (consumers == null) return true;
			Vec3d camPos = context.worldState().cameraRenderState.pos;
			return blockOverlay.renderOutline(context.matrices(), consumers, camPos, outlineState);
		});
	}

	public boolean handleKeyPress(int keyCode) {
		ClickGuiModule guiMod = moduleManager.get(ClickGuiModule.class);
		if (guiMod != null && keyCode == guiMod.getKeyCode()) {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.currentScreen == null) {
				while (menuKeyBinding.wasPressed()) {
					// Drain queued binding press
				}
				mc.setScreen(new ClickGuiScreen());
				return true;
			}
			return false;
		}
		InstantReplayModule replay = moduleManager.get(InstantReplayModule.class);
		if (replay != null) {
			replay.handleKey(keyCode);
		}
		TotemSwapModule totemSwap = moduleManager.get(TotemSwapModule.class);
		if (totemSwap != null) {
			totemSwap.handleKey(keyCode);
		}
		QuickPearlModule quickPearl = moduleManager.get(QuickPearlModule.class);
		if (quickPearl != null) {
			quickPearl.handleKey(keyCode);
		}
		ChestSwapModule chestSwap = moduleManager.get(ChestSwapModule.class);
		if (chestSwap != null) {
			chestSwap.handleKey(keyCode);
		}
		moduleManager.onKeyPress(keyCode);
		return false;
	}

	public ThemeManager getThemeManager() {
		return themeManager;
	}

	public ModuleManager getModuleManager() {
		return moduleManager;
	}

	public HudManager getHudManager() {
		return hudManager;
	}

	public NotificationManager getNotificationManager() {
		return notificationManager;
	}

	public ConfigManager getConfigManager() {
		return configManager;
	}

	public String getActiveProfile() {
		return activeProfile;
	}

	public void switchProfile(String name) {
		configManager.save(activeProfile);
		this.activeProfile = name;
		if (!configManager.load(name)) {
			// Apply curated defaults for newly created quick profiles
			ClickGuiModule gui = moduleManager.get(ClickGuiModule.class);
			if ("dark".equalsIgnoreCase(name)) {
				if (gui != null) {
					gui.hudStyle.setValue("Clean Dark");
					gui.themePreset.setValue("Midnight Pulse");
					gui.customColors.setValue(false);
					gui.glowIntensity.setValue(0.08);
					gui.animatedGradient.setValue(false);
					gui.animatedBorders.setValue(false);
					gui.syncThemeToManager();
				}
				setEnabledSafe(OptimizationModule.class, true);
				setEnabledSafe(CleanMenusModule.class, true);
				setEnabledSafe(DynamicIslandModule.class, true);
				setEnabledSafe(InfoHudModule.class, true);
				setEnabledSafe(TargetHudModule.class, true);
				setEnabledSafe(AutoSprintModule.class, true);
			} else if ("white".equalsIgnoreCase(name)) {
				if (gui != null) {
					gui.themePreset.setValue("iOS Ice");
					gui.hudStyle.setValue("Liquid Glass");
					gui.syncThemeToManager();
				}
				setEnabledSafe(OptimizationModule.class, true);
				setEnabledSafe(CleanMenusModule.class, true);
				setEnabledSafe(CineSkyModule.class, true);
				setEnabledSafe(AutoSprintModule.class, true);
				setEnabledSafe(TargetEspModule.class, true);
				setEnabledSafe(HitMarkersModule.class, true);
				setEnabledSafe(WTapCueModule.class, true);
				setEnabledSafe(TotemSwapModule.class, true);
				setEnabledSafe(QuickPearlModule.class, true);
				setEnabledSafe(CosmeticsModule.class, true);
			} else if ("pvp".equalsIgnoreCase(name)) {
				if (gui != null) {
					gui.themePreset.setValue("Rival Crimson");
					gui.hudStyle.setValue("Neon Outline");
					gui.syncThemeToManager();
				}
				setEnabledSafe(OptimizationModule.class, true);
				setEnabledSafe(ComboCounterModule.class, true);
				setEnabledSafe(AttackRangeModule.class, true);
				setEnabledSafe(TargetEspModule.class, true);
				setEnabledSafe(HitMarkersModule.class, true);
				setEnabledSafe(WTapCueModule.class, true);
				setEnabledSafe(AutoSprintModule.class, true);
				setEnabledSafe(TotemSwapModule.class, true);
			} else if ("chill".equalsIgnoreCase(name)) {
				if (gui != null) {
					gui.themePreset.setValue("iOS Ice");
					gui.hudStyle.setValue("Liquid Glass");
					gui.syncThemeToManager();
				}
				setEnabledSafe(CineSkyModule.class, true);
				setEnabledSafe(AmbienceModule.class, true);
				setEnabledSafe(SmoothCameraModule.class, true);
				setEnabledSafe(CosmeticsModule.class, true);
				setEnabledSafe(CleanMenusModule.class, true);
			}
			configManager.save(name);
		}
		ClickGuiModule gui = moduleManager.get(ClickGuiModule.class);
		if (gui != null) gui.syncThemeToManager();
	}

	private <T extends dev.pupsvisuals.module.Module> void setEnabledSafe(Class<T> cls, boolean enabled) {
		T m = moduleManager.get(cls);
		if (m != null) m.setEnabledSilent(enabled);
	}
}
