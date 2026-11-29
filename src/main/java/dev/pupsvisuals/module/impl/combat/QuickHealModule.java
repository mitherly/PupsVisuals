package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BindSetting;
import dev.pupsvisuals.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.potion.Potion;
import net.minecraft.potion.Potions;
import net.minecraft.registry.entry.RegistryEntry;
import org.lwjgl.glfw.GLFW;

public class QuickHealModule extends Module {
	public final BindSetting healKey = addSetting(new BindSetting("Клавиша хила", "Зажать для быстрого использования яблока / зелья с хотбара", GLFW.GLFW_KEY_R));
	public final BooleanSetting potsFirst = addSetting(new BooleanSetting("Сначала зелья", "Использовать взрывное зелье лечения раньше золотого яблока", false));

	private boolean activeHold = false;
	private int savedSlot = -1;

	public QuickHealModule() {
		super("QuickHeal", "Зажмите клавишу, чтобы переключиться на хил в хотбаре и зажать ПКМ", Category.COMBAT, false);
	}

	@Override
	protected void onDisable() {
		releaseHold(MinecraftClient.getInstance());
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.getWindow() == null) {
			releaseHold(mc);
			return;
		}

		int key = healKey.getKey();
		boolean pressed = mc.currentScreen == null && key > 0
			&& InputUtil.isKeyPressed(mc.getWindow(), key);

		if (pressed) {
			if (!activeHold) {
				int healSlot = findHealSlot(mc);
				if (healSlot < 0) return;
				savedSlot = mc.player.getInventory().getSelectedSlot();
				mc.player.getInventory().setSelectedSlot(healSlot);
				activeHold = true;
			}
			mc.options.useKey.setPressed(true);
		} else if (activeHold) {
			releaseHold(mc);
		}
	}

	private void releaseHold(MinecraftClient mc) {
		if (!activeHold) return;
		activeHold = false;
		if (mc != null && mc.options != null) {
			mc.options.useKey.setPressed(false);
		}
		if (mc != null && mc.player != null && savedSlot >= 0) {
			mc.player.getInventory().setSelectedSlot(savedSlot);
		}
		savedSlot = -1;
	}

	private int findHealSlot(MinecraftClient mc) {
		int eGapple = -1;
		int gapple = -1;
		int healPot = -1;

		for (int i = 0; i < 9; i++) {
			ItemStack st = mc.player.getInventory().getStack(i);
			if (st.isEmpty()) continue;
			if (st.isOf(Items.ENCHANTED_GOLDEN_APPLE) && eGapple < 0) {
				eGapple = i;
			} else if (st.isOf(Items.GOLDEN_APPLE) && gapple < 0) {
				gapple = i;
			} else if ((st.isOf(Items.SPLASH_POTION) || st.isOf(Items.POTION)) && healPot < 0) {
				PotionContentsComponent pc = st.get(DataComponentTypes.POTION_CONTENTS);
				if (pc != null && pc.potion().isPresent()) {
					RegistryEntry<Potion> p = pc.potion().get();
					if (p.equals(Potions.HEALING) || p.equals(Potions.STRONG_HEALING)
						|| p.equals(Potions.REGENERATION) || p.equals(Potions.STRONG_REGENERATION)) {
						healPot = i;
					}
				}
			}
		}

		if (potsFirst.isEnabled()) {
			if (healPot >= 0) return healPot;
			if (gapple >= 0) return gapple;
			return eGapple;
		}
		if (gapple >= 0) return gapple;
		if (healPot >= 0) return healPot;
		return eGapple;
	}
}
