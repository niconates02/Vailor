package com.vailor.wilds.infrastructure.pets.dogs;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Out with its owner, it now and then stands stock still with its nose towards something they have not noticed.
 * Everything only once: it remembers the last few.
 */
final class PointOut extends Goal {
	private static final int LOOKS_EVERY = 60;
	private static final int POINTS_FOR = 80;
	private static final int RESTS_FOR = 400;
	private static final double WITH_OWNER = 12;
	private static final int REMEMBERS = 16;

	/**
	 * @param key   what tells it from others, for remembering
	 * @param there whether it is still there
	 */
	record Find(Object key, Supplier<Vec3> at, BooleanSupplier there, Component name) {
	}

	private final Dog dog;
	private final Function<Set<Object>, @Nullable Find> search;
	private final Set<Object> shown = new LinkedHashSet<>();
	private @Nullable Find find;
	private int ticks;
	private int notBefore;

	/** @param search looks for something that is not in the set it is given. Asked every few seconds at most. */
	PointOut(Dog dog, Function<Set<Object>, @Nullable Find> search) {
		this.dog = dog;
		this.search = search;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		if (dog.tickCount < notBefore || dog.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0 || !dog.isTame() || dog.isBaby()
				|| dog.isAtWork() || dog.isLeashed() || !dog.comesAlong() || dog.getTarget() != null) {
			return false;
		}
		ServerPlayer owner = dog.owner();
		if (owner == null || dog.distanceTo(owner) > WITH_OWNER) {
			return false;
		}
		find = search.apply(shown);
		return find != null;
	}

	@Override
	public boolean canContinueToUse() {
		return find != null && ticks < POINTS_FOR && find.there().getAsBoolean() && dog.comesAlong() && dog.getTarget() == null;
	}

	@Override
	public void start() {
		ticks = 0;
		dog.getNavigation().stop();
		dog.act(Dog.Act.POINT);
		ServerPlayer owner = dog.owner();
		if (find != null) {
			shown.add(find.key());
			if (shown.size() > REMEMBERS) {
				shown.remove(shown.iterator().next());
			}
			if (owner != null) {
				owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.points_at", dog.getDisplayName(), find.name()));
			}
		}
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		if (find != null) {
			Vec3 at = find.at().get();
			dog.getLookControl().setLookAt(at.x, at.y, at.z, 30, 30);
			dog.setYRot(Mth.rotateIfNecessary(dog.yHeadRot, dog.getYRot(), 5));
		}
	}

	@Override
	public void stop() {
		find = null;
		notBefore = dog.tickCount + RESTS_FOR;
		dog.act(Dog.Act.NONE);
	}
}
