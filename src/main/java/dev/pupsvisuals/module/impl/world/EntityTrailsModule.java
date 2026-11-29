package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.PupsPipelines;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class EntityTrailsModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting("Стиль", "Вид шлейфа", "Neon Ribbon", "Neon Ribbon", "Line"));
	public final BooleanSetting players = addSetting(new BooleanSetting("Игроки", "Рисовать шлейф за другими игроками", true));
	public final BooleanSetting mobs = addSetting(new BooleanSetting("Мобы", "Рисовать шлейф за живыми мобами", false));
	public final BooleanSetting projectiles = addSetting(new BooleanSetting("Снаряды", "Неоновый след за стрелами, пёрлами и трезубцами", true));
	public final BooleanSetting includeSelf = addSetting(new BooleanSetting("Себя от 3-го лица", "Добавлять след и за собой (кроме 1-го лица)", false));
	public final NumberSetting trailLength = addSetting(new NumberSetting("Длина следа", "Время жизни следа в секундах", 1.2, 0.3, 3.0, 0.1, "с"));
	public final NumberSetting ribbonHeight = addSetting(new NumberSetting("Высота ленты", "Высота градиентной ленты", 0.65, 0.2, 1.4, 0.05));
	public final NumberSetting maxDistance = addSetting(new NumberSetting("Дальность", "Максимальная дистанция до сущности", 40.0, 12.0, 80.0, 4.0, "м"));

	private static class Point {
		final float x, y, z;
		final long timeMs;

		Point(float x, float y, float z, long timeMs) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.timeMs = timeMs;
		}
	}

	private final Map<UUID, ArrayDeque<Point>> trails = new HashMap<>();
	private final Set<UUID> projectileIds = new HashSet<>();

	public EntityTrailsModule() {
		super("EntityTrails", "Неоновые шлейфы позади игроков, мобов и летящих снарядов", Category.WORLD, false);
		ribbonHeight.visibleWhen(() -> style.is("Neon Ribbon"));
	}

	@Override
	protected void onDisable() {
		trails.clear();
		projectileIds.clear();
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world == null || mc.player == null) {
			trails.clear();
			projectileIds.clear();
			return;
		}

		long now = System.currentTimeMillis();
		long maxAge = Math.round(trailLength.getValue() * 1000.0);
		double maxDistSq = maxDistance.getValue() * maxDistance.getValue();
		Set<UUID> aliveSeen = new HashSet<>();

		for (Entity e : mc.world.getEntities()) {
			if (!e.isAlive() || e.squaredDistanceTo(mc.player) > maxDistSq) continue;

			boolean isProj = e instanceof ProjectileEntity && projectiles.isEnabled();
			boolean isPlayer = e instanceof PlayerEntity && players.isEnabled();
			boolean isMob = !isPlayer && e instanceof LivingEntity && mobs.isEnabled();
			if (!isProj && !isPlayer && !isMob) continue;

			if (e == mc.player && (!includeSelf.isEnabled() || mc.options.getPerspective().isFirstPerson())) continue;

			UUID id = e.getUuid();
			aliveSeen.add(id);
			if (isProj) projectileIds.add(id);

			float py = (float) (isProj ? e.getY() + e.getHeight() * 0.5 : e.getY() + 0.14);
			float px = (float) e.getX();
			float pz = (float) e.getZ();

			ArrayDeque<Point> dq = trails.computeIfAbsent(id, k -> new ArrayDeque<>(32));
			Point last = dq.peekLast();
			if (last == null || ((px - last.x) * (px - last.x) + (py - last.y) * (py - last.y) + (pz - last.z) * (pz - last.z)) > 0.008f) {
				dq.addLast(new Point(px, py, pz, now));
				if (dq.size() > 64) dq.pollFirst();
			}
			while (!dq.isEmpty() && now - dq.peekFirst().timeMs > maxAge) {
				dq.pollFirst();
			}
		}

		trails.entrySet().removeIf(entry -> {
			ArrayDeque<Point> dq = entry.getValue();
			while (!dq.isEmpty() && now - dq.peekFirst().timeMs > maxAge) {
				dq.pollFirst();
			}
			boolean empty = dq.isEmpty() || (!aliveSeen.contains(entry.getKey()) && dq.size() < 2);
			if (empty) projectileIds.remove(entry.getKey());
			return empty;
		});
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || trails.isEmpty()) return;
		ThemeManager theme = PupsVisuals.get().getThemeManager();
		long now = System.currentTimeMillis();
		long maxAge = Math.round(trailLength.getValue() * 1000.0);
		boolean lineMode = style.is("Line");

		VertexConsumer vc = consumers.getBuffer(lineMode ? RenderLayers.lines() : PupsPipelines.WORLD_QUADS_LAYER);
		Matrix4f mat = matrices.peek().getPositionMatrix();
		float h = ribbonHeight.getFloat();

		for (Map.Entry<UUID, ArrayDeque<Point>> entry : trails.entrySet()) {
			ArrayDeque<Point> dq = entry.getValue();
			if (dq.size() < 2) continue;

			boolean isProj = projectileIds.contains(entry.getKey());
			int baseC1 = isProj ? 0xFFF43F5E : theme.getPrimary();
			int baseC2 = isProj ? 0xFFFACC15 : theme.getSecondary();

			Point prev = null;
			int idx = 0;
			int total = dq.size() - 1;
			for (Point cur : dq) {
				if (prev != null) {
					float f0 = (idx - 1) / (float) Math.max(1, total);
					float f1 = idx / (float) Math.max(1, total);
					float a0 = Math.max(0.0f, 1.0f - (now - prev.timeMs) / (float) maxAge);
					float a1 = Math.max(0.0f, 1.0f - (now - cur.timeMs) / (float) maxAge);

					int c0 = ColorUtils.lerp(baseC1, baseC2, f0);
					int c1 = ColorUtils.lerp(baseC1, baseC2, f1);

					float x0 = (float) (prev.x - camPos.x);
					float y0 = (float) (prev.y - camPos.y);
					float z0 = (float) (prev.z - camPos.z);
					float x1 = (float) (cur.x - camPos.x);
					float y1 = (float) (cur.y - camPos.y);
					float z1 = (float) (cur.z - camPos.z);

					if (lineMode || isProj) {
						Render3D.line(vc, mat, x0, y0, z0, x1, y1, z1, ColorUtils.withAlpha(c1, Math.round(235 * Math.max(a0, a1))), isProj ? 2.2f : 1.7f);
					} else {
						int bot0 = ColorUtils.withAlpha(c0, Math.round(135 * a0));
						int top0 = ColorUtils.withAlpha(c0, Math.round(10 * a0));
						int bot1 = ColorUtils.withAlpha(c1, Math.round(135 * a1));
						int top1 = ColorUtils.withAlpha(c1, Math.round(10 * a1));
						vc.vertex(mat, x0, y0, z0).color(bot0);
						vc.vertex(mat, x0, y0 + h, z0).color(top0);
						vc.vertex(mat, x1, y1 + h, z1).color(top1);
						vc.vertex(mat, x1, y1, z1).color(bot1);
					}
				}
				prev = cur;
				idx++;
			}
		}
	}
}
