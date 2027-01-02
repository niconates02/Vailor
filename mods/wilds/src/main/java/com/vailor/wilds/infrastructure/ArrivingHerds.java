package com.vailor.wilds.infrastructure;

import com.vailor.wilds.WildsMod;
import com.vailor.wilds.domain.animal.Newcomers;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Lets herds of ours walk into land that is older than they are. The game places land animals when it makes land, and hardly ever again:
 * the cows that are there already fill its limit. So in a world from before this mod, or from an earlier version, nobody would meet them.
 */
public final class ArrivingHerds {
	private static final int TRIES_EVERY = 600;
	/** Of so many tries one counts: a herd in a minute and a half, until there are enough. */
	private static final int ONE_IN = 3;
	private static final int PLACES_AT_ONCE = 10;
	private static final int STEPS_FOR_EACH = 4;

	private ArrivingHerds() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % TRIES_EVERY != 0 || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
				return;
			}
			for (ServerPlayer player : level.players()) {
				if (!player.isSpectator() && level.getRandom().nextInt(ONE_IN) == 0 && Newcomers.isRoom(livingAround(level, player.position()))) {
					comeNear(level, player);
				}
			}
		});
	}

	/** One herd at most, whether there is room or not. @return how many came */
	public static int comeNear(ServerLevel level, ServerPlayer player) {
		RandomSource dice = level.getRandom();
		Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
		for (int i = 0; i < PLACES_AT_ONCE; i++) {
			double way = dice.nextDouble() * 2 * Math.PI, far = Newcomers.NEAREST + dice.nextDouble() * (Newcomers.FARTHEST - Newcomers.NEAREST);
			double x = Math.cos(way) * far, z = Math.sin(way) * far;
			BlockPos column = BlockPos.containing(player.getX() + x, level.getSeaLevel(), player.getZ() + z);
			if (Newcomers.isInView(look.x, look.z, x, z) || !level.isLoaded(column) || !level.isPositionEntityTicking(column)) {
				continue;
			}
			WeightedList<MobSpawnSettings.SpawnerData> ours = ours(level, column);
			if (ours.isEmpty()) {
				continue;
			}
			int came = settle(level, column, ours.getRandom(dice).orElseThrow(), dice);
			if (came > 0) {
				return came;
			}
		}
		return 0;
	}

	/** Those that belong to nobody. */
	public static int livingAround(ServerLevel level, Vec3 middle) {
		return level.getEntitiesOfClass(Mob.class, new AABB(middle, middle).inflate(Newcomers.AROUND), one -> one.isAlive() && isOurs(one.getType())
				&& !one.hasCustomName() && !one.isLeashed() && !(one instanceof TamableAnimal pet && pet.isTame())).size();
	}

	private static boolean isOurs(EntityType<?> type) {
		return type.getCategory() == MobCategory.CREATURE && EntityType.getKey(type).getNamespace().equals(WildsMod.MOD_ID);
	}

	private static WeightedList<MobSpawnSettings.SpawnerData> ours(ServerLevel level, BlockPos column) {
		BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
		var all = level.environmentAttributes().getValue(EnvironmentAttributes.NATURAL_MOB_SPAWNS, ground).getMobsToSpawn(MobCategory.CREATURE).unwrap();
		return WeightedList.of(all.stream().filter(one -> isOurs(one.value().type())).toList());
	}

	private static int settle(ServerLevel level, BlockPos column, MobSpawnSettings.SpawnerData herd, RandomSource dice) {
		EntityType<?> type = herd.type();
		int count = herd.count().sample(dice), came = 0;
		SpawnGroupData group = null;
		int x = column.getX(), z = column.getZ();
		for (int step = 0; step < count * STEPS_FOR_EACH && came < count; step++) {
			BlockPos pos = SpawnPlacements.getPlacementType(type).adjustSpawnPosition(level, level.getHeightmapPos(SpawnPlacements.getHeightmapType(type), new BlockPos(x, 0, z)));
			if (mayStand(level, type, pos, dice) && type.create(level, EntitySpawnReason.NATURAL) instanceof Mob mob) {
				mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, dice.nextFloat() * 360, 0);
				if (mob.checkSpawnRules(level, EntitySpawnReason.NATURAL) && mob.checkSpawnObstruction(level)) {
					group = mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.NATURAL, group);
					level.addFreshEntityWithPassengers(mob);
					came++;
				}
			}
			x += dice.nextInt(5) - dice.nextInt(5);
			z += dice.nextInt(5) - dice.nextInt(5);
		}
		return came;
	}

	private static boolean mayStand(ServerLevel level, EntityType<?> type, BlockPos pos, RandomSource dice) {
		return level.isPositionEntityTicking(pos) && SpawnPlacements.isSpawnPositionOk(type, level, pos)
				&& SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.NATURAL, pos, dice)
				&& level.noCollision(type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))
				&& level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Newcomers.NEAREST - 8, false) == null
				&& level.getPoiManager().findClosest(kind -> kind.is(PoiTypes.HOME), pos, Newcomers.FROM_A_BED, PoiManager.Occupancy.ANY).isEmpty();
	}
}
