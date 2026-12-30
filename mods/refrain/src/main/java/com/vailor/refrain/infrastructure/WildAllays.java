package com.vailor.refrain.infrastructure;

import com.vailor.refrain.domain.Color;
import com.vailor.refrain.domain.Haunt;
import com.vailor.refrain.domain.Rarity;
import com.vailor.refrain.domain.Stay;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.gamerules.GameRules;

/** Brings wild allays near players, keeps them about the place where they appeared, and lets them go. */
public final class WildAllays {
	private static final RandomGenerator DICE = RandomGenerator.of("L64X128MixRandom");
	private static final int A_SECOND = 20;

	private WildAllays() {
	}

	public static void register() {
		Wild.register();
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.tickRateManager().runsNormally()) {
				tick(level);
			}
		});
		// Whoever offers it something may take it back within the same second: from then on it is known to somebody.
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!level.isClientSide() && entity instanceof Allay allay && !player.isSpectator() && !player.getItemInHand(hand).isEmpty()) {
				allay.removeAttached(Wild.WILD);
			}
			return InteractionResult.PASS;
		});
	}

	public static void tick(ServerLevel level) {
		long now = level.getGameTime();
		if (now % Rarity.THROWN_EVERY == 0) {
			throwFor(level, DICE);
		}
		for (Allay allay : Loaded.in(level)) {
			if ((now + allay.getId()) % A_SECOND == 0 && allay.isAlive() && allay.hasAttached(Wild.WILD)) {
				lookAfter(level, allay);
			}
		}
	}

	/** One throw for each player in a haunt, but only one for all who are together, and none where no creature may come. @return who came */
	public static List<Allay> throwFor(ServerLevel level, RandomGenerator dice) {
		if (level.players().isEmpty() || !level.getGameRules().get(GameRules.SPAWN_MOBS)) {
			return List.of();
		}
		List<ServerPlayer> thrown = new ArrayList<>();
		List<Allay> came = new ArrayList<>();
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator() || !player.isAlive() || thrown.stream().anyMatch(other -> other.closerThan(player, Rarity.CROWD))) {
				continue;
			}
			Haunt haunt = Land.around(level, player);
			if (haunt != null) {
				thrown.add(player);
				haunt.thrown(dice).ifPresent(color -> came.addAll(bring(level, player.blockPosition(), haunt, color, dice)));
			}
		}
		return came;
	}

	/** @return who came. Nobody, if there was no place out of sight or there are enough of them: that is not made up for. */
	public static List<Allay> bring(ServerLevel level, BlockPos around, Haunt haunt, Color color, RandomGenerator dice) {
		BlockPos pos = Land.search(level, around, haunt, dice);
		int party = pos == null ? 0 : Haunt.party(mostNearAnybody(level, pos), dice);
		List<Allay> came = new ArrayList<>();
		for (int i = 0; i < party; i++) {
			BlockPos at = i == 0 || !Land.isFree(level, pos.above(2)) ? pos : pos.above(2);
			Allay allay = EntityTypes.ALLAY.create(level, EntitySpawnReason.NATURAL);
			if (allay == null) {
				break;
			}
			allay.snapTo(at.getX() + .5, at.getY() + .2, at.getZ() + .5, dice.nextFloat(360), 0);
			allay.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.NATURAL, null);
			Colors.paint(allay, color);
			allay.setAttached(Wild.WILD, new Wild(GlobalPos.of(level.dimension(), pos), level.getGameTime()));
			// The game counts only who may vanish by its own rules, and would let fewer other animals live. An allay never does so anyway.
			allay.setPersistenceRequired();
			if (level.addFreshEntity(allay)) {
				came.add(allay);
			}
		}
		return came;
	}

	/** The most wild ones that any player has around who would have one more there. */
	private static int mostNearAnybody(ServerLevel level, BlockPos pos) {
		int most = 0;
		for (ServerPlayer player : level.players()) {
			if (player.blockPosition().closerThan(pos, Rarity.CROWD)) {
				int near = 0;
				for (Allay allay : Loaded.in(level)) {
					near += allay.isAlive() && allay.hasAttached(Wild.WILD) && allay.closerThan(player, Rarity.CROWD) ? 1 : 0;
				}
				most = Math.max(most, near);
			}
		}
		return most;
	}

	/** Once a second for each wild one. */
	private static void lookAfter(ServerLevel level, Allay allay) {
		Wild wild = allay.getAttachedOrThrow(Wild.WILD);
		long now = level.getGameTime();
		if (isOneTooMany(level, allay) && Land.hasRoom(level, allay.blockPosition()) && !isSomebodys(allay, wild)) {
			allay.discard();
			return;
		}
		boolean near = level.players().stream().anyMatch(player -> !player.isSpectator() && player.closerThan(allay, Rarity.COMPANY_NEAR));
		switch (Stay.of(isSomebodys(allay, wild), near, wild.seen(), now)) {
			case BELONGS -> allay.removeAttached(Wild.WILD);
			case SEEN -> {
				allay.setAttached(Wild.WILD, wild.seenAt(now));
				stayAbout(allay, wild.home().pos());
			}
			case WAITS -> stayAbout(allay, wild.home().pos());
			case LEAVES -> {
				// A cage of somebody's making is the last sign of whose it is, and the only one that takes a while to find.
				if (Land.hasRoom(level, allay.blockPosition())) {
					allay.discard();
				} else {
					allay.removeAttached(Wild.WILD);
				}
			}
		}
	}

	/** Whether a player comes near who has enough of them nearer by, and nobody could see this one go. */
	private static boolean isOneTooMany(ServerLevel level, Allay allay) {
		boolean isTooMany = false;
		for (ServerPlayer player : level.players()) {
			if (player.isSpectator()) {
				continue;
			}
			double far = player.distanceTo(allay);
			if (far < Rarity.UNSEEN) {
				return false;
			}
			isTooMany |= far < Rarity.CROWD && Loaded.in(level).stream().filter(other -> other != allay && other.isAlive() && other.hasAttached(Wild.WILD) && other.distanceTo(player) < far).count() >= Rarity.MOST;
		}
		return isTooMany;
	}

	/** By any sign at all: better one too many that stays than one that somebody misses. */
	private static boolean isSomebodys(Allay allay, Wild wild) {
		if (allay.hasCustomName() || allay.isLeashed() || allay.isPassenger() || allay.isVehicle() || allay.getTeam() != null || !allay.entityTags().isEmpty()
				|| !allay.getInventory().isEmpty() || allay.getBrain().hasMemoryValue(MemoryModuleType.LIKED_PLAYER)
				|| allay.getBrain().hasMemoryValue(MemoryModuleType.LIKED_NOTEBLOCK_POSITION)
				|| !wild.home().isCloseEnough(allay.level().dimension(), allay.blockPosition(), Rarity.TAKEN)) {
			return true;
		}
		for (EquipmentSlot slot : EquipmentSlot.VALUES) {
			if (!allay.getItemBySlot(slot).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	/** Its own mind lets it drift anywhere. The game's home of a creature would do, but is saved, and would hold it there without this mod. */
	private static void stayAbout(Allay allay, BlockPos home) {
		if (!Watchers.isWatching(allay) && !allay.blockPosition().closerThan(home, Rarity.ROAMS) && !allay.isPanicking()) {
			var going = allay.getBrain().getMemory(MemoryModuleType.WALK_TARGET);
			if (going.isEmpty() || !going.get().getTarget().currentBlockPosition().closerThan(home, Rarity.ROAMS)) {
				allay.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(home, 1, 4));
			}
		}
	}
}
