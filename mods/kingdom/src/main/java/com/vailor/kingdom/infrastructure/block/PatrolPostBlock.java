package com.vailor.kingdom.infrastructure.block;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.realm.Defence;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** A stop on a guard's round. The band on it tells which of the four routes it belongs to, and using it moves it to the next. */
public final class PatrolPostBlock extends Block {
	public static final IntegerProperty ROUTE = IntegerProperty.create("route", 1, Defence.ROUTES);
	private static final VoxelShape SHAPE = Block.column(4, 0, 14);

	public PatrolPostBlock(BlockBehaviour.Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(ROUTE, 1));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ROUTE);
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return canSupportCenter(level, pos.below(), Direction.UP);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction toNeighbour,
			BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
		return toNeighbour == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
				: super.updateShape(state, level, ticks, pos, toNeighbour, neighbourPos, neighbour, random);
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
		if (level instanceof ServerLevel server && by instanceof ServerPlayer player) {
			Realms.at(server, pos).filter(town -> town.isRuler(player)).ifPresentOrElse(
					town -> put(server, pos, player, town, town.realm().defence().latestRoute()),
					() -> player.sendSystemMessage(Texts.text("patrol_post.outside"), true));
		}
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level instanceof ServerLevel server && player instanceof ServerPlayer ruler) {
			Realms.at(server, pos).filter(town -> town.isRuler(ruler)).ifPresent(town -> {
				Defence defence = town.realm().defence();
				int route = defence.routeAt(Spots.of(pos));
				put(server, pos, ruler, town, route == 0 ? defence.latestRoute() : route % Defence.ROUTES + 1);
			});
		}
		return InteractionResult.SUCCESS;
	}

	private static void put(ServerLevel level, BlockPos pos, ServerPlayer player, Town town, int route) {
		Spot spot = Spots.of(pos);
		town.realm().defence().put(spot, route);
		town.changed();
		level.setBlockAndUpdate(pos, level.getBlockState(pos).setValue(ROUTE, route));
		player.sendSystemMessage(Texts.text("patrol_post.set", route, town.realm().defence().route(route).size()), true);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
		if (!level.getBlockState(pos).is(this)) {
			Realms.at(level, pos).filter(town -> town.realm().defence().remove(Spots.of(pos))).ifPresent(Town::changed);
		}
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}
}
