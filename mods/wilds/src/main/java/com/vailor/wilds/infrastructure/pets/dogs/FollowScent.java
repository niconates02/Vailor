package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.pets.Scent;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jspecify.annotations.Nullable;

/**
 * Finds the nearest animal that eats or leaves behind what it was shown, and leads its owner there, nose
 * to the ground, waiting when they fall behind. Then it stands and points. It does not touch the animal.
 */
final class FollowScent extends Goal {
	private static final int LONGEST = 2400;
	private static final int POINTS_FOR = 120;
	/** Tries of the drops of one animal. Rare drops may be missed. */
	private static final int TRIES = 6;
	private static final int GIVES_UP_AFTER = 12;
	private final Dog dog;
	private @Nullable Animal quarry;
	private boolean waiting;
	private int ticks;
	private int pointed;
	private int failures;

	FollowScent(Dog dog) {
		this.dog = dog;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	static @Nullable Animal find(Dog dog, ServerPlayer owner, ItemStack shown) {
		double range = Scent.range();
		List<Animal> around = dog.level().getEntitiesOfClass(Animal.class, owner.getBoundingBox().inflate(range, range / 2, range),
				animal -> animal != dog && animal.isAlive() && Scent.isWorthFollowing(animal.distanceTo(owner)));
		return around.stream().sorted(Comparator.comparingDouble(owner::distanceToSqr))
				.filter(animal -> animal.isFood(shown) || leaves(animal, shown)).findFirst().orElse(null);
	}

	/** Reads what would drop, without dropping it. */
	private static boolean leaves(Animal animal, ItemStack shown) {
		ServerLevel level = (ServerLevel) animal.level();
		if (animal.getLootTable().isEmpty()) {
			return false;
		}
		LootTable table = level.getServer().reloadableRegistries().getLootTable(animal.getLootTable().get());
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, animal)
				.withParameter(LootContextParams.ORIGIN, animal.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic()).create(LootContextParamSets.ENTITY);
		for (int i = 0; i < TRIES; i++) {
			for (ItemStack drop : table.getRandomItems(params)) {
				if (drop.is(shown.getItem()) || drop.is(ItemTags.WOOL) && shown.is(ItemTags.WOOL)) {
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public boolean canUse() {
		ItemStack shown = dog.job();
		ServerPlayer owner = dog.owner();
		if (shown == null || owner == null) {
			return false;
		}
		quarry = find(dog, owner, shown);
		if (quarry == null) {
			owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.no_scent", dog.getDisplayName()));
			dog.finishJob(false);
		}
		return quarry != null;
	}

	@Override
	public boolean canContinueToUse() {
		return dog.job() != null && dog.owner() != null && quarry != null && quarry.isAlive() && ticks < LONGEST
				&& pointed < POINTS_FOR && failures < GIVES_UP_AFTER;
	}

	@Override
	public void start() {
		ticks = 0;
		pointed = 0;
		failures = 0;
		waiting = false;
		dog.makeSound(dog.voice());
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		ticks++;
		ServerPlayer owner = dog.owner();
		if (owner == null || quarry == null) {
			return;
		}
		if (pointed > 0 || Scent.isFound(dog.distanceTo(quarry))) {
			point(quarry);
			return;
		}
		waiting = Scent.waits(waiting, dog.distanceTo(owner));
		if (waiting) {
			dog.act(Dog.Act.NONE);
			dog.getNavigation().stop();
			dog.getLookControl().setLookAt(owner, 30, 30);
			if (ticks % 80 == 0) {
				dog.makeSound(Dog.WHINE);
			}
			return;
		}
		dog.act(Dog.Act.SNIFF);
		if (ticks % 10 == 1) {
			failures = dog.getNavigation().moveTo(quarry, 1.1) ? 0 : failures + 1;
		}
		if (ticks % 12 == 0) {
			((ServerLevel) dog.level()).sendParticles(ParticleTypes.WHITE_ASH, dog.getX(), dog.getY() + 0.2, dog.getZ(), 3, 0.2, 0.05, 0.2, 0);
		}
	}

	private void point(Animal at) {
		dog.getNavigation().stop();
		dog.getLookControl().setLookAt(at, 30, 30);
		dog.setYRot(net.minecraft.util.Mth.rotateIfNecessary(dog.yHeadRot, dog.getYRot(), 20));
		dog.act(Dog.Act.POINT);
		if (pointed++ == 10) {
			dog.makeSound(dog.voice());
		}
	}

	@Override
	public void stop() {
		dog.getNavigation().stop();
		dog.finishJob(pointed > 0);
		quarry = null;
	}
}
