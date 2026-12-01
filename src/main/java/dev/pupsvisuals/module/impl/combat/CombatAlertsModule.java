package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.ui.notify.NotificationManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class CombatAlertsModule extends Module {
	public final BooleanSetting potionAlerts = addSetting(new BooleanSetting("Зелья", "Уведомлять когда Сила/Скорость/Огнестойкость почти истекли", true));
	public final BooleanSetting armorAlert = addSetting(new BooleanSetting("Прочность брони", "Предупреждать о критически сломанной броне", true));
	public final BooleanSetting totemAlert = addSetting(new BooleanSetting("Запас тотемов", "Предупреждать когда остался 1 тотем", true));
	public final NumberSetting armorThreshold = addSetting(new NumberSetting("Порог брони %", "Порог прочности для уведомления", 20.0, 8.0, 45.0, 2.0));

	private int ticker = 0;
	private boolean alertedStr = false, alertedSpd = false, alertedFire = false;
	private int lastTotemWarnCount = -1;
	private int armorWarnMask = 0;

	public CombatAlertsModule() {
		super("CombatAlerts", "Умные уведомления о броне, истекающих баффах и тотемах", Category.COMBAT, false);
	}

	@Override
	protected void onDisable() {
		alertedStr = false;
		alertedSpd = false;
		alertedFire = false;
		lastTotemWarnCount = -1;
		armorWarnMask = 0;
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || (ticker++ % 5) != 0) return;
		NotificationManager notify = PupsVisuals.get().getNotificationManager();

		if (potionAlerts.isEnabled()) {
			alertedStr = checkPotion(mc, StatusEffects.STRENGTH, dev.pupsvisuals.util.i18n.Lang.t("Сила", "Strength"), alertedStr, notify);
			alertedSpd = checkPotion(mc, StatusEffects.SPEED, dev.pupsvisuals.util.i18n.Lang.t("Скорость", "Speed"), alertedSpd, notify);
			alertedFire = checkPotion(mc, StatusEffects.FIRE_RESISTANCE, dev.pupsvisuals.util.i18n.Lang.t("Огнестойкость", "Fire Resistance"), alertedFire, notify);
		}

		if (armorAlert.isEnabled()) {
			EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
			String[] names = {
				dev.pupsvisuals.util.i18n.Lang.t("Шлем", "Helmet"),
				dev.pupsvisuals.util.i18n.Lang.t("Нагрудник", "Chestplate"),
				dev.pupsvisuals.util.i18n.Lang.t("Поножи", "Leggings"),
				dev.pupsvisuals.util.i18n.Lang.t("Ботинки", "Boots")
			};
			double thr = armorThreshold.getValue() * 0.01;
			for (int i = 0; i < slots.length; i++) {
				ItemStack st = mc.player.getEquippedStack(slots[i]);
				int bit = 1 << i;
				if (!st.isEmpty() && st.isDamageable() && st.getMaxDamage() > 0) {
					double left = 1.0 - (st.getDamage() / (double) st.getMaxDamage());
					if (left <= thr) {
						if ((armorWarnMask & bit) == 0) {
							armorWarnMask |= bit;
							notify.push("CombatAlerts", names[i] + dev.pupsvisuals.util.i18n.Lang.t(" — осталось ", " — ") + Math.round(left * 100.0) + dev.pupsvisuals.util.i18n.Lang.t("%!", "% left!"), NotificationManager.Type.DISABLE, 3000L);
						}
					} else if (left > thr + 0.08) {
						armorWarnMask &= ~bit;
					}
				} else {
					armorWarnMask &= ~bit;
				}
			}
		}

		if (totemAlert.isEnabled()) {
			int totems = 0;
			if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) totems++;
			for (int i = 0; i < 36; i++) {
				ItemStack st = mc.player.getInventory().getStack(i);
				if (st.isOf(Items.TOTEM_OF_UNDYING)) totems++;
			}
			if (totems == 1 && lastTotemWarnCount > 1) {
				notify.push("CombatAlerts", dev.pupsvisuals.util.i18n.Lang.t("Остался последний тотем!", "Last totem remaining!"), NotificationManager.Type.DISABLE, 3200L);
			}
			lastTotemWarnCount = totems;
		}
	}

	private boolean checkPotion(
		MinecraftClient mc,
		net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> eff,
		String label,
		boolean alreadyAlerted,
		NotificationManager notify
	) {
		StatusEffectInstance inst = mc.player.getStatusEffect(eff);
		if (inst == null) return false;
		int dur = inst.getDuration();
		if (dur > 0 && dur <= 160 && !alreadyAlerted) {
			notify.push("CombatAlerts", label + dev.pupsvisuals.util.i18n.Lang.t(" закончится через " + (dur / 20) + "с", " ends in " + (dur / 20) + "s"), NotificationManager.Type.INFO, 2500L);
			return true;
		}
		if (dur > 240) return false;
		return alreadyAlerted;
	}
}
