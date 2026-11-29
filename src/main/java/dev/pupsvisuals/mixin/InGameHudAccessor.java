package dev.pupsvisuals.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(InGameHud.class)
public interface InGameHudAccessor {
	@Accessor("overlayMessage")
	Text pupsvisuals$getOverlayMessage();

	@Accessor("overlayRemaining")
	int pupsvisuals$getOverlayRemaining();

	@Accessor("title")
	Text pupsvisuals$getTitle();

	@Accessor("subtitle")
	Text pupsvisuals$getSubtitle();

	@Accessor("titleRemainTicks")
	int pupsvisuals$getTitleRemainTicks();
}
