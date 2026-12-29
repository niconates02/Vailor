package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Formula;
import com.vailor.kingdom.domain.work.Mastery;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.domain.work.Workshop;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Recipes;
import com.vailor.kingdom.infrastructure.work.Stores.Chest;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** Makes what the town is short of from what it has: fetches the goods, works them at the right station, and brings the result to the store. */
final class MakeErrand extends LabourErrand {
	/** Tools less worn than this are not worth a smith's time. */
	private static final double WORTH_MENDING = 0.25;
	/** One piece of material makes good a quarter of a tool, as on an anvil. */
	private static final int PIECES_PER_TOOL = 4;
	private static final int MENDING = 60;
	private static final int KINDS_NAMED = 3;

	private Workshop.@Nullable Make batch;
	private @Nullable ItemStack worn;
	private @Nullable String sound;
	/** The armoury chest it came from, where it goes back to. */
	private @Nullable BlockPos cameFrom;
	private @Nullable ItemStack mended;

	MakeErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	@Nullable Task next() {
		sound = null;
		if (worn != null) {
			return mend();
		}
		if (mended != null) {
			Task back = bringBack();
			if (back != null) {
				return back;
			}
		}
		if (batch != null) {
			for (var needed : batch.takes().entrySet()) {
				int lacking = needed.getValue() - who.carries(needed.getKey());
				if (lacking > 0) {
					return fetch(needed.getKey(), lacking);
				}
			}
			return makeIt();
		}
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		Task mending = findWorn();
		if (mending != null) {
			return mending;
		}
		List<Formula> formulas = Recipes.of(level(), work).stream().filter(formula -> station(formula.craft().stations()).isPresent()).toList();
		if (formulas.isEmpty()) {
			return snag(Reason.NO_STATION);
		}
		return switch (Workshop.next(formulas, stores().stock(), Recipes.fuels())) {
			case Workshop.Make make -> {
				batch = make;
				yield next();
			}
			case Workshop.Enough enough -> {
				Task haul = haulOwn();
				yield haul == null ? snag(Reason.ENOUGH_MADE, enough.kept().stream().limit(KINDS_NAMED)
						.map(kept -> kept.have() + " " + Named.word(kept.item()) + " (stops at " + kept.most() + ")").collect(Collectors.joining(", "))) : haul;
			}
			case Workshop.Lacks lacks -> {
				Task haul = haulOwn();
				yield haul == null ? snag(Reason.NO_MATERIALS, lacks.craft().asks().isEmpty() ? Named.word(lacks.item()) : lacks.craft().asks()) : haul;
			}
		};
	}

	/** With the goods for a batch in their hands they are on their way to make it. */
	@Override
	boolean isAbsorbed() {
		return super.isAbsorbed() || batch != null && !who.carried().isEmpty();
	}

	private @Nullable Task fetch(String item, int amount) {
		Predicate<ItemStack> wanted = stack -> Named.isPlain(stack) && Named.id(stack.getItem()).equals(item);
		Optional<Chest> from = stores().nearest(wanted, who.blockPosition(), this::isReachable);
		if (from.isEmpty()) {
			// Somebody else was quicker, or it lies out of reach. What they have already goes back.
			batch = null;
			worn = null;
			town.goodsMoved();
			return who.carried().isEmpty() ? snag(Reason.NO_MATERIALS, Named.word(item)) : deliver();
		}
		BlockPos pos = from.get().pos();
		return new Task(pos, 1.9, 15, null, true, () -> gather(pos, wanted, amount));
	}

	/** The nearest of the workplace's stations that serves, and that nobody is at. */
	private Optional<BlockPos> station(Collection<String> names) {
		return place.survey().workstations().stream().map(Settler::pos)
				.filter(pos -> !avoid.contains(pos) && !town.isTaken(pos, who) && Named.isAny(level().getBlockState(pos), names))
				.min(Comparator.comparingDouble(pos -> pos.distSqr(who.blockPosition())));
	}

	private @Nullable Task makeIt() {
		Formula formula = batch.formula();
		Optional<BlockPos> station = station(formula.craft().stations());
		if (station.isEmpty()) {
			batch = null;
			return snag(Reason.NO_STATION);
		}
		sound = formula.craft().sound();
		return new Task(station.get(), 1.9, time(formula.craft().ticks() * batch.times()), Recipes.result(level(), work, formula), true, this::finish);
	}

