package dev.pupsvisuals.module.impl.player;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import net.minecraft.client.MinecraftClient;

/**
 * Легитный ToggleSprint — автоматически зажимает спринт при движении вперёд.
 */
public class AutoSprintModule extends Module {
	public final BooleanSetting onlyForward = addSetting(new BooleanSetting("Только вперёд", "Включать спринт только при нажатии W", true));
	public final BooleanSetting keepInInventory = addSetting(new BooleanSetting("Не сбрасывать в меню", "Сохранять зажатие при открытии чата/инвентаря", false));

	public AutoSprintModule() {
		super("AutoSprint", "Автоматический бег (ToggleSprint) при движении вперёд", Category.PLAYER, false);
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;
		if (mc.currentScreen != null && !keepInInventory.isEnabled()) return;
		if (mc.player.isSneaking() || mc.player.isUsingItem() || mc.player.horizontalCollision) return;
		if (mc.player.getHungerManager().getFoodLevel() <= 6 && !mc.player.getAbilities().allowFlying) return;

		boolean movingForward = onlyForward.isEnabled()
			? mc.options.forwardKey.isPressed()
			: (mc.options.forwardKey.isPressed() || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed());

		if (movingForward) {
			mc.player.setSprinting(true);
		}
	}
}
