package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.hud.ChatAnimationsModule;
import dev.pupsvisuals.module.impl.theme.CleanMenusModule;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.ChatHud;
import net.minecraft.client.gui.hud.ChatHudLine;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Locale;

@Mixin(ChatHud.class)
public abstract class ChatHudMixin {
	@Shadow
	@Final
	private List<ChatHudLine> messages;

	@Shadow
	protected abstract void refresh();

	@Unique
	private static ChatHudMixin pupsvisuals$activeMixin = null;

	@Unique
	private boolean pupsvisuals$pushedChat = false;
	@Unique
	private DrawContext pupsvisuals$activeContext = null;
	@Unique
	private int pupsvisuals$minX, pupsvisuals$minY, pupsvisuals$maxX, pupsvisuals$maxY, pupsvisuals$maxBgAlpha;
	@Unique
	private String pupsvisuals$lastPlain = "";
	@Unique
	private int pupsvisuals$repeatCount = 1;
	@Unique
	private long pupsvisuals$lastMsgMs = 0L;

	@ModifyVariable(
		method = "addMessage(Lnet/minecraft/text/Text;Lnet/minecraft/network/message/MessageSignatureData;Lnet/minecraft/client/gui/hud/MessageIndicator;)V",
		at = @At("HEAD"),
		argsOnly = true,
		index = 1
	)
	private Text pupsvisuals$enhanceIncomingChat(Text message) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null || message == null) return message;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm == null || !cm.isEnabled()) return message;

		String plain = message.getString();
		Text result = message;
		long now = System.currentTimeMillis();

		if (cm.collapseDuplicates.isEnabled()) {
			if (!plain.isEmpty() && !this.messages.isEmpty() && plain.equals(pupsvisuals$lastPlain) && (now - pupsvisuals$lastMsgMs) < 15000L) {
				pupsvisuals$repeatCount++;
				this.messages.removeFirst();
				this.refresh();
				result = result.copy().append(Text.literal(" [x" + pupsvisuals$repeatCount + "]").formatted(Formatting.GRAY));
			} else {
				pupsvisuals$lastPlain = plain;
				pupsvisuals$repeatCount = 1;
			}
			pupsvisuals$lastMsgMs = now;
		}

		if (cm.highlightMentions.isEnabled()) {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc != null && mc.player != null) {
				String nick = mc.player.getName().getString();
				if (!nick.isEmpty() && !plain.startsWith("<" + nick + ">") && plain.toLowerCase(Locale.ROOT).contains(nick.toLowerCase(Locale.ROOT))) {
					int accent = app.getThemeManager().getPrimary() & 0x00FFFFFF;
					MutableText badge = Text.literal("★ ").styled(style -> style.withColor(accent));
					result = badge.append(result);
				}
			}
		}

		return result;
	}

	@Inject(method = "addMessage(Lnet/minecraft/client/gui/hud/ChatHudLine;)V", at = @At("HEAD"))
	private void pupsvisuals$onChatAdd(ChatHudLine message, CallbackInfo ci) {
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ChatAnimationsModule ca = app.getModuleManager().get(ChatAnimationsModule.class);
		if (ca != null && ca.isEnabled()) {
			ca.onNewMessage();
		}
	}

	@Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V", at = @At("HEAD"))
	private void pupsvisuals$renderHead(DrawContext context, TextRenderer textRenderer, int currentTick, int mouseX, int mouseY, boolean focused, boolean bl, CallbackInfo ci) {
		pupsvisuals$activeMixin = this;
		pupsvisuals$activeContext = context;
		pupsvisuals$minX = Integer.MAX_VALUE;
		pupsvisuals$minY = Integer.MAX_VALUE;
		pupsvisuals$maxX = Integer.MIN_VALUE;
		pupsvisuals$maxY = Integer.MIN_VALUE;
		pupsvisuals$maxBgAlpha = 0;

		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		ChatAnimationsModule ca = app.getModuleManager().get(ChatAnimationsModule.class);
		if (ca != null && ca.isEnabled()) {
			float yOff = ca.getCurrentYOffset();
			if (yOff > 0.1f) {
				context.getMatrices().pushMatrix();
				context.getMatrices().translate(0.0f, yOff);
				pupsvisuals$pushedChat = true;
			}
		}
	}

	@Redirect(
		method = "method_75802",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/hud/ChatHud$Backend;fill(IIIII)V")
	)
	private static void pupsvisuals$collectChatBg(ChatHud.Backend backend, int x1, int y1, int x2, int y2, int color) {
		ChatHudMixin inst = pupsvisuals$activeMixin;
		if (inst != null && inst.pupsvisuals$activeContext != null) {
			PupsVisuals app = PupsVisuals.get();
			if (app != null) {
				CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
				if (cm != null && cm.isEnabled() && cm.chatRedesign.isEnabled()) {
					inst.pupsvisuals$minX = Math.min(inst.pupsvisuals$minX, x1);
					inst.pupsvisuals$minY = Math.min(inst.pupsvisuals$minY, y1);
					inst.pupsvisuals$maxX = Math.max(inst.pupsvisuals$maxX, x2);
					inst.pupsvisuals$maxY = Math.max(inst.pupsvisuals$maxY, y2);
					int alpha = (color >>> 24) & 0xFF;
					if (alpha > inst.pupsvisuals$maxBgAlpha) {
						inst.pupsvisuals$maxBgAlpha = alpha;
					}
					return;
				}
			}
		}
		backend.fill(x1, y1, x2, y2, color);
	}

	@Inject(
		method = "render(Lnet/minecraft/client/gui/hud/ChatHud$Backend;IIZ)V",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/hud/ChatHud;forEachVisibleLine(Lnet/minecraft/client/gui/hud/ChatHud$OpacityRule;Lnet/minecraft/client/gui/hud/ChatHud$LineConsumer;)I",
			ordinal = 0,
			shift = At.Shift.AFTER
		)
	)
	private void pupsvisuals$drawGlassChatBg(ChatHud.Backend backend, int windowHeight, int currentTick, boolean focused, CallbackInfo ci) {
		if (pupsvisuals$activeContext == null || pupsvisuals$minX >= pupsvisuals$maxX || pupsvisuals$maxBgAlpha <= 0) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CleanMenusModule cm = app.getModuleManager().get(CleanMenusModule.class);
		if (cm == null || !cm.isEnabled() || !cm.chatRedesign.isEnabled()) return;

		ThemeManager tm = app.getThemeManager();
		float x = pupsvisuals$minX - 2.0f;
		float y = pupsvisuals$minY - 3.0f;
		float w = (pupsvisuals$maxX - pupsvisuals$minX) + 4.0f;
		float h = (pupsvisuals$maxY - pupsvisuals$minY) + 6.0f;
		int fillAlpha = Math.min(185, pupsvisuals$maxBgAlpha + 70);
		int edgeAlpha = Math.min(140, pupsvisuals$maxBgAlpha + 45);
		Render2D.roundedRect(pupsvisuals$activeContext, x, y, w, h, 5.0f, ColorUtils.withAlpha(tm.getSurfaceDark(), fillAlpha));
		Render2D.roundedOutline(pupsvisuals$activeContext, x, y, w, h, 5.0f, 1.0f, ColorUtils.withAlpha(tm.getPrimary(), edgeAlpha));
	}

	@Inject(method = "render(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;IIIZZ)V", at = @At("RETURN"))
	private void pupsvisuals$renderReturn(DrawContext context, TextRenderer textRenderer, int currentTick, int mouseX, int mouseY, boolean focused, boolean bl, CallbackInfo ci) {
		pupsvisuals$activeContext = null;
		pupsvisuals$activeMixin = null;
		if (pupsvisuals$pushedChat) {
			context.getMatrices().popMatrix();
			pupsvisuals$pushedChat = false;
		}
	}
}
