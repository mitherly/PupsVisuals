package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.entry.RegistryEntry;

public class SlotGuardModule extends Module {
	public final BooleanSetting guardDrop = addSetting(new BooleanSetting("Защита от Q", "Блокирует случайный выброс оружия, тотемов и брони", true));
	public final BooleanSetting allowCtrlQ = addSetting(new BooleanSetting("Разрешить Ctrl+Q", "Позволяет выбрасывать предмет осознанно с Ctrl", true));
	public final BooleanSetting buffAlerts = addSetting(new BooleanSetting("Алерт баффов", "Уведомляет, когда Сила, Скорость или Огнестойкость < 10с", true));

	private long lastWarnMs = 0L;
	private boolean alertedStr = false;
	private boolean alertedSpd = false;
	private boolean alertedFire = false;

	public SlotGuardModule() {
		super("SlotGuard", "Защита ценных предметов от выброса и предупреждение об окончании баффов", Category.PLAYER, false);
	}

	@Override
	protected void onDisable() {
		alertedStr = false;
		alertedSpd = false;
		alertedFire = false;
	}

	public boolean shouldBlockDrop(ItemStack stack, boolean entireStack) {
		if (!isEnabled() || !guardDrop.isEnabled() || stack == null || stack.isEmpty()) return false;
		if (entireStack && allowCtrlQ.isEnabled()) return false;

		boolean valuable = stack.isOf(Items.TOTEM_OF_UNDYING)
			|| stack.isOf(Items.GOLDEN_APPLE)
			|| stack.isOf(Items.ENCHANTED_GOLDEN_APPLE)
			|| stack.isOf(Items.ENDER_PEARL)
			|| stack.isOf(Items.ELYTRA)
			|| stack.isOf(Items.BOW)
			|| stack.isOf(Items.CROSSBOW)
			|| stack.isOf(Items.TRIDENT)
			|| stack.isOf(Items.MACE)
			|| stack.isOf(Items.SHIELD)
			|| stack.contains(DataComponentTypes.WEAPON)
			|| stack.contains(DataComponentTypes.EQUIPPABLE)
			|| (stack.contains(DataComponentTypes.TOOL) && stack.hasEnchantments());

		if (!valuable) return false;

		long now = System.currentTimeMillis();
		if (now - lastWarnMs > 1500L) {
			lastWarnMs = now;
			PupsVisuals.get().getNotificationManager().push(
				"SlotGuard",
				dev.pupsvisuals.util.i18n.Lang.t("Выброс заблокирован", "Drop blocked")
					+ (allowCtrlQ.isEnabled() ? dev.pupsvisuals.util.i18n.Lang.t(" (Ctrl+Q чтобы скинуть)", " (Ctrl+Q to drop)") : ""),
				NotificationManager.Type.INFO,
				1500L
			);
		}
		return true;
	}

	@Override
	public void onTick() {
		if (!buffAlerts.isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		alertedStr = checkBuff(mc, StatusEffects.STRENGTH, dev.pupsvisuals.util.i18n.Lang.t("Сила", "Strength"), alertedStr);
		alertedSpd = checkBuff(mc, StatusEffects.SPEED, dev.pupsvisuals.util.i18n.Lang.t("Скорость", "Speed"), alertedSpd);
		alertedFire = checkBuff(mc, StatusEffects.FIRE_RESISTANCE, dev.pupsvisuals.util.i18n.Lang.t("Огнестойкость", "Fire Resistance"), alertedFire);
	}

	private boolean checkBuff(MinecraftClient mc, RegistryEntry<StatusEffect> effect, String name, boolean alreadyAlerted) {
		StatusEffectInstance inst = mc.player.getStatusEffect(effect);
		if (inst == null || inst.isInfinite()) return false;
		int ticks = inst.getDuration();
		if (ticks > 0 && ticks <= 200) {
			if (!alreadyAlerted) {
				PupsVisuals.get().getNotificationManager().push(
					dev.pupsvisuals.util.i18n.Lang.t("Бафф заканчивается", "Buff fading"),
					name + " (" + (ticks / 20) + dev.pupsvisuals.util.i18n.Lang.t("с)", "s)"),
					NotificationManager.Type.INFO,
					2000L
				);
				return true;
			}
			return true;
		}
		return false;
	}
}
