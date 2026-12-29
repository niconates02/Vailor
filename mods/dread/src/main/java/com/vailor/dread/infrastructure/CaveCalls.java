package com.vailor.dread.infrastructure;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.dread.domain.Cell;
import com.vailor.dread.domain.Crawl;
import com.vailor.dread.domain.HowOften;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Sends a Snuffwick, now and then, into the dark round somebody in a cave. The game brings some by itself as well,
 * but spread over so much rock that, by a rough estimate, one comes near somebody only in ten to twenty hours.
 */
public final class CaveCalls {
	private static final double SPACING = 64;
	/** Beyond the light of a torch beside its player, and near enough to notice them. */
	private static final int NEAREST = 16;
	private static final int FURTHEST = 24;
	/** A chance comes to this only about once an hour. */
	private static final int CELLS_LOOKED_AT = 3000;

	private CaveCalls() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(CaveCalls::tick);
	}

	/** One tick of the game, with all its dice. Public for tests, which roll them more often. */
	public static void tick(MinecraftServer server) {
		if (!server.overworld().getGameRules().get(GameRules.SPAWN_MOBS)) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if ((server.getTickCount() + player.getId()) % HowOften.TICKS_BETWEEN_CHANCES == 0
					&& player.getRandom().nextDouble() < HowOften.SNUFFWICK) {
				callOn(player);
			}
		}
	}

	/** Everything the game would do for a chance that came up, at once. For commands and tests. */
	public static boolean callOn(ServerPlayer player) {
		if (!mayCall(player)) {
			return false;
		}
		ServerLevel level = player.level();
		BlockPos start = findStart(level, player);
		Snuffwick visitor = start == null ? null : DreadContent.SNUFFWICK.create(level, EntitySpawnReason.EVENT);
		if (visitor == null) {
			return false;
		}
		Vec3 place = Vec3.atBottomCenterOf(start);
		visitor.snapTo(place.x, place.y, place.z, level.getRandom().nextFloat() * 360, 0);
		Haunts.soughtOut(player);
		return level.addFreshEntity(visitor);
	}

	private static boolean mayCall(ServerPlayer player) {
		ServerLevel level = player.level();
		return player.getY() < Snuffwick.HIGHEST_HOME && level.getBrightness(LightLayer.SKY, player.blockPosition()) == 0
				&& level.getDifficulty() != Difficulty.PEACEFUL && level.getGameRules().get(GameRules.SPAWN_MONSTERS)
				&& player.isAlive() && !player.isSleeping() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
				&& !CoreMod.sanctuaries().protects(Positions.of(player))
				&& !Haunts.isInPeace(player) && !Haunts.isTaken(player, null)
				&& level.getEntitiesOfClass(Snuffwick.class, player.getBoundingBox().inflate(SPACING)).isEmpty();
	}

	/** Somewhere dark and out of sight in the same caves: a hole in the rock that leads nowhere is no use to it. */
	private static @Nullable BlockPos findStart(ServerLevel level, ServerPlayer player) {
		Cell middle = Creep.cell(player.blockPosition());
		Crawl.Rock open = new Crawl.Rock() {
			@Override
			public boolean canStep(Cell from, Cell to) {
				BlockPos pos = Creep.pos(to);
				return to.distanceTo(middle) <= FURTHEST && level.isLoaded(pos) && isOpen(level, pos);
			}

			@Override
			public double cost(Cell cell) {
				return 1;
			}
		};
		List<Cell> way = Crawl.to(middle, open, cell -> cell.distanceTo(middle) >= NEAREST && willDo(level, Creep.pos(cell)),
				cell -> Math.max(0, NEAREST - cell.distanceTo(middle)), CELLS_LOOKED_AT);
		return way.isEmpty() ? null : Creep.pos(way.getLast());
	}

	private static boolean isOpen(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
	}

	private static boolean willDo(ServerLevel level, BlockPos pos) {
		return Snuffwick.isHome(level, pos) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
				&& !CoreMod.sanctuaries().protects(Positions.of(level, pos))
				&& !Hideout.isInSight(level, Vec3.atBottomCenterOf(pos), DreadContent.SNUFFWICK.getHeight());
	}
}
