package com.vailor.encore.infrastructure.vulture;

import com.vailor.core.game.LandRights;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.animal.Appetite;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** Eats one piece of meat off the ground, wherever it came from, but never what a player lost by dying. */
final class CleanUpGoal extends Goal {
	private static final TagKey<Item> MEAT = TagKey.create(Registries.ITEM, EncoreMod.id("scavenged_meat"));
	private static final double SIGHT = 20;
	private static final int GIVES_UP_AFTER = 300;
	/** Ticks a meal lasts. */
	private static final int MEAL = 6000;
	private static final int ASKS_PER_LOOK = 3;
	private final Vulture vulture;
	private final LandRights rights = new LandRights();
	private @Nullable ItemEntity food;
	private int ticks;

	CleanUpGoal(Vulture vulture) {
		this.vulture = vulture;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private boolean mayTake(ItemEntity item) {
		return item.isAlive() && item.onGround() && !item.hasPickUpDelay() && item.getItem().is(MEAT) && !Troubles.isSomebodys(item)
				&& vulture.isWithinHome(item.blockPosition());
	}

	@Override
	public boolean canUse() {
		if (vulture.isBaby() || vulture.getRandom().nextInt(reducedTickDelay(20)) != 0 || !vulture.isHungry()
				|| !((ServerLevel) vulture.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		ServerLevel level = (ServerLevel) vulture.level();
		food = level.getEntitiesOfClass(ItemEntity.class, vulture.getBoundingBox().inflate(SIGHT),
						item -> mayTake(item) && !rights.wasRefused(level, item.blockPosition(), 0)).stream()
				.sorted(Comparator.comparingDouble(vulture::distanceToSqr)).limit(ASKS_PER_LOOK)
				.filter(item -> rights.allow(level, item.blockPosition(), vulture)).findFirst().orElse(null);
		return food != null;
	}

	@Override
	public boolean canContinueToUse() {
		return food != null && mayTake(food) && ticks < GIVES_UP_AFTER;
	}

	@Override
	public void start() {
		ticks = 0;
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (food == null) {
			// Goals run on for a tick after their work is done.
			return;
		}
		vulture.getLookControl().setLookAt(food, 30, 30);
		if (ticks++ % 10 == 0) {
			vulture.getNavigation().moveTo(food, 1);
		}
		if (vulture.getBoundingBox().inflate(0.7, 0.5, 0.7).intersects(food.getBoundingBox())) {
			if (!rights.allow((ServerLevel) vulture.level(), food.blockPosition(), vulture)) {
				food = null;
				return;
			}
			ItemStack rest = food.getItem().copy();
			ItemStack piece = rest.split(1);
			if (rest.isEmpty()) {
				food.discard();
			} else {
				food.setItem(rest);
			}
			food = null;
			eat((ServerLevel) vulture.level(), piece);
		}
	}

	private void eat(ServerLevel level, ItemStack piece) {
		vulture.setAppetite(new Appetite(level.getGameTime() + MEAL));
		vulture.heal(2);
		vulture.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT);
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(piece)),
				vulture.getX(), vulture.getY(0.6), vulture.getZ(), 10, 0.2, 0.1, 0.2, 0.04);
		vulture.playSound(SoundEvents.GENERIC_EAT.value(), 0.8F, 0.8F);
	}

	@Override
	public void stop() {
		food = null;
		vulture.getNavigation().stop();
	}
}
