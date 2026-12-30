package com.vailor.stonewake.infrastructure.hay;

import com.vailor.stonewake.domain.hay.Bundle;
import com.vailor.stonewake.infrastructure.StonewakeSounds;
import com.vailor.stonewake.infrastructure.base.Stores;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One errand after the other: to a plant and do what it needs, or to a chest and back.
 * Everything is looked at again at the moment it is touched, as somebody else may have been there.
 */
final class WorkFieldsGoal extends Goal {
	private static final double ARM = 2.3;
	private static final double ARM_UP = 3.4;
	private static final double ARM_DOWN = 1.6;
	private static final int PLANT_TAKES = 12;
	/** From the lid going up until it is down again, and when in between hands go in. */
	private static final int CHEST_TAKES = 14;
	private static final int REACHES_IN_AT = 8;
	private static final int GIVES_UP_AFTER = 500;
	private static final int PATH_EVERY = 20;
	private static final int LOOKS_AT_FULL_CHESTS_EVERY = 100;
	private static final int FEEDS_EVERY = 200;

	private final HayGolem golem;

	/** The plant it is busy with, if any. */
	private Fields.@Nullable Task task;
	/** What it goes to that chest for. */
	private Predicate<ItemStack> wanted = stack -> false;
	/** The chest it goes to now, before the plant. */
	private @Nullable BlockPos chest;
	private int walked;
	private int working;
	private int nextLook;
	private int nextMeal;

	WorkFieldsGoal(HayGolem golem) {
		this.golem = golem;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public boolean canUse() {
		return golem.isAtWork() && choose();
	}

	@Override
	public boolean canContinueToUse() {
		return golem.isAtWork() && (task != null || chest != null || choose());
	}

	@Override
	public void start() {
		walked = 0;
		working = 0;
	}

	@Override
	public void stop() {
		drop();
		golem.getNavigation().stop();
	}

	/** Forgets what it was about. Nothing it carries is lost by that. */
	private void drop() {
		if (task != null) {
			golem.fields().giveBack(task);
		}
		task = null;
		leaveChest();
		golem.setHarvesting(false);
		walked = 0;
		working = 0;
	}

	private void leaveChest() {
		golem.closeLid();
		chest = null;
		walked = 0;
		working = 0;
	}

	/** The plant it is going to or bends over. */
	@Nullable BlockPos plant() {
		return task == null ? null : task.pos();
	}

	// ---- What next

	private boolean choose() {
		ServerLevel level = (ServerLevel) golem.level();
		boolean day = golem.isDaytime();
		if (day && !golem.inHand().isEmpty() && !golem.fields().anythingRipe()) {
			// It has more seeds in its hand: on to the next bed with them.
			Fields.Task more = golem.fields().nextToSow(bed -> fits(golem.inHand(), bed));
			if (more != null && golem.fields().claim(level, more)) {
				task = more;
				return true;
			}
		}
		putHandAway();
		if (!golem.inHand().isEmpty() || Bundle.isDue(golem.carries(), day && !golem.isStuck() && golem.fields().anythingRipe())) {
			return goToStore();
		}
		golem.setStuck(false);
		if (!day) {
			return false;
		}
		Fields.Task next = golem.fields().next();
		if (next == null && golem.tickCount >= nextMeal) {
			nextMeal = golem.tickCount + FEEDS_EVERY;
			next = golem.fields().toFeed();
		}
		if (next == null || !golem.fields().claim(level, next)) {
			return false;
		}
		task = next;
		if (next.what() == Fields.What.FEED || next.what() == Fields.What.SOW) {
			wanted = wantedFor(next);
			chest = golem.fields().stores().holding(wanted);
			if (chest == null && next.what() == Fields.What.SOW && next.bed() == null) {
				// Better something else than nothing.
				wanted = stack -> Plants.sownWith(stack) != null;
				chest = golem.fields().stores().holding(wanted);
				if (chest == null) {
					golem.fields().noSeeds();
				}
			}
			if (chest == null) {
				golem.fields().done(next);
				task = null;
				return false;
			}
		}
		return true;
	}

	/** What it fetched for a plant that no longer needs it goes home with the harvest. */
	private void putHandAway() {
		if (!golem.inHand().isEmpty()) {
			golem.take(golem.bundle().addItem(golem.inHand()));
		}
	}

	private boolean goToStore() {
		if (golem.isStuck() && golem.tickCount < nextLook) {
			return chest != null;
		}
		ItemStack first = golem.inHand().isEmpty() ? golem.bundle().getItems().stream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY) : golem.inHand();
		chest = golem.fields().stores().bestFor(first);
		golem.setStuck(chest == null);
		if (chest == null) {
			nextLook = golem.tickCount + LOOKS_AT_FULL_CHESTS_EVERY;
			chest = golem.fields().stores().nearest();
		}
		return chest != null;
	}

	private Predicate<ItemStack> wantedFor(Fields.Task task) {
		if (task.what() == Fields.What.FEED) {
			return stack -> stack.is(Items.BONE_MEAL);
		}
		return stack -> fits(stack, task);
	}

	/** Whether this is the seed for that bed. */
	private boolean fits(ItemStack stack, Fields.Task task) {
		Block crop = golem.fields().cropFor((ServerLevel) golem.level(), task);
		return crop == null ? Plants.sownWith(stack) != null : ItemStack.isSameItem(stack, seed(task.pos(), crop));
	}

	private ItemStack seed(BlockPos soil, Block crop) {
		return crop.defaultBlockState().getCloneItemStack(golem.level(), soil.above(), false);
	}

	// ---- On the way and there

	@Override
	public void tick() {
		if (chest != null) {
			visit(chest);
		} else if (task != null) {
			tend(task);
		}
	}

