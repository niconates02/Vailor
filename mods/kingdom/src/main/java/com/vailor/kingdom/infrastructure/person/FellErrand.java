package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Tree.Part;
import com.vailor.kingdom.domain.work.Tree;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Rights;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Fells whole trees inside the yard, never part of one, and plants another wherever one stood. */
final class FellErrand extends LabourErrand {
	private static final int PER_LOG = 16;
	private static final int PLANTING = 30;
	/** The leaves of a short oak hang at head height two blocks around it, so nobody gets nearer than this. */
	private static final double REACH = 4;
	/** Free ground between young trees where nobody has felled one. */
	private static final int APART = 4;
	private static final int SAPLINGS_CARRIED = 8;

	/** Where trees stood, and the sapling that belongs there. */
	private final Map<BlockPos, String> stumps = new LinkedHashMap<>();

	FellErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	boolean changesTheWorld() {
		return true;
	}

	@Override
	@Nullable Task next() {
		Task litter = pickUpFromGround(KingdomTags.YARD_LITTER);
		if (litter != null) {
			return litter;
		}
		Task planting = plantNext();
		if (planting != null) {
			return planting;
		}
		if (carriesMuch()) {
			return deliver();
		}
		Tree tree = nearestTree();
		if (tree != null) {
			BlockPos foot = Settler.pos(tree.roots().getFirst());
			return new Task(foot, REACH, time(PER_LOG * tree.logs().size()), null, true, () -> fell(foot));
		}
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		Task haul = haulOwn();
		return haul == null ? snag(Reason.NOTHING_READY) : haul;
	}

	// ---- Felling

