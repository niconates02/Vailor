package com.vailor.stonewake.infrastructure.making;

import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import java.util.Map;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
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

/** A carved pumpkin on two blocks of the same kind: a head on a body. */
public final class GolemBuilding {
	private static final double WITNESSES_WITHIN = 5;

	private static final Map<Block, EntityType<? extends Golem>> BODIES = Map.of(
			Blocks.HAY_BLOCK, StonewakeContent.HAY_GOLEM,
			Blocks.CLAY, StonewakeContent.CLAY_GOLEM,
			Blocks.MOSSY_COBBLESTONE, StonewakeContent.MOSSY_GOLEM,
			Blocks.AMETHYST_BLOCK, StonewakeContent.AMETHYST_GOLEM,
			Blocks.OBSIDIAN, StonewakeContent.OBSIDIAN_GOLEM);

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

	/** Which golem a head set down there would finish. */
	public static @Nullable EntityType<? extends Golem> finishedBy(LevelReader level, BlockPos head) {
		Block body = level.getBlockState(head.below()).getBlock();
		return level.getBlockState(head.below(2)).is(body) ? BODIES.get(body) : null;
	}

	/** Asked for every carved pumpkin and jack o'lantern that appears, however it does. */
	public static void headAppeared(Level anyLevel, BlockPos head) {
		if (!(anyLevel instanceof ServerLevel level)) {
			return;
		}
		EntityType<? extends Golem> type = finishedBy(level, head);
		Golem golem = type == null ? null : type.create(level, EntitySpawnReason.TRIGGERED);
		if (golem == null) {
			return;
		}
		// All three are gone before anything else happens, so that no second head finds them.
		BlockState[] were = new BlockState[3];
		for (int down = 0; down < were.length; down++) {
			were[down] = level.getBlockState(head.below(down));
			level.setBlock(head.below(down), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			level.levelEvent(LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, head.below(down), Block.getId(were[down]));
		}
		BlockPos feet = head.below(2);
		float yaw = builder == null ? 0 : builder.getDirection().getOpposite().toYRot();
		golem.snapTo(feet.getX() + 0.5, feet.getY() + 0.05, feet.getZ() + 0.5, yaw, 0);
		golem.yBodyRot = yaw;
		golem.yHeadRot = yaw;
		golem.setOwner(builder);
		level.addFreshEntity(golem);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(WITNESSES_WITHIN))) {
			CriteriaTriggers.SUMMONED_ENTITY.trigger(player, golem);
		}
		for (int down = 0; down < were.length; down++) {
			level.updateNeighborsAt(head.below(down), were[down].getBlock());
		}
	}
}
