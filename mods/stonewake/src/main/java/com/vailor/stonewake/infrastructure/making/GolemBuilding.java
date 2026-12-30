package com.vailor.stonewake.infrastructure.making;

import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** A carved pumpkin on a body: one block of hay or clay, two of anything else. Obsidian makes three sizes, from one, two or four blocks. */
public final class GolemBuilding {
	private static final double WITNESSES_WITHIN = 5;

	private static final Map<Block, EntityType<? extends Golem>> BODIES = Map.of(
			Blocks.MOSSY_COBBLESTONE, StonewakeContent.MOSSY_GOLEM,
			Blocks.AMETHYST_BLOCK, StonewakeContent.AMETHYST_GOLEM,
			Blocks.OBSIDIAN, StonewakeContent.OBSIDIAN_GOLEM);

	/** Made of one block, whatever lies below it. */
	private static final Map<Block, EntityType<? extends Golem>> SMALL_BODIES = Map.of(
			Blocks.HAY_BLOCK, StonewakeContent.HAY_GOLEM,
			Blocks.CLAY, StonewakeContent.CLAY_GOLEM);

	/** Whoever is placing a block this very moment. A pumpkin comes to life before the game says who set it down. */
	private static @Nullable ServerPlayer builder;

	private GolemBuilding() {
	}

	/** Runs the placing of a block in somebody's name. Machines that place blocks as a made-up player have none. */
	public static boolean placing(@Nullable Player by, Supplier<Boolean> placing) {
		if (!(by instanceof ServerPlayer player) || by instanceof FakePlayer) {
			return placing.get();
		}
		ServerPlayer before = builder;
		builder = player;
		try {
			return placing.get();
		} finally {
			builder = before;
		}
	}

	/**
	 * What a head set down somewhere would finish.
	 *
	 * @param feet the lowest block, where it will stand
	 * @param blocks all of them but the head
	 */
	public record Body(EntityType<? extends Golem> type, BlockPos feet, List<BlockPos> blocks) {
	}

	/** Which body a head set down there would finish. The largest counts. */
	public static @Nullable Body finishedBy(LevelReader level, BlockPos head) {
		BlockPos upper = head.below(), lower = head.below(2);
		Block block = level.getBlockState(upper).getBlock();
		boolean stacked = level.getBlockState(lower).is(block);
		if (block == Blocks.CRYING_OBSIDIAN) {
			return level.getBlockState(lower).is(Blocks.OBSIDIAN) ? great(level, upper, lower) : null;
		}
		if (SMALL_BODIES.containsKey(block)) {
			return new Body(SMALL_BODIES.get(block), upper, List.of(upper));
		}
		if (stacked && BODIES.containsKey(block)) {
			return new Body(BODIES.get(block), lower, List.of(upper, lower));
		}
		return block == Blocks.OBSIDIAN ? new Body(StonewakeContent.SMALL_OBSIDIAN_GOLEM, upper, List.of(upper)) : null;
	}

	/** As an iron golem is built, with an arm on either side, but weeping in the middle. */
	private static @Nullable Body great(LevelReader level, BlockPos middle, BlockPos lower) {
		for (Direction side : List.of(Direction.EAST, Direction.SOUTH)) {
			BlockPos one = middle.relative(side), other = middle.relative(side.getOpposite());
			if (level.getBlockState(one).is(Blocks.OBSIDIAN) && level.getBlockState(other).is(Blocks.OBSIDIAN)) {
				return new Body(StonewakeContent.GREAT_OBSIDIAN_GOLEM, lower, List.of(middle, lower, one, other));
			}
		}
		return null;
	}

	/** Asked for every carved pumpkin and jack o'lantern that appears, however it does. */
	public static void headAppeared(Level anyLevel, BlockPos head) {
		if (!(anyLevel instanceof ServerLevel level)) {
			return;
		}
		Body body = finishedBy(level, head);
		Golem golem = body == null ? null : body.type().create(level, EntitySpawnReason.TRIGGERED);
		if (golem == null) {
			return;
		}
		// All of them are gone before anything else happens, so that no second head finds them.
		List<BlockPos> used = new ArrayList<>(body.blocks());
		used.addFirst(head);
		List<BlockState> were = used.stream().map(level::getBlockState).toList();
		for (int i = 0; i < used.size(); i++) {
			level.setBlock(used.get(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, used.get(i), Block.getId(were.get(i)));
		}
		BlockPos feet = body.feet();
		float yaw = builder == null ? 0 : builder.getDirection().getOpposite().toYRot();
		golem.snapTo(feet.getX() + 0.5, feet.getY() + 0.05, feet.getZ() + 0.5, yaw, 0);
		golem.yBodyRot = yaw;
		golem.yHeadRot = yaw;
		golem.setOwner(builder);
		level.addFreshEntity(golem);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(WITNESSES_WITHIN))) {
			CriteriaTriggers.SUMMONED_ENTITY.trigger(player, golem);
		}
		for (int i = 0; i < used.size(); i++) {
			level.updateNeighborsAt(used.get(i), were.get(i).getBlock());
		}
	}
}