	/** @return whether it can touch the place by now */
	private boolean reach(BlockPos pos) {
		golem.getLookControl().setLookAt(Vec3.atCenterOf(pos));
		if (isInReach(golem.position(), pos)) {
			golem.getNavigation().stop();
			return true;
		}
		golem.setHarvesting(false);
		if (walked++ % PATH_EVERY == 0) {
			Path path = golem.getNavigation().createPath(pos, 1);
			Node end = path == null ? null : path.getEndNode();
			golem.getNavigation().moveTo(path, 1);
			if (end == null || !isInReach(Vec3.atBottomCenterOf(end.asBlockPos()), pos)) {
				// No way there from here, as far as one can see.
				walked += 3 * PATH_EVERY;
			}
		}
		if (walked >= GIVES_UP_AFTER) {
			golem.fields().shun(pos);
			drop();
		}
		return false;
	}

	private static boolean isInReach(Vec3 feet, BlockPos pos) {
		Vec3 middle = Vec3.atCenterOf(pos);
		double up = middle.y - feet.y;
		return middle.subtract(feet).horizontalDistance() <= ARM && up <= ARM_UP && up >= -ARM_DOWN;
	}

	private void visit(BlockPos pos) {
		ServerLevel level = (ServerLevel) golem.level();
		if (!reach(pos)) {
			return;
		}
		if (golem.isStuck()) {
			// Stands there and waits for room.
			if (golem.tickCount >= nextLook) {
				chest = null;
			}
			return;
		}
		Container container = Stores.open(level, pos);
		if (container == null) {
			leaveChest();
			if (task != null) {
				drop();
			}
			return;
		}
		if (working++ == 0) {
			golem.openLid(pos, container);
		}
		if (working == REACHES_IN_AT) {
			if (task != null) {
				golem.take(Stores.take(container, wanted, task.what() == Fields.What.SOW ? golem.fields().handful() : 1));
			} else {
				unload(pos, container);
			}
		}
		if (working >= CHEST_TAKES) {
			boolean without = task != null && golem.inHand().isEmpty();
			leaveChest();
			if (without) {
				golem.fields().done(task);
				task = null;
			}
		}
	}

	/** Everything that belongs in this chest and in no better one. */
	private void unload(BlockPos pos, Container container) {
		if (!golem.inHand().isEmpty()) {
			golem.take(Stores.put(container, golem.inHand()));
		}
		for (int slot = 0; slot < golem.bundle().getContainerSize(); slot++) {
			ItemStack stack = golem.bundle().getItem(slot);
			if (!stack.isEmpty() && pos.equals(golem.fields().stores().bestFor(stack))) {
				golem.bundle().setItem(slot, Stores.put(container, stack));
			}
		}
	}

	private void tend(Fields.Task task) {
		ServerLevel level = (ServerLevel) golem.level();
		if (!golem.fields().isStillThere(level, task)) {
			golem.fields().done(task);
			drop();
			return;
		}
		if (!reach(task.pos())) {
			return;
		}
		golem.setHarvesting(true);
		working++;
		if (working >= PLANT_TAKES) {
			// Asked again: whoever guards the ground may have come in the meantime.
			if (golem.fields().rights().allow(level, task.pos(), golem)) {
				touch(level, task);
			} else {
				golem.fields().shun(task.pos());
			}
			golem.fields().done(task);
			this.task = null;
			working = 0;
			walked = 0;
		}
	}

	private void touch(ServerLevel level, Fields.Task task) {
		BlockPos pos = task.pos();
		switch (task.what()) {
			case HARVEST -> harvest(level, pos);
			case TILL -> {
				level.setBlock(pos, task.bed().soil(), Block.UPDATE_ALL);
				level.playSound(null, pos, SoundEvents.HOE_TILL.value(), golem.getSoundSource(), 1, 1);
				level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(golem, task.bed().soil()));
				golem.fields().tilled(task);
			}
			case SOW -> sow(level, task);
			case FEED -> {
				if (golem.inHand().is(Items.BONE_MEAL) && BoneMealItem.growCrop(golem.inHand(), level, pos)) {
					level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, pos, 15);
				}
			}
		}
	}

	private void harvest(ServerLevel level, BlockPos pos) {
		Plants.Harvest harvest = Plants.look(level, pos, golem);
		if (harvest == null || !golem.hasRoomFor(harvest.goods())) {
			// Not to be sown again, or more than it can carry. The next search finds it again.
			if (harvest == null) {
				golem.fields().shun(pos);
			}
			return;
		}
		Plants.cut(level, harvest, golem);
		List<ItemStack> goods = harvest.goods();
		goods.forEach(stack -> golem.bundle().addItem(stack));
		golem.playSound(StonewakeSounds.HAY_GOLEM_HARVEST, 0.8F, golem.getVoicePitch());
	}

	private void sow(ServerLevel level, Fields.Task task) {
		Block belongs = golem.fields().cropFor(level, task);
		Block crop = belongs != null && ItemStack.isSameItem(golem.inHand(), seed(task.pos(), belongs)) ? belongs : Plants.sownWith(golem.inHand());
		BlockState young = crop instanceof CropBlock plant ? plant.getStateForAge(0) : crop.defaultBlockState();
		BlockPos above = task.pos().above();
		if (golem.inHand().isEmpty() || !(crop instanceof CropBlock || crop instanceof StemBlock) || !young.canSurvive(level, above)) {
			return;
		}
		golem.inHand().shrink(1);
		level.setBlock(above, young, Block.UPDATE_ALL);
		level.playSound(null, above, SoundEvents.CROP_PLANTED, golem.getSoundSource(), 1, 1);
		level.gameEvent(GameEvent.BLOCK_PLACE, above, GameEvent.Context.of(golem, young));
	}
}
