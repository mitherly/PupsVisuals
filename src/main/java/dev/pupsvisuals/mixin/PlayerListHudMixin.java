package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.CustomTabListModule;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
	@Shadow
	private Text header;
	@Shadow
	private Text footer;

	@Shadow
	private List<PlayerListEntry> collectPlayerEntries() {
		return List.of();
	}

	@Shadow
	public Text getPlayerName(PlayerListEntry entry) {
		return Text.empty();
	}

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void pupsvisuals$renderCustomTab(
		DrawContext context,
		int scaledWindowWidth,
		Scoreboard scoreboard,
		ScoreboardObjective objective,
		CallbackInfo ci
	) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CustomTabListModule mod = app.getModuleManager().get(CustomTabListModule.class);
		if (mod == null || !mod.isEnabled()) return;

		ci.cancel();
		mod.render(
			context,
			scaledWindowWidth,
			scoreboard,
			objective,
			this.collectPlayerEntries(),
			this::getPlayerName,
			this.header,
			this.footer
		);
	}
}
