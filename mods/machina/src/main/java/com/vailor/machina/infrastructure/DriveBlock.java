package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.DriveState;
import com.vailor.machina.domain.drive.Motion;
import com.vailor.machina.domain.drive.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A block that turns and has no screen. An empty hand asks it how it is doing. What turns is drawn
 * by the client from the block's {@link Turning}; the block model is only what stands still.
 */
public abstract class DriveBlock extends BaseEntityBlock {
	private final BlockEntityType.BlockEntitySupplier<? extends TurningBlockEntity> factory;

	protected DriveBlock(BlockBehaviour.Properties properties,
			BlockEntityType.BlockEntitySupplier<? extends TurningBlockEntity> factory) {
		super(properties);
		this.factory = factory;
	}

	/** What a block in this state is to the drivetrain, before anything drives or loads it. */
	public abstract Part partOf(BlockState state);

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return factory.create(pos, state);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof TurningBlockEntity part) {
			player.sendOverlayMessage(part.report());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		showTrouble(level, pos, random);
	}

	/** Smoke and cracking where a train is jammed, and a groan now and then from one that is overloaded. */
	static void showTrouble(Level level, BlockPos pos, RandomSource random) {
		if (!(level.getBlockEntity(pos) instanceof DrivePart part)) {
			return;
		}
		Motion motion = part.turning().motion();
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		if (motion.fault()) {
			for (int i = 0; i < 4; i++) {
				level.addParticle(ParticleTypes.LARGE_SMOKE, x + random.nextDouble() - 0.5, y + random.nextDouble() * 0.6,
						z + random.nextDouble() - 0.5, 0, 0.03, 0);
			}
			level.addParticle(ParticleTypes.CRIT, x, y + 0.4, z, random.nextDouble() - 0.5, 0.3, random.nextDouble() - 0.5);
			level.playLocalSound(x, y, z, SoundEvents.WOODEN_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.7F, 0.5F, false);
		} else if (motion.state() == DriveState.STALLED && random.nextInt(8) == 0) {
			level.playLocalSound(x, y, z, SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.3F, 0.5F, false);
		}
	}
}
