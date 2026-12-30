package com.vailor.machina.infrastructure.gremlin;

import com.vailor.machina.domain.gremlin.Portion;
import com.vailor.machina.infrastructure.MachineBlockEntity;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Looks after the machines around its home, one errand after the other. Everything is looked at again at the moment it is
 * touched, as somebody else may have been there.
 */
final class TendGoal extends Goal {
	private enum What {
		/** Knock a jammed machine loose. */
		FREE,
		/** Take out what is done. */
		EMPTY,
		/** Get from a chest what a machine needs. */
		FETCH,
		/** Put it into the machine. */
		BRING,
		/** Put away what it has. */
		STORE,
		/** Nothing to carry: hammer at something that runs. */
		HAMMER
	}

	/** @param goods what it goes there for, if anything */
	private record Errand(What what, BlockPos at, ItemStack goods, int many) {
		Errand(What what, BlockPos at) {
			this(what, at, ItemStack.EMPTY, 0);
		}
	}

	private static final int THINKS_EVERY = 20;
	private static final int LOOKS_AT_FULL_CHESTS_EVERY = 100;
	/** From the lid going up until it is down again, and when in between hands go in. */
	private static final int CHEST_TAKES = 14;
	private static final int REACHES_IN_AT = 8;
	private static final int MACHINE_TAKES = 12;
	private static final int KNOCKS_FOR = 48;
	private static final int HAMMERS_FOR = 96;
	private static final int PAUSES_FOR = 100;
	private static final int LAUGHS_FOR = 40;

	private final Gremlin gremlin;
	private @Nullable Errand errand;
	private @Nullable Approach way;
	private int working;
	private int nextThought;
	private int nextHammering;
	/** Which machine it asks about next. One at a time, as asking looks into every chest. */
	private int turn;

