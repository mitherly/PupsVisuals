package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class QuickPearlModule extends Module {
	public final ModeSetting itemMode = addSetting(new ModeSetting("Предмет", "Что использовать по нажатию", "Auto", "Auto", "Pearl", "Rocket", "WindCharge"));
	public final BooleanSetting middleClick = addSetting(new BooleanSetting("СКМ", "Использовать по нажатию средней кнопки мыши", true));
	public final BindSetting bindKey = addSetting(new BindSetting("Клавиша", "Дополнительная клавиша быстрого броска", GLFW.GLFW_KEY_UNKNOWN));

	private int pendingRestoreSlot = -1;
	private long lastUseMs = 0L;

	public QuickPearlModule() {
		super("QuickPearl", "Легитный быстрый бросок жемчуга, фейерверка или заряда ветра с хотбара", Category.COMBAT, false);
	}

	@Override
	protected void onDisable() {
		pendingRestoreSlot = -1;
	}

	@Override
	public void onTick() {
		if (pendingRestoreSlot < 0) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player != null) {
			mc.player.getInventory().setSelectedSlot(pendingRestoreSlot);
		}
		pendingRestoreSlot = -1;
	}

	public void onMouseButton(int button) {
		if (!isEnabled() || !middleClick.isEnabled() || button != GLFW.GLFW_MOUSE_BUTTON_MIDDLE) return;
		triggerUse();
	}

	public boolean handleKey(int keyCode) {
		if (!isEnabled() || keyCode < 0 || keyCode != bindKey.getKey()) return false;
		triggerUse();
		return true;
	}

	private void triggerUse() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.interactionManager == null || mc.currentScreen != null) return;
		long now = System.currentTimeMillis();
		if (now - lastUseMs < 180L) return;

		int slot = findHotbarItem(mc);
		if (slot < 0) {
			PupsVisuals.get().getNotificationManager().push("QuickPearl", dev.pupsvisuals.util.i18n.Lang.t("Нет предмета в хотбаре", "Item not in hotbar"), NotificationManager.Type.INFO, 1200L);
			return;
		}

		lastUseMs = now;
		int prevSlot = mc.player.getInventory().getSelectedSlot();
		mc.player.getInventory().setSelectedSlot(slot);
		ActionResult res = mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
		if (res.isAccepted()) {
			mc.player.swingHand(Hand.MAIN_HAND);
		}
		if (prevSlot != slot) {
			pendingRestoreSlot = prevSlot;
		}
	}

	private int findHotbarItem(MinecraftClient mc) {
		if (itemMode.is("Pearl")) return findItem(mc, Items.ENDER_PEARL);
		if (itemMode.is("Rocket")) return findItem(mc, Items.FIREWORK_ROCKET);
		if (itemMode.is("WindCharge")) return findItem(mc, Items.WIND_CHARGE);

		// Auto: firework while gliding, otherwise pearl, otherwise wind charge
		if (mc.player.isGliding()) {
			int r = findItem(mc, Items.FIREWORK_ROCKET);
			if (r >= 0) return r;
		}
		int p = findItem(mc, Items.ENDER_PEARL);
		if (p >= 0) return p;
		int w = findItem(mc, Items.WIND_CHARGE);
		if (w >= 0) return w;
		return findItem(mc, Items.FIREWORK_ROCKET);
	}

	private static int findItem(MinecraftClient mc, Item item) {
		for (int i = 0; i < 9; i++) {
			if (mc.player.getInventory().getStack(i).isOf(item)) {
				return i;
			}
		}
		return -1;
	}
}
