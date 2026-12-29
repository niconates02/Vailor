package com.vailor.machina.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.machina.domain.drive.Part;
import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.lift.Haul;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Fallable;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

/**
 * Winds a rope that hangs straight down. It takes hold of the block under it and of what somebody has
 * tied to that, or if nothing is tied, of every block of the same kind joined to it, and remembers them, so a lift does not take the floor along that it
 * lands beside. It moves them a whole block at a time and holds them when the shaft stops.
 */
public final class WindlassBlockEntity extends TurningBlockEntity {
	private static final int TICKS_BETWEEN_TRIES = 10;
	/** Time for the drivetrain to feel a new load before anything moves. */
	private static final int TICKS_TO_TAKE_UP = 2;
	private static final double NOISE_REACH = 20;

	/** Why nothing moves, for the player who asks. */
	private enum Rope { EMPTY, TOO_MUCH, UNLIFTABLE, HOLDS, BLOCKED }

	/** Where each block is or is going, and what it is. */
	private SequencedMap<Spot, Block> load = new TreeMap<>();
	/** Whether somebody tied it together, or it is only of one kind. */
	private boolean tied;
	private Rope rope = Rope.EMPTY;
	private boolean hauling;
	private int wait;

	public WindlassBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.WINDLASS_ENTITY, pos, state);
	}

	@Override
	public Part part() {
		return hauling ? super.part().loaded(Haul.weight(load.size())) : super.part();
	}

	@Override
	public void rest() {
		hauling = false;
	}

	/** Whether a rope hangs from the drum to a load. Clients know this too. */
	public boolean holds() {
		return rope == Rope.HOLDS || rope == Rope.BLOCKED;
	}

	private boolean windsUp() {
		return turning().speed() > 0 != getBlockState().getValue(WindlassBlock.POWERED);
	}

	void serverTick(ServerLevel level) {
		if (holds() && !settle(level)) {
			return;
		}
		if (turning().speed() == 0) {
			return;
		}
		if (wait > 0) {
			wait--;
			return;
		}
		if (holds() && !isAsTied(level)) {
			letGo();
		}
		if (!holds()) {
			grab(level);
		}
		if (holds()) {
			haul(level, windsUp());
		} else {
			wait = TICKS_BETWEEN_TRIES;
		}
	}

	/** Sets down what has arrived. Returns whether the load is all there, whole and at rest. */
	private boolean settle(ServerLevel level) {
		Map<Spot, HauledBlockEntity> moving = new HashMap<>();
		for (Spot spot : load.keySet()) {
			BlockPos pos = at(spot);
			if (!level.isLoaded(pos)) {
				return false;
			}
			if (level.getBlockEntity(pos) instanceof HauledBlockEntity hauled) {
				if (!hauled.arrived()) {
					return false;
				}
				moving.put(spot, hauled);
			}
		}
		moving.values().forEach(HauledBlockEntity::land);
		for (Map.Entry<Spot, Block> held : load.entrySet()) {
			if (!level.getBlockState(at(held.getKey())).is(held.getValue())) {
				letGo();
				return false;
			}
		}
		return true;
	}

	private void grab(ServerLevel level) {
		Spot here = Sides.of(getBlockPos());
		for (int down = 1; down <= Haul.ROPE; down++) {
			Spot spot = new Spot(here.x(), here.y() - down, here.z());
			if (!level.isLoaded(at(spot))) {
				return;
			}
			BlockState state = level.getBlockState(at(spot));
			if (state.isAir()) {
				continue;
			}
			if (state.is(MachinaContent.HAULED)) {
				return;
			}
			hang(hold(level, spot, state));
			return;
		}
		hang(Rope.EMPTY);
	}

	/** What is tied to the hook goes with it, and nothing else. If nothing is, everything of its kind that is not tied does. */
	private Rope hold(ServerLevel level, Spot hook, BlockState state) {
		if (!canLift(level, at(hook), state)) {
			return Rope.UNLIFTABLE;
		}
		Ropes ropes = Ropes.in(level);
		SequencedMap<Spot, Block> bundle = ropes.at(level, hook);
		boolean byHand = !bundle.isEmpty();
		if (!byHand) {
			Block block = state.getBlock();
			Optional<Set<Spot>> joined = Haul.grab(hook, s -> level.isLoaded(at(s)) && level.getBlockState(at(s)).is(block) && !ropes.isTied(level, s));
			if (joined.isEmpty()) {
				return Rope.TOO_MUCH;
			}
			joined.get().forEach(s -> bundle.put(s, block));
		}
		if (!canLiftAll(level, bundle.keySet())) {
			return Rope.UNLIFTABLE;
		}
		load = bundle;
		tied = byHand;
		setChanged();
		return Rope.HOLDS;
	}

	private static boolean canLiftAll(ServerLevel level, Set<Spot> spots) {
		return spots.stream().map(WindlassBlockEntity::at).allMatch(pos -> level.isLoaded(pos) && canLift(level, pos, level.getBlockState(pos)));
	}

	/** Whether somebody has tied or untied something of the load since the rope took hold. */
	private boolean isAsTied(ServerLevel level) {
		Ropes ropes = Ropes.in(level);
		return tied ? ropes.at(level, load.firstEntry().getKey()).keySet().equals(load.keySet()) : load.keySet().stream().noneMatch(s -> ropes.isTied(level, s));
	}

	/** Plain blocks only: nothing that holds things, falls, is fixed in place or needs another to hang on. */
	static boolean canLift(ServerLevel level, BlockPos pos, BlockState state) {
		PushReaction reaction = state.getPistonPushReaction();
		return !state.isAir() && !state.hasBlockEntity() && !(state.getBlock() instanceof Fallable) && state.getFluidState().isEmpty()
				&& state.getDestroySpeed(level, pos) >= 0
				&& (reaction == PushReaction.PUSH_PULL || reaction == PushReaction.PUSH);
	}

	private void haul(ServerLevel level, boolean up) {
		Optional<Haul.Step> step = Haul.step(load.keySet(), up, spot -> isFree(level, spot));
		if (step.isEmpty() || !up && !ropeReaches(step.get().into()) || !hasRoomForAll(level, step.get(), up)) {
			hang(Rope.BLOCKED);
			setHauling(false);
			wait = TICKS_BETWEEN_TRIES;
			return;
		}
		// The states may only change by moving. Water that has run in since stays where it is.
		if (!canLiftAll(level, load.keySet())) {
			letGo();
			return;
		}
		hang(Rope.HOLDS);
		if (!hauling) {
			setHauling(true);
			wait = TICKS_TO_TAKE_UP;
			return;
		}
		move(level, step.get(), up);
	}

	private static boolean isFree(ServerLevel level, Spot spot) {
		BlockPos pos = at(spot);
		return !level.isOutsideBuildHeight(pos.getY()) && level.isLoaded(pos) && level.getBlockState(pos).isAir();
	}

	private boolean ropeReaches(Set<Spot> into) {
		Spot here = Sides.of(getBlockPos());
		return into.stream().anyMatch(s -> s.x() == here.x() && s.z() == here.z() && here.y() - s.y() <= Haul.ROPE);
	}

	/** Nobody may be pressed between the load and anything else, whichever way it goes. */
	private boolean hasRoomForAll(ServerLevel level, Haul.Step step, boolean up) {
		for (Spot spot : step.entering()) {
			// Fences reach half a block above themselves.
			AABB box = new AABB(at(spot)).expandTowards(0, up ? 0.5 : 0, 0).deflate(0.01);
			for (Entity entity : level.getEntities((Entity) null, box, WindlassBlockEntity::matters)) {
				if (up ? !fits(level, entity.getBoundingBox().move(0, 1, 0).deflate(0.01)) : !ridesLoad(entity)) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean matters(Entity entity) {
		return !entity.noPhysics && !entity.isSpectator() && entity.getPistonPushReaction() != PushReaction.IGNORE_ENTITY
				&& !(entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof Projectile);
	}

	private boolean fits(ServerLevel level, AABB box) {
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY - 1, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (!load.containsKey(Sides.of(pos)) && level.getBlockState(pos).getCollisionShape(level, pos).toAabbs().stream()
					.anyMatch(part -> part.move(pos).intersects(box))) {
				return false;
			}
		}
		return true;
	}

	/** Whether it stands on the load, or on what does, and so goes down with it. */
	private boolean ridesLoad(Entity entity) {
		AABB feet = entity.getRootVehicle().getBoundingBox();
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(feet.minX, feet.minY - 0.6, feet.minZ), BlockPos.containing(feet.maxX, feet.minY - 0.01, feet.maxZ))) {
			if (load.containsKey(Sides.of(pos))) {
				return true;
			}
		}
		return false;
	}

	private void move(ServerLevel level, Haul.Step step, boolean up) {
		int ticks = Haul.ticksPerBlock(turning().speed());
		Map<Spot, BlockState> states = new HashMap<>();
		Map<Spot, Boolean> closed = new HashMap<>();
		for (Spot into : step.into()) {
			states.put(into, level.getBlockState(at(into).below(up ? 1 : -1)));
			boolean entering = step.entering().contains(into);
			BlockPos above = at(into).above();
			closed.put(into, entering && (up
					? !level.getBlockState(above).getCollisionShape(level, above).isEmpty()
					: level.getEntities((Entity) null, new AABB(at(into)), WindlassBlockEntity::matters).isEmpty()));
		}
		int quietly = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS;
		BlockState hauled = MachinaContent.HAULED.defaultBlockState();
		BlockState air = Blocks.AIR.defaultBlockState();
		for (Spot into : step.into()) {
			level.setBlock(at(into), hauled, quietly);
			if (level.getBlockEntity(at(into)) instanceof HauledBlockEntity entity) {
				entity.carry(states.get(into), up, closed.get(into), ticks);
			}
		}
		step.left().forEach(spot -> level.setBlock(at(spot), air, quietly));
		Ropes ropes = Ropes.in(level);
		ropes.forget(step.entering());
		if (tied) {
			ropes.move(load.firstEntry().getKey(), up);
		}
		SequencedMap<Spot, Block> moved = new TreeMap<>();
		states.forEach((spot, state) -> moved.put(spot, state.getBlock()));
		load = moved;
		setChanged();
		// Only now may the neighbours look: a torch on the gate falls off, a fence beside it lets go.
		for (Spot into : step.into()) {
			hauled.updateNeighbourShapes(level, at(into), Block.UPDATE_ALL);
			level.updateNeighborsAt(at(into), MachinaContent.HAULED, null);
		}
		for (Spot left : step.left()) {
			air.updateNeighbourShapes(level, at(left), Block.UPDATE_ALL);
			level.updateNeighborsAt(at(left), MachinaContent.HAULED, null);
		}
		if (up) {
			Milestones.LIFTED_GATE.reach(level, getBlockPos());
		}
		CoreMod.bus().publish(new NoiseMade(Positions.of(level, getBlockPos()), NOISE_REACH));
	}

	private void setHauling(boolean now) {
		if (hauling != now) {
			hauling = now;
			Drives.changed(this);
		}
	}

	/** Forgets the load, which stays where it is. The next turn of the drum looks for one again. */
	void letGo() {
		load = new TreeMap<>();
		tied = false;
		hang(Rope.EMPTY);
		setHauling(false);
	}

	private void hang(Rope now) {
		boolean held = holds();
		if (rope != now) {
			rope = now;
			setChanged();
			if (holds() != held) {
				turning().tellClients();
			}
		}
	}

	static BlockPos at(Spot spot) {
		return new BlockPos(spot.x(), spot.y(), spot.z());
	}

	@Override
	public Component report() {
		Component more = switch (rope) {
			case EMPTY -> Component.translatable("windlass.vailor_machina.empty");
			case TOO_MUCH -> Component.translatable("windlass.vailor_machina.too_much", Haul.MOST);
			case UNLIFTABLE -> Component.translatable("windlass.vailor_machina.unliftable");
			case HOLDS -> Component.translatable("windlass.vailor_machina.holds", load.size());
			case BLOCKED -> Component.translatable("windlass.vailor_machina.blocked", load.size());
		};
		return Component.empty().append(super.report()).append(" ").append(more);
	}

	/** Places are saved from the windlass, so a building moved with its chunks still works. */
	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		if (!load.isEmpty()) {
			output.store("load", BlockPos.CODEC.listOf(), load.keySet().stream().map(s -> at(s).subtract(getBlockPos())).toList());
			output.store("load_kinds", BuiltInRegistries.BLOCK.byNameCodec().listOf(), List.copyOf(load.values()));
			output.putBoolean("load_tied", tied);
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		if (input.getBooleanOr("rope_out", false)) {
			rope = Rope.HOLDS;
			return;
		}
		List<BlockPos> places = input.read("load", BlockPos.CODEC.listOf()).orElse(List.of());
		// Before ropes could tie, a load was of one kind and saved it once.
		List<Block> kinds = input.read("load_kinds", BuiltInRegistries.BLOCK.byNameCodec().listOf())
				.or(() -> input.read("load_kind", BuiltInRegistries.BLOCK.byNameCodec()).map(kind -> Collections.nCopies(places.size(), kind)))
				.orElse(List.of());
		load = new TreeMap<>();
		for (int i = 0; i < places.size() && kinds.size() == places.size(); i++) {
			load.put(Sides.of(places.get(i).offset(getBlockPos())), kinds.get(i));
		}
		tied = input.getBooleanOr("load_tied", false);
		rope = load.isEmpty() ? Rope.EMPTY : Rope.HOLDS;
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		CompoundTag tag = super.getUpdateTag(registries);
		tag.putBoolean("rope_out", holds());
		return tag;
	}
}
