package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public class HitSoundsModule extends Module {
	public final ModeSetting preset = addSetting(new ModeSetting("Звук", "Тип звука при попадании", "Amethyst", "Amethyst", "Bell", "Orb", "Crit"));
	public final NumberSetting volume = addSetting(new NumberSetting("Громкость", "Громкость звука удара", 0.75, 0.1, 2.0, 0.05));
	public final NumberSetting pitch = addSetting(new NumberSetting("Тон", "Высота тона (pitch)", 1.15, 0.5, 2.0, 0.05));

	public HitSoundsModule() {
		super("HitSounds", "Приятный кастомный звук при ударе по противнику", Category.COMBAT, false);
	}

	public void playHitSound() {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.getSoundManager() == null) return;

		SoundEvent ev = switch (preset.getValue()) {
			case "Bell" -> SoundEvents.BLOCK_NOTE_BLOCK_BELL.value();
			case "Orb" -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
			case "Crit" -> SoundEvents.ENTITY_PLAYER_ATTACK_CRIT;
			default -> SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME;
		};

		mc.getSoundManager().play(PositionedSoundInstance.ui(ev, pitch.getFloat(), volume.getFloat()));
	}
}
