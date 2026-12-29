package com.vailor.dread.infrastructure;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.gameevent.EntityPositionSource;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.level.gameevent.PositionSource;
import net.minecraft.world.phys.Vec3;

/** Tells a {@link Latchwight} who opened the door it waits at. Villagers and golems invite nobody in. */
final class DoorWatch implements GameEventListener {
	private static final int RADIUS = 16;
	/** A lever, a button or a plate opens a door in nobody's name, but there is a person beside it. */
	private static final double WORKED_FROM = 6;

	private final Latchwight owner;
	private final PositionSource position;

	DoorWatch(Latchwight owner) {
		this.owner = owner;
		this.position = new EntityPositionSource(owner, 1);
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
		if (!event.is(GameEvent.BLOCK_OPEN) || !owner.waitsAt(where)) {
			return false;
		}
		Entity opener = context.sourceEntity();
		if (opener == null) {
			opener = level.getNearestPlayer(where.x, where.y, where.z, WORKED_FROM, owner::canBeLetInBy);
		}
		if (opener instanceof ServerPlayer player && owner.canBeLetInBy(player)) {
			owner.openedBy(player);
			return true;
		}
		return false;
	}
}
