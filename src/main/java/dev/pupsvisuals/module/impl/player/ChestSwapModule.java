package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class ChestSwapModule extends Module {
	public final BindSetting swapKey = addSetting(new BindSetting("Клавиша", "Быстрая смена нагрудник ↔ элитры с хотбара", GLFW.GLFW_KEY_X));

	private int pendingRestoreSlot = -1;
	private long lastSwapMs = 0L;

	public ChestSwapModule() {
		super("ChestSwap", "Легитная смена нагрудника и элитр с хотбара в одно нажатие", Category.PLAYER, false);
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

	public boolean handleKey(int keyCode) {
		if (!isEnabled() || keyCode < 0 || keyCode != swapKey.getKey()) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.interactionManager == null || mc.currentScreen != null) return false;

		long now = System.currentTimeMillis();
		if (now - lastSwapMs < 200L) return false;

		ItemStack worn = mc.player.getEquippedStack(EquipmentSlot.CHEST);
		boolean wearingElytra = worn.isOf(Items.ELYTRA);

		int targetSlot = -1;
		for (int i = 0; i < 9; i++) {
			ItemStack st = mc.player.getInventory().getStack(i);
			if (st.isEmpty()) continue;
			if (wearingElytra) {
				EquippableComponent eq = st.get(DataComponentTypes.EQUIPPABLE);
				if (eq != null && eq.slot() == EquipmentSlot.CHEST && !st.isOf(Items.ELYTRA)) {
					targetSlot = i;
					break;
				}
			} else if (st.isOf(Items.ELYTRA)) {
				targetSlot = i;
				break;
			}
		}

		if (targetSlot < 0) {
			PupsVisuals.get().getNotificationManager().push(
				"ChestSwap",
				wearingElytra
					? dev.pupsvisuals.util.i18n.Lang.t("В хотбаре нет нагрудника", "No chestplate in hotbar")
					: dev.pupsvisuals.util.i18n.Lang.t("В хотбаре нет элитр", "No elytra in hotbar"),
				NotificationManager.Type.INFO,
				1400L
			);
			return true;
		}

		lastSwapMs = now;
		int prevSlot = mc.player.getInventory().getSelectedSlot();
		mc.player.getInventory().setSelectedSlot(targetSlot);
		ActionResult res = mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
		if (res.isAccepted()) {
			PupsVisuals.get().getNotificationManager().push(
				"ChestSwap",
				wearingElytra
					? dev.pupsvisuals.util.i18n.Lang.t("Надет нагрудник", "Equipped chestplate")
					: dev.pupsvisuals.util.i18n.Lang.t("Надеты элитры", "Equipped elytra"),
				NotificationManager.Type.SUCCESS,
				1200L
			);
		}
		if (prevSlot != targetSlot) {
			pendingRestoreSlot = prevSlot;
		}
		return true;
	}
}
