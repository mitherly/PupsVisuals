package dev.pupsvisuals.module.impl.world;

import dev.pupsvisuals.module.Category;
import dev.pupsvisuals.module.Module;
import dev.pupsvisuals.module.setting.BooleanSetting;
import dev.pupsvisuals.module.setting.NumberSetting;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BeaconBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * Реальная оптимизация клиента (FPS, время кадра и нагрузка на CPU/GPU):
 * - Куллинг сущностей и block-entities по дистанции и за непрозрачными стенами (с кешем без аллокаций);
 * - Отключение лишних 3D-надписей на табличках и брони на дальней дистанции;
 * - Отключение/экономия теней сущностей и быстрые листья (удаление внутренних граней);
 * - Жёсткий лимит частиц и отсечка их создания по дистанции до аллокации;
 * - Снижение холостых проверок 1334 случайных блоков за тик и лёгкая погода/виньетка;
 * - Ограничение FPS при потере фокуса окна и троттлинг пересчёта лайтмапа.
 */
public class OptimizationModule extends Module {
	public static volatile OptimizationModule INSTANCE;

	public final BooleanSetting cullHiddenEntities = addSetting(new BooleanSetting("Куллинг за стенами", "Не рендерить мобов/дроп за сплошными стенами", true));
	public final NumberSetting entityDistance = addSetting(new NumberSetting("Дистанция мобов", "Макс. дальность рендера сущностей", 40.0, 16.0, 96.0, 2.0));
	public final BooleanSetting keepPlayersFar = addSetting(new BooleanSetting("Игроки всегда видны", "Не ограничивать дальность и куллинг для игроков", true));
	public final NumberSetting itemDistance = addSetting(new NumberSetting("Дистанция дропа/XP", "Макс. дальность предметов и сфер опыта", 24.0, 8.0, 64.0, 2.0));
	public final NumberSetting blockEntityDistance = addSetting(new NumberSetting("Дистанция сундуков/BE", "Макс. дальность сундуков, голов, знамён и столов", 28.0, 12.0, 64.0, 2.0));
	public final NumberSetting signTextDistance = addSetting(new NumberSetting("Текст табличек", "Дальность рендера 3D-текста на табличках (0 = выкл)", 14.0, 0.0, 48.0, 2.0));
	public final BooleanSetting disableShadows = addSetting(new BooleanSetting("Без теней сущностей", "Отключить круглые тени под мобами и дропом", true));
	public final BooleanSetting cullDistantArmor = addSetting(new BooleanSetting("Броня вдали off", "Скрывать 3D-броню на сущностях дальше 24 блоков", true));
	public final BooleanSetting cullLeaves = addSetting(new BooleanSetting("Быстрая листва", "Скрывать внутренние грани между соседними блоками листвы", true));
	public final NumberSetting maxParticles = addSetting(new NumberSetting("Лимит частиц", "Макс. число активных частиц (ваниль = 16384/лист)", 350.0, 50.0, 2000.0, 50.0));
	public final NumberSetting ambientTicksPct = addSetting(new NumberSetting("Амбиент-блоки %", "Частота тиков фоновых частиц мира (в ванили 1334 блока/тик)", 20.0, 0.0, 100.0, 10.0));
	public final BooleanSetting reduceWeather = addSetting(new BooleanSetting("Лёгкая погода/UI", "Отключить тяжелую геометрию дождя/снега и виньетку", true));
	public final BooleanSetting smartLightmap = addSetting(new BooleanSetting("Оптим. лайтмап", "Снизить частоту пересчёта текстуры освещения", true));
	public final BooleanSetting unfocusedFpsLimit = addSetting(new BooleanSetting("FPS в фоне (15)", "Ограничивать FPS до 15, когда окно игры не в фокусе", true));

	private final Int2LongOpenHashMap occlusionCache = new Int2LongOpenHashMap(256);
	private final BlockPos.Mutable walkPos = new BlockPos.Mutable();
	private ClientWorld lastWorld;
	private boolean lastLeavesActive = false;
	private int ambientCounter = 0;
	private long lastLightmapMs = 0L;

	public OptimizationModule() {
		super("Optimization", "Реальная оптимизация FPS: куллинг сущностей, BE, листвы, частиц, теней и троттлинг", Category.WORLD, false);
		INSTANCE = this;
		occlusionCache.defaultReturnValue(-1L);
	}

	@Override
	protected void onEnable() {
		occlusionCache.clear();
		syncLeavesState();
	}

	@Override
	protected void onDisable() {
		occlusionCache.clear();
		syncLeavesState();
	}

