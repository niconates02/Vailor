package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Roofs;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind.Goods;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.building.Larder;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Stores;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One stroll: to somewhere in town or just a few steps, and a while looking around there. */
final class WanderErrand extends Errand {
	private static final double KEEPS_AWAY = 7;

	private @Nullable BlockPos to;
	private int lingers;
	private boolean there;
	/** Where they are taking goods left over from work. */
	private @Nullable BlockPos chest;

	WanderErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		chest = chestForLeftovers();
		lingers = 60 + who.random().nextInt(140);
		List<Building> buildings = List.copyOf(town.realm().buildings());
		int pick = who.random().nextInt(10);
		Settler wanted = Together.toMakeUpWith(town, subject).orElseGet(() -> pick >= 5 ? friend() : null);
		if (wanted != null) {
			to = Places.standingNear(level(), wanted.blockPosition()).orElse(null);
		} else if (pick < 3) {
			to = nearHearth();
		} else if (pick < 6 && !buildings.isEmpty()) {
			Building building = buildings.get(who.random().nextInt(buildings.size()));
			to = building.survey().entrances().isEmpty() ? spotIn(building).orElse(null)
					: Places.standingNear(level(), Settler.pos(building.survey().entrances().getFirst())).orElse(null);
		}
		if (to != null && (Roofs.isRoof(level(), town, to) || wanted == null && isNearARival(to))) {
			to = null;
		}
		if (to == null) {
			Vec3 middle = Vec3.atCenterOf(town.hearth());
			Vec3 step = who.position().distanceTo(middle) > 40 ? LandRandomPos.getPosTowards(who, 12, 5, middle) : LandRandomPos.getPos(who, 10, 4);
			to = step == null || Roofs.isRoof(level(), town, BlockPos.containing(step)) ? who.blockPosition() : BlockPos.containing(step);
		}
	}

	/** One of the friends who are up and about, the dearest more often than the rest. */
	private @Nullable Settler friend() {
		return town.bodies().stream().filter(other -> other != who && other.level() == level() && !other.isSleeping() && !other.isDown()
				&& town.realm().contains(Spots.dimension(level()), Spots.of(other.blockPosition())) && subject.bonds().with(other.subjectId()).isFriend())
				.max(Comparator.comparingDouble(other -> subject.bonds().with(other.subjectId()).warmth() * (0.3 + who.random().nextDouble()))).orElse(null);
	}

	/** There is always somewhere else to be. */
	private boolean isNearARival(BlockPos pos) {
		return town.realm().quarrels().of(subject.id()).flatMap(quarrel -> town.body(quarrel.otherThan(subject.id())))
				.filter(rival -> rival.blockPosition().closerThan(pos, KEEPS_AWAY)).isPresent();
	}

	/** Someone who has stopped working still has things that belong in a chest. */
	private @Nullable BlockPos chestForLeftovers() {
		if (!who.tool().isEmpty() && town.postOf(subject).filter(post -> Named.is(who.tool(), post.work().tool())).isEmpty()) {
			who.putAwayTool();
		}
		if (who.carried().isEmpty()) {
			return null;
		}
		Stores stores = town.stores(level());
		ItemStack goods = who.carried().getFirst();
		return stores.withRoom(goods, who.blockPosition(), to -> to.goods() == Goods.SHARED).or(() -> stores.withRoom(goods, who.blockPosition(), to -> true))
				.map(Stores.Chest::pos).orElse(null);
	}

	private void putLeftoversAway() {
		Container container = Larder.open(level(), town.realm(), chest);
		if (container != null) {
			who.carried().replaceAll(goods -> Larder.store(container, goods));
			who.carried().removeIf(ItemStack::isEmpty);
			level().playSound(null, chest, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.3F, 1.1F);
			town.goodsMoved();
		}
		chest = null;
	}

	private @Nullable BlockPos nearHearth() {
		BlockPos hearth = town.hearth();
		return Places.standingNear(level(), hearth.offset(who.random().nextInt(7) - 3, 0, who.random().nextInt(7) - 3)).orElse(null);
	}

	@Override
	Status tick() {
		if (chest != null) {
			who.hold(who.carried().getFirst());
			switch (go(chest, 1.9, WALK)) {
				case WALKING -> {
				}
				case STUCK -> chest = null;
				case THERE -> putLeftoversAway();
			}
			if (chest == null) {
				who.hold(ItemStack.EMPTY);
			}
			return Status.RUNNING;
		}
		if (!there && go(to, 1.2, STROLL) == Walk.Progress.WALKING) {
			return Status.RUNNING;
		}
		there = true;
		lookAbout();
		return --lingers > 0 ? Status.RUNNING : Status.DONE;
	}

	@Override
	void stop() {
		who.hold(ItemStack.EMPTY);
	}
}
