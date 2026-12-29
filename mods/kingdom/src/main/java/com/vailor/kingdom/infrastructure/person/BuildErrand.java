package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Repairs;
import com.vailor.kingdom.infrastructure.work.Rights;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/** Fills the gaps the ruler has asked to have mended, with what stood there and nothing else. */
final class BuildErrand extends LabourErrand {
	private static final int PER_BLOCK = 40;
	/** How far they can reach up or down from where they stand. */
	private static final int REACHES_UP = 5;
	private static final int REACHES_DOWN = 2;
	private static final int TAKES_ALONG = 16;

	BuildErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	boolean changesTheWorld() {
		return true;
	}

	@Override
	@Nullable Task next() {
		String lacking = null;
		boolean outOfReach = false;
		for (Building building : List.copyOf(town.realm().buildings())) {
			for (Spot gap : gaps(building)) {
				BlockState block = Repairs.drawn(building, gap);
				String item = Named.id(block.getBlock().asItem());
				int amount = Repairs.amount(block);
				if (who.carries(item) >= amount) {
					BlockPos to = Settler.pos(gap);
					Optional<BlockPos> stand = standFor(to);
					if (stand.isEmpty()) {
						outOfReach = true;
						continue;
					}
					ItemStack shown = who.carried().stream().filter(stack -> Named.id(stack.getItem()).equals(item)).findFirst().orElse(null);
					return new Task(stand.get(), 1, time(PER_BLOCK), shown, true, to, () -> put(building, gap, block, item, amount));
				}
				Task fetch = fetch(building, item, amount);
				if (fetch != null) {
					return fetch;
				}
				lacking = item;
			}
		}
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		return lacking != null ? snag(Reason.NO_MATERIALS, Named.word(lacking)) : snag(outOfReach ? Reason.CANNOT_REACH : Reason.NOTHING_READY);
	}

	/** What is still to be filled, the lowest first. What somebody filled in the meantime is theirs. */
	private List<Spot> gaps(Building building) {
		var gaps = new ArrayList<Spot>();
		var settled = new ArrayList<Spot>();
		for (Spot spot : building.repairs()) {
			BlockPos pos = Settler.pos(spot);
			if (!Spots.isLoaded(level(), pos) || avoid.contains(pos)) {
				continue;
			}
			BlockState block = Repairs.drawn(building, spot);
			if (block.isAir() || !Repairs.isGap(level(), spot)) {
				settled.add(spot);
			} else if (!Repairs.isSecondHalf(block)) {
				gaps.add(spot);
			}
		}
		if (!settled.isEmpty()) {
			building.settled(settled);
			town.changed();
		}
		gaps.sort(Comparator.comparingInt(Spot::y));
		// Torches and the like go up when there is a wall to hang them on.
		return gaps.stream().filter(spot -> Repairs.drawn(building, spot).canSurvive(level(), Settler.pos(spot))).toList();
	}

	private @Nullable Task fetch(Building building, String item, int amount) {
		int needed = gaps(building).stream().map(gap -> Repairs.drawn(building, gap)).filter(block -> Named.id(block.getBlock().asItem()).equals(item))
				.mapToInt(Repairs::amount).sum();
		int spare = stores().stock().spare(item);
		if (spare < amount) {
			return null;
		}
		return stores().nearest(stack -> isPlain(stack, item), who.blockPosition(), this::isReachable).map(chest -> new Task(chest.pos(), 1.9, 15, null, true,
				() -> gather(chest.pos(), stack -> isPlain(stack, item), Math.min(spare, Math.clamp(needed, amount, TAKES_ALONG))))).orElse(null);
	}

	private static boolean isPlain(ItemStack stack, String item) {
		return Named.isPlain(stack) && Named.id(stack.getItem()).equals(item);
	}

	/** Somewhere to stand from which a place can be reached. */
	private Optional<BlockPos> standFor(BlockPos to) {
		BlockPos best = null;
		for (BlockPos pos : BlockPos.betweenClosed(to.offset(-3, -REACHES_UP, -3), to.offset(3, REACHES_DOWN, 3))) {
			boolean inTheWay = pos.getX() == to.getX() && pos.getZ() == to.getZ() && to.getY() - pos.getY() < 2;
			if (!inTheWay && !avoid.contains(pos) && (best == null || worth(pos, to) < worth(best, to)) && Places.canStand(level(), pos)) {
				best = pos.immutable();
			}
		}
		return Optional.ofNullable(best);
	}

	private double worth(BlockPos stand, BlockPos to) {
		return Math.sqrt(stand.distSqr(who.blockPosition())) + 0.5 * Math.sqrt(stand.distSqr(to));
	}

	private void put(Building building, Spot gap, BlockState drawn, String item, int amount) {
		BlockPos pos = Settler.pos(gap);
		BlockPos other = Repairs.otherHalf(drawn, pos);
		BlockState block = inPlace(drawn, pos);
		boolean fits = Repairs.isGap(level(), gap) && block.canSurvive(level(), pos) && (other == null || level().getBlockState(other).canBeReplaced())
				&& level().isUnobstructed(block, pos, CollisionContext.empty()) && Rights.mayChange(level(), town.realm(), pos);
		if (!fits || !useCarried(item, amount)) {
			avoid.add(pos);
			return;
		}
		level().setBlock(pos, block, other == null ? Block.UPDATE_ALL : Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		if (other != null) {
			BlockState rest = Repairs.drawn(building, Spots.of(other));
			level().setBlock(other, inPlace(rest.is(block.getBlock()) ? rest : Repairs.opposite(block), other), Block.UPDATE_ALL);
			building.settled(List.of(Spots.of(other)));
		}
		building.settled(List.of(gap));
		sound(block, pos, true);
		town.disturbedByWork(gap);
		town.changed();
	}

	/** Water may have come or gone since the building was drawn. */
	private BlockState inPlace(BlockState drawn, BlockPos pos) {
		return drawn.hasProperty(BlockStateProperties.WATERLOGGED)
				? drawn.setValue(BlockStateProperties.WATERLOGGED, level().getFluidState(pos).is(Fluids.WATER)) : drawn;
	}
}
