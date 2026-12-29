package com.vailor.kingdom.infrastructure.person;

import java.util.Set;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The town's arrows in flight. Each one shot is one less in the town, and each one found again is one more. */
final class Arrows {
	private static final float POWER = 1.6F;
	/** How far a beginner's arrows stray, in the game's own measure. */
	private static final double WIDEST_SPREAD = 4;
	/** From one corner of a tower to clear of the opposite wall. They step to the near side before they shoot, but have to see the danger first. */
	private static final double LEANS_OUT = 5;

	private Arrows() {
	}

	/** Where they would shoot from: where they stand, or, up on a tower, leaning out over the wall. Null if they cannot see the target from either. */
	static @Nullable Vec3 stance(Settler who, LivingEntity target, boolean aloft) {
		Vec3 eye = who.getEyePosition();
		if (who.getSensing().hasLineOfSight(target)) {
			return eye;
		}
		Vec3 out = target.position().subtract(eye).multiply(1, 0, 1);
		if (!aloft || target.getY() > who.getY() || out.lengthSqr() < 0.01) {
			return null;
		}
		for (double far = 0.8; far <= LEANS_OUT; far += 0.3) {
			Vec3 over = eye.add(out.normalize().scale(far));
			if (!isOpen(who, eye, over)) {
				return null;
			}
			if (isOpen(who, over, target.getEyePosition())) {
				return over;
			}
		}
		return null;
	}

	private static boolean isOpen(Settler who, Vec3 from, Vec3 to) {
		return who.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who)).getType() == HitResult.Type.MISS;
	}

	/** Whether nobody they must not hit is near the line to the target. */
	static boolean isClear(Settler who, Vec3 from, LivingEntity target) {
		Vec3 to = target.getEyePosition(), beyond = to.add(to.subtract(from).normalize().scale(4));
		AABB between = new AABB(from, beyond).inflate(1);
		for (Entity other : who.level().getEntities(who, between, other -> other instanceof LivingEntity && other != target && Peace.isSpared(other))) {
			AABB around = other.getBoundingBox().inflate(0.7);
			// A line that begins inside a box does not count as going in, so whoever stands right before them is looked for too.
			boolean before = around.contains(from) && other.position().subtract(from).multiply(1, 0, 1).dot(to.subtract(from)) > 0;
			if (before || around.clip(from, beyond).isPresent()) {
				return false;
			}
		}
		return true;
	}

	/** Looses one arrow. A practised hand spreads less. */
	static void shoot(Settler who, Town town, Vec3 from, LivingEntity target, double skill) {
		ItemStack arrow = who.gear().quiver().split(1);
		ItemStack bow = who.weapon();
		var level = (ServerLevel) who.level();
		AbstractArrow shot = ProjectileUtil.getMobArrow(who, arrow, 1, bow);
		shot.pickup = AbstractArrow.Pickup.ALLOWED;
		shot.setPos(from.x, from.y - 0.1, from.z);
		double dx = target.getX() - from.x, dz = target.getZ() - from.z;
		double dy = target.getY(0.3333333333333333) - shot.getY();
		Projectile.spawnProjectileUsingShoot(shot, level, arrow, dx, dy + Math.hypot(dx, dz) * shot.getTrajectoryCorrectionFactor(), dz, POWER,
				(float) (WIDEST_SPREAD - 3 * skill));
		who.playSound(SoundEvents.ARROW_SHOOT, 1, 1 / (who.getRandom().nextFloat() * 0.4F + 0.8F));
		town.realm().ledger().used(Named.id(arrow.getItem()), 1, town.now());
		who.wearWeapon(level, 1);
	}

	/** An arrow of the town that lies about, and that anyone could pick up. */
	static Optional<AbstractArrow> lyingNear(Settler who, Town town, double within, Set<AbstractArrow> leaving) {
		return who.level().getEntitiesOfClass(AbstractArrow.class, who.getBoundingBox().inflate(within, 12, within), arrow -> arrow.isAlive() && !leaving.contains(arrow)
				&& arrow.pickup == AbstractArrow.Pickup.ALLOWED && arrow.getDeltaMovement().lengthSqr() < 1.0E-3 && arrow.tickCount > 20
				&& arrow.getOwner() instanceof Settler shooter && shooter.town().filter(theirs -> theirs == town).isPresent()
				&& town.realm().contains(Spots.dimension(who.level()), spot(arrow))).stream().min(Comparator.comparingDouble(who::distanceToSqr));
	}

	private static Spot spot(Entity entity) {
		return Spots.of(entity.blockPosition());
	}

	/** @return false if there was no room for it */
	static boolean pickUp(Settler who, Town town, AbstractArrow arrow) {
		ItemStack stack = arrow.getPickupItemStackOrigin().copyWithCount(1);
		if (!who.gear().addArrow(stack)) {
			return false;
		}
		town.realm().ledger().made(Named.id(stack.getItem()), 1, town.now());
		who.take(arrow, 1);
		arrow.discard();
		return true;
	}

	/** Fills a quiver from a chest. @return whether anything was taken */
	static boolean fill(Settler who, Container chest) {
		boolean any = false;
		for (int i = 0; i < chest.getContainerSize(); i++) {
			ItemStack stack = chest.getItem(i);
			while (!stack.isEmpty() && who.gear().addArrow(stack.copyWithCount(1))) {
				stack.shrink(1);
				any = true;
			}
		}
		if (any) {
			chest.setChanged();
		}
		return any;
	}
}
