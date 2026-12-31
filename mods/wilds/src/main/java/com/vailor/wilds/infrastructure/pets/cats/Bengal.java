package com.vailor.wilds.infrastructure.pets.cats;

import com.vailor.wilds.domain.pets.OnceADay;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Spawning;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Not afraid of water: once a day it paws a fish out of a pond near its owner or its home. */
public final class Bengal extends HouseCat {
	private static final ResourceKey<LootTable> CATCH = ResourceKey.create(Registries.LOOT_TABLE, AnimalType.id("gameplay/bengal_fishing"));
	private OnceADay fishing = OnceADay.READY;

	public Bengal(EntityType<? extends Bengal> type, Level level) {
		super(type, level);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(8, new PawForFish());
	}

	@Override
	float depth() {
		return 1.1F;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("FishesAt", fishing.nextAt());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		fishing = new OnceADay(input.getLongOr("FishesAt", 0));
	}

	private final class PawForFish extends Goal {
		private static final int LOOKS_EVERY = 100;
		private static final int RANGE = 8;
		private static final int WALKS_FOR = 300;
		private static final int TAKES = 100;
		private static final double AT_THE_EDGE = 0.8;
		private @Nullable BlockPos bank;
		private @Nullable BlockPos water;
		private int walked;
		private int pawed;

		PawForFish() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
		}

		@Override
		public boolean canUse() {
			if (!isTame() || isBaby() || isOrderedToSit() || isLeashed() || !isActiveNow() || !fishing.isReady(level().getGameTime())
					|| random.nextInt(reducedTickDelay(LOOKS_EVERY)) != 0) {
				return false;
			}
			bank = Nearby.closest(blockPosition(), RANGE, 3, pos -> Spawning.isBank(level(), pos, 1)
					&& level().getBlockState(pos).isFaceSturdy(level(), pos, Direction.UP) && level().isEmptyBlock(pos.above()) && isWithinHome(pos.above()));
			water = bank == null ? null : waterBeside(bank);
			return water != null;
		}

		private @Nullable BlockPos waterBeside(BlockPos ground) {
			for (int down = 0; down <= 1; down++) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					BlockPos pos = ground.relative(side).below(down);
					if (level().getFluidState(pos).is(FluidTags.WATER)) {
						return pos;
					}
				}
			}
			return null;
		}

		@Override
		public boolean canContinueToUse() {
			return bank != null && water != null && !isOrderedToSit() && !isLeashed() && walked < WALKS_FOR && pawed <= TAKES
					&& level().getFluidState(water).is(FluidTags.WATER);
		}

		@Override
		public void start() {
			walked = 0;
			pawed = 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (bank == null || water == null) {
				return;
			}
			Vec3 edge = Vec3.atBottomCenterOf(bank.above());
			if (position().distanceTo(edge) > AT_THE_EDGE) {
				walked++;
				walkRightTo(edge, 1);
				return;
			}
			getNavigation().stop();
			Vec3 surface = Vec3.atBottomCenterOf(water).add(0, 0.9, 0);
			getLookControl().setLookAt(surface.x, surface.y, surface.z);
			Vec3 way = surface.subtract(position());
			setYRot((float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90);
			yBodyRot = getYRot();
			pose(true);
			pawed++;
			ServerLevel level = (ServerLevel) level();
			if (pawed % 25 == 0) {
				level.sendParticles(ParticleTypes.SPLASH, surface.x, surface.y, surface.z, 6, 0.15, 0, 0.15, 0);
				playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.15F, 1.4F);
			}
			if (pawed == TAKES) {
				fishing = fishing.done(level.getGameTime());
				dropFromGiftLootTable(level, CATCH, Bengal.this::spawnAtLocation);
				keeping().pleased(1200);
			}
		}

		@Override
		public void stop() {
			pose(false);
			getNavigation().stop();
		}
	}
}