	TendGoal(Gremlin gremlin) {
		this.gremlin = gremlin;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public boolean canUse() {
		return gremlin.isAtWork() && think();
	}

	@Override
	public boolean canContinueToUse() {
		return gremlin.isAtWork() && errand != null;
	}

	/** Nothing it carries is lost by that. */
	@Override
	public void stop() {
		done();
		gremlin.getNavigation().stop();
	}

	private void done() {
		gremlin.closeLid();
		gremlin.setWorking(false);
		errand = null;
		way = null;
		working = 0;
	}

	/** Where it is busy, so that no other goes to the same place. */
	@Nullable BlockPos place() {
		return errand == null ? null : errand.at;
	}

	private void go(Errand next) {
		done();
		errand = next;
		way = new Approach(gremlin, next.at, 1);
	}

	// ---- What next

	private boolean think() {
		if (gremlin.tickCount < nextThought) {
			return false;
		}
		nextThought = gremlin.tickCount + THINKS_EVERY;
		Errand next = gremlin.load().isEmpty() ? nextJob() : putAway();
		if (next == null) {
			return false;
		}
		go(next);
		return true;
	}

	private @Nullable Errand putAway() {
		ItemStack load = gremlin.load();
		Errand bring = gremlin.isLoadMade() ? null : gremlin.workshop().machines().stream()
				.filter(pos -> gremlin.workshop().machine(pos) instanceof MachineBlockEntity machine && isWanted(machine, load)).findFirst().map(pos -> new Errand(What.BRING, pos)).orElse(null);
		if (bring != null) {
			return bring;
		}
		BlockPos store = gremlin.workshop().bestFor(load);
		gremlin.setStuck(store == null);
		if (store == null) {
			nextThought = gremlin.tickCount + LOOKS_AT_FULL_CHESTS_EVERY;
			return null;
		}
		return new Errand(What.STORE, store);
	}

	private @Nullable Errand nextJob() {
		gremlin.setStuck(false);
		ServerLevel level = (ServerLevel) gremlin.level();
		Set<BlockPos> taken = takenByOthers(level);
		List<BlockPos> machines = gremlin.workshop().machines().stream().filter(pos -> !taken.contains(pos)).toList();
		for (BlockPos pos : machines) {
			MachineBlockEntity machine = gremlin.workshop().machine(pos);
			if (machine == null) {
				continue;
			}
			if (machine.isJammed()) {
				return new Errand(What.FREE, pos);
			}
			ItemStack finished = Hands.finished(machine);
			if (Portion.isDue(finished.getCount(), Workshop.isRunning(level, pos)) && gremlin.workshop().bestFor(finished) != null) {
				return new Errand(What.EMPTY, pos);
			}
		}
		if (machines.isEmpty()) {
			return null;
		}
		Errand fetch = fetchFor(level, machines.get(Math.floorMod(turn++, machines.size())));
		return fetch != null || gremlin.tickCount < nextHammering ? fetch : hammer(level, machines);
	}

	private Set<BlockPos> takenByOthers(ServerLevel level) {
		var taken = new HashSet<BlockPos>();
		for (Gremlin other : level.getEntitiesOfClass(Gremlin.class, new AABB(gremlin.home()).inflate(2 * Workshop.REACH), other -> other != gremlin)) {
			BlockPos place = other.busyAt();
			if (place != null) {
				taken.add(place);
			}
		}
		return taken;
	}

	private @Nullable Errand fetchFor(ServerLevel level, BlockPos pos) {
		MachineBlockEntity machine = gremlin.workshop().machine(pos);
		if (machine == null) {
			return null;
		}
		for (BlockPos store : gremlin.workshop().stores()) {
			Container container = Workshop.open(level, store);
			if (container == null || !gremlin.workshop().mayUse(store)) {
				continue;
			}
			var seen = new HashSet<Item>();
			for (int slot = 0; slot < container.getContainerSize(); slot++) {
				ItemStack goods = container.getItem(slot);
				if (!goods.isEmpty() && seen.add(goods.getItem()) && isWanted(machine, goods)) {
					return new Errand(What.FETCH, store, goods.copyWithCount(1), Hands.wanted(machine, goods));
				}
			}
		}
		return null;
	}

	private boolean isWanted(MachineBlockEntity machine, ItemStack goods) {
		return !gremlin.handiwork().isFrom(name(machine), name(goods)) && Hands.wanted(machine, goods) > 0;
	}

	private static String name(MachineBlockEntity machine) {
		return BuiltInRegistries.BLOCK.getKey(machine.getBlockState().getBlock()).toString();
	}

	private static String name(ItemStack goods) {
		return BuiltInRegistries.ITEM.getKey(goods.getItem()).toString();
	}

	private @Nullable Errand hammer(ServerLevel level, List<BlockPos> machines) {
		List<BlockPos> running = machines.stream().filter(pos -> Workshop.isRunning(level, pos)).toList();
		return running.isEmpty() ? null : new Errand(What.HAMMER, running.get(gremlin.getRandom().nextInt(running.size())));
	}

	// ---- On the way and there

	@Override
	public void tick() {
		if (errand == null || way == null) {
			return;
		}
		if (!way.isThere()) {
			if (way.isHopeless()) {
				gremlin.workshop().shun(errand.at);
				done();
			}
			return;
		}
		working++;
		if (errand.what == What.FETCH || errand.what == What.STORE) {
			atChest((ServerLevel) gremlin.level(), errand);
		} else {
			atMachine(errand);
		}
	}

	private void atChest(ServerLevel level, Errand now) {
		Container container = Workshop.open(level, now.at);
		if (container == null || !gremlin.workshop().mayUse(now.at)) {
			done();
			return;
		}
		if (working == 1) {
			gremlin.openLid(now.at, container);
		}
		if (working == REACHES_IN_AT) {
			if (now.what == What.STORE) {
				gremlin.carry(Workshop.put(container, gremlin.load()), gremlin.isLoadMade());
			} else if (gremlin.load().isEmpty()) {
				gremlin.carry(Workshop.take(container, now.goods, now.many), false);
			}
		}
		if (working >= CHEST_TAKES) {
			done();
			nextThought = gremlin.tickCount;
		}
	}

	private void atMachine(Errand now) {
		MachineBlockEntity machine = gremlin.workshop().machine(now.at);
		if (machine == null) {
			done();
			return;
		}
		switch (now.what) {
			case FREE -> {
				gremlin.setWorking(true);
				if (working >= KNOCKS_FOR || !machine.isJammed()) {
					machine.free();
					done();
				}
			}
			case HAMMER -> {
				gremlin.setWorking(true);
				if (working >= HAMMERS_FOR) {
					nextHammering = gremlin.tickCount + PAUSES_FOR + gremlin.getRandom().nextInt(PAUSES_FOR);
					done();
					if (gremlin.getRandom().nextInt(3) == 0) {
						gremlin.laugh(LAUGHS_FOR);
					}
				}
			}
			default -> {
				if (working >= MACHINE_TAKES) {
					if (now.what == What.BRING) {
						Hands.putIn(machine, gremlin.load());
						gremlin.loadChanged();
					} else if (gremlin.load().isEmpty()) {
						empty(machine);
					}
					done();
					nextThought = gremlin.tickCount;
				}
			}
		}
	}

	private void empty(MachineBlockEntity machine) {
		ItemStack goods = Hands.takeFinished(machine);
		if (goods.isEmpty()) {
			return;
		}
		gremlin.carry(goods, true);
		gremlin.handiwork().remember(name(machine), name(goods));
		// It tells the others, or they would saw up its planks.
		gremlin.level().getEntitiesOfClass(Gremlin.class, new AABB(gremlin.home()).inflate(2 * Workshop.REACH), other -> !other.isWild())
				.forEach(other -> other.handiwork().remember(name(machine), name(goods)));
	}
}
