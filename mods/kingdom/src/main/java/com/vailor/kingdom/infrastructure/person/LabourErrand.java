package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind.Goods;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.work.Mastery;
import com.vailor.kingdom.domain.work.Snag;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Rights;
import com.vailor.kingdom.infrastructure.work.Stores.Chest;
import com.vailor.kingdom.infrastructure.work.Stores;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * A day's work: one task after another, each a walk, some time spent and a deed. Goods are always in a
 * chest or in the worker's hands, and what is in their hands is saved with them.
 */
abstract class LabourErrand extends Errand {
	/**
	 * @param at where it is done, {@code reach} how near is near enough
	 * @param shown what they hold meanwhile, or null for their tool
	 * @param busy whether it looks like work, or only like waiting
	 * @param eyes what they look at meanwhile
	 */
	record Task(BlockPos at, double reach, int ticks, @Nullable ItemStack shown, boolean busy, BlockPos eyes, Runnable deed) {
		Task(BlockPos at, double reach, int ticks, @Nullable ItemStack shown, boolean busy, Runnable deed) {
			this(at, reach, ticks, shown, busy, at, deed);
		}
	}

	/** Different kinds of goods they can carry at a time. */
	static final int LOAD = 4;
	/** How much of what the work uses up stays at the workplace. */
	static final int USES_KEPT = 16;
	private static final int CARRIES = 64;
	private static final int AT_HAND = 8;
	private static final int A_WHILE = 80;
	private static final int GIVES_UP_AFTER = 4;
	/** Nobody crosses the town for a single carrot. */
	private static final int WORTH_THE_WALK = 3;

	final @Nullable Building place;
	final Work work;
	final double skill;
	/** Places that turned out to be out of reach. */
	final Set<BlockPos> avoid = new HashSet<>();
	private @Nullable Task task;
	private int busy;
	private int stuck;
	private boolean there;
	private Snag snag = Snag.of(Reason.NOTHING_READY);

	LabourErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject);
		this.work = work;
		place = who.workplace(town, subject).orElse(null);
		skill = subject.job() == null ? 0 : subject.skills().at(subject.job().post());
	}

	/** What to do next, or null after {@link #snag} when there is nothing. */
	abstract @Nullable Task next();

	/** Whether the work changes the world, which some worlds do not allow. */
	boolean changesTheWorld() {
		return false;
	}

	final @Nullable Task snag(Reason why, String what) {
		snag = new Snag(why, what);
		return null;
	}

	final @Nullable Task snag(Reason why) {
		return snag(why, "");
	}

	@Override
	boolean isUnderWay() {
		return there;
	}

	@Override
	Status tick() {
		if (place == null || place.survey().bounds() == null) {
			return Status.FAILED;
		}
		if (task == null) {
			task = plan();
			busy = 0;
			if (task == null) {
				who.snagged(snag);
				return Status.FAILED;
			}
			town.take(task.at, who);
			who.hold(shown(task));
		}
		switch (busy > 0 ? Walk.Progress.THERE : go(task.at, task.reach, there && isNear(task.at) ? STROLL : WALK)) {
			case WALKING -> {
				return Status.RUNNING;
			}
			case STUCK -> {
				avoid.add(task.at);
				drop();
				if (++stuck >= GIVES_UP_AFTER) {
					who.snagged(Snag.of(Reason.CANNOT_REACH));
					return Status.FAILED;
				}
				return Status.RUNNING;
			}
			case THERE -> there = true;
		}
		lookAt(task.eyes);
		always(busy);
		if (++busy < task.ticks) {
			if (busy % 10 == 5 && task.busy) {
				swing();
				atIt(busy);
			}
			return Status.RUNNING;
		}
		Task done = task;
		drop();
		done.deed.run();
		who.snagged(null);
		// Only one failure after another means that there is nothing to be done here.
		stuck = 0;
		return Status.RUNNING;
	}

	/** Nobody hurries from one plant to the next, but nobody dawdles all the way to the storehouse either. */
	private boolean isNear(BlockPos at) {
		return at.distSqr(who.blockPosition()) < AT_HAND * AT_HAND;
	}

	/** In the middle of something that would have to be begun again. A chat can wait. */
	boolean isAbsorbed() {
		return task != null && busy > 0 && task.busy && task.ticks > A_WHILE;
	}

	/** Has something to do, and is not just standing about. */
	boolean hasTask() {
		return task != null;
	}

	/** The sound of a block being knocked at or set down. */
	final void sound(BlockState block, BlockPos at, boolean placed) {
		BlockSoundSet sounds = block.getSounds(level());
		(placed ? sounds.placeSound() : sounds.hitSound()).ifPresent(sound ->
				level().playSound(null, at, sound.value(), SoundSource.BLOCKS, (sounds.volume() + 1) / 2, sounds.pitch() * 0.8F));
	}

	final void swing() {
		who.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
	}

	/** Every tick they are at a task, busy or not. */
	void always(int ticks) {
	}

	/** Every half second while they are at a task: the place for sounds and sparks. */
	void atIt(int ticks) {
	}

	private ItemStack shown(Task next) {
		return next.shown == null ? who.tool() : next.shown;
	}

	/** Leaves off what they are at, for something more pressing. */
	final void giveUpTask() {
		drop();
	}

	private void drop() {
		if (task != null) {
			town.leave(task.at, who);
			task = null;
		}
	}

	private @Nullable Task plan() {
		if (changesTheWorld() && !Rights.mayWork(level())) {
			return snag(Reason.FORBIDDEN);
		}
		if (!work.tool().isEmpty()) {
			Task fetch = fetchTool();
			if (fetch != null) {
				return fetch;
			}
			if (who.tool().isEmpty() && work.needsTool()) {
				return snag(Reason.NO_TOOL, work.toolName());
			}
		}
		return next();
	}

	// ---- Tools

	private boolean isTool(ItemStack stack) {
		return Named.is(stack, work.tool());
	}

	private static double wear(ItemStack stack) {
		return stack.isDamageableItem() ? (double) stack.getDamageValue() / stack.getMaxDamage() : 0;
	}

	/** A first tool, or a better one when theirs is nearly done. The old one goes back to the store, where a smith may see to it. */
	private @Nullable Task fetchTool() {
		if (!who.tool().isEmpty() && !isTool(who.tool())) {
			who.putAwayTool();
		}
		if (!who.tool().isEmpty() && wear(who.tool()) < 0.8) {
			return null;
		}
		double worn = who.tool().isEmpty() ? 0.97 : 0.5;
		Predicate<ItemStack> good = stack -> isTool(stack) && wear(stack) < worn;
		return stores().nearest(good, who.blockPosition(), this::isReachable).map(chest -> new Task(chest.pos(), 1.9, 12, null, true, () -> {
			ItemStack taken = take(chest.pos(), good, 1);
			if (!taken.isEmpty()) {
				who.putAwayTool();
				who.tool(taken);
				who.hold(taken);
			}
		})).orElse(null);
	}

	/** Wears their tool down by one use. */
	final void wearTool(int uses) {
		ItemStack tool = who.tool();
		if (tool.isEmpty()) {
			return;
		}
		String id = Named.id(tool.getItem());
		tool.hurtAndBreak(uses, level(), null, broken -> {
			town.realm().ledger().used(id, 1, town.now());
			who.playSound(SoundEvents.ITEM_BREAK.value(), 0.8F, 1);
			who.say("tool_broke", null);
		});
		if (tool.isEmpty()) {
			who.tool(ItemStack.EMPTY);
			who.hold(ItemStack.EMPTY);
		}
	}

	// ---- Goods

	final Stores stores() {
		return town.stores(level());
	}

	final boolean isReachable(Chest chest) {
		return !avoid.contains(chest.pos());
	}

	final boolean isHere(Chest chest) {
		return chest.building() == place;
	}

	/** Takes things out of a chest. What comes out is the caller's to look after. */
	final ItemStack take(BlockPos pos, Predicate<ItemStack> wanted, int amount) {
		Container container = Larder.open(level(), town.realm(), pos);
		if (container == null) {
			return ItemStack.EMPTY;
		}
		level().playSound(null, pos, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.3F, 1.1F);
		town.goodsMoved();
		return Larder.take(container, wanted, amount);
	}

	/** Takes up to an amount into their hands, from as many slots as it lies in. @return how many */
	final int gather(BlockPos pos, Predicate<ItemStack> wanted, int amount) {
		int got = 0;
		while (got < amount) {
			ItemStack taken = take(pos, wanted, amount - got);
			if (taken.isEmpty()) {
				break;
			}
			got += taken.getCount();
			who.carry(taken);
		}
		return got;
	}

	final boolean isLoaded() {
		return who.carried().size() >= LOAD;
	}

	/** Heavy goods are brought in before they become too many. */
	final boolean carriesMuch() {
		return isLoaded() || who.carried().stream().mapToInt(ItemStack::getCount).sum() >= CARRIES;
	}

	/** Goes for something lying in their plot that comes of the work. What a player threw there stays. */
	final @Nullable Task pickUpFromGround(TagKey<Item> wanted) {
		var plot = place.survey().bounds();
		var area = new AABB(plot.min().x(), plot.min().y(), plot.min().z(), plot.max().x() + 1, plot.max().y() + 2, plot.max().z() + 1).inflate(3, 0, 3);
		return level().getEntitiesOfClass(ItemEntity.class, area, item -> item.isAlive() && item.getItem().is(wanted) && !(item.getOwner() instanceof Player)
				&& !item.hasPickUpDelay() && !avoid.contains(item.blockPosition())).stream()
				.min(Comparator.comparingDouble(item -> item.distanceToSqr(who))).map(item -> new Task(item.blockPosition(), 1.5, 5, null, true, () -> {
					if (item.isAlive() && item.distanceTo(who) < 3) {
						who.take(item, item.getItem().getCount());
						ItemStack found = item.getItem().copy();
						item.discard();
						made(found);
					}
				})).orElse(null);
	}

	/** Takes all they carry to where it belongs: a storehouse, or the workplace if there is none or a hauler will see to it. */
	final @Nullable Task deliver() {
		Task tax = payTax();
		if (tax != null) {
			return tax;
		}
		ItemStack first = who.carried().getFirst();
		Optional<Chest> here = stores().withRoom(first, who.blockPosition(), chest -> isHere(chest) && isReachable(chest));
		Optional<Chest> store = stores().withRoom(first, who.blockPosition(), chest -> chest.goods() == Goods.SHARED && isReachable(chest));
		Optional<Chest> to = town.hasHauler() && here.isPresent() ? here : store.or(() -> here);
		if (to.isEmpty()) {
			return snag(Reason.STORE_FULL);
		}
		BlockPos pos = to.get().pos();
		return new Task(pos, 1.9, 12, first, true, () -> putAway(pos));
	}

	/** Brings the ruler's share of what was made to the hall. It is taken from the goods themselves, or not at all. */
	private @Nullable Task payTax() {
		if (!town.realm().inForce(Decree.TAXES)) {
			return null;
		}
		if (who.carried().stream().mapToInt(this::taxOn).sum() < WORTH_THE_WALK) {
			return null;
		}
		for (ItemStack goods : who.carried()) {
			if (taxOn(goods) == 0) {
				continue;
			}
			for (Spot chest : town.realm().throne().orElseThrow().survey().storage()) {
				BlockPos pos = Spots.pos(chest);
				Container container = avoid.contains(pos) ? null : Larder.open(level(), town.realm(), pos);
				if (container != null && Stores.hasRoom(container, goods)) {
					return new Task(pos, 1.9, 12, goods, true, () -> handOver(pos));
				}
			}
		}
		return null;
	}

	private int taxOn(ItemStack goods) {
		return Named.isPlain(goods) ? Math.min(goods.getCount(), town.realm().decrees().owed(Named.id(goods.getItem()))) : 0;
	}

	private void handOver(BlockPos pos) {
		Container container = Larder.open(level(), town.realm(), pos);
		if (container == null) {
			return;
		}
		for (ItemStack goods : List.copyOf(who.carried())) {
			int due = taxOn(goods);
			if (due > 0) {
				String item = Named.id(goods.getItem());
				ItemStack over = Larder.store(container, goods.split(due));
				town.realm().decrees().paid(item, due - over.getCount());
				if (!over.isEmpty()) {
					who.carry(over);
				}
			}
		}
		who.carried().removeIf(ItemStack::isEmpty);
		level().playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.3F, 1.1F);
		town.changed();
	}

	/** Drops nothing: what does not fit stays with them. */
	private void putAway(BlockPos pos) {
		Container container = Larder.open(level(), town.realm(), pos);
		if (container == null) {
			return;
		}
		var left = new ArrayList<ItemStack>();
		for (ItemStack goods : who.carried()) {
			ItemStack over = Larder.store(container, goods);
			if (!over.isEmpty()) {
				left.add(over);
			}
		}
		who.carried().clear();
		who.carried().addAll(left);
		level().playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.3F, 1.1F);
		town.goodsMoved();
	}

	/** Goods at a workplace that its own work does not need. */
	final Predicate<ItemStack> surplusOf(Chest chest) {
		List<String> uses = town.usesOf(chest.building());
		var counts = stores().in(chest.building());
		return stack -> !Named.isAny(stack, uses) || counts.getOrDefault(Named.id(stack.getItem()), 0) >= USES_KEPT + stack.getCount();
	}

	/** Without anyone to haul, people bring what they made to the storehouse themselves when there is nothing better to do. */
	final @Nullable Task haulOwn() {
		if (town.hasHauler() || !stores().hasStorehouse()) {
			return null;
		}
		return stores().chests().stream().filter(chest -> isHere(chest) && chest.goods() == Goods.SENT && isReachable(chest))
				.flatMap(chest -> pickUp(chest).stream()).findFirst().orElse(null);
	}

	/** Loads up on what can go from a chest, if a storehouse has room for it. */
	final Optional<Task> pickUp(Chest chest) {
		Predicate<ItemStack> surplus = surplusOf(chest);
		Predicate<ItemStack> welcome = stack -> surplus.test(stack) && stores().withRoom(stack, chest.pos(), to -> to.goods() == Goods.SHARED).isPresent();
		if (stores().nearest(welcome, chest.pos(), chest::equals).isEmpty()) {
			return Optional.empty();
		}
		return Optional.of(new Task(chest.pos(), 1.9, 20, null, true, () -> {
			while (!isLoaded()) {
				ItemStack taken = take(chest.pos(), surplusOf(chest), 64);
				if (taken.isEmpty()) {
					return;
				}
				who.carry(taken);
			}
		}));
	}

	final int time(int beginner) {
		return Mastery.ticks(beginner, skill, who.spirits());
	}

	final void made(ItemStack goods) {
		if (town.realm().inForce(Decree.TAXES)) {
			town.realm().decrees().made(Named.id(goods.getItem()), goods.getCount());
		}
		town.realm().ledger().made(Named.id(goods.getItem()), goods.getCount(), town.now());
		who.carry(goods);
	}

	final void used(ItemStack goods, int count) {
		town.realm().ledger().used(Named.id(goods.getItem()), count, town.now());
		goods.shrink(count);
		who.carried().removeIf(ItemStack::isEmpty);
	}

	/** Uses up some of what is in their hands. @return false, changing nothing, if there is not enough */
	final boolean useCarried(String item, int count) {
		if (who.carries(item) < count) {
			return false;
		}
		int left = count;
		for (ItemStack stack : List.copyOf(who.carried())) {
			if (left > 0 && Named.isPlain(stack) && Named.id(stack.getItem()).equals(item)) {
				int part = Math.min(left, stack.getCount());
				used(stack, part);
				left -= part;
			}
		}
		return true;
	}

	@Override
	void stop() {
		drop();
		who.hold(ItemStack.EMPTY);
	}
}
