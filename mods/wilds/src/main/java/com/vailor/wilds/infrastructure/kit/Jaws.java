package com.vailor.wilds.infrastructure.kit;

import com.vailor.wilds.domain.animal.Grab;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Holds a victim and carries out the {@link Grab} rules. The victim is the holder's passenger, so
 * the game itself keeps the two together smoothly on every screen. Sneaking does not dismount it
 * (see {@code PlayerMixin}); it counts as struggling.
 */
public final class Jaws {
	/** When each recent victim may be grabbed again, by any animal. */
	private static final Map<LivingEntity, Long> MERCY = new WeakHashMap<>();
	private static final double[] LIFTS = {0, 0.5, 1, 1.5, -0.5, -1};

	private final WildAnimal holder;
	private final Grab.Rules rules;
	private @Nullable Grab grab;
	private @Nullable LivingEntity victim;

	Jaws(WildAnimal holder, Grab.Rules rules) {
		this.holder = holder;
		this.rules = rules;
	}

	public static void register() {
		// Before the player is saved, or the holder would be saved with them and leave the world.
		ServerPlayerEvents.LEAVE.register(player -> {
			if (holderOf(player) instanceof WildAnimal animal && animal.jaws() != null) {
				animal.jaws().letGo();
			}
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
				!source.is(DamageTypes.IN_WALL) || holderOf(entity) == null);
	}

	/** The animal that has this creature in its jaws. Known on both sides. */
	public static @Nullable WildAnimal holderOf(Entity entity) {
		return entity.getVehicle() instanceof WildAnimal animal && animal.isHolding() ? animal : null;
	}

	public boolean canSeize(LivingEntity target) {
		boolean player = target instanceof Player;
		return grab == null && holder.isAlive() && !holder.isBaby() && !holder.isVehicle() && !holder.isPassenger()
				&& holder.canAttack(target)
				&& Grab.canHold(new Grab.Victim(target.isAlive(),
						target.isInvulnerable() || player && (((Player) target).isCreative() || target.isSpectator()),
						target.isPassenger() || target.isVehicle(),
						MERCY.getOrDefault(target, 0L) > holder.level().getGameTime(),
						target.getBbWidth() * target.getBbHeight()), holder.getBbWidth() * holder.getBbHeight());
	}

	/** Takes hold if it can. Call it from the server after a bite. */
	public boolean seize(LivingEntity target) {
		if (!canSeize(target) || !target.startRiding(holder, true, false)) {
			return false;
		}
		grab = new Grab(rules, target instanceof Player, target.getMaxHealth(), pressesSneak(target));
		victim = target;
		holder.setGrip(true, false);
		holder.positionRider(target);
		return true;
	}

	void tick(ServerLevel level) {
		if (grab == null || victim == null) {
			// A saved holder can wake up with last night's victim still aboard.
			if (holder.isVehicle() && !holder.rideable()) {
				holder.setGrip(false, false);
				holder.ejectPassengers();
			}
			return;
		}
		if (victim.getVehicle() != holder || !victim.isAlive() || !holder.canAttack(victim) || untouchable(victim)) {
			letGo();
			return;
		}
		grab.sneak(pressesSneak(victim));
		if (grab.tick(holder.isInWater() || holder.squeezesOnLand()).isPresent()) {
			letGo();
			return;
		}
		boolean rolling = grab.phase() == Grab.Phase.ROLLING;
		holder.setGrip(true, rolling);
		if (grab.hurtsNow()) {
			wound(level, grab, victim);
		}
	}

	private void wound(ServerLevel level, Grab current, LivingEntity target) {
		float before = target.getHealth() + target.getAbsorptionAmount();
		double damage = Math.min(holder.getAttributeValue(Attributes.ATTACK_DAMAGE) / 2, current.harmLeft());
		target.hurtServer(level, level.damageSources().mobAttack(holder), (float) damage);
		current.harmed(before - target.getHealth() - target.getAbsorptionAmount());
	}

	/** Someone hit the holder. */
	void struck() {
		if (grab != null) {
			grab.blow();
		}
	}

	/** Opens the jaws, whatever happened. Safe to call at any time. */
	public void letGo() {
		LivingEntity released = victim;
		boolean held = grab != null;
		grab = null;
		victim = null;
		if (released != null && released.getVehicle() == holder) {
			released.stopRiding();
		}
		holder.setGrip(false, false);
		if (held && released != null) {
			MERCY.put(released, holder.level().getGameTime() + rules.mercy());
			if (released.isAlive() && holder.isAlive()) {
				holder.giveUp();
			}
		}
	}

	private static boolean untouchable(LivingEntity target) {
		return target instanceof Player player && (player.isCreative() || player.isSpectator());
	}

	private static boolean pressesSneak(LivingEntity target) {
		return target instanceof ServerPlayer player && player.getLastClientInput().shift();
	}

	/**
	 * Where the victim's feet go: at the snout if its head is clear of blocks there, otherwise closer
	 * in, and at worst with its head inside the holder's own body, which is never inside a wall.
	 */
	static Vec3 grip(WildAnimal holder, Entity victim) {
		Vec3 ahead = Vec3.directionFromRotation(0, holder.yBodyRot).scale(holder.getBbWidth() * 0.5 + 0.6);
		Vec3 feet = holder.position();
		double lowered = holder.getBbHeight() * 0.6 - victim.getEyeHeight();
		Vec3[] places = {feet.add(ahead), feet.add(ahead).add(0, lowered, 0), feet, feet.add(0, lowered, 0)};
		for (Vec3 place : places) {
			if (!headInBlock(holder.level(), victim, place)) {
				return place;
			}
		}
		return places[3];
	}

	private static boolean headInBlock(Level level, Entity victim, Vec3 feet) {
		double width = victim.getBbWidth();
		AABB head = AABB.ofSize(feet.add(0, victim.getEyeHeight(), 0), width, 0.1, width);
		for (BlockPos pos : BlockPos.betweenClosed(head)) {
			BlockState state = level.getBlockState(pos);
			if (state.isSuffocating(level, pos)) {
				return true;
			}
		}
		return false;
	}

	/** The nearest spot where the whole victim fits, trying the snout first. */
	static Vec3 wayOut(WildAnimal holder, LivingEntity victim) {
		Vec3 feet = holder.position();
		for (double distance : new double[] {holder.getBbWidth() * 0.5 + 0.6, 0, 2.5}) {
			for (int turn = 0; turn < 8; turn++) {
				Vec3 side = Vec3.directionFromRotation(0, holder.yBodyRot + turn * 45).scale(distance);
				for (double lift : LIFTS) {
					Vec3 place = feet.add(side).add(0, lift, 0);
					if (holder.level().noCollision(victim, victim.getLocalBoundsForPose(victim.getPose()).move(place))) {
						return place;
					}
				}
			}
		}
		return feet;
	}
}
