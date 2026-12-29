package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Smells what lies buried: ground that hides something, and chests that nobody has opened yet. It
 * scratches away the earth above, at most a few blocks, and leaves the find itself to its owner's brush
 * or hands. It makes nothing that was not there, and digs only where its owner may.
 */
final class DigUp extends Goal {
	private static final TagKey<Block> FINDS = AnimalType.blockTag("terriers_smell");
	private static final TagKey<Block> EARTH = AnimalType.blockTag("terriers_dig");
	private static final int RANGE = 10;
	private static final int DEEP = 6;
	private static final int MOST_EARTH = 3;
	private static final int DIGS_FOR = 40;
	private static final int PATIENCE = 400;
	private static final int POINTS_FOR = 60;
	private final Dog dog;
	private final Refusals refusals = new Refusals();
	private @Nullable BlockPos find;
	private int ticks;
	private int digging;
	private int pointed;

	DigUp(Dog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	/** Blocks of earth above it, 0 if it lies open, -1 if a dog cannot get at it. */
	static int earthAbove(Level level, BlockPos find) {
		BlockPos.MutableBlockPos pos = find.above().mutable();
		for (int earth = 0; earth <= MOST_EARTH; earth++, pos.move(0, 1, 0)) {
			BlockState state = level.getBlockState(pos);
			if (state.canBeReplaced() && state.getFluidState().isEmpty()) {
				return earth;
			}
			if (!state.is(EARTH)) {
				return -1;
			}
		}
		return -1;
	}

	private boolean isFind(BlockPos pos) {
		Level level = dog.level();
		if (!level.getBlockState(pos).is(FINDS) || earthAbove(level, pos) < 0) {
			return false;
		}
		// A chest that somebody put there is nobody's business but theirs.
		return !(level.getBlockEntity(pos) instanceof net.minecraft.world.Container)
				|| level.getBlockEntity(pos) instanceof RandomizableContainer chest && chest.getLootTable() != null;
	}

	@Override
	public boolean canUse() {
		ServerPlayer owner = dog.owner();
		if (dog.job() == null || owner == null) {
			return false;
		}
		find = Nearby.closest(dog.blockPosition(), RANGE, DEEP, this::isFind);
		if (find == null) {
			owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.nothing_buried", dog.getDisplayName()));
			dog.finishJob(false);
		}
		return find != null;
	}

	@Override
	public boolean canContinueToUse() {
		return dog.job() != null && dog.owner() != null && find != null && ticks < PATIENCE && pointed < POINTS_FOR && isFind(find);
	}

	@Override
	public void start() {
		ticks = 0;
		digging = 0;
		pointed = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		ServerPlayer owner = dog.owner();
		if (find == null || owner == null || !(dog.level() instanceof ServerLevel level)) {
			return;
		}
		int earth = Math.max(0, earthAbove(level, find));
		BlockPos top = find.above(earth);
		Vec3 stand = Vec3.atBottomCenterOf(top);
		dog.getLookControl().setLookAt(stand);
		if (stand.distanceToSqr(dog.position()) > 1.3 * 1.3) {
			dog.act(Dog.Act.SNIFF);
			dog.walkRightTo(stand, 1.2);
			return;
		}
		dog.getNavigation().stop();
		if (earth == 0) {
			dog.act(Dog.Act.POINT);
			if (pointed++ == 5) {
				dog.makeSound(dog.voice());
			}
			return;
		}
		BlockPos dirt = top.below();
		if (digging == 0 && !refusals.mayChange(dog, dirt)) {
			// Barks at the spot, and leaves the digging to those who may.
			pointed++;
			dog.act(Dog.Act.POINT);
			return;
		}
		ticks--;
		dog.act(Dog.Act.DIG);
		BlockState state = level.getBlockState(dirt);
		if (++digging % 4 == 0) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), stand.x, stand.y + 0.1, stand.z, 5, 0.25, 0.1, 0.25, 0.1);
		}
		if (digging % 10 == 0) {
			state.getSounds(level).hitSound().ifPresent(sound -> dog.playSound(sound.value(), 0.6F, 1.1F));
		}
		if (digging >= DIGS_FOR) {
			digging = 0;
			level.destroyBlock(dirt, true, dog);
		}
	}

	@Override
	public void stop() {
		dog.getNavigation().stop();
		dog.finishJob(pointed > 0);
		find = null;
	}
}
