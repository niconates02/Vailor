package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.wood.Cut;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bench with a frame of blades that goes up and down. Sneak and use it with an empty hand to change what it cuts. */
public final class SawmillBlock extends HandWorkedBlock {
	public static final EnumProperty<Setting> SETTING = EnumProperty.create("cut", Setting.class);
	private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateHorizontal(Shapes.or(
			Block.box(0, 0, 0, 16, 10, 16), Block.box(1, 10, 6, 3, 16, 10), Block.box(13, 10, 6, 15, 16, 10)));

	/** The cuts, with the names used in the block's state. */
	public enum Setting implements StringRepresentable {
		PLANKS(Cut.PLANKS),
		SLABS(Cut.SLABS),
		STAIRS(Cut.STAIRS),
		STICKS(Cut.STICKS);

		private final Cut cut;

		Setting(Cut cut) {
			this.cut = cut;
		}

		public Cut cut() {
			return cut;
		}

		Setting next() {
			return values()[cut.next().ordinal()];
		}

		@Override
		public String getSerializedName() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	public SawmillBlock(BlockBehaviour.Properties properties) {
		super(properties, SawmillBlockEntity::new);
		registerDefaultState(defaultBlockState().setValue(SETTING, Setting.PLANKS));
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (!player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) {
			return super.useWithoutItem(state, level, pos, player, hit);
		}
		if (!level.isClientSide()) {
			Setting next = state.getValue(SETTING).next();
			level.setBlockAndUpdate(pos, state.setValue(SETTING, next));
			level.playSound(null, pos, SoundEvents.BARREL_CLOSE, SoundSource.BLOCKS, 0.6F, 0.8F);
			player.sendOverlayMessage(Component.translatable("sawmill.vailor_machina." + next.getSerializedName()));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		super.animateTick(state, level, pos, random);
		if (state.getValue(LIT)) {
			for (int i = 0; i < 3; i++) {
				level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.OAK_PLANKS.defaultBlockState()),
						pos.getX() + 0.2 + 0.6 * random.nextDouble(), pos.getY() + 0.7, pos.getZ() + 0.2 + 0.6 * random.nextDouble(), 0, 0.05, 0);
			}
			if (random.nextInt(4) == 0) {
				level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.AXE_STRIP.value(), SoundSource.BLOCKS,
						0.35F, 0.6F + 0.2F * random.nextFloat(), false);
			}
		}
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(SETTING);
	}
}
