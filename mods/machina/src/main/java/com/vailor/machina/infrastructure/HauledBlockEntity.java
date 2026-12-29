package com.vailor.machina.infrastructure;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One block on its way up or down by one. This is the only place the block exists meanwhile, and it
 * arrives by itself, so nothing is lost if the windlass goes away or the world is saved half way.
 */
public final class HauledBlockEntity extends BlockEntity {
	/** How far under or over the surface feet may be and still count as standing on it. */
	private static final double REACH = 0.05;
	/** Lets the windlass set everything down at once and go on without a stop. */
	private static final int GRACE = 2;

	private BlockState carried = Blocks.AIR.defaultBlockState();
	private boolean up;
	/** Nothing may slip into the closing gap: the whole way is solid from the start. */
	private boolean closed;
	private int age;
	private int ticks = 1;
	private boolean landed;

	public HauledBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.HAULED_ENTITY, pos, state);
	}

	void carry(BlockState block, boolean goingUp, boolean closeTheGap, int duration) {
		carried = block;
		up = goingUp;
		closed = closeTheGap;
		ticks = Math.max(1, duration);
		age = 0;
		setChanged();
	}

	public BlockState carried() {
		return carried;
	}

	boolean arrived() {
		return age >= ticks;
	}

	/** How far it still is from this place, in blocks upwards. */
	public double offset(float partialTicks) {
		return offsetAt(age - 1 + partialTicks);
	}

	private double offsetAt(double time) {
		double left = 1 - Math.clamp(time / ticks, 0, 1);
		return up ? -left : left;
	}

	void tick(Level level) {
		if (age >= ticks) {
			if (!level.isClientSide() && ++age > ticks + GRACE) {
				land();
			}
			return;
		}
		double before = offsetAt(age);
		age++;
		carryRiders(level, offsetAt(age), Math.abs(offsetAt(age) - before));
		if (!level.isClientSide()) {
			level.blockEntityChanged(getBlockPos());
		}
	}

	/** Sets everyone who stands on it on its new surface. Doing so twice, from two blocks, changes nothing. */
	private void carryRiders(Level level, double offset, double moved) {
		for (AABB part : carried.getCollisionShape(level, getBlockPos()).toAabbs()) {
			AABB box = part.move(getBlockPos()).move(0, offset, 0);
			double low = up ? box.maxY - moved - REACH : box.maxY;
			double high = up ? box.maxY : box.maxY + moved + REACH;
			AABB feet = new AABB(box.minX, low, box.minZ, box.maxX, high, box.maxZ);
			for (Entity entity : level.getEntities((Entity) null, feet, HauledBlockEntity::rides)) {
				double by = box.maxY - entity.getY();
				if (entity.getY() < low || entity.getY() > high || !up && entity.getDeltaMovement().y > 0) {
					continue;
				}
				entity.move(MoverType.PISTON, new Vec3(0, by, 0));
				entity.resetFallDistance();
			}
		}
	}

	private static boolean rides(Entity entity) {
		return !entity.isPassenger() && !entity.noPhysics && !entity.isSpectator()
				&& entity.getPistonPushReaction() != PushReaction.IGNORE_ENTITY;
	}

	VoxelShape collision(BlockGetter level) {
		VoxelShape there = carried.getCollisionShape(level, getBlockPos());
		VoxelShape here = there.move(0, offsetAt(age), 0);
		return closed ? Shapes.or(here, there, Shapes.block()) : here;
	}

	/** Puts the block down where it was going. */
	void land() {
		if (landed || level == null) {
			return;
		}
		landed = true;
		BlockPos pos = getBlockPos();
		BlockState fitted = Block.updateFromNeighbourShapes(carried, level, pos);
		if (fitted.isAir()) {
			level.setBlock(pos, carried, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			Block.updateOrDestroy(carried, fitted, level, pos, Block.UPDATE_ALL);
			return;
		}
		level.setBlock(pos, fitted, Block.UPDATE_ALL | Block.UPDATE_MOVE_BY_PISTON);
		level.neighborChanged(pos, fitted.getBlock(), null);
	}

	/** Something else took its place on the way. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (!landed && level != null) {
			landed = true;
			Block.dropResources(carried, level, pos);
		}
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("carried", BlockState.CODEC, carried);
		output.putBoolean("up", up);
		output.putBoolean("closed", closed);
		output.putInt("age", age);
		output.putInt("ticks", ticks);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		carried = input.read("carried", BlockState.CODEC).orElse(Blocks.AIR.defaultBlockState());
		up = input.getBooleanOr("up", false);
		closed = input.getBooleanOr("closed", false);
		age = input.getIntOr("age", 0);
		ticks = Math.max(1, input.getIntOr("ticks", 1));
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}
}
