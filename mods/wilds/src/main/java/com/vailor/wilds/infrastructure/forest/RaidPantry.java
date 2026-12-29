package com.vailor.wilds.infrastructure.forest;

import com.vailor.wilds.domain.forest.Pilfering;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Ground;
import com.vailor.wilds.infrastructure.kit.Noticing;
import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Sneaks up to a chest or barrel with food in it, lifts the lid for a moment, and takes one piece. */
final class RaidPantry extends MoveToBlockGoal {
	private static final TagKey<Block> OPENS = AnimalType.blockTag("raccoons_open");
	private static final double GUARDED_WITHIN = 5;
	private static final int FUMBLES_FOR = 25;
	private final Raccoon raccoon;
	private final Refusals refusals = new Refusals();
	private int fumbled;
	private @Nullable BlockPos open;

	RaidPantry(Raccoon raccoon) {
		super(raccoon, 1, 14, 3);
		this.raccoon = raccoon;
	}

	private boolean dares() {
		return raccoon.isUpToSomething() && ((ServerLevel) raccoon.level()).getGameRules().get(GameRules.MOB_GRIEFING);
	}

	@Override
	protected int nextStartTick(PathfinderMob mob) {
		return reducedTickDelay(100 + mob.getRandom().nextInt(200));
	}

	@Override
	public boolean canUse() {
		return dares() && super.canUse();
	}

	@Override
	public boolean canContinueToUse() {
		return dares() && tryTicks < 400 && super.canContinueToUse();
	}

	/** It cannot stand on most of what it robs, so beside it will do. */
	@Override
	public double acceptedDistance() {
		return 2.2;
	}

	@Override
	public void start() {
		super.start();
		fumbled = 0;
	}

	@Override
	public void tick() {
		if (!dares()) {
			// Goals tick once more after their work is done, and by then its paws are full.
			return;
		}
		super.tick();
		raccoon.getLookControl().setLookAt(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
		if (!isReachedTarget() || !canReach()) {
			return;
		}
		raccoon.getNavigation().stop();
		if (open == null) {
			if (!mayOpen(blockPos)) {
				return;
			}
			lid(true);
		}
		if (++fumbled >= FUMBLES_FOR) {
			take((ServerLevel) raccoon.level());
		}
	}

	private boolean canReach() {
		BlockHitResult hit = raccoon.level().clip(new ClipContext(raccoon.getEyePosition(), Vec3.atCenterOf(blockPos),
				ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, raccoon));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(blockPos);
	}

	private void take(ServerLevel level) {
		Container store = store(level, blockPos);
		if (store == null) {
			return;
		}
		for (int slot = 0; slot < store.getContainerSize(); slot++) {
			if (Raccoon.wouldTake(store.getItem(slot))) {
				raccoon.makeOffWith(store.removeItem(slot, 1));
				store.setChanged();
				return;
			}
		}
	}

	/** Only for show: a player who has it open sees no difference. */
	private void lid(boolean up) {
		BlockPos at = up ? blockPos.immutable() : open;
		if (at == null) {
			return;
		}
		BlockState state = raccoon.level().getBlockState(at);
		if (state.getBlock() instanceof ChestBlock) {
			raccoon.level().blockEvent(at, state.getBlock(), 1, up ? 1 : 0);
			raccoon.level().playSound(null, at, up ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE, raccoon.getSoundSource(), 0.3F, 1.1F);
		} else {
			raccoon.level().playSound(null, at, up ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE, raccoon.getSoundSource(), 0.3F, 1.1F);
		}
		open = up ? at : null;
	}

	@Override
	public void stop() {
		super.stop();
		lid(false);
	}

	/** What the block holds, if a raccoon may open it. */
	private @Nullable Container store(LevelReader level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (!state.is(OPENS) || !(level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity holder)) {
			return null;
		}
		Container store = state.getBlock() instanceof ChestBlock chest
				? ChestBlock.getContainer(chest, state, raccoon.level(), pos, false) : holder;
		// Somebody openly beside the chest is noticed from wherever the raccoon is.
		double fromHere = GUARDED_WITHIN + 1 + Math.sqrt(pos.distToCenterSqr(raccoon.position()));
		boolean guarded = raccoon.level().getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, GUARDED_WITHIN,
				player -> EntitySelector.NO_SPECTATORS.test(player) && Noticing.notices(raccoon, player, fromHere)) != null;
		boolean blocked = store == null;
		return Pilfering.canOpen(new Pilfering.Store(isLocked(state, pos), blocked, isUntouched(state, pos), guarded)) ? store : null;
	}

	/** Either half of a double chest can hold the lock, or treasure nobody has seen yet. */
	private boolean isLocked(BlockState state, BlockPos pos) {
		return halves(state, pos).anyMatch(RandomizableContainerBlockEntity::isLocked);
	}

	private boolean isUntouched(BlockState state, BlockPos pos) {
		return halves(state, pos).anyMatch(half -> half.getLootTable() != null);
	}

	/** On guarded ground it keeps its paws off, also if only one half of the chest stands there. */
	private boolean mayOpen(BlockPos pos) {
		return !refusals.knows(raccoon, pos)
				&& (halves(raccoon.level().getBlockState(pos), pos).allMatch(half -> Ground.mayOpen(raccoon, half.getBlockPos()))
						|| refusals.remember(raccoon, pos));
	}

	private Stream<RandomizableContainerBlockEntity> halves(BlockState state, BlockPos pos) {
		BlockPos other = state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE)
				!= ChestType.SINGLE ? ChestBlock.getConnectedBlockPos(pos, state) : pos;
		return Stream.of(pos, other).map(raccoon.level()::getBlockEntity)
				.filter(RandomizableContainerBlockEntity.class::isInstance).map(RandomizableContainerBlockEntity.class::cast);
	}

	@Override
	protected boolean isValidTarget(LevelReader level, BlockPos pos) {
		Container store = store(level, pos);
		return store != null && store.hasAnyMatching(Raccoon::wouldTake) && !refusals.knows(raccoon, pos);
	}
}
