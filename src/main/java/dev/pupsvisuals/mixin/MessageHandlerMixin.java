package dev.pupsvisuals.mixin;

import com.mojang.authlib.GameProfile;
import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.world.ChatBubblesModule;
import net.minecraft.client.network.message.MessageHandler;
import net.minecraft.network.message.MessageType;
import net.minecraft.network.message.SignedMessage;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.time.Instant;

@Mixin(MessageHandler.class)
public class MessageHandlerMixin {
	@Inject(method = "processChatMessageInternal", at = @At("RETURN"))
	private void pupsvisuals$onSignedChat(
		MessageType.Parameters params,
		SignedMessage message,
		Text decorated,
		GameProfile sender,
		boolean onlyShowSecureChat,
		Instant receptionTimestamp,
		CallbackInfoReturnable<Boolean> cir
	) {
		if (!cir.getReturnValueZ() || message == null || sender == null) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ChatBubblesModule cb = app.getModuleManager().get(ChatBubblesModule.class);
		if (cb != null && cb.isEnabled()) {
			cb.onSignedChat(sender.id(), message.getSignedContent());
		}
	}

	@Inject(method = "onProfilelessMessage", at = @At("TAIL"))
	private void pupsvisuals$onProfilelessChat(Text content, MessageType.Parameters params, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ChatBubblesModule cb = app.getModuleManager().get(ChatBubblesModule.class);
		if (cb != null && cb.isEnabled()) {
			cb.onUnboundChat(content);
		}
	}

	@Inject(method = "onGameMessage", at = @At("TAIL"))
	private void pupsvisuals$onGameMessage(Text message, boolean overlay, CallbackInfo ci) {
		if (overlay) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ChatBubblesModule cb = app.getModuleManager().get(ChatBubblesModule.class);
		if (cb != null && cb.isEnabled()) {
			cb.onUnboundChat(message);
		}
	}
}
