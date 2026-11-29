package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.BossBarRestylerModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.BossBarHud;
import net.minecraft.client.gui.hud.ClientBossBar;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

@Mixin(BossBarHud.class)
public class BossBarHudMixin {
	@Shadow
	@Final
	Map<UUID, ClientBossBar> bossBars;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$renderBossBars(DrawContext context, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		BossBarRestylerModule restyler = app.getModuleManager().get(BossBarRestylerModule.class);
		if (restyler != null && restyler.renderBossBars(context, bossBars)) {
			ci.cancel();
		}
	}
}
