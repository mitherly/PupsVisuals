package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.impl.hud.TargetHudModule;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

public class AttackRangeModule extends Module {
	public final BooleanSetting rangeRing = addSetting(new BooleanSetting("Кольцо удара", "Неоновый круг дистанции атаки под игроком", true));
	public final NumberSetting range = addSetting(new NumberSetting("Радиус", "Дистанция кольца (блоки)", 3.0, 2.0, 6.0, 0.1));
	public final BooleanSetting hitboxes = addSetting(new BooleanSetting("Хитбоксы", "Красивая рамка хитбокса вокруг целей", false));
	public final BooleanSetting aroundTarget = addSetting(new BooleanSetting("На цели боя", "Показывать кольцо вокруг текущей цели", true));

	public AttackRangeModule() {
		super("AttackRange", "Неоновое кольцо радиуса удара и хитбоксы игроков", Category.COMBAT, false);
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, float tickDelta) {
		if (!isEnabled()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || mc.world == null) return;

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		int c1 = theme.getPrimary();
		int c2 = theme.getSecondary();
		float r = range.getFloat();

		if (rangeRing.isEnabled()) {
			LivingEntity centerEntity = mc.player;
			if (aroundTarget.isEnabled()) {
				TargetHudModule th = PupsVisuals.get().getModuleManager().get(TargetHudModule.class);
				if (th != null && th.getActiveTarget() != null) {
					centerEntity = th.getActiveTarget();
				}
			}

			if (centerEntity != mc.player || !mc.options.getPerspective().isFirstPerson()) {
				Vec3d pos = centerEntity.getLerpedPos(tickDelta);
				double y = pos.y + 0.03;
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, pos.x, y, pos.z, r - 0.14f, r, ColorUtils.withAlpha(c1, 0), ColorUtils.withAlpha(c1, 185), 48, false);
				Render3D.drawHorizontalGlowRing(matrices, consumers, camPos, pos.x, y, pos.z, r, r + 0.10f, ColorUtils.withAlpha(c2, 185), ColorUtils.withAlpha(c2, 0), 48, false);
			}
		}

		if (hitboxes.isEnabled()) {
			for (Entity e : mc.world.getEntities()) {
				if (e == mc.player || !(e instanceof LivingEntity living) || !living.isAlive()) continue;
				if (!(e instanceof PlayerEntity) && e.distanceTo(mc.player) > 16.0f) continue;
				if (e.distanceTo(mc.player) > 48.0f) continue;

				Vec3d lerped = e.getLerpedPos(tickDelta);
				Vec3d cur = new Vec3d(e.getX(), e.getY(), e.getZ());
				Box box = e.getBoundingBox().offset(lerped.subtract(cur));
				int boxCol = theme.getAccent(e.getId());
				Render3D.drawBoxOutline(matrices, consumers, camPos, box, ColorUtils.withAlpha(boxCol, 220), 1.6f);
			}
		}
	}
}