	private Part look(Spot spot) {
		BlockPos pos = Spots.pos(spot);
		if (!Spots.isLoaded(level(), pos)) {
			return Part.BUILT;
		}
		BlockState state = level().getBlockState(pos);
		if (state.isAir() || state.is(KingdomContent.BOUNDARY_STAKE) || state.is(KingdomContent.CHARTER)) {
			return Part.WILD;
		}
		if (state.is(BlockTags.LEAVES)) {
			return state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT) ? Part.BUILT : Part.LEAVES;
		}
		if (Rights.isPartOfABuilding(town.realm(), spot, place)) {
			return Part.BUILT;
		}
		if (state.is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
			return Part.LOG;
		}
		return state.is(KingdomTags.TREE_SOIL) ? Part.SOIL : state.is(KingdomTags.GROWS_WILD) ? Part.WILD : Part.BUILT;
	}

	private @Nullable Tree nearestTree() {
		Box plot = place.survey().bounds();
		var feet = new ArrayList<BlockPos>();
		BlockPos.betweenClosed(Settler.pos(plot.min()), Settler.pos(plot.max()).above(2)).forEach(pos -> {
			if (level().getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS) && level().getBlockState(pos.below()).is(KingdomTags.TREE_SOIL)
					&& !avoid.contains(pos) && !town.isTaken(pos, who)) {
				feet.add(pos.immutable());
			}
		});
		feet.sort(Comparator.comparingDouble(foot -> foot.distSqr(who.blockPosition())));
		for (BlockPos foot : feet) {
			Optional<Tree> tree = Tree.at(Spots.of(foot), this::look).filter(this::isWhollyTheirs);
			if (tree.isPresent()) {
				return tree.get();
			}
			avoid.add(foot);
		}
		return null;
	}

	/** Every foot of it stands in the yard, and all of it on the realm's land. */
	private boolean isWhollyTheirs(Tree tree) {
		Box plot = place.survey().bounds().grow(2);
		return tree.roots().stream().allMatch(plot::contains)
				&& tree.logs().stream().allMatch(log -> town.realm().contains(Spots.dimension(level()), log));
	}

	private void fell(BlockPos foot) {
		Optional<Tree> tree = Tree.at(Spots.of(foot), this::look).filter(this::isWhollyTheirs);
		if (tree.isEmpty() || !tree.get().logs().stream().allMatch(log -> Rights.mayChange(level(), town.realm(), Spots.pos(log)))) {
			avoid.add(foot);
			return;
		}
		String sapling = saplingOf(level().getBlockState(foot));
		tree.get().roots().forEach(root -> stumps.put(Spots.pos(root), sapling));
		for (Spot log : tree.get().logs()) {
			BlockPos pos = Spots.pos(log);
			List<ItemStack> drops = Block.getDrops(level().getBlockState(pos), level(), pos, null, who, who.tool());
			level().destroyBlock(pos, false, who);
			drops.forEach(this::made);
		}
		wearTool(tree.get().logs().size());
	}

	/** Game and mods alike name an oak log's sapling after the oak. Where they do not, any sapling will do. */
	private static String saplingOf(BlockState log) {
		return BuiltInRegistries.BLOCK.getKey(log.getBlock()).toString().replaceFirst("_(log|wood)$", "_sapling");
	}

	@Override
	void atIt(int ticks) {
		sound(Blocks.OAK_LOG.defaultBlockState(), who.blockPosition(), false);
	}

	// ---- Planting

	private @Nullable Task plantNext() {
		stumps.keySet().removeIf(stump -> !isPlantable(stump) || avoid.contains(stump));
		for (var stump : stumps.entrySet()) {
			String right = stump.getValue();
			Predicate<ItemStack> wanted = BuiltInRegistries.ITEM.getKey(Named.item(right)).toString().equals(right)
					? stack -> Named.id(stack.getItem()).equals(right) : FellErrand::isSapling;
			Task planting = plant(stump.getKey(), wanted);
			if (planting != null) {
				return planting;
			}
		}
		return freeGround().map(pos -> plant(pos, FellErrand::isSapling)).orElse(null);
	}

	private static boolean isSapling(ItemStack stack) {
		return stack.is(ItemTags.SAPLINGS) && stack.getItem() instanceof BlockItem;
	}

	private @Nullable Task plant(BlockPos to, Predicate<ItemStack> wanted) {
		if (who.carried().stream().anyMatch(wanted)) {
			return new Task(to, 1.6, time(PLANTING), who.carried().stream().filter(wanted).findFirst().orElseThrow(), true, () -> plantIt(to, wanted));
		}
		return stores().nearest(wanted, who.blockPosition(), this::isReachable)
				.map(chest -> new Task(chest.pos(), 1.9, 12, null, true, () -> gather(chest.pos(), wanted, SAPLINGS_CARRIED))).orElse(null);
	}

	private void plantIt(BlockPos to, Predicate<ItemStack> wanted) {
		ItemStack sapling = who.carried().stream().filter(wanted).findFirst().orElse(ItemStack.EMPTY);
		if (sapling.isEmpty() || !isPlantable(to) || !Rights.mayChange(level(), town.realm(), to)) {
			avoid.add(to);
			return;
		}
		BlockState young = ((BlockItem) sapling.getItem()).getBlock().defaultBlockState();
		if (!young.canSurvive(level(), to)) {
			avoid.add(to);
			return;
		}
		level().setBlockAndUpdate(to, young);
		sound(young, to, true);
		used(sapling, 1);
		stumps.remove(to);
	}

	private boolean isPlantable(BlockPos pos) {
		BlockState now = level().getBlockState(pos);
		return (now.isAir() || now.canBeReplaced() && now.getFluidState().isEmpty()) && level().getBlockState(pos.below()).is(KingdomTags.TREE_SOIL);
	}

	/** Ground in the yard with nothing on it or near it, so the wood fills up by itself. */
	private Optional<BlockPos> freeGround() {
		Box plot = place.survey().bounds();
		for (int x = plot.min().x() + 2; x <= plot.max().x() - 2; x += APART) {
			for (int z = plot.min().z() + 2; z <= plot.max().z() - 2; z += APART) {
				for (int y = plot.min().y(); y <= plot.max().y(); y++) {
					var pos = new BlockPos(x, y, z);
					if (isPlantable(pos) && !avoid.contains(pos) && isOpen(pos)) {
						return Optional.of(pos);
					}
				}
			}
		}
		return Optional.empty();
	}

	private boolean isOpen(BlockPos pos) {
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 4, 2))) {
			BlockState state = level().getBlockState(near);
			if (!state.isAir() && !state.canBeReplaced() && !state.is(BlockTags.LEAVES) || state.is(BlockTags.SAPLINGS)) {
				return false;
			}
		}
		return true;
	}
}
