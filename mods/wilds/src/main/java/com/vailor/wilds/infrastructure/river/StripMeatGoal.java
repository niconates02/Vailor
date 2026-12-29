package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.river.Shoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Refusals;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import org.jspecify.annotations.Nullable;

/** Raw meat thrown into the water makes it boil, until only bones are left. Better the meat than you. */
final class StripMeatGoal extends Goal {
	private static final TagKey<Item> MEAT = AnimalType.itemTag("piranhas_strip");
	private static final int LOOKS_EVERY = 20;
	private static final double SMELLS = 16;
	private static final double RUSH = 0.2;
	private final Piranha piranha;
	private final Refusals refusals = new Refusals();
	private @Nullable ItemEntity meat;
	private int untilBite;

	StripMeatGoal(Piranha piranha) {
		this.piranha = piranha;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private static boolean isMeat(ItemEntity item) {
		return item.isAlive() && item.isInWater() && !item.hasPickUpDelay() && item.getItem().is(MEAT);
	}

	@Override
	public boolean canUse() {
		if (!piranha.isInWater() || piranha.getRandom().nextInt(reducedTickDelay(LOOKS_EVERY)) != 0
				|| !((ServerLevel) piranha.level()).getGameRules().get(GameRules.MOB_GRIEFING)) {
			return false;
		}
		meat = piranha.level().getEntitiesOfClass(ItemEntity.class, piranha.getBoundingBox().inflate(SMELLS),
						item -> isMeat(item) && !refusals.knows(piranha, item.blockPosition()))
				.stream().min(Comparator.comparingDouble(piranha::distanceToSqr)).orElse(null);
		return meat != null;
	}

	@Override
	public boolean canContinueToUse() {
		return meat != null && isMeat(meat) && piranha.isInWater();
	}

	@Override
	public void start() {
		untilBite = piranha.getRandom().nextInt(Shoal.BITES_EVERY);
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void tick() {
		if (meat == null) {
			return;
		}
		untilBite--;
		piranha.getLookControl().setLookAt(meat, 60, 60);
		StraightAhead.rush(piranha, meat.getBoundingBox().getCenter(), RUSH);
		if (untilBite <= 0 && piranha.getBoundingBox().inflate(0.4).intersects(meat.getBoundingBox())) {
			untilBite = Shoal.BITES_EVERY;
			bite((ServerLevel) piranha.level(), meat);
		}
	}

	private void bite(ServerLevel level, ItemEntity lump) {
		piranha.swingForAttack(InteractionHand.MAIN_HAND);
		piranha.playSound(Piranha.NIBBLE, 0.6F, 0.9F + piranha.getRandom().nextFloat() * 0.3F);
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, lump.getItem().getItem()), lump.getX(), lump.getY() + 0.2,
				lump.getZ(), 4, 0.1, 0.1, 0.1, 0.05);
		level.sendParticles(ParticleTypes.SPLASH, lump.getX(), lump.getY() + 0.5, lump.getZ(), 6, 0.3, 0.05, 0.3, 0.1);
		int bites = Piranha.bitesAt(lump);
		if (!Shoal.finishesPiece(bites)) {
			return;
		}
		if (!refusals.mayChange(piranha, lump.blockPosition())) {
			meat = null;
			return;
		}
		if (Shoal.leavesBone(bites)) {
			level.addFreshEntity(new ItemEntity(level, lump.getX(), lump.getY(), lump.getZ(), new ItemStack(Items.BONE)));
		}
		ItemStack rest = lump.getItem().copy();
		rest.shrink(1);
		if (rest.isEmpty()) {
			lump.discard();
		} else {
			lump.setItem(rest);
		}
	}

	@Override
	public void stop() {
		meat = null;
	}
}