	private void finish() {
		Workshop.Make made = batch;
		batch = null;
		for (var needed : made.takes().entrySet()) {
			if (who.carries(needed.getKey()) < needed.getValue()) {
				return;
			}
		}
		String spared = Mastery.sparesOne(skill, who.random().nextDouble())
				? made.takes().keySet().stream().filter(item -> !item.equals(made.fuel())).findFirst().orElse(null) : null;
		for (var needed : made.takes().entrySet()) {
			int count = needed.getValue() - (needed.getKey().equals(spared) ? 1 : 0);
			useCarried(needed.getKey(), count);
			ItemStackTemplate left = needed.getKey().equals(made.fuel()) ? null : Named.item(needed.getKey()).getCraftingRemainder();
			if (left != null) {
				made(left.create().copyWithCount(left.count() * count));
			}
		}
		ItemStack one = Recipes.result(level(), work, made.formula());
		boolean tool = one.isDamageableItem();
		int extra = !tool && Mastery.makesOneMore(skill, who.random().nextDouble()) ? 1 : 0;
		for (int left = made.times() * one.getCount() + extra; left > 0;) {
			ItemStack goods = one.copyWithCount(Math.min(left, one.getMaxStackSize()));
			left -= goods.getCount();
			if (tool && Mastery.makesItFine(skill, who.random().nextDouble())) {
				goods.enchant(level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.UNBREAKING), 1);
				who.say("fine_work", null);
			}
			made(goods);
		}
	}

	@Override
	void atIt(int ticks) {
		if (sound == null || sound.isEmpty() || ticks % 40 != 5) {
			return;
		}
		BuiltInRegistries.SOUND_EVENT.getOptional(Identifier.parse(sound)).ifPresent(event -> level().playSound(null, who.blockPosition(), event,
				SoundSource.NEUTRAL, 0.5F, 0.9F + who.getRandom().nextFloat() * 0.2F));
		level().sendParticles(ParticleTypes.SMOKE, who.getX() + who.getLookAngle().x * 0.7, who.getY() + 1.1,
				who.getZ() + who.getLookAngle().z * 0.7, 2, 0.1, 0.1, 0.1, 0);
	}

	// ---- Mending

	private static boolean isWorthMending(ItemStack stack) {
		return stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage() * WORTH_MENDING;
	}

	/** Material for a tool that the town can spare. */
	private Optional<String> materialFor(ItemStack tool) {
		return stores().stock().counts().keySet().stream().filter(item -> stores().stock().spare(item) > 0
				&& tool.isValidRepairItem(new ItemStack(Named.item(item)))).findFirst();
	}

	private @Nullable Task findWorn() {
		if (work.repairs().isEmpty() || station(work.repairs()).isEmpty()) {
			return null;
		}
		Predicate<ItemStack> mendable = stack -> isWorthMending(stack) && materialFor(stack).isPresent();
		// Arms first: somebody's life may hang on them.
		Optional<BlockPos> armoury = Armoury.holding(level(), town, who.blockPosition(), mendable).filter(chest -> !avoid.contains(chest));
		return armoury.or(() -> stores().nearest(mendable, who.blockPosition(), this::isReachable).map(Chest::pos))
				.map(chest -> new Task(chest, 1.9, 15, null, true, () -> {
					ItemStack taken = take(chest, mendable, 1);
					if (!taken.isEmpty()) {
						who.carry(taken);
						worn = taken;
						cameFrom = armoury.isPresent() ? chest : null;
					}
				})).orElse(null);
	}

	/** What was mended for the watch goes back to the watch. If it cannot, it goes to the store with everything else. */
	private @Nullable Task bringBack() {
		ItemStack thing = mended;
		BlockPos chest = cameFrom;
		mended = null;
		cameFrom = null;
		if (chest == null || avoid.contains(chest) || !who.carried().contains(thing)) {
			return null;
		}
		return new Task(chest, 1.9, 12, thing, true, () -> {
			Container container = Larder.open(level(), town.realm(), chest);
			if (container != null && who.carried().removeIf(stack -> stack == thing)) {
				ItemStack over = Larder.store(container, thing);
				if (!over.isEmpty()) {
					who.carry(over);
				}
				town.goodsMoved();
			}
		});
	}

	private @Nullable Task mend() {
		ItemStack tool = worn;
		Optional<String> inHand = who.carried().stream().filter(stack -> Named.isPlain(stack) && tool.isValidRepairItem(stack))
				.map(stack -> Named.id(stack.getItem())).findFirst();
		int pieces = Math.max(1, (int) Math.ceil((double) PIECES_PER_TOOL * tool.getDamageValue() / tool.getMaxDamage()));
		if (inHand.isEmpty()) {
			Optional<String> material = materialFor(tool);
			if (material.isEmpty()) {
				worn = null;
				return next();
			}
			return fetch(material.get(), Math.min(pieces, stores().stock().spare(material.get())));
		}
		Optional<BlockPos> station = station(work.repairs());
		if (station.isEmpty()) {
			worn = null;
			return next();
		}
		int uses = Math.min(pieces, who.carries(inHand.get()));
		sound = "minecraft:block.anvil.use";
		return new Task(station.get(), 1.9, time(MENDING * uses), tool.copy(), true, () -> {
			worn = null;
			mended = tool;
			if (useCarried(inHand.get(), uses)) {
				tool.setDamageValue(Math.max(0, tool.getDamageValue() - uses * tool.getMaxDamage() / PIECES_PER_TOOL));
			}
		});
	}
}
