package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Picks ripe fruit near its owner, up a tree if need be, and leaves the plant to grow again. */
public final class PickFruit extends Goal {
	/** Plants with an {@code age}, ripe at its highest. Any mod can add its own with a data file. */
	public static final TagKey<Block> PICKABLE = AnimalType.blockTag("picked_by_pets");
	private static final int LOOK_EVERY = 60;
	private static final int REACH_FROM_OWNER = 16;
	private static final int PATIENCE = 240;
	private final HandyPet pet;
	private final Refusals refusals = new Refusals();
	private final double speed;
	private @Nullable BlockPos fruit;
	private int ticks;

	public PickFruit(HandyPet pet, double speed) {
		this.pet = pet;
		this.speed = speed;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
	}

	public static @Nullable IntegerProperty age(BlockState state) {
		for (Property<?> property : state.getProperties()) {
			if (property instanceof IntegerProperty number && property.getName().equals("age")) {
				return number;
			}
		}
		return null;
	}

	private static int ripeAge(IntegerProperty age) {
		return age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
	}

	public static boolean isRipe(BlockState state) {
		IntegerProperty age = state.is(PICKABLE) ? age(state) : null;
		return age != null && state.getValue(age) == ripeAge(age);
	}

	/** Picks it as a player would who breaks it and plants one seed back. */
	public static List<ItemStack> pick(ServerLevel level, BlockPos pos, Picker hand) {
		BlockState state = level.getBlockState(pos);
		IntegerProperty age = age(state);
		if (age == null || !isRipe(state)) {
			return List.of();
		}
		List<ItemStack> picked = Block.getDrops(state, level, pos, null, null, ItemStack.EMPTY);
		if (state.is(Blocks.COCOA)) {
			picked.stream().findFirst().ifPresent(beans -> beans.shrink(1));
		}
		level.setBlockAndUpdate(pos, state.setValue(age, Math.max(0, ripeAge(age) - 2)));
		level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1, 0.9F);
		hand.picked();
		return picked;
	}

	/** Told when something was picked, to move a hand or a beak. */
	public interface Picker {
		void picked();
	}

	@Override
	public boolean canUse() {
		if (!pet.isTame() || pet.isBaby() || pet.isOrderedToSit() || pet.isLeashed() || pet.isCarrying()
				|| pet.getRandom().nextInt(reducedTickDelay(LOOK_EVERY)) != 0
				|| pet.getOwner() == null || pet.distanceToSqr(pet.getOwner()) > REACH_FROM_OWNER * REACH_FROM_OWNER
				|| !((ServerLevel) pet.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		fruit = Nearby.closest(pet.blockPosition(), 7, 5, pos -> isRipe(pet.level().getBlockState(pos)) && !refusals.knows(pet, pos));
		return fruit != null;
	}

	@Override
	public boolean canContinueToUse() {
		return fruit != null && ticks < PATIENCE && !pet.isOrderedToSit() && isRipe(pet.level().getBlockState(fruit));
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (fruit == null) {
			// Done. The game may still tick a goal once before it stops it.
			return;
		}
		Vec3 middle = Vec3.atCenterOf(fruit);
		pet.getLookControl().setLookAt(middle);
		if (pet.getEyePosition().distanceToSqr(middle) < 2) {
			if (refusals.mayChange(pet, fruit)) {
				pick((ServerLevel) pet.level(), fruit, () -> pet.swingForAttack(InteractionHand.MAIN_HAND))
						.forEach(this::keep);
			}
			fruit = null;
			return;
		}
		double across = Math.hypot(middle.x - pet.getX(), middle.z - pet.getZ());
		if (across < 0.6 && middle.y > pet.getY() && pet.climbTowards(HandyPet.feetIn(fruit).subtract(0, 0.8, 0))) {
			return;
		}
		BlockPos below = fruit;
		while (below.getY() > pet.level().getMinY() && pet.level().getBlockState(below.below())
				.getCollisionShape(pet.level(), below.below()).isEmpty() && fruit.getY() - below.getY() < 12) {
			below = below.below();
		}
		pet.walkRightTo(HandyPet.feetIn(below), speed);
	}

	/** In its hands, so the owner surely gets it: what falls near the owner is left lying. */
	private void keep(ItemStack stack) {
		if (pet.isCarrying()) {
			Block.popResource(pet.level(), pet.blockPosition(), stack);
		} else {
			pet.carry(stack);
		}
	}

	@Override
	public void stop() {
		fruit = null;
		pet.getNavigation().stop();
	}
}
