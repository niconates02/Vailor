package com.vailor.wilds.dryland.infrastructure;

import com.vailor.wilds.dryland.domain.RainBloom;
import com.vailor.wilds.plants.infrastructure.Ground;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Stands shut until water reaches it: rain in the country nearby, a thunderstorm anywhere, or a bottle poured over it.
 * Some days later it shuts again. One that turns takes its neighbours along, as the eyeblossoms do.
 */
public final class RainFlowerBlock extends FlowerBlock {
	/** Days it still stays open, roughly; none of them for a flower that is shut. */
	public static final IntegerProperty BLOOM = IntegerProperty.create("bloom", RainBloom.SHUT, RainBloom.FRESH);
	private static final int AROUND = 3;

	public RainFlowerBlock(Holder<MobEffect> stewEffect, float seconds, Properties properties) {
		super(stewEffect, seconds, properties);
		registerDefaultState(defaultBlockState().setValue(BLOOM, RainBloom.SHUT));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(BLOOM);
	}

	@Override
	protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
		return Ground.DRY.holds(state);
	}

	public static boolean isOpen(BlockState state) {
		return state.getValue(BLOOM) > RainBloom.SHUT;
	}

	@Override
	protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		turn(state, level, pos, RainBloom.next(state.getValue(BLOOM), isRainNear(level, pos), random::nextInt), random);
	}

	/** A neighbour turned. */
	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (isOpen(state)) {
			turn(state, level, pos, RainBloom.SHUT, random);
		} else {
			turn(state, level, pos, RainBloom.FRESH, random);
		}
	}

	private void turn(BlockState state, ServerLevel level, BlockPos pos, int bloom, RandomSource random) {
		if (bloom == state.getValue(BLOOM)) {
			return;
		}
		BlockState turned = state.setValue(BLOOM, bloom);
		level.setBlock(pos, turned, UPDATE_CLIENTS);
		if (isOpen(state) == isOpen(turned)) {
			return;
		}
		level.playSound(null, pos, isOpen(turned) ? SoundEvents.EYEBLOSSOM_OPEN : SoundEvents.EYEBLOSSOM_CLOSE, SoundSource.BLOCKS, 0.6F, 1.3F);
		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(turned));
		for (BlockPos near : BlockPos.betweenClosed(pos.offset(-AROUND, -1, -AROUND), pos.offset(AROUND, 1, AROUND))) {
			BlockState other = level.getBlockState(near);
			if (other.is(this) && isOpen(other) == isOpen(state)) {
				int away = (int) Math.sqrt(near.distSqr(pos));
				level.scheduleTick(near.immutable(), this, 5 + away * random.nextIntBetweenInclusive(5, 10));
			}
		}
	}

	/** Rain never falls on a desert itself, so it is the weather around it that counts. */
	public static boolean isRainNear(ServerLevel level, BlockPos pos) {
		if (!level.isRaining()) {
			return false;
		}
		if (level.isThundering() || rains(level, pos)) {
			return true;
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos there = pos.relative(side, RainBloom.SHOWER_REACH);
			BlockPos corner = pos.relative(side, RainBloom.SHOWER_REACH * 2 / 3).relative(side.getClockWise(), RainBloom.SHOWER_REACH * 2 / 3);
			if (rains(level, there) || rains(level, corner)) {
				return true;
			}
		}
		return false;
	}

	private static boolean rains(ServerLevel level, BlockPos pos) {
		return level.getBiome(pos).value().getPrecipitationAt(pos, level.getSeaLevel()) == Biome.Precipitation.RAIN;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
			InteractionHand hand, BlockHitResult hit) {
		PotionContents potion = stack.get(DataComponents.POTION_CONTENTS);
		if (!stack.is(Items.POTION) || potion == null || !potion.is(Potions.WATER) || state.getValue(BLOOM) == RainBloom.FRESH) {
			return super.useItemOn(stack, state, level, pos, player, hand, hit);
		}
		if (level instanceof ServerLevel server) {
			player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
			server.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS);
			server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0);
			turn(state, server, pos, RainBloom.FRESH, server.getRandom());
		}
		return InteractionResult.SUCCESS;
	}
}
