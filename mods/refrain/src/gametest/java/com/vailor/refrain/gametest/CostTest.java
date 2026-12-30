package com.vailor.refrain.gametest;

import static com.vailor.refrain.gametest.Scene.check;

import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Meetings;
import com.vailor.refrain.infrastructure.Wild;
import com.vailor.refrain.infrastructure.WildAllays;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** What all this costs: ten players in ten places of a dappled forest, two wild allays near each and five more that are theirs. */
public final class CostTest {
	@GameTest(environment = "vailor_refrain_test:wild", maxTicks = 12000)
	public void tenPlayersCostNextToNothing(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "glade");
		List<TestPlayer> players = new ArrayList<>();
		List<Allay> allays = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			players.add(TestPlayer.join(level, new Vec3(30_000.5 + 300 * i, -60, .5)));
		}
		long[] spent = new long[1];
		helper.startSequence().thenIdle(100).thenExecute(() -> players.forEach(player -> {
			for (int i = 0; i < 7; i++) {
				Allay allay = Scene.allay(level, player.position().add(4 + i, 2, 4), Color.values()[i % 5]);
				if (i < 2) {
					allay.setAttached(Wild.WILD, new Wild(GlobalPos.of(level.dimension(), BlockPos.containing(allay.position())), level.getGameTime()));
				}
				allays.add(allay);
			}
		})).thenIdle(100).thenExecuteFor(800, () -> {
			long began = System.nanoTime();
			WildAllays.tick(level);
			Meetings.tick(level);
			spent[0] += System.nanoTime() - began;
		}).thenExecute(() -> {
			double each = spent[0] / 800 / 1e6;
			LoggerFactory.getLogger("Cost").info("COST {} ms a tick for ten players and {} allays", String.format("%.4f", each), allays.size());
			allays.forEach(Allay::discard);
			players.forEach(TestPlayer::leave);
			check(helper, each < .1, "it costs " + each + " ms a tick");
		}).thenSucceed();
	}
}
