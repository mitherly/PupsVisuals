package dev.pupsvisuals.mixin;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.impl.combat.CritParticlesModule;
import dev.pupsvisuals.module.impl.combat.TotemPopModule;
import dev.pupsvisuals.module.impl.combat.TotemSwapModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityStatuses;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
	@Inject(method = "onEntityStatus", at = @At("TAIL"))
	private void pupsvisuals$onEntityStatus(EntityStatusS2CPacket packet, CallbackInfo ci) {
		if (packet.getStatus() != EntityStatuses.USE_TOTEM_OF_UNDYING) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		Entity entity = packet.getEntity(mc.world);
		TotemPopModule tp = app.getModuleManager().get(TotemPopModule.class);
		if (tp != null && tp.isEnabled() && entity != null) {
			tp.onTotemPop(entity);
		}
		if (entity != null && entity == mc.player) {
			TotemSwapModule ts = app.getModuleManager().get(TotemSwapModule.class);
			if (ts != null) {
				ts.onLocalTotemPop();
			}
		}
	}

	@Inject(method = "onEntityAnimation", at = @At("TAIL"))
	private void pupsvisuals$onEntityAnimation(EntityAnimationS2CPacket packet, CallbackInfo ci) {
		int anim = packet.getAnimationId();
		if (anim != EntityAnimationS2CPacket.CRIT && anim != EntityAnimationS2CPacket.ENCHANTED_HIT) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null) return;
		PupsVisuals app = PupsVisuals.get();
		if (app == null) return;
		CritParticlesModule crit = app.getModuleManager().get(CritParticlesModule.class);
		if (crit != null && crit.isEnabled()) {
			Entity entity = mc.world.getEntityById(packet.getEntityId());
			if (entity != null && entity != mc.player) {
				crit.onHit(entity, true);
			}
		}
	}
}
