package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Noise;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.GameEventTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Hears the game's events for an {@link Undermire} and passes on only where each was and how loud.
 * What it can hear is what people do; a swamp full of frogs and zombies would never let it rest.
 */
final class Ears implements GameEventListener {
	/** The game itself carries an event little further than 16 blocks, so more than this gains nothing. */
	private static final int RADIUS = 32;
	/** How far each carries, in blocks. Anything else the game counts as a vibration carries {@link #OTHER}. */
	private static final Map<Holder<GameEvent>, Double> REACH = Map.ofEntries(
			Map.entry(GameEvent.STEP, 9.0),
			Map.entry(GameEvent.SWIM, 10.0),
			Map.entry(GameEvent.HIT_GROUND, 12.0),
			Map.entry(GameEvent.SPLASH, 15.0),
			Map.entry(GameEvent.PROJECTILE_LAND, 15.0),
			Map.entry(GameEvent.BLOCK_PLACE, 12.0),
			Map.entry(GameEvent.BLOCK_DESTROY, 16.0),
			Map.entry(GameEvent.NOTE_BLOCK_PLAY, 24.0),
			Map.entry(GameEvent.INSTRUMENT_PLAY, 32.0),
			Map.entry(GameEvent.LIGHTNING_STRIKE, 32.0),
			Map.entry(GameEvent.EXPLODE, 32.0));
	private static final double OTHER = 8;

	private final Undermire owner;
	private final PositionSource position;

	Ears(Undermire owner) {
		this.owner = owner;
		this.position = new EntityPositionSource(owner, 0.4F);
	}

	@Override
	public PositionSource getListenerSource() {
		return position;
	}

	@Override
	public int getListenerRadius() {
		return RADIUS;
	}

	@Override
	public boolean handleGameEvent(ServerLevel level, Holder<GameEvent> event, GameEvent.Context context, Vec3 where) {
		Double reach = REACH.getOrDefault(event, event.is(GameEventTags.VIBRATIONS) ? OTHER : null);
		if (reach == null || !owner.isAlive() || isMuffled(event, context) || !isMadeByPeople(context.sourceEntity()) || isTaken(context.sourceEntity())
				|| CoreMod.sanctuaries().protects(Positions.of(level, where))) {
			return false;
		}
		boolean inWater = level.getFluidState(BlockPos.containing(where)).is(FluidTags.WATER);
		owner.hear(inWater ? Noise.inWater(Undermire.spot(where), reach) : new Noise(Undermire.spot(where), reach));
		return true;
	}

	/** The same things that muffle a sound for the game's own listeners. */
	private static boolean isMuffled(Holder<GameEvent> event, GameEvent.Context context) {
		Entity source = context.sourceEntity();
		if (source != null && (source.dampensVibrations()
				|| source.isSteppingCarefully() && event.is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING))) {
			return true;
		}
		return context.affectedState() != null && context.affectedState().is(BlockTags.DAMPENS_VIBRATIONS);
	}

	/** Somebody another horror is after makes no sound that this one minds. */
	private boolean isTaken(@Nullable Entity source) {
		return source instanceof ServerPlayer player && Haunts.isTaken(player, owner);
	}

	/** Things count, whoever set them off; creatures do not, unless a player threw or rides them. */
	private static boolean isMadeByPeople(@Nullable Entity source) {
		if (source instanceof Projectile projectile && projectile.getOwner() != null) {
			return isMadeByPeople(projectile.getOwner());
		}
		if (source != null && source.getControllingPassenger() != null) {
			return isMadeByPeople(source.getControllingPassenger());
		}
		if (source instanceof Player) {
			return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(source);
		}
		return !(source instanceof LivingEntity);
	}
}
