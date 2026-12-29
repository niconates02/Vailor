package com.vailor.machina.gametest;

import static com.vailor.machina.gametest.DriveGameTest.craft;
import static com.vailor.machina.gametest.DriveGameTest.engine;
import static com.vailor.machina.gametest.DriveGameTest.player;
import static com.vailor.machina.gametest.RopeGameTest.done;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.infrastructure.BellowsBlockEntity;
import com.vailor.machina.infrastructure.BeltBlockEntity;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MillHubBlockEntity;
import com.vailor.machina.infrastructure.MillstoneBlockEntity;
import com.vailor.machina.infrastructure.SailBlock;
import com.vailor.machina.infrastructure.SawmillBlock;
import com.vailor.machina.infrastructure.SawmillBlockEntity;
import com.vailor.machina.infrastructure.WindlassBlockEntity;
import com.vailor.machina.infrastructure.WorkingBlockEntity;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.Vec3;

/** What tells a player how things work, and the ready-made builds that others photograph. */
public final class GuidanceGameTest {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);
	private static final String[] STEPS = {"root", "first_gear", "hand_crank", "first_flour", "mill_hub", "sails", "windmill", "own_windmill", "belt",
			"mill_line", "sawmill", "windlass", "rope", "lifted_gate"};

	/** One tree, every step with words. */
	@GameTest
	public void theAdvancementsFormOneTreeWithWords(GameTestHelper helper) {
		JsonObject words = words();
		for (String step : STEPS) {
			AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(MachinaMod.id("machina/" + step));
			helper.assertTrue(holder != null, step + " is missing");
			helper.assertTrue(holder.value().parent().isPresent() != step.equals("root"), step + " hangs on nothing");
			AdvancementHolder above = holder;
			for (int i = 0; i < STEPS.length && above.value().parent().isPresent(); i++) {
				above = helper.getLevel().getServer().getAdvancements().get(above.value().parent().get());
			}
			helper.assertValueEqual(above.id(), MachinaMod.id("machina/root"), "the root of " + step);
			DisplayInfo display = holder.value().display().orElseThrow();
			for (Component text : List.of(display.title(), display.description())) {
				keys(text).forEach(key -> helper.assertTrue(words.has(key), "no words for " + key));
			}
		}
		helper.succeed();
	}

	/** Each trouble has its own answer. */
	@GameTest(maxTicks = 120)
	public void machinesSayWhyTheyDoNothing(GameTestHelper helper) {
		helper.setBlock(CENTER, MachinaContent.SAWMILL.defaultBlockState().setValue(SawmillBlock.SETTING, SawmillBlock.Setting.STAIRS));
		SawmillBlockEntity saw = helper.getBlockEntity(CENTER, SawmillBlockEntity.class);
		BlockPos bellowsAt = new BlockPos(5, 2, 5);
		helper.setBlock(bellowsAt, MachinaContent.BELLOWS);
		BlockPos drum = new BlockPos(1, 4, 5);
		helper.setBlock(drum, MachinaContent.WINDLASS);
		helper.runAfterDelay(5, () -> {
			expect(helper, saw.report(), "drive.vailor_machina.still", "work.vailor_machina.nothing");
			expect(helper, helper.getBlockEntity(bellowsAt, BellowsBlockEntity.class).report(), "drive.vailor_machina.still", "bellows.vailor_machina.no_fire");
			expect(helper, helper.getBlockEntity(drum, WindlassBlockEntity.class).report(), "drive.vailor_machina.still", "windlass.vailor_machina.empty");
			saw.setItem(WorkingBlockEntity.INPUT, new ItemStack(Items.OAK_PLANKS, 2));
			engine(helper, CENTER.west());
		});
		helper.runAfterDelay(20, () -> {
			expect(helper, saw.report(), "drive.vailor_machina.turning", "work.vailor_machina.too_few");
			saw.setItem(WorkingBlockEntity.INPUT, new ItemStack(Items.OAK_PLANKS, 9));
			saw.setItem(WorkingBlockEntity.OUTPUT, new ItemStack(Items.OAK_STAIRS, 64));
		});
		helper.runAfterDelay(30, () -> {
			expect(helper, saw.report(), "drive.vailor_machina.turning", "work.vailor_machina.no_room");
			saw.setItem(WorkingBlockEntity.OUTPUT, ItemStack.EMPTY);
			// Three saws are more than the engine can turn.
			for (int x = 4; x <= 5; x++) {
				helper.setBlock(new BlockPos(x, 2, 3), MachinaContent.SAWMILL);
				helper.getBlockEntity(new BlockPos(x, 2, 3), SawmillBlockEntity.class).setItem(WorkingBlockEntity.INPUT, new ItemStack(Items.OAK_LOG, 9));
			}
		});
		helper.runAfterDelay(45, () -> {
			expect(helper, saw.report(), "drive.vailor_machina.stalled");
			helper.succeed();
		});
	}

	/** Dyed sails craft from any others, turn like them, mix, and the hub tells where its wind comes from. */
	@GameTest(maxTicks = 100, skyAccess = true)
	public void dyedSailsCatchTheWind(GameTestHelper helper) {
		ItemStack plain = new ItemStack(MachinaContent.SAIL);
		ItemStack red = new ItemStack(MachinaContent.DYED_SAILS.get(DyeColor.RED));
		for (DyeColor color : DyeColor.values()) {
			ItemStack dye = new ItemStack(Items.DYE.pick(color));
			craft(helper, MachinaContent.DYED_SAILS.get(color).asItem(), 8, 3, plain, red, plain, plain, dye, plain, red, plain, plain);
		}
		BlockPos hubAt = new BlockPos(3, 4, 3);
		MillHubBlockEntity hub = DriveGameTest.windmill(helper, hubAt, 2, true);
		for (Map.Entry<BlockPos, DyeColor> sail : Map.of(hubAt.above(), DyeColor.BLUE, hubAt.below(2), DyeColor.LIME).entrySet()) {
			helper.setBlock(sail.getKey(), MachinaContent.DYED_SAILS.get(sail.getValue()).defaultBlockState().setValue(SailBlock.AXIS, Direction.Axis.Z));
		}
		ServerPlayer player = player(helper);
		helper.runAfterDelay(70, () -> {
			helper.assertTrue(hub.turning().speed() > 0, "it should turn");
			helper.assertBlockProperty(hubAt.above(), SailBlock.RIGGED, true);
			expect(helper, hub.report(), "drive.vailor_machina.turning", "mill.vailor_machina.wind");
			helper.assertTrue(done(helper, player, "windmill"), "whoever stands by should have the advancement");
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.succeed();
		});
	}

	/** The mill in ready_made/mill.txt, built by its commands alone, turns wheat in one chest into flour in the other. */
	@GameTest(maxTicks = 2400, skyAccess = true)
	public void theReadyMadeMillGrinds(GameTestHelper helper) {
		ServerPlayer player = player(helper);
		build(helper, "mill");
		ChestBlockEntity from = helper.getBlockEntity(new BlockPos(1, 2, 4), ChestBlockEntity.class);
		ChestBlockEntity to = helper.getBlockEntity(new BlockPos(7, 2, 4), ChestBlockEntity.class);
		helper.succeedWhen(() -> {
			helper.assertTrue(from.isEmpty(), "wheat left");
			helper.assertTrue(helper.getBlockEntity(new BlockPos(4, 2, 4), MillstoneBlockEntity.class).isEmpty(), "wheat in the stone");
			helper.assertValueEqual(to.countItem(MachinaContent.FLOUR), 8, "flour");
			for (String step : List.of("windmill", "first_flour", "mill_line")) {
				helper.assertTrue(done(helper, player, step), "no advancement for " + step);
			}
			helper.getLevel().getServer().getPlayerList().remove(player);
		});
	}

	@GameTest(maxTicks = 200)
	public void theReadyMadeGateRises(GameTestHelper helper) {
		build(helper, "mixed_gate");
		helper.runAfterDelay(120, () -> {
			helper.assertBlockPresent(Blocks.SPRUCE_FENCE, new BlockPos(2, 3, 3));
			helper.assertBlockPresent(Blocks.IRON_BARS, new BlockPos(3, 4, 3));
			helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, new BlockPos(4, 5, 3));
			helper.assertBlockPresent(Blocks.STONE_BRICKS, new BlockPos(5, 5, 3));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void theOtherReadyMadeBuildsStand(GameTestHelper helper) {
		build(helper, "sails");
		Set<Block> seen = new HashSet<>();
		BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 5, 7)).forEach(pos -> seen.add(helper.getBlockState(pos).getBlock()));
		helper.assertTrue(seen.containsAll(MachinaContent.DYED_SAILS.values()) && seen.contains(MachinaContent.SAIL), "sails missing");
		BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(7, 5, 7)).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
		build(helper, "belt_ride");
		helper.runAfterDelay(10, () -> {
			BeltBlockEntity last = helper.getBlockEntity(new BlockPos(5, 0, 3), BeltBlockEntity.class);
			helper.assertValueEqual(last.turning().speed(), -32.0, "speed of the last belt");
			helper.succeed();
		});
	}

	/** Runs every command of a file from the corner of the test. Each must work. */
	private static void build(GameTestHelper helper, String name) {
		MinecraftServer server = helper.getLevel().getServer();
		for (String line : lines(name)) {
			boolean[] worked = {false};
			CommandSourceStack source = server.createCommandSourceStack().withLevel(helper.getLevel()).withSuppressedOutput()
					.withPosition(Vec3.atLowerCornerOf(helper.absolutePos(BlockPos.ZERO))).withCallback((success, result) -> worked[0] = success);
			server.getCommands().performPrefixedCommand(source, line);
			helper.assertTrue(worked[0], "failed: " + line);
		}
	}

	static List<String> lines(String name) {
		try (InputStream in = GuidanceGameTest.class.getResourceAsStream("/ready_made/" + name + ".txt")) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(l -> !l.isBlank() && !l.startsWith("#")).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static JsonObject words() {
		return JsonParser.parseReader(new InputStreamReader(
				MachinaMod.class.getResourceAsStream("/assets/vailor_machina/lang/en_us.json"), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	private static void expect(GameTestHelper helper, Component report, String... keys) {
		helper.assertValueEqual(keys(report), List.of(keys), "what it says");
		JsonObject words = words();
		for (String key : keys) {
			helper.assertTrue(words.has(key), "no words for " + key);
		}
	}

	static List<String> keys(Component text) {
		List<String> keys = new ArrayList<>();
		if (text.getContents() instanceof TranslatableContents words) {
			keys.add(words.getKey());
		}
		text.getSiblings().forEach(sibling -> keys.addAll(keys(sibling)));
		return keys;
	}
}