	@Override
	public void onTick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.world != lastWorld) {
			lastWorld = mc.world;
			occlusionCache.clear();
		} else if (occlusionCache.size() > 1500) {
			occlusionCache.clear();
		}
		syncLeavesState();
	}

	private void syncLeavesState() {
		boolean now = isEnabled() && cullLeaves.isEnabled();
		if (now != lastLeavesActive) {
			lastLeavesActive = now;
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.worldRenderer != null && mc.world != null) {
				mc.worldRenderer.reload();
			}
		}
	}

	public static boolean isActive() {
		OptimizationModule m = INSTANCE;
		return m != null && m.isEnabled();
	}

	public boolean shouldRenderEntityFast(Entity entity, double camX, double camY, double camZ) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (entity == mc.player || entity == mc.getCameraEntity()) return true;
		if (entity instanceof EnderDragonEntity || entity instanceof WitherEntity) return true;

		double dx = entity.getX() - camX;
		double dy = (entity.getY() + entity.getHeight() * 0.5) - camY;
		double dz = entity.getZ() - camZ;
		double distSq = dx * dx + dy * dy + dz * dz;

		boolean isPlayer = entity instanceof PlayerEntity;
		if (entity instanceof ItemEntity || entity instanceof ExperienceOrbEntity) {
			double d = itemDistance.getValue();
			if (distSq > d * d) return false;
		} else if (!isPlayer || !keepPlayersFar.isEnabled()) {
			double d = entityDistance.getValue();
			if (distSq > d * d) return false;
		}

		if (!cullHiddenEntities.isEnabled()) return true;
		if (isPlayer && keepPlayersFar.isEnabled()) return true;
		if (distSq < 100.0 || entity.isGlowing()) return true;
		if (entity.getWidth() > 2.4f || entity.getHeight() > 3.2f) return true;

		World world = entity.getEntityWorld();
		if (world == null) return true;

		long now = System.currentTimeMillis();
		int id = entity.getId();
		long cached = occlusionCache.get(id);
		if (cached != -1L) {
			long age = now - (cached >>> 1);
			if (age >= 0L && age < 55L) {
				return (cached & 1L) != 0L;
			}
		}

		boolean visible = checkEntityVisible(world, entity, camX, camY, camZ);
		occlusionCache.put(id, (now << 1) | (visible ? 1L : 0L));
		return visible;
	}

	private boolean checkEntityVisible(World world, Entity entity, double camX, double camY, double camZ) {
		// Не куллим, если камера сама внутри плотного блока (листва, блок и т.п.)
		walkPos.set((int) Math.floor(camX), (int) Math.floor(camY), (int) Math.floor(camZ));
		if (world.isChunkLoaded(walkPos.getX() >> 4, walkPos.getZ() >> 4)) {
			if (world.getBlockState(walkPos).isOpaqueFullCube()) {
				return true;
			}
		}

		Box box = entity.getBoundingBox();
		double tx = entity.getX();
		double tz = entity.getZ();
		double midY = (box.minY + box.maxY) * 0.5;

		if (isRayClear(world, camX, camY, camZ, tx, midY, tz)) return true;
		if (isRayClear(world, camX, camY, camZ, tx, box.maxY - 0.1, tz)) return true;
		return isRayClear(world, camX, camY, camZ, tx, box.minY + 0.15, tz);
	}

	private boolean isRayClear(World world, double sx, double sy, double sz, double ex, double ey, double ez) {
		double dx = ex - sx;
		double dy = ey - sy;
		double dz = ez - sz;
		double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (dist < 1.2) return true;

		double step = 0.75;
		int steps = Math.min(48, (int) ((dist - 0.8) / step));
		if (steps <= 1) return true;

		double inv = step / dist;
		double stepX = dx * inv;
		double stepY = dy * inv;
		double stepZ = dz * inv;

		double x = sx + stepX;
		double y = sy + stepY;
		double z = sz + stepZ;

		int lastBx = Integer.MIN_VALUE;
		int lastBy = Integer.MIN_VALUE;
		int lastBz = Integer.MIN_VALUE;

		for (int i = 0; i < steps; i++) {
			int bx = (int) Math.floor(x);
			int by = (int) Math.floor(y);
			int bz = (int) Math.floor(z);
			if (bx != lastBx || by != lastBy || bz != lastBz) {
				lastBx = bx;
				lastBy = by;
				lastBz = bz;
				if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
					return true;
				}
				walkPos.set(bx, by, bz);
				BlockState bs = world.getBlockState(walkPos);
				if (bs.isOpaqueFullCube()) {
					return false;
				}
			}
			x += stepX;
			y += stepY;
			z += stepZ;
		}
		return true;
	}

	public boolean shouldRenderBlockEntity(BlockEntity be, Vec3d camPos) {
		if (camPos == null || be instanceof BeaconBlockEntity) return true;
		double maxD = blockEntityDistance.getValue();
		return be.getPos().getSquaredDistance(camPos) <= maxD * maxD;
	}

	public boolean shouldRenderSignText(BlockPos pos) {
		double maxD = signTextDistance.getValue();
		if (maxD <= 0.5) return false;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return true;
		Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
		return pos.getSquaredDistance(cam) <= maxD * maxD;
	}

	public boolean shouldSpawnParticleAt(double x, double y, double z) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.gameRenderer == null || mc.gameRenderer.getCamera() == null) return true;
		Vec3d cam = mc.gameRenderer.getCamera().getCameraPos();
		double dx = x - cam.x;
		double dy = y - cam.y;
		double dz = z - cam.z;
		return (dx * dx + dy * dy + dz * dz) <= (28.0 * 28.0);
	}

	public boolean shouldRunAmbientBlockTick() {
		int pct = (int) Math.round(ambientTicksPct.getValue());
		if (pct >= 100) return true;
		if (pct <= 0) return false;
		ambientCounter = (ambientCounter + pct);
		if (ambientCounter >= 100) {
			ambientCounter -= 100;
			return true;
		}
		return false;
	}

	public boolean shouldAllowLightmapUpdateNow() {
		if (!smartLightmap.isEnabled()) return true;
		long now = System.currentTimeMillis();
		if (now - lastLightmapMs < 48L) {
			return false;
		}
		lastLightmapMs = now;
		return true;
	}
}
