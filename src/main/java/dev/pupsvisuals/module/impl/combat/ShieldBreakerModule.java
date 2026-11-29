package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.hud.TargetHudModule;
import dev.pupsvisuals.render.FontRenderer2D;
import dev.pupsvisuals.render.Render2D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class ShieldBreakerModule extends Module {
	private final Map<UUID, Long> shieldStunUntilMs = new HashMap<>();

	public ShieldBreakerModule() {
		super("ShieldBreaker", "Таймер отключения щита цели после удара топором", Category.COMBAT, false);
	}

	public void onAttack(LivingEntity victim) {
		if (!isEnabled() || victim == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null) return;

		boolean axe = mc.player.getMainHandStack().isIn(ItemTags.AXES);
		boolean blocking = victim.isUsingItem() && victim.getActiveItem().isOf(Items.SHIELD);
		if (axe && blocking) {
			shieldStunUntilMs.put(victim.getUuid(), System.currentTimeMillis() + 5000L);
		}
	}

	public void render(DrawContext ctx) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.currentScreen != null) return;

		long now = System.currentTimeMillis();
		shieldStunUntilMs.entrySet().removeIf(e -> now >= e.getValue());

		TargetHudModule th = PupsVisuals.get().getModuleManager().get(TargetHudModule.class);
		LivingEntity target = th != null ? th.getActiveTarget() : null;
		if (target == null) return;

		Long stunUntil = shieldStunUntilMs.get(target.getUuid());
		boolean blocking = target.isUsingItem() && target.getActiveItem().isOf(Items.SHIELD);
		if (stunUntil == null && !blocking) return;

		int sw = mc.getWindow().getScaledWidth();
		int sh = mc.getWindow().getScaledHeight();
		ThemeManager theme = PupsVisuals.get().getThemeManager();

		String text;
		int col;
		if (stunUntil != null) {
			float rem = (stunUntil - now) * 0.001f;
			text = String.format(Locale.US, "SHIELD STUN %.1fs", Math.max(0.0f, rem));
			col = 0xFF22C55E;
		} else {
			text = "SHIELD UP";
			col = 0xFFF59E0B;
		}

		float w = FontRenderer2D.widthScaled(text, 0.70f, FontRenderer2D.Weight.BOLD) + 16.0f;
		float h = 15.0f;
		float x = sw * 0.5f - w * 0.5f;
		float y = sh * 0.5f - 26.0f;

		Render2D.glassCard(ctx, x, y, w, h, 7.5f, theme.getSurfaceDark(), theme.getSurfaceCard(), ColorUtils.withAlpha(col, 190), ColorUtils.withAlpha(col, 60), 6.0f);
		FontRenderer2D.drawCentered(ctx, text, sw * 0.5f, y + 4.2f, 0.70f, col, FontRenderer2D.Weight.BOLD, false);
	}
}
