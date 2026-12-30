package com.vailor.refrain.gametest;

import static com.vailor.refrain.gametest.Scene.check;

import com.vailor.refrain.domain.Color;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The two advancements. */
public final class MeetingTest {
	private static final String FIRST = "meet_colored_allay", ALL = "meet_every_color";

	private static Allay still(ServerLevel level, Vec3 at, Color color) {
		Allay allay = Scene.allay(level, at, color);
		allay.setNoAi(true);
		return allay;
	}

	@GameTest(maxTicks = 1200)
	public void oneIsMetByWhoSeesIt(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		Vec3 at = new Vec3(20_000.5, -60, .5);
		TestPlayer player = TestPlayer.join(level, at), ghost = TestPlayer.join(level, at);
		ghost.setGameMode(GameType.SPECTATOR);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(at).offset(-6, 0, 4), BlockPos.containing(at).offset(6, 6, 4))) {
			level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
		}
		var them = new Allay[3];
		helper.startSequence().thenIdle(30).thenExecute(() -> {
			them[0] = still(level, at.add(0, 1, -5), null);
			them[1] = still(level, at.add(0, 1, 8), Color.RED);
			them[2] = still(level, at.add(0, 1, -24), Color.PINK);
		}).thenIdle(45).thenExecute(() -> {
			check(helper, !Scene.has(player, FIRST), "met by a blue one, through a wall or from afar");
			Scene.allay(level, at.add(0, 1, -5), Color.RED).setNoAi(true);
		}).thenIdle(25).thenExecute(() -> {
			check(helper, Scene.has(player, FIRST), "not met");
			check(helper, !Scene.has(player, ALL), "one color is not all of them");
			check(helper, !Scene.has(ghost, FIRST), "met by a spectator");
			Scene.allays(level, at, 30).forEach(Allay::discard);
			player.leave();
			ghost.leave();
		}).thenSucceed();
	}

	/** It is an allay that is not blue, but nobody has to find it to have them all. */
	@GameTest(maxTicks = 1200)
	public void aGrayOneIsMetToo(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		Vec3 at = new Vec3(22_000.5, -60, .5);
		TestPlayer player = TestPlayer.join(level, at);
		helper.startSequence().thenIdle(30).thenExecute(() -> still(level, at.add(0, 1, 4), Color.GRAY)).thenIdle(25).thenExecute(() -> {
			check(helper, Scene.has(player, FIRST) && !Scene.has(player, ALL), "not met, or all are");
			Scene.allays(level, at, 10).forEach(Allay::discard);
			player.leave();
		}).thenSucceed();
	}

	@GameTest(maxTicks = 1200)
	public void allFiveOneAfterTheOther(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		Vec3 at = new Vec3(21_000.5, -60, .5);
		TestPlayer player = TestPlayer.join(level, at);
		var sequence = helper.startSequence().thenIdle(30);
		for (Color color : Color.values()) {
			if (color == Color.GRAY) {
				continue;
			}
			sequence.thenExecute(() -> {
				check(helper, !Scene.has(player, ALL), "all met before " + color);
				still(level, at.add(0, 1, 4), color);
			}).thenIdle(25).thenExecute(() -> Scene.allays(level, at, 10).forEach(Allay::discard));
		}
		sequence.thenExecute(() -> {
			check(helper, Scene.has(player, ALL), "five met, and nothing happened");
			player.leave();
		}).thenSucceed();
	}
}
