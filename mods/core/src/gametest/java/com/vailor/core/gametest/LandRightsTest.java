package com.vailor.core.gametest;

import com.vailor.core.CoreMod;
import com.vailor.core.game.LandRights;
import com.vailor.core.game.Positions;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Everybody who may refuse a player a place is asked, and only as often as needed. */
public final class LandRightsTest {
	public static final Set<BlockPos> SPAWN = ConcurrentHashMap.newKeySet();
	private static final Logger LOGGER = LoggerFactory.getLogger(LandRightsTest.class);
	private static final Set<BlockPos> WARDED = ConcurrentHashMap.newKeySet();
	/** Who alone may break there, and who asked. */
	private static final Map<BlockPos, Set<UUID>> CLAIMED = new HashMap<>();
	private static final Map<BlockPos, List<UUID>> ASKED = new HashMap<>();

	static {
		CoreMod.sanctuaries().add(place -> WARDED.contains(BlockPos.containing(Positions.point(place))));
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
			Set<UUID> allowed = CLAIMED.get(pos);
			if (allowed != null) {
				ASKED.computeIfAbsent(pos.immutable(), at -> new ArrayList<>()).add(player.getUUID());
			}
			return allowed == null || allowed.contains(player.getUUID());
		});
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	@GameTest
	public void everyKindOfProtectionCounts(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos free = helper.absolutePos(new BlockPos(1, 1, 1));
		BlockPos warded = helper.absolutePos(new BlockPos(3, 1, 1));
		BlockPos claimed = helper.absolutePos(new BlockPos(5, 1, 1));
		BlockPos spawn = helper.absolutePos(new BlockPos(1, 1, 5));
		WARDED.add(warded);
		CLAIMED.put(claimed, Set.of());
		SPAWN.add(spawn);
		check(helper, LandRights.isOpen(level, free, null), "open land is shut");
		check(helper, !LandRights.isOpen(level, warded, null), "a sanctuary is open");
		check(helper, !LandRights.isOpen(level, claimed, null), "a claim is open");
		check(helper, !LandRights.isOpen(level, spawn, null), "the spawn is open");
		check(helper, !LandRights.isOpen(level, new BlockPos(29_999_000, 64, 0), null), "land that is not loaded is open");
		var border = level.getWorldBorder();
		double size = border.getSize();
		double x = border.getCenterX();
		border.setCenter(free.getX() + 100, border.getCenterZ());
		border.setSize(1);
		boolean beyond = LandRights.isOpen(level, free, null);
		border.setCenter(x, border.getCenterZ());
		border.setSize(size);
		check(helper, !beyond, "beyond the border is open");
		helper.succeed();
	}

	@GameTest
	public void theRuleOfTheGameCountsOnlyWhereItIsAskedFor(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos free = helper.absolutePos(new BlockPos(1, 1, 1));
		boolean before = level.getGameRules().get(GameRules.MOB_GRIEFING);
		check(helper, LandRights.mayChange(level, free, null), "may not change open land");
		level.getGameRules().set(GameRules.MOB_GRIEFING, false, level.getServer());
		boolean may = LandRights.mayChange(level, free, null);
		boolean open = LandRights.isOpen(level, free, null);
		level.getGameRules().set(GameRules.MOB_GRIEFING, before, level.getServer());
		check(helper, !may && open, "may change: " + may + ", open: " + open);
		helper.succeed();
	}

	/** The owner is not even there, and still only their own animal comes in. */
	@GameTest
	public void aTameOneMayWhatItsOwnerMay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos claimed = helper.absolutePos(new BlockPos(5, 1, 1));
		UUID owner = UUID.randomUUID();
		CLAIMED.put(claimed, Set.of(owner));
		Wolf wild = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(2, 1, 2));
		Wolf tame = helper.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(2, 1, 4));
		tame.setTame(true, false);
		tame.setOwnerReference(EntityReference.of(owner));
		check(helper, !LandRights.isOpen(level, claimed, wild), "a wild one comes in");
		check(helper, LandRights.isOpen(level, claimed, tame), "the owner's own does not");
		List<UUID> asked = ASKED.get(claimed);
		check(helper, asked.size() == 2 && !asked.getFirst().equals(owner) && asked.getLast().equals(owner), "asked as " + asked);
		helper.succeed();
	}

	@GameTest(maxTicks = 1400)
	public void aRefusalIsRememberedForAMinute(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos claimed = helper.absolutePos(new BlockPos(5, 1, 1));
		CLAIMED.put(claimed, Set.of());
		LandRights rights = new LandRights();
		check(helper, !rights.wasRefused(level, claimed, 4), "refused before it asked");
		helper.onEachTick(() -> {
			if (helper.getTick() < 1190) {
				check(helper, !rights.allow(level, claimed, null), "let in");
				check(helper, ASKED.get(claimed).size() == 1, "asked " + ASKED.get(claimed).size() + " times");
			}
		});
		helper.runAfterDelay(100, () -> {
			check(helper, rights.wasRefused(level, claimed, 0) && rights.wasRefused(level, claimed.offset(3, 0, 0), 4), "forgot it");
			check(helper, !rights.wasRefused(level, claimed.offset(3, 0, 0), 0) && !rights.wasRefused(level, claimed.offset(6, 0, 0), 4), "keeps off too far");
		});
		helper.runAfterDelay(1250, () -> {
			CLAIMED.remove(claimed);
			check(helper, !rights.wasRefused(level, claimed, 0) && rights.allow(level, claimed, null), "never asks again");
			helper.succeed();
		});
	}

	/** Not a rule but a measurement, for the log. */
	@GameTest
	public void whatAskingCosts(GameTestHelper helper) {
		BlockPos free = helper.absolutePos(new BlockPos(1, 1, 1));
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
		int times = 20_000;
		int open = 0;
		for (int round = 0; round < 3; round++) {
			long start = System.nanoTime();
			for (int i = 0; i < times; i++) {
				open += LandRights.isOpen(helper.getLevel(), free, null) ? 1 : 0;
			}
			LOGGER.info("COST of one question: {} ns", (System.nanoTime() - start) / times);
		}
		check(helper, open == 3 * times, "refused");
		helper.succeed();
	}
}
