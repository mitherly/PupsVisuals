package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.StringSetting;
import dev.pupsvisuals.util.discord.DiscordIPC;
import net.minecraft.client.MinecraftClient;

import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class DiscordRpcModule extends Module {
	// Users can set their own Discord Developer Application ID directly inside ClickGUI
	public final StringSetting applicationId = addSetting(new StringSetting("App ID", "ID приложения из Discord Developer Portal", "1314893506187493416", "Вставьте Discord App ID...", 24));
	public final ModeSetting detailsMode = addSetting(new ModeSetting("Строка статуса", "Что показывать в Discord", "Server & World", "Server & World", "Modules & Style", "Combat & HP", "Custom"));
	public final StringSetting customDetails = addSetting(new StringSetting("Свой текст", "Пользовательский текст в статусе Discord", "Играет с PupsVisuals 1.21.11", "Текст статуса...", 64));
	public final BooleanSetting hideServerIp = addSetting(new BooleanSetting("Скрывать IP", "Показывать просто Multiplayer вместо адреса сервера", false));
	public final BooleanSetting showProfile = addSetting(new BooleanSetting("Профиль конфига", "Показывать активный конфиг в нижней строке", true));
	public final BooleanSetting showCosmetic = addSetting(new BooleanSetting("Косметика в статусе", "Показывать выбранную 3D модельку", true));

	private final DiscordIPC ipc = new DiscordIPC();
	private ScheduledExecutorService worker;

	public DiscordRpcModule() {
		super("DiscordRPC", "Красивый статус PupsVisuals в профиле Discord (IPC)", Category.PLAYER, false);
		customDetails.visibleWhen(() -> detailsMode.is("Custom"));
	}

	@Override
	protected void onEnable() {
		startWorker();
	}

	@Override
	protected void onDisable() {
		stopWorker();
		ipc.close();
	}

	private synchronized void startWorker() {
		if (worker != null && !worker.isShutdown()) return;
		worker = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "PupsVisuals-DiscordRPC");
			t.setDaemon(true);
			return t;
		});
		worker.scheduleAtFixedRate(this::tickRpcSafe, 0L, 4L, TimeUnit.SECONDS);
	}

	private synchronized void stopWorker() {
		if (worker != null) {
			worker.shutdownNow();
			worker = null;
		}
	}

	private void tickRpcSafe() {
		try {
			if (!isEnabled()) return;
			String appId = applicationId.getValue().trim();
			if (appId.isEmpty()) return;

			if (!ipc.isConnected() && !ipc.connect(appId)) {
				return;
			}

			MinecraftClient mc = MinecraftClient.getInstance();
			PupsVisuals app = PupsVisuals.get();
			if (app == null) return;

			String details;
			if (detailsMode.is("Custom")) {
				details = customDetails.getValue();
			} else if (mc.world == null || mc.player == null) {
				details = dev.pupsvisuals.util.i18n.Lang.t("В главном меню PupsVisuals", "In PupsVisuals main menu");
			} else if (detailsMode.is("Modules & Style")) {
				int enabled = app.getModuleManager().getEnabledModules().size();
				details = dev.pupsvisuals.util.i18n.Lang.t("Визуалов активно: ", "Active visuals: ") + enabled + " • " + app.getThemeManager().getHudStyle().displayName;
			} else if (detailsMode.is("Combat & HP")) {
				float hp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
				details = String.format(Locale.US, dev.pupsvisuals.util.i18n.Lang.t("В игре • %.1f HP • %d FPS", "In game • %.1f HP • %d FPS"), hp, mc.getCurrentFps());
			} else {
				if (mc.isInSingleplayer()) {
					details = dev.pupsvisuals.util.i18n.Lang.t("Одиночная игра (1.21.11)", "Singleplayer (1.21.11)");
				} else if (mc.getCurrentServerEntry() != null && !hideServerIp.isEnabled()) {
					details = dev.pupsvisuals.util.i18n.Lang.t("Сервер: ", "Server: ") + mc.getCurrentServerEntry().address;
				} else {
					details = dev.pupsvisuals.util.i18n.Lang.t("Сетевая игра (1.21.11)", "Multiplayer (1.21.11)");
				}
			}

			StringBuilder state = new StringBuilder("Minecraft 1.21.11");
			if (showProfile.isEnabled()) {
				state.append(" • cfg: ").append(app.getActiveProfile());
			}
			if (showCosmetic.isEnabled()) {
				CosmeticsModule cos = app.getModuleManager().get(CosmeticsModule.class);
				if (cos != null && cos.isEnabled()) {
					state.append(" • ").append(cos.mode.getValue());
				}
			}

			ipc.updatePresence(details, state.toString(), "logo", "PupsVisuals • Liquid Glass", app.getThemeManager().getPreset().displayName);
		} catch (Exception ignored) {
			// Stay silent if Discord is closed or busy
		}
	}

	public boolean isDiscordConnected() {
		return isEnabled() && ipc.isConnected();
	}
}
