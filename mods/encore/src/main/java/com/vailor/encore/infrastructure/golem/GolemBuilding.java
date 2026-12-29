package com.vailor.encore.infrastructure.golem;

import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.Optional;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Chiseled tuff set down on a block of wool: a head on a cloak. */
public final class GolemBuilding {
	private static final double WITNESSES_WITHIN = 5;

	private GolemBuilding() {
	}

	/** Asked for every block anybody places. */
	public static void placed(Level anyLevel, BlockPos head, BlockState state, @Nullable LivingEntity by) {
		if (!state.is(Blocks.CHISELED_TUFF) || !(anyLevel instanceof ServerLevel level)) {
			return;
		}
		woolColour(level.getBlockState(head.below())).ifPresent(colour -> build(level, head, colour, by));
	}

	private static Optional<DyeColor> woolColour(BlockState state) {
		return DyeColor.VALUES.stream().filter(colour -> state.is(Blocks.WOOL.pick(colour))).findFirst();
	}

	private static void build(ServerLevel level, BlockPos head, DyeColor colour, @Nullable LivingEntity by) {
		TuffGolem golem = EncoreContent.TUFF_GOLEM.create(level, EntitySpawnReason.TRIGGERED);
		if (golem == null) {
			return;
		}
		BlockPos wool = head.below();
		level.destroyBlock(head, false);
		level.destroyBlock(wool, false);
		// It looks at whoever made it, squarely, as a statue should.
		float yaw = by == null ? 0 : by.getDirection().getOpposite().toYRot();
		golem.snapTo(wool.getX() + 0.5, wool.getY(), wool.getZ() + 0.5, yaw, 0);
		golem.yBodyRot = yaw;
		golem.yHeadRot = yaw;
		golem.setCloak(colour);
		level.addFreshEntity(golem);
		golem.playSound(EncoreSounds.TUFF_GOLEM_WAKE, 1, 1);
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, golem.getBoundingBox().inflate(WITNESSES_WITHIN))) {
			CriteriaTriggers.SUMMONED_ENTITY.trigger(player, golem);
		}
	}
}
