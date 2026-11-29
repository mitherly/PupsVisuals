package dev.pupsvisuals.module.impl.combat;

import dev.pupsvisuals.PupsVisuals;
import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.ModeSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import dev.pupsvisuals.render.Render3D;
import dev.pupsvisuals.util.color.ColorUtils;
import dev.pupsvisuals.util.color.ThemeManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

public class CritParticlesModule extends Module {
	public final ModeSetting style = addSetting(new ModeSetting("Стиль", "Форма критических частиц", "Stars", "Stars", "Sparks", "Theme Orbs"));
	public final NumberSetting count = addSetting(new NumberSetting("Количество", "Частиц за крит", 14.0, 4.0, 32.0, 2.0));
	public final NumberSetting size = addSetting(new NumberSetting("Размер", "Масштаб звёзд и искр", 0.13, 0.05, 0.28, 0.01));
	public final BooleanSetting onlyCrit = addSetting(new BooleanSetting("Только криты", "Спавнить только при критических ударах", true));

	private static class CritSpark {
		double x, y, z;
		double vx, vy, vz;
		float spin, spinSpeed, scale;
		int color;
		long createdAt;
		long maxAgeMs;
	}

	private final List<CritSpark> particles = new ArrayList<>();
	private final Map<Integer, Long> recentEntityCritMs = new HashMap<>();
	private long lastNanos = System.nanoTime();

	public CritParticlesModule() {
		super("CritParticles", "Эффектные 3D звёзды и искры при критических ударах", Category.COMBAT, true);
	}

	@Override
	protected void onDisable() {
		particles.clear();
		recentEntityCritMs.clear();
	}

	public void onHit(Entity victim, boolean isCrit) {
		if (!isEnabled() || victim == null) return;
		if (onlyCrit.isEnabled() && !isCrit) return;

		long now = System.currentTimeMillis();
		Long prev = recentEntityCritMs.get(victim.getId());
		if (prev != null && now - prev < 85L) return;
		recentEntityCritMs.put(victim.getId(), now);
		if (recentEntityCritMs.size() > 64) {
			recentEntityCritMs.entrySet().removeIf(e -> now - e.getValue() > 1000L);
		}

		ThemeManager theme = PupsVisuals.get().getThemeManager();
		ThreadLocalRandom rng = ThreadLocalRandom.current();
		int n = count.getInt();
		float baseSize = size.getFloat();
		double cx = victim.getX();
		double cy = victim.getY() + victim.getHeight() * 0.62;
		double cz = victim.getZ();

		for (int i = 0; i < n; i++) {
			CritSpark s = new CritSpark();
			s.x = cx + rng.nextDouble(-0.22, 0.22);
			s.y = cy + rng.nextDouble(-0.25, 0.25);
			s.z = cz + rng.nextDouble(-0.22, 0.22);

			double yaw = rng.nextDouble(0, Math.PI * 2.0);
			double spd = rng.nextDouble(1.8, 4.6);
			s.vx = Math.cos(yaw) * spd;
			s.vy = rng.nextDouble(1.4, 3.8);
			s.vz = Math.sin(yaw) * spd;
			s.spin = rng.nextFloat() * 6.28f;
			s.spinSpeed = rng.nextFloat(-8.0f, 8.0f);
			s.scale = baseSize * rng.nextFloat(0.75f, 1.3f);

			if (style.is("Sparks")) {
				s.color = rng.nextBoolean() ? 0xFFFACC15 : 0xFFFB923C;
			} else if (style.is("Stars")) {
				s.color = ColorUtils.lerp(isCrit ? 0xFFF43F5E : theme.getPrimary(), 0xFFFACC15, rng.nextFloat() * 0.55f);
			} else {
				s.color = ColorUtils.lerp(theme.getPrimary(), theme.getSecondary(), rng.nextFloat());
			}
			s.createdAt = now;
			s.maxAgeMs = 520L + rng.nextLong(0, 260L);
			particles.add(s);
		}
		if (particles.size() > 260) {
			particles.subList(0, particles.size() - 260).clear();
		}
	}

	public void renderWorld(MatrixStack matrices, VertexConsumerProvider consumers, Vec3d camPos, Quaternionf camRot) {
		if (!isEnabled() || particles.isEmpty()) {
			lastNanos = System.nanoTime();
			return;
		}
		long nowNanos = System.nanoTime();
		double dt = Math.min((nowNanos - lastNanos) / 1_000_000_000.0, 0.05);
		lastNanos = nowNanos;
		long now = System.currentTimeMillis();
		MinecraftClient mc = MinecraftClient.getInstance();
		boolean starMode = style.is("Stars");

		for (int i = particles.size() - 1; i >= 0; i--) {
			CritSpark s = particles.get(i);
			long age = now - s.createdAt;
			if (age >= s.maxAgeMs) {
				particles.remove(i);
				continue;
			}

			s.vy -= 8.4 * dt;
			s.vx *= Math.pow(0.30, dt);
			s.vz *= Math.pow(0.30, dt);

			double nx = s.x + s.vx * dt;
			double ny = s.y + s.vy * dt;
			double nz = s.z + s.vz * dt;
			if (mc.world != null && !mc.world.getBlockState(BlockPos.ofFloored(nx, ny, nz)).isAir()) {
				s.vy = Math.abs(s.vy) * 0.45;
				s.vx *= 0.65;
				s.vz *= 0.65;
				ny = s.y + s.vy * dt;
			}
			s.x = nx;
			s.y = ny;
			s.z = nz;
			s.spin += s.spinSpeed * (float) dt;

			float life = 1.0f - (age / (float) s.maxAgeMs);
			float curSize = s.scale * (0.4f + 0.6f * life);
			int core = ColorUtils.withAlpha(s.color, Math.round(245 * life));
			int rim = ColorUtils.withAlpha(s.color, Math.round(25 * life));

			Render3D.drawBillboardDiamond(matrices, consumers, camPos, camRot, s.x, s.y, s.z, curSize, s.spin, core, rim);
			if (starMode) {
				// Second orthogonal 45-degree diamond forms a crisp 8-point star
				Render3D.drawBillboardDiamond(matrices, consumers, camPos, camRot, s.x, s.y, s.z, curSize * 0.72f, s.spin + 0.7854f, ColorUtils.withAlpha(0xFFFFFFFF, Math.round(180 * life)), rim);
			}
		}
	}
}
