package com.vailor.wilds.infrastructure.desert;

import com.vailor.wilds.domain.desert.SmallLife;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements.SpawnPredicate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;

/**
 * Small, many and short-lived. They use the ambient spawn cap, as bats do, come and go with the player,
 * and do not push each other about, which is most of what a crowd costs.
 */
public abstract class SmallAnimal extends WildAnimal {
	public static final TagKey<EntityType<?>> SMALL_LIFE = AnimalType.animalTag("small_life");

	protected SmallAnimal(EntityType<? extends SmallAnimal> type, Level level) {
		super(type, level);
	}

	/**
	 * Under the open sky, on the blocks of the tag {@code <name>s_live_on}.
	 *
	 * @param oneIn how many tries it takes on average
	 */
	static <T extends SmallAnimal> SpawnPredicate<T> outside(String name, int mostOfKind, int oneIn) {
		TagKey<Block> ground = AnimalType.blockTag(name + "s_live_on");
		return (type, level, reason, pos, random) -> level.getBlockState(pos.below()).is(ground)
				&& (EntitySpawnReason.isSpawner(reason) || random.nextInt(oneIn) == 0 && level.canSeeSky(pos)
						&& level.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), SmallLife.SEEN_WITHIN)
						&& hasRoom(type, level.getLevel(), pos, mostOfKind));
	}

	static boolean hasRoom(EntityType<?> type, Level level, BlockPos pos, int mostOfKind) {
		List<SmallAnimal> around = level.getEntitiesOfClass(SmallAnimal.class,
				new AABB(pos).inflate(SmallLife.PLACE, 16, SmallLife.PLACE), e -> e.is(SMALL_LIFE));
		return SmallLife.hasRoomFor(around.size(), (int) around.stream().filter(e -> e.getType() == type).count(), mostOfKind);
	}

	@Override
	public boolean removeWhenFarAway(double distanceSquared) {
		return !hasCustomName();
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(Entity entity) {
	}

	@Override
	protected void pushEntities() {
	}
}
