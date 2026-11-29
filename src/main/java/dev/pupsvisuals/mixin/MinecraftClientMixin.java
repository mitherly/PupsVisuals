package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.player.SlotGuardModule;
import dev.pupsvisuals.module.impl.theme.ClickGuiModule;
import dev.pupsvisuals.module.impl.theme.CustomPauseMenuModule;
import dev.pupsvisuals.ui.gui.CustomPauseScreen;
import dev.pupsvisuals.ui.gui.CustomTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen pupsvisuals$customTitleScreen(Screen screen) {
		if (screen instanceof TitleScreen) {
			if (CustomTitleScreen.bypassOnce) {
				CustomTitleScreen.bypassOnce = false;
				return screen;
			}
			PupsVisuals app = PupsVisuals.get();
			if (app != null) {
				ClickGuiModule gui = app.getModuleManager().get(ClickGuiModule.class);
				if (gui == null || gui.customMenu.isEnabled()) {
					return new CustomTitleScreen();
				}
			}
		} else if (screen instanceof GameMenuScreen gms && gms.shouldShowMenu()) {
			PupsVisuals app = PupsVisuals.get();
			if (app != null) {
				CustomPauseMenuModule pauseMod = app.getModuleManager().get(CustomPauseMenuModule.class);
				if (pauseMod != null && pauseMod.isEnabled()) {
					return new CustomPauseScreen();
				}
			}
		}
		return screen;
	}

	@Redirect(
		method = "handleInputEvents",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;dropSelectedItem(Z)Z")
	)
	private boolean pupsvisuals$guardDrop(ClientPlayerEntity player, boolean entireStack) {
		PupsVisuals app = PupsVisuals.get();
		if (app != null) {
			SlotGuardModule guard = app.getModuleManager().get(SlotGuardModule.class);
			if (guard != null && guard.shouldBlockDrop(player.getMainHandStack(), entireStack)) {
				return false;
			}
		}
		return player.dropSelectedItem(entireStack);
	}
}
