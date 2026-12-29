package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Rights;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import org.jspecify.annotations.Nullable;

/** Gathers what is ripe, sows it again, fills bare soil from the farm's own seed, and puts the harvest in its chest. */
final class FarmErrand extends LabourErrand {
	private static final int CARRIES = 6;
	private static final int PER_PLANT = 34;
	/** How much quicker it goes with a hoe. */
	private static final double WITH_HOE = 0.75;

	FarmErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	boolean changesTheWorld() {
		return true;
	}

	/** Ripe plants first, then a full load, then bare soil. */
	@Override
	@Nullable Task next() {
		var ripe = new ArrayList<BlockPos>();
		var bare = new ArrayList<BlockPos>();
		var growing = new ArrayList<BlockPos>();
		Box plot = place.survey().bounds();
		BlockPos.betweenClosed(Settler.pos(plot.min()), Settler.pos(plot.max()).above()).forEach(pos -> {
			BlockState state = level().getBlockState(pos);
			if (state.getBlock() instanceof CropBlock crop) {
				(crop.isMaxAge(state) ? ripe : growing).add(pos.immutable());
			} else if (state.is(KingdomTags.FARM_SOIL) && level().getBlockState(pos.above()).isAir()) {
				bare.add(pos.above());
			}
		});
		ripe.removeIf(this::isNotForThem);
		bare.removeIf(this::isNotForThem);
		boolean loaded = who.carried().stream().filter(stack -> !isSeed(stack)).count() >= CARRIES;
		if (!ripe.isEmpty() && !loaded) {
			BlockPos to = nearest(ripe);
			return new Task(to, 1.3, perPlant(), null, true, () -> harvest(to));
		}
		if (!bare.isEmpty() && hasSeed()) {
			BlockPos to = nearest(bare);
			return new Task(to, 1.3, perPlant(), null, true, () -> sow(to));
		}
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		Task haul = haulOwn();
		if (haul != null) {
			return haul;
		}
		if (growing.isEmpty()) {
			return bare.isEmpty() ? snag(Reason.NOTHING_READY) : snag(Reason.NO_MATERIALS, "seeds");
		}
		return new Task(growing.get(who.random().nextInt(growing.size())), 1.3, 120, null, false, () -> { });
	}

	private boolean isNotForThem(BlockPos pos) {
		return avoid.contains(pos) || town.isTaken(pos, who);
	}

	private int perPlant() {
		return (int) (time(PER_PLANT) * (who.tool().isEmpty() ? 1 : WITH_HOE));
	}

	private BlockPos nearest(List<BlockPos> spots) {
		return spots.stream().min(Comparator.comparingDouble(pos -> pos.distSqr(who.blockPosition()))).orElseThrow();
	}

	private static boolean isSeed(ItemStack stack) {
		return stack.is(KingdomTags.FARM_SEEDS) && stack.getItem() instanceof BlockItem item && item.getBlock() instanceof CropBlock;
	}

	/** Has seed on them, or fetches some from the farm's chest without a second trip: it is only a few steps. */
	private boolean hasSeed() {
		if (who.carried().stream().anyMatch(FarmErrand::isSeed)) {
			return true;
		}
		return stores().nearest(FarmErrand::isSeed, who.blockPosition(), this::isHere)
				.filter(chest -> gather(chest.pos(), FarmErrand::isSeed, USES_KEPT) > 0).isPresent();
	}

	private void harvest(BlockPos to) {
		BlockState state = level().getBlockState(to);
		if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state) || !Rights.mayChange(level(), town.realm(), to)) {
			avoid.add(to);
			return;
		}
		List<ItemStack> drops = Block.getDrops(state, level(), to, null, who, who.tool());
		ItemStack seed = state.getCloneItemStack(level(), to, false);
		level().destroyBlock(to, false, who);
		boolean sown = false;
		for (ItemStack drop : drops) {
			if (!sown && !seed.isEmpty() && drop.is(seed.getItem()) && plant(crop, to)) {
				drop.shrink(1);
				sown = true;
			}
			if (!drop.isEmpty()) {
				made(drop);
			}
		}
		wearTool(1);
	}

	private void sow(BlockPos to) {
		if (!level().getBlockState(to).isAir() || !Rights.mayChange(level(), town.realm(), to)) {
			avoid.add(to);
			return;
		}
		who.carried().stream().filter(FarmErrand::isSeed).findFirst().ifPresent(seed -> {
			if (plant((CropBlock) ((BlockItem) seed.getItem()).getBlock(), to)) {
				used(seed, 1);
			} else {
				avoid.add(to);
			}
		});
	}

	private boolean plant(CropBlock crop, BlockPos to) {
		BlockState young = crop.getStateForAge(0);
		if (!young.canSurvive(level(), to)) {
			return false;
		}
		level().setBlockAndUpdate(to, young);
		level().gameEvent(GameEvent.BLOCK_PLACE, to, Context.of(who, young));
		level().playSound(null, to, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1);
		return true;
	}
}
