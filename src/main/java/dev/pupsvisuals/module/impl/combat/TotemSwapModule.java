package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.mixin.ClientPlayerInteractionManagerAccessor;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerActionC2SPacket;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.lwjgl.glfw.GLFW;

/**
 * Помощник перекладки тотема в левую руку:
 * - Клавиша (Хотбар): перенос по клавише с хотбара (с корректной синхронизацией слота) или из инвентаря;
 * - Hover в инвентаре: быстрый перенос при наведении + нажатии/удержании клавиши в открытом инвентаре;
 * - Авто-хотбар (Low HP): автоматический перенос при падении HP ниже порога или после срабатывания тотема;
 * - Авто (Всегда): автоматическое поддержание тотема в левой руке, если он есть в хотбаре или инвентаре.
 */
public class TotemSwapModule extends Module {
	public final ModeSetting mode = addSetting(new ModeSetting(
		"Режим",
		"Способ переноса тотема в левую руку",
		"Клавиша (Хотбар)",
		"Клавиша (Хотбар)",
		"Hover в инвентаре",
		"Авто-хотбар (Low HP)",
		"Авто (Всегда)"
	));
	public final BindSetting swapKey = addSetting(new BindSetting("Клавиша тотема", "Переложить тотем в левую руку / с ховера", GLFW.GLFW_KEY_V));
	public final NumberSetting healthThreshold = addSetting(new NumberSetting("Порог HP", "При скольких HP (с поглощением) переносить тотем", 8.0, 2.0, 20.0, 1.0));
	public final BooleanSetting afterPop = addSetting(new BooleanSetting("После поп-тотема", "Сразу добирать тотем в Low HP режиме после срабатывания", true));
	public final BooleanSetting fromInventory = addSetting(new BooleanSetting("Из инвентаря", "Брать тотем из основного инвентаря, если его нет в хотбаре", true));
	public final NumberSetting swapDelay = addSetting(new NumberSetting("Задержка (мс)", "Минимальная пауза между автоперекладками", 120.0, 0.0, 500.0, 20.0));
	public final BooleanSetting returnSlot = addSetting(new BooleanSetting("Возвращать слот", "Возвращаться к прежнему слоту на следующем тике", true));

	private long lastSwapMs = 0L;
	private int pendingRestoreSlot = -1;
	private int swappedFromSlot = -1;
	private boolean pendingPopRefill = false;

	public TotemSwapModule() {
		super("TotemSwap", "Перенос тотема в левую руку по клавише, ховеру или автоматически", Category.COMBAT, false);
		healthThreshold.visibleWhen(() -> mode.is("Авто-хотбар (Low HP)"));
		afterPop.visibleWhen(() -> mode.is("Авто-хотбар (Low HP)"));
		swapKey.visibleWhen(() -> mode.is("Клавиша (Хотбар)") || mode.is("Hover в инвентаре"));
		swapDelay.visibleWhen(() -> mode.is("Авто-хотбар (Low HP)") || mode.is("Авто (Всегда)"));
	}

	@Override
	protected void onDisable() {
		pendingRestoreSlot = -1;
		swappedFromSlot = -1;
		pendingPopRefill = false;
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (pendingRestoreSlot >= 0) {
			if (mc.player != null && mc.interactionManager != null
				&& mc.player.getInventory().getSelectedSlot() == swappedFromSlot) {
				mc.player.getInventory().setSelectedSlot(pendingRestoreSlot);
				((ClientPlayerInteractionManagerAccessor) mc.interactionManager).pupsvisuals$syncSelectedSlot();
			}
			pendingRestoreSlot = -1;
			swappedFromSlot = -1;
		}

		if (mc.player == null || mc.world == null || mc.getNetworkHandler() == null || mc.interactionManager == null) {
			pendingPopRefill = false;
			return;
		}
		if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
			pendingPopRefill = false;
			return;
		}

		boolean autoAlways = mode.is("Авто (Всегда)");
		boolean autoLowHp = mode.is("Авто-хотбар (Low HP)");
		if (!autoAlways && !autoLowHp) return;

		if (autoLowHp && !pendingPopRefill) {
			float totalHp = mc.player.getHealth() + mc.player.getAbsorptionAmount();
			if (totalHp > healthThreshold.getFloat()) return;
		}

