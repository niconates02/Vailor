package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Quarry;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Rights;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Digs out natural stone and ore between the stakes, a layer at a time, and leaves everything else where it is. */
final class MineErrand extends LabourErrand {
	private static final int PER_BLOCK = 50;
	/** Darker than this, by torches alone, and it wants another. The sky helps nobody at night. */
	private static final int BRIGHT_ENOUGH = 8;
	private static final int TORCHES_ALONG = 4;
	private static final String TORCH = "minecraft:torch";

	MineErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	boolean changesTheWorld() {
		return true;
	}

	@Override
	@Nullable Task next() {
		Box plot = place.survey().bounds();
		// The survey looks from two blocks under the lowest stake, so the ground it stands on is one higher.
		Quarry quarry = Quarry.inside(plot, plot.min().y() + 1);
		Task light = quarry == null ? null : light(quarry);
		if (light != null) {
			return light;
		}
		if (carriesMuch()) {
			return deliver();
		}
		List<Spot> layer = quarry == null ? List.of() : quarry.next(this::canDig);
		Spot here = Spots.of(who.blockPosition());
		Spot next = layer.stream().min(Comparator.comparingDouble(here::squaredDistanceTo)).orElse(null);
		if (next != null) {
			BlockPos pos = Settler.pos(next);
			return new Task(pos, 2.2, time(PER_BLOCK), null, true, () -> dig(pos));
		}
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		Task haul = haulOwn();
		return haul == null ? snag(Reason.NOTHING_READY) : haul;
	}

	/** Sets up a torch where the stair has got to, if the town has one to spare. Without any they dig on in the dark. */
	private @Nullable Task light(Quarry quarry) {
		BlockPos dark = quarry.lights().stream().map(Spots::pos).filter(this::wantsLight).findFirst().orElse(null);
		if (dark == null) {
			return null;
		}
		if (who.carries(TORCH) > 0) {
			return new Task(dark, 2.2, 10, new ItemStack(Items.TORCH), true, () -> setUp(dark));
		}
		if (isLoaded()) {
			return null;
		}
		Predicate<ItemStack> torch = stack -> Named.isPlain(stack) && stack.is(Items.TORCH);
		return stores().nearest(torch, who.blockPosition(), this::isReachable)
				.map(chest -> new Task(chest.pos(), 1.9, 12, null, true, () -> gather(chest.pos(), torch, TORCHES_ALONG))).orElse(null);
	}

	private boolean wantsLight(BlockPos pos) {
		return !avoid.contains(pos) && level().isLoaded(pos) && level().getBlockState(pos).isAir() && level().getBrightness(LightLayer.BLOCK, pos) < BRIGHT_ENOUGH
				&& Blocks.TORCH.defaultBlockState().canSurvive(level(), pos);
	}

	private void setUp(BlockPos pos) {
		if (!wantsLight(pos) || !Rights.mayChange(level(), town.realm(), pos) || !useCarried(TORCH, 1)) {
			avoid.add(pos);
			return;
		}
		BlockState torch = Blocks.TORCH.defaultBlockState();
		level().setBlockAndUpdate(pos, torch);
		sound(torch, pos, true);
	}

	private boolean canDig(Spot spot) {
		BlockPos pos = Spots.pos(spot);
		if (avoid.contains(pos) || !Spots.isLoaded(level(), pos)) {
			return false;
		}
		BlockState state = level().getBlockState(pos);
		if (!state.is(KingdomTags.QUARRY_STONE) || state.hasBlockEntity() || state.requiresCorrectToolForDrops() && !who.tool().isCorrectToolForDrops(state)) {
			return false;
		}
		for (Direction side : Direction.values()) {
			if (!level().getFluidState(pos.relative(side)).isEmpty()) {
				return false;
			}
		}
		// Whatever stands on it would be left hanging, or fall.
		BlockState above = level().getBlockState(pos.above());
		return (above.canBeReplaced() || above.is(KingdomTags.QUARRY_STONE)) && !Rights.isPartOfABuilding(town.realm(), spot, place);
	}

	private void dig(BlockPos pos) {
		if (!canDig(Spots.of(pos)) || !Rights.mayChange(level(), town.realm(), pos)) {
			avoid.add(pos);
			return;
		}
		List<ItemStack> drops = Block.getDrops(level().getBlockState(pos), level(), pos, null, who, who.tool());
		level().destroyBlock(pos, false, who);
		drops.forEach(this::made);
		wearTool(1);
	}

	@Override
	void atIt(int ticks) {
		sound(Blocks.STONE.defaultBlockState(), who.blockPosition(), false);
	}
}
