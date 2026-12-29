package com.vailor.kingdom.infrastructure.person;

import java.util.Set;
import java.util.HashSet;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Snag;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Gathers what was shot, fills the quiver, climbs the tower and looks out from it. */
final class WatchErrand extends DutyErrand {
	private static final double LOOKS_FOR_ARROWS_WITHIN = 24;
	private static final int LOOKS_ELSEWHERE_EVERY = 60;

	private enum Step { DOWN, GATHER, ARM, TO_THE_FOOT, UP, WATCH }

	private Step step = Step.ARM;
	private @Nullable DescendErrand down;
	private @Nullable AbstractArrow arrow;
	private final Set<AbstractArrow> outOfReach = new HashSet<>();
	private @Nullable Climb climb;
	private List<BlockPos> way = List.of();
	private int looked;

	WatchErrand(Settler who, Town town, Subject subject) {
		super(who, town, subject);
	}

	@Override
	void start() {
		boolean stays = isUp() && isDangerBelow() && who.gear().canShoot();
		boolean something = !stays && seesArrows();
		boolean needsArms = !stays && !who.gear().canShoot();
		down = something || needsArms ? DescendErrand.from(who, town, subject) : null;
		step = down != null ? Step.DOWN : something ? Step.GATHER : isUp() ? Step.WATCH : Step.ARM;
		if (step == Step.WATCH) {
			who.hold(who.weapon());
		}
	}

	private boolean seesArrows() {
		return who.gear().quiver().getCount() < Gear.QUIVER && Arrows.lyingNear(who, town, LOOKS_FOR_ARROWS_WITHIN, outOfReach).isPresent();
	}

	/** Whether they can see it or not: nobody climbs down to a monster for an arrow. */
	private boolean isDangerBelow() {
		return !level().getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(LOOKS_FOR_ARROWS_WITHIN), Peace::isDangerous).isEmpty();
	}

	private boolean isUp() {
		Towers.Place tower = Towers.under(level(), town, who.blockPosition());
		return tower != null && tower.isUp(who.blockPosition());
	}

	@Override
	boolean isUnderWay() {
		return step == Step.WATCH;
	}

	@Override
	Status tick() {
		return switch (step) {
			case DOWN -> {
				if (down == null || down.tick() != Status.RUNNING) {
					step = Step.GATHER;
				}
				yield Status.RUNNING;
			}
			case GATHER -> gather();
			case ARM -> {
				if (!isArming()) {
					yield arrived();
				}
				yield Status.RUNNING;
			}
			case TO_THE_FOOT -> switch (go(way.getFirst(), 1.2, WALK)) {
				case WALKING -> Status.RUNNING;
				case STUCK -> Status.FAILED;
				case THERE -> {
					climb = new Climb(who, way);
					step = Step.UP;
					yield Status.RUNNING;
				}
			};
			case UP -> switch (climb.tick()) {
				case WALKING -> Status.RUNNING;
				case STUCK -> Status.FAILED;
				case THERE -> {
					step = Step.WATCH;
					yield Status.RUNNING;
				}
			};
			case WATCH -> watch();
		};
	}

	private Status gather() {
		if (arrow == null || !arrow.isAlive()) {
			arrow = who.gear().quiver().getCount() < Gear.QUIVER ? Arrows.lyingNear(who, town, LOOKS_FOR_ARROWS_WITHIN, outOfReach).orElse(null) : null;
			if (arrow == null) {
				step = Step.ARM;
				return Status.RUNNING;
			}
		}
		switch (go(arrow.blockPosition(), 1.5, WALK)) {
			case WALKING -> {
			}
			case THERE -> {
				if (!Arrows.pickUp(who, town, arrow)) {
					step = Step.ARM;
				}
				arrow = null;
			}
			// On a roof perhaps. It is not worth more time, now or later.
			case STUCK -> {
				outOfReach.add(arrow);
				arrow = null;
			}
		}
		return Status.RUNNING;
	}

	private Status arrived() {
		if (!who.gear().canShoot()) {
			who.snagged(new Snag(who.gear().in(EquipmentSlot.MAINHAND).isEmpty() ? Reason.NO_TOOL : Reason.NO_MATERIALS,
					Named.word(who.gear().in(EquipmentSlot.MAINHAND).isEmpty() ? "minecraft:bow" : "minecraft:arrow")));
			return Status.FAILED;
		}
		Towers.Place tower = Towers.of(who.workplace(town, subject).orElse(null));
		way = tower == null ? List.of() : tower.wayUp(level(), town);
		if (way.isEmpty()) {
			return Status.FAILED;
		}
		step = Step.TO_THE_FOOT;
		return Status.RUNNING;
	}

	private Status watch() {
		if (!isUp()) {
			return Status.DONE;
		}
		if (looked++ % LOOKS_ELSEWHERE_EVERY == 0) {
			// Without arrows there is nothing to stay up here for, whatever is below.
			if (!who.gear().canShoot() || seesArrows() && !isDangerBelow()) {
				start();
				return Status.RUNNING;
			}
			double angle = who.random().nextDouble() * Math.PI * 2;
			who.gazeAt(who.getX() + Math.cos(angle) * 10, who.getEyeY() - 2, who.getZ() + Math.sin(angle) * 10, LOOKS_ELSEWHERE_EVERY);
		}
		return Status.RUNNING;
	}

	@Override
	void stop() {
		who.hold(ItemStack.EMPTY);
	}
}