		long delay = Math.max(80L, Math.round(swapDelay.getValue()));
		if (performSwap(mc, false, delay)) {
			pendingPopRefill = false;
		}
	}

	public boolean handleKey(int keyCode) {
		if (!isEnabled() || keyCode < 0 || keyCode != swapKey.getKey()) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.currentScreen != null) return false;
		if (mode.is("Клавиша (Хотбар)")) {
			return performSwap(mc, true, 160L);
		}
		return false;
	}

	/** Вызывается из HandledScreenMixin при нажатии клавиши в открытом инвентаре / контейнере. */
	public boolean onInventoryKeyPress(int keyCode, Slot hoveredSlot, int syncId) {
		if (!isEnabled() || keyCode < 0 || keyCode != swapKey.getKey()) return false;
		if (!mode.is("Hover в инвентаре") && !mode.is("Клавиша (Хотбар)")) return false;
		if (hoveredSlot != null && hoveredSlot.hasStack() && hoveredSlot.getStack().isOf(Items.TOTEM_OF_UNDYING)) {
			return swapScreenSlotToOffhand(hoveredSlot, syncId, 120L);
		}
		if (mode.is("Клавиша (Хотбар)")) {
			MinecraftClient mc = MinecraftClient.getInstance();
			return mc.player != null && performSwap(mc, true, 160L);
		}
		return false;
	}

	/** Вызывается из HandledScreenMixin при удержании клавиши и наведении на тотем в инвентаре. */
	public void onInventorySlotHover(Slot hoveredSlot, int syncId) {
		if (!isEnabled() || !mode.is("Hover в инвентаре") || hoveredSlot == null || !hoveredSlot.hasStack()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.interactionManager == null || mc.getWindow() == null) return;
		if (!hoveredSlot.getStack().isOf(Items.TOTEM_OF_UNDYING)) return;
		if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;

		int key = swapKey.getKey();
		if (key > 0 && !InputUtil.isKeyPressed(mc.getWindow(), key)) return;
		swapScreenSlotToOffhand(hoveredSlot, syncId, 180L);
	}

	/** Вызывается из ClientPlayNetworkHandlerMixin сразу при срабатывании тотема локального игрока. */
	public void onLocalTotemPop() {
		if (!isEnabled()) return;
		if (mode.is("Авто (Всегда)") || (mode.is("Авто-хотбар (Low HP)") && afterPop.isEnabled())) {
			pendingPopRefill = true;
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.player != null && mc.interactionManager != null && mc.getNetworkHandler() != null) {
				if (performSwap(mc, false, 0L)) {
					pendingPopRefill = false;
				}
			}
		}
	}

	private boolean swapScreenSlotToOffhand(Slot hoveredSlot, int syncId, long minCooldownMs) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.interactionManager == null) return false;
		if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return false;

		long now = System.currentTimeMillis();
		if (now - lastSwapMs < minCooldownMs) return false;
		lastSwapMs = now;

		mc.interactionManager.clickSlot(syncId, hoveredSlot.id, 40, SlotActionType.SWAP, mc.player);
		return true;
	}

	private boolean performSwap(MinecraftClient mc, boolean notifyIfMissing, long minCooldownMs) {
		if (mc.player == null || mc.interactionManager == null || mc.getNetworkHandler() == null) return false;
		long now = System.currentTimeMillis();
		if (now - lastSwapMs < minCooldownMs) return false;
		if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return false;

		int hotbarSlot = -1;
		for (int i = 0; i < 9; i++) {
			ItemStack st = mc.player.getInventory().getStack(i);
			if (st.isOf(Items.TOTEM_OF_UNDYING)) {
				hotbarSlot = i;
				break;
			}
		}

		// 1. Хотбар-свап при закрытом экране: обязательная синхронизация selectedSlot до отправки SWAP пакета
		if (hotbarSlot >= 0 && mc.currentScreen == null) {
			lastSwapMs = now;
			int prevSlot = mc.player.getInventory().getSelectedSlot();
			if (prevSlot != hotbarSlot) {
				mc.player.getInventory().setSelectedSlot(hotbarSlot);
			}
			((ClientPlayerInteractionManagerAccessor) mc.interactionManager).pupsvisuals$syncSelectedSlot();
			mc.getNetworkHandler().sendPacket(new PlayerActionC2SPacket(
				PlayerActionC2SPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ORIGIN, Direction.DOWN
			));
			if (returnSlot.isEnabled() && prevSlot != hotbarSlot) {
				pendingRestoreSlot = prevSlot;
				swappedFromSlot = hotbarSlot;
			}
			return true;
		}

		// 2. Перенос из основного инвентаря (или из открытого контейнера по player inventory слотам)
		if (fromInventory.isEnabled() || mc.currentScreen != null) {
			ScreenHandler handler = mc.player.currentScreenHandler;
			if (handler != null) {
				Slot target = null;
				for (Slot s : handler.slots) {
					if (s.inventory == mc.player.getInventory() && s.hasStack() && s.getStack().isOf(Items.TOTEM_OF_UNDYING)) {
						target = s;
						break;
					}
				}
				if (target != null) {
					lastSwapMs = now;
					mc.interactionManager.clickSlot(handler.syncId, target.id, 40, SlotActionType.SWAP, mc.player);
					return true;
				}
			}
		}

		if (notifyIfMissing) {
			PupsVisuals.get().getNotificationManager().push(
				"TotemSwap",
				fromInventory.isEnabled()
					? dev.pupsvisuals.util.i18n.Lang.t("В инвентаре нет тотема", "No totem in inventory")
					: dev.pupsvisuals.util.i18n.Lang.t("В хотбаре нет тотема", "No totem in hotbar"),
				NotificationManager.Type.INFO,
				1400L
			);
		}
		return false;
	}
}
