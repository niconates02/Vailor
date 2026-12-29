package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.UseRemainder;
import org.jspecify.annotations.Nullable;

/** Fetches something from a chest of the realm and eats it. What is left of their own provisions comes last. */
final class EatErrand extends Errand {
	private static final int CHEWS_FOR = 40;
	private static final double FULL = 0.85;
	private static final double JOINS_WITHIN = 12;
	private static final double TOGETHER_WITHIN = 4.5;
	private static final int LOOKS_FOR_COMPANY_FOR = 160;
	private static final double COMES_TO_THE_HEARTH_WITHIN = 48;
	private static final int WAITS_FOR_OTHERS = 200;

	private @Nullable BlockPos larder;
	private ItemStack meal = ItemStack.EMPTY;
	private int chewing;
	/** Who they take their food to, and with whom they have eaten. */
	private @Nullable Settler table;
	private int walkedFor;
	/** Where everyone eats, when the ruler wants them to eat together. */
	private @Nullable BlockPos board;
	private int waitsFor;
	private final Set<Settler> ateWith = new HashSet<>();

	EatErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		look();
		if (larder == null && subject.provisions() == 0) {
			// Nobody forgets who had the last of it.
			town.hadTheLastMeal().filter(who -> !who.equals(subject.id())).ifPresent(who ->
					town.realm().quarrels().resent(subject.id(), who, Deed.LAST_MEAL, "", town.now()));
		}
	}

	boolean hasMeal() {
		return !meal.isEmpty();
	}

	private void look() {
		Spot found = Larder.findMeal(level(), town.realm(), subject.personality(), Spots.of(who.blockPosition()));
		larder = found == null ? null : Settler.pos(found);
	}

	@Override
	Status tick() {
		if (!meal.isEmpty()) {
			return sitsDown() || joins() ? Status.RUNNING : chew();
		}
		if (larder == null) {
			if (!subject.eatProvisions()) {
				return Status.FAILED;
			}
			take(new ItemStack(Items.BREAD));
			return Status.RUNNING;
		}
		return switch (go(larder, 1.9, WALK)) {
			case WALKING -> Status.RUNNING;
			case STUCK -> {
				larder = null;
				yield subject.provisions() > 0 ? Status.RUNNING : Status.FAILED;
			}
			case THERE -> fetch();
		};
	}

	private Status fetch() {
		lookAt(larder);
		ItemStack food = serve(who, town, subject, larder);
		if (food.isEmpty()) {
			// Someone else was quicker.
			look();
			return larder == null && subject.provisions() == 0 ? Status.FAILED : Status.RUNNING;
		}
		if (Larder.findMeal(level(), town.realm(), subject.personality(), Spots.of(who.blockPosition())) == null) {
			town.lastMealWentTo(subject.id());
		}
		take(food);
		return Status.RUNNING;
	}

	/** Takes a meal out of a chest of the realm. @return nothing if there is none */
	static ItemStack serve(Settler who, Town town, Subject subject, BlockPos larder) {
		var level = (ServerLevel) who.level();
		Container container = Larder.open(level, town.realm(), larder);
		Larder.Meal found = container == null ? Larder.Meal.NONE : Larder.takeMeal(container, subject.personality());
		if (found.food().isEmpty()) {
			return ItemStack.EMPTY;
		}
		level.playSound(null, larder, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.4F, 1.1F);
		who.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
		town.realm().ledger().used(Named.id(found.used().getItem()), found.used().getCount(), town.now());
		giveBackBowl(who, town, container, found.food());
		town.goodsMoved();
		return found.food();
	}

	/** At once, because a bowl in the hands of someone who is called away would be lost. */
	private static void giveBackBowl(Settler who, Town town, Container container, ItemStack food) {
		UseRemainder bowl = food.get(DataComponents.USE_REMAINDER);
		if (bowl != null) {
			ItemStack empty = bowl.convertInto().create();
			town.realm().ledger().made(Named.id(empty.getItem()), empty.getCount(), town.now());
			ItemStack over = Larder.store(container, empty);
			if (!over.isEmpty()) {
				who.carry(over);
			}
		}
	}

	/** @return true while they are on their way to the hearth, or waiting there for someone to eat with */
	private boolean sitsDown() {
		if (board != null) {
			if (go(board, 1.2, WALK) == Walk.Progress.WALKING) {
				return true;
			}
			board = null;
		}
		if (chewing > 0 || waitsFor <= 0 || town.bodies().stream().anyMatch(other -> other != who && other.isAtAMeal() && other.distanceTo(who) < TOGETHER_WITHIN)) {
			return false;
		}
		waitsFor--;
		lookAbout();
		return true;
	}

	private void take(ItemStack food) {
		meal = food;
		chewing = 0;
		who.hold(food);
		if (who.situation() != null && who.situation().isMealtime()) {
			if (waitsFor == 0 && who.blockPosition().closerThan(town.hearth(), COMES_TO_THE_HEARTH_WITHIN)) {
				double angle = who.random().nextDouble() * Math.PI * 2;
				board = Places.standingNear(level(), town.hearth().offset((int) Math.round(Math.cos(angle) * 2.4), 0, (int) Math.round(Math.sin(angle) * 2.4))).orElse(null);
				waitsFor = WAITS_FOR_OTHERS;
			}
			return;
		}
		if (table == null && walkedFor == 0) {
			// Food tastes better in company, and best among friends.
			table = town.bodies().stream().filter(other -> other != who && other.level() == level() && other.isAtAMeal() && other.distanceTo(who) < JOINS_WITHIN
					&& Together.areSpeaking(town, who, other)).max(Comparator.comparingDouble(other -> subject.bonds().with(other.subjectId()).warmth())).orElse(null);
		}
	}

	/** @return true while they are on their way to someone who is eating too */
	private boolean joins() {
		if (table == null || chewing > 0) {
			return false;
		}
		if (table.isRemoved() || !table.isAtAMeal() || ++walkedFor > LOOKS_FOR_COMPANY_FOR || go(table.blockPosition(), 2, WALK) != Walk.Progress.WALKING) {
			table = null;
			who.getNavigation().stop();
			return false;
		}
		return true;
	}

	/** Those who eat beside them, and those who would rather they ate something else. */
	private void share(ItemStack eaten) {
		for (Settler other : town.bodies()) {
			if (other == who || other.level() != level() || other.isDown() || other.isSleeping() || other.distanceTo(who) > TOGETHER_WITHIN) {
				continue;
			}
			other.subject().filter(beside -> Larder.dislikes(beside.personality(), eaten)).ifPresent(beside -> town.realm().quarrels()
					.resent(beside.id(), subject.id(), Deed.TASTE, eaten.getHoverName().getString().toLowerCase(Locale.ROOT), town.now()));
			if (other.isAtAMeal() && ateWith.add(other)) {
				Together.share(town, who, other, Deed.SHARED_MEAL, 1);
			}
		}
	}

	private Status chew() {
		if (++chewing % 5 == 0) {
			who.spawnItemParticles(meal, 4);
			who.playSound(SoundEvents.GENERIC_EAT.value(), 0.4F, 0.9F + who.getRandom().nextFloat() * 0.2F);
		}
		if (chewing < CHEWS_FOR) {
			return Status.RUNNING;
		}
		subject.eat(Larder.nourishment(meal));
		subject.cheer(Larder.likes(subject.personality(), meal) ? 0.1 : 0);
		who.hasEaten();
		share(meal);
		meal = ItemStack.EMPTY;
		who.hold(ItemStack.EMPTY);
		if (subject.needs().food() >= FULL) {
			return Status.DONE;
		}
		look();
		return larder == null && subject.provisions() == 0 ? Status.DONE : Status.RUNNING;
	}

	/** Called away in the middle of a meal, they finish it on the way. */
	@Override
	void stop() {
		if (!meal.isEmpty()) {
			subject.eat(Larder.nourishment(meal));
			meal = ItemStack.EMPTY;
		}
		who.hold(ItemStack.EMPTY);
	}
}
