package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Feasts;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import org.jspecify.annotations.Nullable;

/** Fetches a meal from the stores, eats it with everyone at the hearth, dances around it and listens to stories. */
final class FeastErrand extends Errand {
	private static final int CHEWS_FOR = 60;
	/** The ring moves on by one place this often. */
	private static final int STEP_EVERY = 40;
	private static final int STORY_EVERY = 110;
	private static final double ELBOW_ROOM = 1.5;
	private static final double SMALLEST_RING = 2.6;
	private static final double BESIDE = 3.5;
	private static final double CHEERS = 0.15;

	private @Nullable BlockPos larder;
	private ItemStack meal = ItemStack.EMPTY;
	private boolean nothingLeft;
	private int chewing;
	private @Nullable BlockPos place;
	private boolean there;
	private int step = -1;
	private int ringOf;

	FeastErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	Status tick() {
		Feasts feasts = town.realm().feasts();
		Feasts.Stage stage = feasts.stage(town.now());
		if (stage == null) {
			return Status.DONE;
		}
		if (meal.isEmpty() && !nothingLeft && !feasts.hasEaten(subject.id())) {
			fetch();
			return Status.RUNNING;
		}
		int into = feasts.into(town.now());
		find(stage == Feasts.Stage.DANCE ? into / STEP_EVERY : 0);
		if (!there && place != null) {
			if (go(place, 0.8, stage == Feasts.Stage.DANCE ? STROLL : WALK) == Walk.Progress.WALKING) {
				if (stage == Feasts.Stage.DANCE) {
					hop();
				}
				return Status.RUNNING;
			}
			// Wherever they got to is good enough. Nobody misses a feast over a flower bed.
			there = true;
		}
		if (!meal.isEmpty() && stage != Feasts.Stage.GATHER) {
			chew();
			return Status.RUNNING;
		}
		switch (stage) {
			case DANCE -> {
				lookAt(town.hearth());
				hop();
				if (who.random().nextInt(500) == 0) {
					who.say("feast_dance", null);
				}
			}
			case TELL -> listen(into);
			default -> {
				if (who.random().nextInt(3) == 0) {
					lookAbout();
				}
				if (who.random().nextInt(400) == 0) {
					who.say("feast_wait", null);
				}
			}
		}
		return Status.RUNNING;
	}

	private void fetch() {
		if (larder == null) {
			Spot found = Larder.findMeal(level(), town.realm(), subject.personality(), Spots.of(who.blockPosition()));
			larder = found == null ? null : Settler.pos(found);
			nothingLeft = found == null;
			return;
		}
		switch (go(larder, 1.9, WALK)) {
			case WALKING -> {
			}
			case STUCK -> nothingLeft = true;
			case THERE -> {
				lookAt(larder);
				meal = EatErrand.serve(who, town, subject, larder);
				larder = null;
				who.hold(meal);
			}
		}
	}

	/** Everyone has a place in a ring around the hearth. In the dance they all move on to the next. */
	private void find(int now) {
		if (now == step && town.now() % STEP_EVERY != 0) {
			return;
		}
		List<Settler> guests = guests();
		int count = Math.max(guests.size(), 1);
		if (now == step && count == ringOf) {
			return;
		}
		step = now;
		ringOf = count;
		there = false;
		double radius = Math.max(SMALLEST_RING, count * ELBOW_ROOM / (2 * Math.PI));
		// Halfway through they turn around.
		int turned = now % 14 < 7 ? now % 14 : 14 - now % 14;
		place = inCircle(town.hearth(), guests.indexOf(who) + turned, count, radius);
	}

	private List<Settler> guests() {
		return town.bodies().stream().filter(other -> other.level() == who.level() && other.decision().activity() == Activity.FEAST)
				.sorted((one, other) -> one.subjectId().compareTo(other.subjectId())).toList();
	}

	private void chew() {
		lookAt(town.hearth());
		if (++chewing % 5 == 0) {
			who.spawnItemParticles(meal, 4);
			who.playSound(SoundEvents.GENERIC_EAT.value(), 0.4F, 0.9F + who.getRandom().nextFloat() * 0.2F);
		}
		if (chewing >= CHEWS_FOR) {
			finish();
			for (Settler other : guests()) {
				if (other != who && other.distanceTo(who) < BESIDE && town.realm().feasts().hasEaten(other.subjectId())) {
					Together.share(town, who, other, Deed.SHARED_MEAL, 1);
				}
			}
		}
	}

	private void finish() {
		if (town.realm().feasts().eats(subject.id())) {
			subject.cheer(CHEERS);
		}
		subject.eat(Larder.nourishment(meal));
		who.hasEaten();
		meal = ItemStack.EMPTY;
		who.hold(ItemStack.EMPTY);
		town.changed();
	}

	private void hop() {
		if (who.onGround() && (who.tickCount + who.getId() * 5) % 12 == 0) {
			who.getJumpControl().jump();
			if (who.random().nextInt(3) == 0) {
				who.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			}
		}
	}

	/** One after the other they tell of something that happened to them, and everyone looks at whoever speaks. */
	private void listen(int into) {
		List<Settler> guests = guests();
		if (guests.isEmpty()) {
			return;
		}
		Settler teller = guests.get(into / STORY_EVERY % guests.size());
		if (teller != who) {
			who.getLookControl().setLookAt(teller);
			if (into % STORY_EVERY == STORY_EVERY - 10 && who.random().nextInt(3) == 0) {
				who.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
			}
			return;
		}
		lookAt(town.hearth());
		if (into % STORY_EVERY == 5) {
			who.fallSilent();
			who.say("feast_tale", null);
		}
	}

	/** Called away with food in hand, they eat it on the way. It was their share. */
	@Override
	void stop() {
		if (!meal.isEmpty()) {
			finish();
		}
		who.hold(ItemStack.EMPTY);
	}
}
