package com.vailor.pack.gametest;

import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.wilds.infrastructure.coast.CoastAnimals;
import com.vailor.wilds.infrastructure.coast.Pelican;
import com.vailor.wilds.infrastructure.coast.SeaOtter;
import com.vailor.wilds.infrastructure.dappled.DappledAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.arcana.infrastructure.ward.Wards;
import com.vailor.wilds.domain.pets.Trick;
import com.vailor.wilds.infrastructure.ocean.Narwhal;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.infrastructure.ocean.Orca;
import com.vailor.wilds.infrastructure.opensea.MantaRay;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimal;
import com.vailor.wilds.infrastructure.opensea.OpenSeaAnimals;
import com.vailor.wilds.infrastructure.opensea.WhaleShark;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import com.vailor.wilds.infrastructure.river.Alligator;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.CameraType;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Photographs everything Vailor adds, for a person to look at. The camera faces south (+z). */
public final class ScreenshotTour implements FabricClientGameTest {
	private static final int GROUND = -60;

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(client -> requireNames());
		// Nobody touches the keyboard here, and Minecraft would drop to 10 frames (so 10 ticks) a second.
		// WindowMixin keeps the window out of sight. It should not be heard either.
		context.runOnClient(client -> client.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0));
		context.runOnClient(client -> client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var tour = new Tour(context, world);
			context.getInput().resizeWindow(1280, 720);
			tour.run("gamemode creative @a", "time set 6000", "weather clear");
			world.getConnection().waitForChunksRender();
			var scenes = new LinkedHashMap<String, Consumer<Tour>>();
			scenes.put("blocks", ScreenshotTour::blocks);
			scenes.put("crops", ScreenshotTour::crops);
			scenes.put("thrumhorns", ScreenshotTour::thrumhorns);
			scenes.put("tarrier", ScreenshotTour::tarrier);
			scenes.put("ritual", ScreenshotTour::ritual);
			scenes.put("menus", ScreenshotTour::menus);
			scenes.put("horrors", ScreenshotTour::horrors);
			scenes.put("kitchen", ScreenshotTour::kitchen);
			scenes.put("fields", ScreenshotTour::fields);
			scenes.put("machinery", ScreenshotTour::machinery);
			scenes.put("plants", ScreenshotTour::plants);
			scenes.put("waterAnimals", ScreenshotTour::waterAnimals);
			scenes.put("encore", ScreenshotTour::encore);
			scenes.put("encoreTricks", ScreenshotTour::encoreTricks);
			scenes.put("encoreGiants", ScreenshotTour::encoreGiants);
			scenes.put("encoreSmall", ScreenshotTour::encoreSmall);
			scenes.put("builtMills", ScreenshotTour::builtMills);
			scenes.put("elfWeights", ScreenshotTour::elfWeights);
			scenes.put("goldenMilk", ScreenshotTour::goldenMilk);
			scenes.put("riverLooks", ScreenshotTour::riverLooks);
			scenes.put("elfPlaces", ScreenshotTour::elfPlaces);
			scenes.put("elfForests", ScreenshotTour::elfForests);
			scenes.put("elfCaves", ScreenshotTour::elfCaves);
			scenes.put("guide", ScreenshotTour::guide);
			scenes.put("guidePlans", ScreenshotTour::guidePlans);
			scenes.put("guideElves", ScreenshotTour::guideElves);
			scenes.put("guideNew", ScreenshotTour::guideNew);
			scenes.put("obsidian", ScreenshotTour::obsidian);
			scenes.put("horned", ScreenshotTour::horned);
			scenes.put("healing", ScreenshotTour::healing);
			scenes.put("metals", ScreenshotTour::metals);
			scenes.put("alloys", ScreenshotTour::alloys);
			scenes.put("metalbag", ScreenshotTour::metalBag);
			scenes.put("steel", ScreenshotTour::steel);
			scenes.put("shop", ScreenshotTour::shop);
			scenes.put("parts", ScreenshotTour::parts);
			scenes.put("plating", ScreenshotTour::plating);
			scenes.put("metalGear", MetalGear::tour);
			scenes.put("metalGearMore", MetalGear::more);
			scenes.put("gear", ScreenshotTour::gear);
			scenes.put("gremlins", ScreenshotTour::gremlins);
			scenes.put("gray", ScreenshotTour::grayAllay);
			scenes.put("penned", ScreenshotTour::penned);
			scenes.put("mound", ScreenshotTour::mound);
			scenes.put("goldenCheese", ScreenshotTour::goldenCheese);
			scenes.put("guideHands", ScreenshotTour::guideHands);
			scenes.put("petBeds", ScreenshotTour::petBeds);
			scenes.put("petJourneys", ScreenshotTour::petJourneys);
			scenes.put("golems", ScreenshotTour::golems);
			scenes.put("glows", ScreenshotTour::glows);
			scenes.put("allays", ScreenshotTour::allays);
			scenes.put("elfJourneys", ScreenshotTour::elfJourneys);
			scenes.put("elfEnd", ScreenshotTour::elfEnd);
			scenes.put("lateLooks", ScreenshotTour::lateLooks);
			scenes.put("dreadFeeling", ScreenshotTour::dreadFeeling);
			scenes.put("cortege", ScreenshotTour::cortege);
			scenes.put("dreadRuins", ScreenshotTour::dreadRuins);
			scenes.put("snuffwick", ScreenshotTour::snuffwick);
			scenes.put("jungleLooks", ScreenshotTour::jungleLooks);
			scenes.put("latchwight", ScreenshotTour::latchwight);
			scenes.put("wights", ScreenshotTour::wights);
			scenes.put("dreadGoods", ScreenshotTour::dreadGoods);
			scenes.put("hiddenHungers", ScreenshotTour::hiddenHungers);
			scenes.put("wildsLooks", ScreenshotTour::wildsLooks);
			scenes.put("moved", ScreenshotTour::moved);
			scenes.put("encoreFixes", ScreenshotTour::encoreFixes);
			scenes.put("forestLooks", ScreenshotTour::forestLooks);
			scenes.put("plainsLooks", ScreenshotTour::plainsLooks);
			scenes.put("faces", ScreenshotTour::faces);
			scenes.put("feet", ScreenshotTour::feet);
			scenes.put("smallGrazers", ScreenshotTour::smallGrazers);
			scenes.put("woods", ScreenshotTour::woods);
			scenes.put("jungle", ScreenshotTour::jungle);
			scenes.put("river", ScreenshotTour::river);
			scenes.put("trunks", ScreenshotTour::trunks);
			scenes.put("beavers", ScreenshotTour::beavers);
			scenes.put("dappled", ScreenshotTour::dappled);
			scenes.put("elfLanterns", ScreenshotTour::elfLanterns);
			scenes.put("bigBeasts", ScreenshotTour::bigBeasts);
			scenes.put("dogs", ScreenshotTour::dogs);
			scenes.put("newDogs", ScreenshotTour::newDogs);
			scenes.put("newPets", NewPetsScene::tour);
			scenes.put("houseElves", ScreenshotTour::houseElves);
			scenes.put("wildfire", ScreenshotTour::wildfire);
			scenes.put("pets", ScreenshotTour::pets);
			scenes.put("homePets", ScreenshotTour::homePets);
			scenes.put("oceanAnimals", ScreenshotTour::oceanAnimals);
			scenes.put("seaTour", ScreenshotTour::seaTour);
			scenes.put("openSea", ScreenshotTour::openSea);
			scenes.put("deepSquid", ScreenshotTour::deepSquid);
			scenes.put("whales", ScreenshotTour::whales);
			scenes.put("coastLife", ScreenshotTour::coastLife);
			scenes.put("seaScenery", ScreenshotTour::seaScenery);
			scenes.put("desertScenery", DesertScenery::tour);
			scenes.put("dryLife", DryLifeScene::tour);
			scenes.put("deathRoll", ScreenshotTour::deathRoll);
			scenes.put("riverAnimals", ScreenshotTour::riverAnimals);
			scenes.put("forestAnimals", ScreenshotTour::forestAnimals);
			scenes.put("jungleAnimals", ScreenshotTour::jungleAnimals);
			scenes.put("desertAnimals", ScreenshotTour::desertAnimals);
			scenes.put("shoulderPets", ScreenshotTour::shoulderPets);
			scenes.put("savanna", ScreenshotTour::savanna);
			scenes.put("kingdom", ScreenshotTour::kingdom);
			scenes.put("medieval", ScreenshotTour::medieval);
			scenes.put("works", ScreenshotTour::works);
			scenes.put("shelves", ScreenshotTour::shelves);
			scenes.put("readyMade", ScreenshotTour::readyMade);
			// TOUR=kingdom,medieval photographs only those scenes.
			String wanted = System.getenv("TOUR");
			if (wanted != null && wanted.contains("medievalTown")) {
				// Stands on the same plots as the plain town, so the two are never in one run.
				scenes.remove("kingdom");
				scenes.put("medievalTown", ScreenshotTour::medievalTown);
			}
			if (wanted != null && !wanted.isBlank()) {
				List<String> chosen = List.of(wanted.split(","));
				if (!scenes.keySet().containsAll(chosen)) {
					throw new IllegalArgumentException("TOUR names a scene that is not one of " + scenes.keySet());
				}
				scenes.keySet().retainAll(chosen);
			}
			scenes.values().forEach(scene -> scene.accept(tour));
		}
	}

	private static void blocks(Tour tour) {
		String[] states = {"vailor_machina:cinderwheel[facing=north,lit=false]", "vailor_machina:cinderwheel[facing=north,lit=true]",
				"vailor_machina:gristjaw[facing=north,lit=false]", "vailor_machina:gristjaw[facing=north,lit=true]",
				"vailor_arcana:ritual_altar[lit=false]", "vailor_arcana:ritual_altar[lit=true]", "vailor_arcana:offering_pedestal"};
		tour.stand(0, 1.2, 0, 0, 20);
		for (int i = 0; i < states.length; i++) {
			tour.run("setblock %d %d 5 %s".formatted(6 - i * 2, GROUND, states[i]));
		}
		tour.shoot("blocks", 8);
	}

	private static void crops(Tour tour) {
		tour.stand(100, 0.6, 0, 0, 25);
		for (int i = 0; i < 4; i++) {
			int x = 103 - i * 2;
			tour.run("setblock %d %d 4 minecraft:farmland[moisture=7]".formatted(x, GROUND - 1),
					"setblock %d %d 4 vailor_harvest:wickroot_crop[age=%d]".formatted(x, GROUND, i));
		}
		tour.shoot("wickroot_stages", 10);
	}

	private static void thrumhorns(Tour tour) {
		tour.stand(200, 0.4, 0, 0, 10);
		tour.run("summon vailor_wilds:thrumhorn 202.5 %d 5 {NoAI:1b,Rotation:[180f,0f]}".formatted(GROUND),
				"summon vailor_wilds:thrumhorn 199.5 %d 5 {NoAI:1b,Rotation:[90f,0f]}".formatted(GROUND),
				"summon vailor_wilds:thrumhorn 197 %d 4 {NoAI:1b,Age:-20000,Rotation:[135f,0f]}".formatted(GROUND));
		tour.shoot("thrumhorns", 20);
	}

	private static void tarrier(Tour tour) {
		tour.stand(300, 0.2, 0, 0, 5);
		tour.run("summon vailor_dread:tarrier 301.5 %d 5 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]}".formatted(GROUND),
				"summon vailor_dread:tarrier 298.5 %d 5 {NoAI:1b,PersistenceRequired:1b,Rotation:[90f,0f]}".formatted(GROUND));
		tour.shoot("tarrier_day", 20);
		tour.run("time set 18000");
		tour.shoot("tarrier_night", 20);
	}

	private static void ritual(Tour tour) {
		tour.stand(400, 4, -6, 0, 35);
		String[] offerings = {"bread", "candle", "coal", "white_wool"};
		int[][] pedestals = {{0, -3}, {3, 0}, {0, 3}, {-3, 0}};
		tour.run("setblock 400 %d 0 vailor_arcana:ritual_altar".formatted(GROUND));
		for (int i = 0; i < 4; i++) {
			int x = 400 + pedestals[i][0];
			int z = pedestals[i][1];
			tour.run("setblock %d %d %d vailor_arcana:offering_pedestal{offering:{id:\"minecraft:%s\",count:1}}"
					.formatted(x, GROUND, z, offerings[i]));
		}
		for (int[] light : new int[][] {{2, -2}, {2, 2}, {-2, 2}, {-2, -2}}) {
			tour.run("setblock %d %d %d minecraft:lantern".formatted(400 + light[0], GROUND, light[1]));
		}
		tour.shoot("ritual_ready", 20);
		tour.world.getServer().runOnServer(server ->
				Wards.raise(server.overworld(), new BlockPos(400, GROUND, 0), 12, 12000));
		tour.stand(400, 0, -22, 0, 0);
		tour.shoot("ward_from_outside", 40);
		tour.stand(400, 0, -5, 180, 0);
		tour.shoot("ward_from_inside", 40);
	}

	private static void menus(Tour tour) {
		tour.run("time set 6000");
		tour.stand(500, 0, 0, 0, 0);
		tour.run("setblock 500 %d 3 vailor_machina:cinderwheel".formatted(GROUND),
				"setblock 501 %d 3 vailor_machina:gristjaw".formatted(GROUND),
				"item replace block 500 %d 3 container.0 with minecraft:coal 32".formatted(GROUND),
				"item replace block 501 %d 3 container.0 with minecraft:raw_iron 16".formatted(GROUND));
		tour.context.waitTicks(320);
		tour.open(new BlockPos(500, GROUND, 3));
		tour.shoot("menu_cinderwheel", 10);
		tour.open(new BlockPos(501, GROUND, 3));
		tour.shoot("menu_gristjaw", 10);

		tour.run("setblock 503 %d 3 minecraft:chest".formatted(GROUND));
		List<String> items = BuiltInRegistries.ITEM.keySet().stream()
				.filter(id -> id.getNamespace().startsWith("vailor_")).map(Object::toString).sorted().toList();
		for (int i = 0; i < items.size(); i++) {
			tour.run("item replace block 503 %d 3 container.%d with %s".formatted(GROUND, i, items.get(i)));
		}
		tour.open(new BlockPos(503, GROUND, 3));
		tour.shoot("item_icons", 10);
		tour.context.setScreen(() -> null);
	}

	private static void horrors(Tour tour) {
		tour.run("time set 6000");
		tour.stand(600, 0.4, 0, 0, 8);
		String semblant = "summon vailor_dread:semblant %s %d %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String[] shapes = {"cow", "pig", "sheep"};
		for (int i = 0; i < shapes.length; i++) {
			tour.run(semblant.formatted(605.5 - i * 2.5, GROUND, "6", 200, ",shape:{type:\"minecraft:" + shapes[i] + "\"}"));
		}
		tour.run(semblant.formatted("598", GROUND, "6", 200, ",shape:{type:\"minecraft:cow\"},disguise_stage:\"SHEDDING\",disguise_time:1.0d"));
		tour.run(semblant.formatted("595", GROUND, "5", 200, ",disguise_stage:\"HUNTING\""));
		tour.shoot("semblant_shapes", 20);
		tour.stand(700, 1, -2, 0, 12);
		tour.run("fill 692 %d 1 708 %d 9 minecraft:water".formatted(GROUND - 2, GROUND - 1));
		String undermire = "summon vailor_dread:undermire %s -61.0 5.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[180f,0f]%s}";
		tour.run(undermire.formatted("705.5", ""),
				undermire.formatted("700.5", ",lurk_stage:\"RISING\",lurk_time:0.1d,lurk_certainty:80d,lurk_target:[700.5d,-61d,2.5d]"),
				undermire.formatted("695.5", ",lurk_stage:\"SPENT\",lurk_time:2.0d"));
		tour.shoot("undermire", 20);
	}

	private static void kitchen(Tour tour) {
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.stand(800, 1.6, 0, 0, 24);
		String[] stations = {"hearthpot[contents=raw]", "hearthpot[contents=cooked]", "skillet", "clay_oven[facing=north,lit=true]"};
		for (int i = 0; i < stations.length; i++) {
			int x = 803 - i * 2;
			tour.run("setblock %d %d 4 minecraft:campfire".formatted(x, GROUND), "setblock %d %d 4 vailor_harvest:%s".formatted(x, GROUND + 1, stations[i]));
		}
		tour.run("setblock 805 %d 3 vailor_harvest:cutting_board".formatted(GROUND));
		String[] feasts = {"harvest_roast", "stuffed_pumpkin", "fishers_platter", "honey_layer_cake"};
		for (int i = 0; i < feasts.length; i++) {
			tour.run("setblock %d %d 2 vailor_harvest:%s[taken=%d]".formatted(803 - i * 2, GROUND, feasts[i], i));
		}
		tour.shoot("kitchen", 20);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	private static void fields(Tour tour) {
		tour.stand(900, 2, -1, 0, 30);
		String[] crops = {"onion", "cabbage", "tomato", "chilli", "corn"};
		for (int row = 0; row < crops.length; row++) {
			for (int age = 0; age < 4; age++) {
				int x = 904 - row * 2;
				tour.run("setblock %d %d %d minecraft:farmland[moisture=7]".formatted(x, GROUND - 1, 2 + age),
						"setblock %d %d %d vailor_harvest:%s_crop[age=%d]".formatted(x, GROUND, 2 + age, crops[row], age));
			}
		}
		tour.shoot("crops", 10);
	}

	private static void machinery(Tour tour) {
		tour.stand(1000, 2.5, -3, 0, 10);
		String m = "vailor_machina:";
		tour.run("setblock 1000 %d 9 %smill_hub[facing=north]".formatted(GROUND + 5, m),
				"setblock 1000 %d 10 %sshaft[axis=z]".formatted(GROUND + 5, m),
				"fill 1000 %d 9 1000 %d 9 %ssail[axis=z,upright=true]".formatted(GROUND + 6, GROUND + 9, m),
				"fill 1000 %d 9 1000 %d 9 %ssail[axis=z,upright=true]".formatted(GROUND + 1, GROUND + 4, m),
				"fill 1001 %d 9 1004 %d 9 %ssail[axis=z,upright=false]".formatted(GROUND + 5, GROUND + 5, m),
				"fill 996 %d 9 999 %d 9 %ssail[axis=z,upright=false]".formatted(GROUND + 5, GROUND + 5, m));
		tour.shoot("windmill", 60);
		tour.stand(1100, 1.2, 0, 0, 18);
		tour.run("setblock 1103 %d 4 %scinderwheel".formatted(GROUND, m),
				"item replace block 1103 %d 4 container.0 with minecraft:coal 8".formatted(GROUND),
				"setblock 1102 %d 4 %sclutch[axis=x]".formatted(GROUND, m),
				"setblock 1101 %d 4 %ssmall_gear[axis=x]".formatted(GROUND, m),
				"setblock 1100 %d 4 %sshaft[axis=x]".formatted(GROUND, m),
				"setblock 1099 %d 4 %sgristjaw".formatted(GROUND, m),
				"item replace block 1099 %d 4 container.0 with minecraft:raw_iron 8".formatted(GROUND),
				"setblock 1101 %d 5 %slarge_gear[axis=x]".formatted(GROUND + 1, m),
				"setblock 1100 %d 5 %sshaft[axis=x]".formatted(GROUND + 1, m),
				"setblock 1096 %d 4 %smillstone".formatted(GROUND, m),
				"setblock 1096 %d 4 %sshaft[axis=y]".formatted(GROUND + 1, m),
				"setblock 1096 %d 4 %shand_crank[facing=up]".formatted(GROUND + 2, m));
		tour.shoot("gears", 60);
	}

	private static void plants(Tour tour) {
		String[] small = {"lavender", "bluebell", "heather", "snowdrop", "edelweiss", "moth_orchid", "tiger_orchid", "clover", "bracken",
				"moss_campion", "gorse", "dog_rose", "hydrangea", "fly_agaric", "ink_cap", "ghost_pipe"};
		tour.stand(1200, 1.4, -1, 0, 25);
		for (int i = 0; i < small.length; i++) {
			tour.run("setblock %d %d %d vailor_wilds:%s".formatted(1204 - i % 8, GROUND, 2 + i / 8 * 2, small[i]));
		}
		String[] tall = {"foxglove", "fireweed", "red_hot_poker", "bird_of_paradise"};
		for (int i = 0; i < tall.length; i++) {
			tour.run("setblock %d %d 6 vailor_wilds:%s[half=lower]".formatted(1203 - i * 2, GROUND, tall[i]),
					"setblock %d %d 6 vailor_wilds:%s[half=upper]".formatted(1203 - i * 2, GROUND + 1, tall[i]));
		}
		tour.shoot("plants", 10);
		String[] trees = {"willow", "palm", "baobab"};
		for (int i = 0; i < trees.length; i++) {
			int x = 1300 + i * 100;
			tour.stand(x, 5, -14, 0, 0);
			tour.run("fill %d %d -2 %d %d 2 %s".formatted(x - 2, GROUND - 1, x + 2, GROUND - 1, i == 1 ? "minecraft:sand" : "minecraft:grass_block"),
					"place feature vailor_wilds:%s %d %d 0".formatted(trees[i], x, GROUND));
			tour.shoot("tree_" + trees[i], 20);
		}
	}

	private static void waterAnimals(Tour tour) {
		tour.stand(1700, 1.5, -2, 0, 20);
		tour.run("fill 1690 %d 4 1710 %d 14 minecraft:water".formatted(GROUND - 3, GROUND - 1),
				"summon vailor_wilds:alligator 1702.5 %d 2.5 {NoAI:1b,Rotation:[120f,0f]}".formatted(GROUND),
				"summon vailor_wilds:alligator 1697 -60.6 6 {NoAI:1b,Rotation:[160f,0f]}");
		tour.shoot("alligators", 20);
		tour.run("fill 1790 -63 0 1810 -52 14 minecraft:glass", "fill 1791 -62 0 1809 -53 13 minecraft:water");
		tour.stand(1800, 2.5, 2, 0, 0);
		tour.run("summon vailor_wilds:great_white_shark 1803 -58 8 {NoAI:1b,Rotation:[120f,0f]}",
				"summon vailor_wilds:hammerhead_shark 1797 -57 8 {NoAI:1b,Rotation:[220f,0f]}");
		tour.shoot("sharks", 20);
	}

	private static void wildfire(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Wildfires at rest"));
		tour.shoot("wildfires", 40);
		tour.runAsPlayer(section(file, "# -- Wildfire, its wave"));
		tour.shoot("wildfire_wave_1", 65);
		for (int i = 2; i <= 9; i++) {
			tour.shoot("wildfire_wave_" + i, 4);
		}
		tour.runAsPlayer(section(file, "# -- Wildfire, its volley"));
		tour.shoot("wildfire_volley_1", 70);
		for (int i = 2; i <= 5; i++) {
			tour.shoot("wildfire_volley_" + i, 8);
		}
	}

	private static void encoreGiants(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Barnacle at rest"));
		tour.shoot("barnacle", 60);
		tour.runAsPlayer(section(file, "# -- Barnacle, its trick"));
		tour.shoot("barnacle_pull_1", 20);
		for (int i = 2; i <= 6; i++) {
			tour.shoot("barnacle_pull_" + i, 12);
		}
		tour.run("gamemode creative @a", "effect clear @a");
		tour.runAsPlayer(section(file, "# -- Great Hungers"));
		tour.shoot("great_hungers", 40);
		tour.runAsPlayer(section(file, "# -- Great Hunger, its trick"));
		for (int i = 1; i <= 5; i++) {
			tour.shoot("great_hunger_bite_" + i, 9);
		}
		wildfire(tour);
	}

	private static void encoreFixes(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"hidden_hungers", "# -- Great Hungers hidden in five"}, {"great_hungers", "# -- Great Hungers"}, {"rascals", "# -- Rascals: hiding"},
				{"rascal_points", "# -- Rascal, its trick"}, {"wildfires", "# -- Wildfires at rest"}, {"iceologer", "# -- Iceologer at rest"},
				{"glare", "# -- Glare, content"}, {"barnacle", "# -- Barnacle at rest"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], scene[0].equals("rascal_points") ? 20 : 60);
		}
		Path mills = Path.of("../../../../machina/art/photo-commands-mills.txt");
		tour.runAsPlayer(section(mills, "# -- Log stocks"));
		tour.shoot("mill_tower", 60);
		tour.runAsPlayer(section(mills, "# -- Half built"));
		tour.shoot("mill_fault", 60);
	}

	private static void wildsLooks(Tour tour) {
		Path file = Path.of("../../../../wilds/art/photo-commands-looks.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"look_bears", "# -- Bears and a cub"},
				{"look_riders", "# -- Bear and moose with riders"},
				{"look_moose", "# -- Moose bull"},
				{"look_deer_boar", "# -- Deer and boar"},
				{"look_small", "# -- Raccoon, skunk"},
				{"look_birds", "# -- Owls, eagle"},
				{"look_lions", "# -- Pride of lions"},
				{"look_zebras", "# -- Zebras"},
				{"look_hyenas", "# -- Hyenas"},
				{"look_rhinos", "# -- Rhino and calf"},
				{"look_elephants", "# -- Elephant, matriarch"},
				{"look_elephant_rider", "# -- Elephant with rider"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 40);
		}
	}

	private static void goldenMilk(Tour tour) {
		tour.run("time set 6000", "weather clear");
		tour.runAsPlayer(section(Path.of("../../../../encore/art/photo-commands.txt"), "# -- Moobloom after the visit"));
		tour.shoot("golden_milk", 100);
	}

	private static void jungleLooks(Tour tour) {
		Path file = Path.of("../../../../wilds/art/photo-commands-looks.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"look_tigers", "# -- Tigers"}, {"look_gorillas", "# -- Gorillas"}, {"look_monkeys", "# -- Monkeys"},
				{"look_shark", "# -- Great white"}, {"look_orcas", "# -- Orcas"}, {"look_humpback", "# -- Humpback"}, {"look_seals", "# -- Seals"},
				{"look_walrus", "# -- Walrus"}, {"look_dogs", "# -- Dogs"}, {"look_small_pets", "# -- Fennec"}, {"look_thrumhorns", "# -- Thrumhorns"},
				{"look_owls", "# -- Owls, eagle"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 40);
		}
	}

	private static void riverLooks(Tour tour) {
		Path file = Path.of("../../../../wilds/art/photo-commands-looks.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"look_hippo", "# -- Hippo and calf"}, {"look_capybara", "# -- Capybaras, otter"}, {"look_piranha", "# -- Piranhas"},
				{"look_roadrunner", "# -- Roadrunner and"}, {"look_snails", "# -- Snails and beetles"}, {"look_small", "# -- Raccoon, skunk"},
				{"look_birds", "# -- Owls, eagle"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 40);
		}
	}

	private static void moved(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands-moved.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"penguins", "# -- Penguins on ice"},
				{"ostriches", "# -- Ostriches"},
				{"ostrich_seat", "# -- The seat"},
				{"vultures", "# -- Vultures"},
				{"vulture_above", "# -- A vulture above"},
				{"crabs", "# -- Crabs"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], scene[0].equals("vulture_above") ? 420 : 40);
		}
	}

	private static void dreadGoods(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands-signs.txt");
		tour.run("time set 6000", "weather clear");
		String[][] scenes = {{"dread_items", "# -- Every item in frames"}, {"dread_worn", "# -- Cloak and boots"},
				{"dread_chimes", "# -- Chime in its four"}, {"dread_salt", "# -- Salt: a ring"},
				{"dread_traces", "# -- The traces on the ground"}, {"dread_traces_wall", "# -- The traces on walls"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], scene[0].equals("dread_chimes") ? 2 : 40);
		}
		tour.runAsPlayer(section(file, "# -- The lens"));
		tour.context.waitTicks(40);
		tour.context.getInput().holdKey(options -> options.keyUse);
		tour.shoot("dread_lens_raised", 20);
		tour.run("tp @a 1620.5 -60 1500.5 0 0");
		tour.shoot("dread_lens_1", 6);
		tour.shoot("dread_lens_2", 30);
		tour.context.getInput().releaseKey(options -> options.keyUse);
		tour.run("kill @e[type=vailor_dread:tarrier]", "gamemode creative @a", "clear @a", "effect clear @a", "time set 6000");
	}

	private static void wights(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands-wights.txt");
		tour.run("clear @a");
		String[][] scenes = {{"wights_tall_1", "# -- Twelve tall ones"}, {"wights_tall_2", "# -- The other six"}, {"wights_crawling", "# -- Crawling ones"},
				{"wights_squatting", "# -- Squatting ones"}, {"latchwights", "# -- Latchwights with"}, {"wights_hunting", "# -- The four side by side"},
				{"wights_night", "# -- The same four"}, {"latchwight_let_in", "# -- Latchwight let in"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 40);
		}
		// Alive, in a wood at night: whatever it does, it does by itself.
		tour.run("gamerule spawn_mobs false", "time set 18000", "tp @a 1300.5 -60 1300.5 0 0", "fillbiome 1270 -64 1270 1330 -40 1345 minecraft:dark_forest");
		tour.context.waitTicks(20);
		for (int i = 0; i < 40; i++) {
			int x = 1276 + (i % 8) * 7 + (i * 5) % 3;
			int z = 1286 + (i / 8) * 9 + (i * 7) % 4;
			if (Math.abs(x - 1300) + Math.abs(z - 1300) > 5) {
				tour.run("fill %d -60 %d %d -52 %d minecraft:oak_log".formatted(x, z, x, z), "fill %d -53 %d %d -51 %d minecraft:oak_leaves keep".formatted(x - 3, z - 3, x + 3, z + 3));
			}
		}
		tour.run("effect give @a minecraft:night_vision infinite 0 true", "effect give @a minecraft:resistance infinite 4 true", "gamemode survival @a",
				"summon vailor_dread:tall_wight 1300.5 -60 1325.5 {look:3}");
		for (int i = 1; i <= 8; i++) {
			tour.context.waitTicks(40);
			tour.run("execute as @a at @s facing entity @e[type=vailor_dread:tall_wight,limit=1,sort=nearest] eyes run tp @s ~ ~ ~ ~ ~");
			tour.shoot("wight_stalks_" + i, 3);
			tour.run("execute as @a at @s run tp @s ~ ~ ~ ~120 0");
		}
		tour.run("kill @e[type=vailor_dread:tall_wight]", "gamemode creative @a", "effect clear @a", "gamerule spawn_mobs true", "time set 6000");
	}

	private static void latchwight(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands.txt");
		tour.run("gamemode creative @a", "tp @a 807.5 -60 612.5");
		tour.context.waitTicks(20);
		tour.runAsPlayer(section(file, "# -- Latchwight waiting"));
		view(tour, "latchwight_street", "807.5 -59 612 150 5");
		view(tour, "latchwight_face", "802.5 -59 608 -90 0");
		tour.run("kill @e[type=vailor_dread:latchwight]");
		tour.runAsPlayer(section(file, "# -- Latchwight let in"));
		view(tour, "latchwight_inside", "809.5 -58.5 602 115 5");
		tour.runAsPlayer(section(file, "# -- Latchwight in plain daylight"));
		view(tour, "latchwight_front", "826.5 -59 610 180 0");
		view(tour, "latchwight_side", "832 -59 604.5 90 0");
		tour.run("kill @e[type=vailor_dread:latchwight]");
	}

	private static void snuffwick(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands.txt");
		tour.run("gamemode creative @a", "tp @a 845.5 -59 610.5 180 0");
		tour.context.waitTicks(20);
		tour.runAsPlayer(section(file, "# -- Snuffwick: three"));
		view(tour, "snuffwick_hall", "845.5 -59 610.5 180 0");
		view(tour, "snuffwick_near", "845.5 -59.6 603.8 180 12");
		tour.runAsPlayer(section(file, "# -- Snuffwick by its embers"));
		view(tour, "snuffwick_embers", "845.5 -59.4 607.5 180 -5");
		tour.runAsPlayer(section(file, "# -- Snuffwick drawing"));
		view(tour, "snuffwick_day", "866.5 -59.3 606 180 8");
		tour.runAsPlayer(section(file, "# -- Lights before"));
		view(tour, "snuffwick_lights", "885.5 -58.6 606 180 0");
		tour.run("kill @e[type=vailor_dread:snuffwick]", "time set 6000");
	}

	private static void dreadRuins(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands-signs.txt");
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 1750.5 -58 1489.5 0 8");
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(file, "# -- The three ruins"));
		view(tour, "ruin_camp", "1713.5 -58 1489.5 0 8");
		view(tour, "ruin_camp_inside", "1712.5 -60 1501.5 -20 12");
		view(tour, "ruin_shrine", "1752.5 -60 1496.5 -23 -5");
		view(tour, "ruin_shrine_inside", "1755.5 -60 1500.5 0 5");
		view(tour, "ruin_shrine_behind", "1755.5 -58 1507.5 180 25");
		view(tour, "ruin_cellar", "1790.5 -52 1490.5 0 22");
		view(tour, "ruin_cellar_door", "1787.5 -59 1499.5 -50 8");
		view(tour, "ruin_cellar_bed", "1791.5 -59 1503.5 70 18");
		view(tour, "ruin_cellar_barrel", "1788.5 -59 1503.5 -68 15");
		tour.run("effect clear @a");
		tour.runAsPlayer(section(file, "# -- The pages and the book"));
		view(tour, "book_items", "1830.5 -60 1503.5 0 -5");
		tour.run("tp @a 1830.5 -60 1502.5 180 -30");
		tour.context.waitTicks(10);
		tour.context.getInput().pressKey(options -> options.keyUse);
		tour.shoot("book_open_1", 20);
		tour.context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN);
		tour.shoot("book_open_2", 10);
		tour.context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN);
		tour.shoot("book_open_3", 10);
		tour.context.setScreen(() -> null);
		tour.run("clear @a", "time set 6000");
	}

	private static void cortege(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands.txt");
		tour.run("gamemode creative @a", "tp @a 912.5 -59 606 180 5");
		tour.context.waitTicks(20);
		tour.runAsPlayer(section(file, "# -- Cortege: seven"));
		view(tour, "cortege_line", "912.5 -59 606 180 5");
		view(tour, "cortege_along", "920.5 -59.4 603.5 125 5");
		tour.runAsPlayer(section(file, "# -- Cortege by their lanterns"));
		view(tour, "cortege_lanterns", "912.5 -59 609 180 3");
		tour.runAsPlayer(section(file, "# -- Cortege, one passing"));
		view(tour, "cortege_day", "936.5 -59 605 180 5");
		tour.run("kill @e[type=vailor_dread:cortege]", "time set 6000");
	}

	private static void dreadFeeling(Tour tour) {
		Path file = Path.of("../../../../dread/art/photo-commands-signs.txt");
		tour.run("gamemode creative @a", "weather clear");
		tour.runAsPlayer(section(file, "# -- The door bar"));
		view(tour, "bar_inside", "1871.5 -60 1503.5 0 12");
		view(tour, "bar_outside", "1871.5 -60 1513.5 180 12");
		tour.runAsPlayer(section(file, "# -- The steadfast candle"));
		view(tour, "candle_steadfast", "1901.5 -60 1503.5 0 20");
		tour.context.setScreen(() -> new net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen(null, net.minecraft.client.Minecraft.getInstance().options));
		tour.context.getInput().setCursorPos(640, 360);
		tour.context.getInput().scroll(-200);
		tour.shoot("feeling_setting", 20);
		tour.context.setScreen(() -> null);
		tour.runAsPlayer(section(file, "# -- The feeling"));
		tour.shoot("feeling_0", 10);
		tellDread(tour, "0");
		for (int dread : new int[] {40, 50, 75, 100}) {
			tour.context.waitFor(client -> dread(client) >= dread, 2400);
			// At 50 the first breath stands before the eyes after six ticks; the edges need longer to follow.
			tour.shoot("feeling_" + dread, dread == 50 ? 6 : 40);
			tellDread(tour, "" + dread);
		}
		tour.run("time set 6000");
		tour.shoot("feeling_day", 40);
		tour.run("time set 18000");
		feel(tour, "OFF");
		tour.shoot("feeling_off", 200);
		tellDread(tour, "off");
		feel(tour, "FULL");
		tour.shoot("feeling_full_again", 200);
		tour.run("gamemode creative @a", "kill @e[type=vailor_dread:tarrier]", "time set 6000");
	}

	private static double dread(net.minecraft.client.Minecraft client) {
		try {
			Object dread = Class.forName("com.vailor.dread.infrastructure.PlayerDread").getMethod("of", net.minecraft.world.entity.player.Player.class).invoke(null, client.player);
			return (double) dread.getClass().getMethod("value").invoke(dread);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void tellDread(Tour tour, String when) {
		tour.context.runOnClient(client -> {
			try {
				Object dread = Class.forName("com.vailor.dread.infrastructure.PlayerDread").getMethod("of", net.minecraft.world.entity.player.Player.class).invoke(null, client.player);
				var edges = Class.forName("com.vailor.dread.client.FeltDread").getDeclaredField("edges");
				edges.setAccessible(true);
				System.out.println("DREAD at " + when + ": " + dread + ", edges " + edges.get(null) + ", difficulty " + client.level.getDifficulty()
						+ ", mode " + client.gameMode.getPlayerMode());
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	/** By name, so that the pack's tests need none of Dread's client code to compile. */
	private static void feel(Tour tour, String how) {
		tour.context.runOnClient(client -> {
			try {
				Object feeling = Enum.valueOf(Class.forName("com.vailor.dread.domain.Feeling").asSubclass(Enum.class), how);
				@SuppressWarnings("unchecked")
				var button = (net.minecraft.client.OptionInstance<Object>) Class.forName("com.vailor.dread.client.FeelingOption").getField("BUTTON").get(null);
				button.set(feeling);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	private static void lateLooks(Tour tour) {
		Path file = Path.of("../../../../wilds/art/photo-commands-looks.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Hammerhead shark, out of the water to be seen"));
		tour.shoot("look_hammerhead", 60);
		tour.runAsPlayer(section(file, "# -- Late changes"));
		tour.shoot("look_late", 40);
	}

	private static void guidePlans(Tour tour) {
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 1700.5 -60 1702.5 0 10");
		tour.context.waitTicks(40);
		tour.context.getInput().resizeWindow(1720, 1130);
		page(tour, "plan_hand", "machina", 3, 745);
		page(tour, "plan_water", "machina", 8, 745);
		page(tour, "plan_sails", "machina", 9, 1335);
		page(tour, "plan_windmill", "machina", 10, 745);
		page(tour, "plan_gears", "machina", 4, 1335);
		for (int turns = 5; turns < 20; turns++) {
			page(tour, "wilds_" + turns, "wilds", turns, 0);
		}
		for (int turns = 1; turns < 12; turns++) {
			page(tour, "encore_" + turns, "encore", turns, 0);
		}
		tour.context.setScreen(() -> null);
		tour.context.getInput().resizeWindow(1280, 720);
	}

	private static void guide(Tour tour) {
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 1700.5 -60 1702.5 0 10");
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(Path.of("../../../../guide/art/photo-commands.txt"), "# -- The closed book"));
		tour.shoot("guide_closed", 25);
		tour.context.getInput().pressKey(options -> options.keyUse);
		tour.context.waitTicks(10);
		tour.context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_HOME);
		tour.shoot("guide_small_window", 10);
		tour.context.getInput().resizeWindow(1720, 1130);
		tour.context.waitTicks(5);
		tour.shoot("guide_contents", 10);
		page(tour, "guide_household", "household", 0, 0);
		page(tour, "guide_shackles", "household", 3, 0);
		page(tour, "guide_hearthpot", "harvest", 4, 0);
		page(tour, "guide_creature", "wilds", 12, 0);
		tour.shoot("guide_creature_turned", 40);
		page(tour, "guide_tall", "wilds", 10, 0);
		page(tour, "guide_encore", "encore", 11, 0);
		page(tour, "guide_plan_first", "machina", 3, 0);
		page(tour, "guide_plan_water", "machina", 8, 745);
		page(tour, "guide_plan_windmill", "machina", 10, 745);
		page(tour, "guide_plan_gears", "machina", 4, 1335);
		page(tour, "guide_dread", "dread", 2, 0);
		page(tour, "guide_together", "together", 2, 0);
		tour.context.setScreen(() -> null);
		tour.context.getInput().resizeWindow(1280, 720);
	}

	/** Opens a chapter, turns pages, and clicks the small arrow of a plan until its last step stands there. */
	private static void page(Tour tour, String name, String chapter, int turns, int arrow) {
		tour.context.setScreen(() -> null);
		tour.runAsPlayer("guide " + chapter);
		tour.context.waitTicks(10);
		for (int turn = 0; turn < turns; turn++) {
			tour.context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
			tour.context.waitTicks(1);
		}
		for (int step = 0; arrow > 0 && step < 3; step++) {
			tour.context.getInput().setCursorPos(arrow, 622);
			tour.context.waitTicks(1);
			tour.context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
			tour.context.waitTicks(2);
		}
		tour.context.getInput().setCursorPos(5, 5);
		tour.shoot(name, 15);
	}

	/** Pages of the book that changed after the great photo run: all about elves, and the gears. */
	/** The swamp golem as a mound: on its page, and in the world from the moment it appears. */
	private static void mound(Tour tour) {
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.runAsPlayer(section(Path.of("../../../../stonewake/art/photo-commands.txt"), "# -- 11."));
		for (int i = 1; i <= 5; i++) {
			tour.shoot("mound_" + i, i == 1 ? 1 : 10);
		}
		tour.context.getInput().resizeWindow(1720, 1130);
		page(tour, "mound_page", "stonewake", 9, 0);
		tour.context.setScreen(() -> null);
		tour.context.getInput().resizeWindow(1280, 720);
	}

	/** The nine obsidian golems: each size in a row, all beside the game's own, at rest, and by night. */
	private static void horned(Tour tour) {
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		String[][] looks = {{"small_obsidian_golem", "kid", "cube", "ramling"}, {"obsidian_golem", "bull", "stack", "ram"}, {"great_obsidian_golem", "longhorn", "yoke", "demon"}};
		double[] apart = {1.5, 2.2, 3.6}, off = {3, 4.6, 7.2};
		for (int size = 0; size < 3; size++) {
			int x = 12100 + 40 * size;
			for (int turn = 0; turn < 3; turn++) {
				int z = 9600 + 30 * turn;
				tour.runAsPlayer("tp @s %s -60 %s 0 6".formatted(x + 0.5, z + 0.5));
				for (int i = 0; i < 3; i++) {
					tour.runAsPlayer("summon vailor_stonewake:%s %s -60 %s {NoAI:1b,look:\"%s\",order:\"%s\",Rotation:[%sf,0f]}".formatted(looks[size][0], x + 0.5 + (1 - i) * apart[size], z + 0.5 + off[size],
							looks[size][i + 1], turn == 2 ? "REST" : "HOME", turn == 1 ? 0 : 200 - 20 * i));
				}
				tour.shoot("horned_" + looks[size][0] + "_" + new String[] {"front", "back", "rest"}[turn], 40);
			}
		}
		tour.runAsPlayer("tp @s 12250.5 -60 9600.5 0 4");
		String[] row = {"minecraft:copper_golem", "vailor_stonewake:small_obsidian_golem", "minecraft:snow_golem", "vailor_stonewake:obsidian_golem", "minecraft:iron_golem", "vailor_stonewake:great_obsidian_golem"};
		double[] at = {5.4, 3.8, 2.2, 0.4, -2, -5};
		for (int i = 0; i < row.length; i++) {
			tour.runAsPlayer("summon %s %s -60 9609.5 {NoAI:1b,Rotation:[180f,0f]}".formatted(row[i], 12250.5 + at[i]));
		}
		tour.shoot("horned_beside_the_games", 40);
		tour.run("time set 18000");
		tour.shoot("horned_night", 40);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Of each size one that is whole, on the left, and one whose cracks close and shine. */
	private static void healing(Tour tour) {
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		String[] looks = {"small_obsidian_golem", "cube", "obsidian_golem", "bull", "great_obsidian_golem", "demon"};
		double[] apart = {0.9, 1.2, 2}, off = {3, 4, 7};
		for (int size = 0; size < 3; size++) {
			int x = 12300 + 30 * size;
			tour.runAsPlayer("tp @s %s -60 9700.5 0 8".formatted(x + 0.5));
			for (int side : new int[] {1, -1}) {
				tour.runAsPlayer("summon vailor_stonewake:%s %s -60 %s {look:\"%s\",order:\"REST\",Health:%s,Rotation:[180f,0f]}".formatted(looks[2 * size], x + 0.5 + side * apart[size], 9700.5 + off[size],
						looks[2 * size + 1], side == 1 ? "160f" : "5f"));
			}
			tour.run("time set 2000");
			for (int i = 1; i <= 3; i++) {
				tour.shoot("healing_" + looks[2 * size] + "_day_" + i, i == 1 ? 60 : 12);
			}
			tour.run("time set 18000");
			tour.shoot("healing_" + looks[2 * size] + "_night", 40);
		}
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Metallurgy: ores, metal blocks, the bloomery and the crucible at work, gear worn and hung up. */
	private static void metals(Tour tour) {
		String m = "vailor_machina:";
		String[] metals = {"tin", "nickel", "silver"}, alloys = {"bronze", "rose_gold", "sterling_silver"};
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());

		tour.runAsPlayer("tp @s 12400.5 -60 9600.5 0 0");
		tour.run("fill 12395 -60 9605 12405 -56 9606 minecraft:stone", "fill 12395 -60 9605 12405 -59 9606 minecraft:deepslate");
		for (int i = 0; i < 3; i++) {
			int x = 12403 - 3 * i;
			tour.run("fill %d -58 9605 %d -57 9605 %s%s_ore".formatted(x - 1, x, m, metals[i]), "fill %d -60 9605 %d -59 9605 %sdeepslate_%s_ore".formatted(x - 1, x, m, metals[i]));
		}
		tour.shoot("metals_ores", 40);

		tour.runAsPlayer("tp @s 12440.5 -60 9600.5 0 8");
		for (int i = 0; i < 3; i++) {
			tour.run("setblock %d -60 9605 %s%s_block".formatted(12443 - i, m, metals[i]), "setblock %d -59 9605 %sraw_%s_block".formatted(12443 - i, m, metals[i]),
					"setblock %d -60 9605 %s%s_block".formatted(12440 - i, m, alloys[i]));
		}
		tour.run("fill 12435 -60 9606 12437 -58 9606 %sslag_bricks".formatted(m), "setblock 12436 -60 9605 %sslag_brick_stairs[facing=south]".formatted(m), "setblock 12435 -60 9605 %sslag_brick_wall".formatted(m), "fill 12439 -61 9603 12442 -61 9604 %sslag_gravel".formatted(m));
		tour.shoot("metals_blocks", 40);

		// The bloomery: empty, filled and burning.
		tour.runAsPlayer("tp @s 12480.5 -59 9600.5 0 14");
		String[] states = {"lit=false", "lit=false,layers=8", "lit=true,layers=5"};
		for (int i = 0; i < 3; i++) {
			tour.run("setblock %d -60 9604 %sbloomery[facing=north,half=lower,%s]".formatted(12482 - 2 * i, m, states[i].contains("true") ? "lit=true" : "lit=false"),
					"setblock %d -59 9604 %sbloomery[facing=north,half=upper,%s]".formatted(12482 - 2 * i, m, states[i]));
		}
		tour.shoot("metals_bloomery", 40);
		tour.stand(12480, 2.4, 9601.2, 0, 42);
		tour.shoot("metals_bloomery_top", 20);

		// The crucible, fed by throwing metal in: first the pieces, then the melt.
		tour.stand(12520, 1.9, 9601.4, 0, 38);
		String[][] mixes = {{"minecraft:copper_ingot", m + "tin_ingot"}, {"minecraft:gold_ingot", "minecraft:copper_ingot"}, {m + "silver_ingot", "minecraft:copper_ingot"}};
		for (int i = 0; i < 3; i++) {
			int x = 12522 - 2 * i;
			tour.run("setblock %d -60 9604 minecraft:campfire".formatted(x), "setblock %d -59 9604 %scrucible".formatted(x, m));
			for (int part = 0; part < 2; part++) {
				tour.run("summon item %s -57.9 9604.5 {Item:{id:\"%s\",count:%d}}".formatted(x + 0.5, mixes[i][part], part == 0 ? 6 : 2));
			}
		}
		tour.shoot("metals_crucible_pieces", 15);
		tour.shoot("metals_crucible_half", 260);
		tour.shoot("metals_crucible_melt", 500);
		tour.run("time set 18000");
		tour.shoot("metals_crucible_night", 40);
		tour.run("time set 2000");

		// Worn, with the gear on the wall behind.
		tour.runAsPlayer("tp @s 12560.5 -60 9600.5 0 2");
		tour.run("fill 12553 -60 9607 12567 -55 9607 minecraft:spruce_planks");
		String[] pieces = {"sword", "pickaxe", "axe", "shovel", "hoe", "spear"};
		for (int i = 0; i < 3; i++) {
			double x = 12563.5 - 3 * i;
			tour.run(("summon armor_stand %s -60 9604.5 {ShowArms:1b,NoBasePlate:1b,Rotation:[180f,0f],equipment:{head:{id:\"%s_helmet\"},chest:{id:\"%s_chestplate\"},legs:{id:\"%s_leggings\"},feet:{id:\"%s_boots\"},mainhand:{id:\"%s_sword\"}}}")
					.formatted(x, m + alloys[i], m + alloys[i], m + alloys[i], m + alloys[i], m + alloys[i]));
		}
		tour.shoot("metals_worn", 40);
		tour.runAsPlayer("tp @s 12600.5 -59 9600.5 0 0");
		tour.run("fill 12594 -60 9605 12606 -55 9605 minecraft:spruce_planks");
		for (int i = 0; i < 3; i++) {
			for (int piece = 0; piece < 6; piece++) {
				tour.run("summon item_frame %d %d 9604 {Facing:2b,Item:{id:\"%s_%s\"}}".formatted(12603 - piece, -56 - i, m + alloys[i], pieces[piece]));
			}
		}
		tour.shoot("metals_gear", 40);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.runAsPlayer("give @s %sbronze_pickaxe".formatted(m));
		tour.shoot("metals_in_hand", 40);
	}

	/** The metal items in an inventory, the game's own among them, to see whether they belong together. */
	private static void metalBag(Tour tour) {
		String[] made = {"iron", "steel", "bronze", "sterling_silver", "rose_gold", "blue_gold", "diamond_steel", "netherite", "netherite_bronze"};
		String[] more = {"golden", "red_copper", "silicon_iron", "emerald_silver", "diamond", "netherite_steel", "netherite_silver", "gilded_netherite", "copper"};
		String[] scree = {"iron", "gold", "copper", "tin", "silver", "nickel"};
		String[][] pages = {bag(made, "ingot", "sword", "pickaxe", "chestplate"), bag(more, "axe", "spear", "helmet", "boots"), bag(made, "nugget", "plate", "shovel", "leggings"), new String[36]};
		String[] states = {"%s_scree", "washed_%s_scree", "roasted_%s_scree"};
		String[] beside = {"minecraft:gunpowder", "minecraft:sugar", "minecraft:glowstone_dust"};
		for (int row = 0; row < 3; row++) {
			for (int i = 0; i < 6; i++) {
				pages[3][row * 9 + i] = "vailor_machina:" + states[row].formatted(scree[i]);
			}
			pages[3][row * 9 + 6] = beside[row];
			pages[3][row * 9 + 7] = "vailor_machina:raw_" + scree[3 + row];
			pages[3][row * 9 + 8] = "minecraft:raw_" + scree[row];
		}
		String[] last = {"vailor_machina:slag", "vailor_machina:muddled_metal", "minecraft:flint", "vailor_machina:tin_ingot", "vailor_machina:silver_ingot", "vailor_machina:nickel_ingot",
				"vailor_machina:pig_iron_ingot", "vailor_machina:steel_block", "minecraft:iron_block"};
		System.arraycopy(last, 0, pages[3], 27, 9);
		tour.run("gamemode survival @a", "time set 2000", "weather clear");
		for (int page = 0; page < pages.length; page++) {
			tour.run("clear @a");
			for (int slot = 0; slot < 36; slot++) {
				String item = pages[page][slot];
				if (item != null) {
					tour.run("item replace entity @a " + (slot < 27 ? "inventory." + slot : "hotbar." + (slot - 27)) + " with " + item);
				}
			}
			tour.context.waitTicks(10);
			tour.context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
			tour.context.waitTicks(5);
			// The news of new recipes would lie over the items.
			tour.context.runOnClient(client -> client.gui.toastManager().clear());
			tour.shoot("metalbag_" + (page + 1), 1);
			tour.context.setScreen(() -> null);
		}
		tour.run("clear @a", "gamemode creative @a");
	}

	private static String[] bag(String[] metals, String... pieces) {
		String[] slots = new String[36];
		for (int i = 0; i < 36; i++) {
			String metal = metals[i % 9];
			String piece = pieces[i / 9];
			boolean vanilla = java.util.List.of("iron", "golden", "copper", "diamond", "netherite").contains(metal);
			if (vanilla && (piece.equals("nugget") || piece.equals("plate")) && !metal.equals("iron")) {
				continue;
			}
			slots[i] = (vanilla && !piece.equals("plate") ? "minecraft:" : "vailor_machina:") + metal + "_" + piece;
		}
		return slots;
	}

	/** All ten alloys: worn, hung up, as blocks, as trims on the game's own armor, and in the bag. */
	private static void alloys(Tour tour) {
		String m = "vailor_machina:";
		String[] alloys = {"bronze", "rose_gold", "sterling_silver", "red_copper", "blue_gold", "silicon_iron", "emerald_silver", "netherite_bronze", "netherite_silver", "gilded_netherite"};
		String[] parts = {"head", "helmet", "chest", "chestplate", "legs", "leggings", "feet", "boots"};
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		for (int half = 0; half < 2; half++) {
			int x = 12700 + 40 * half;
			tour.runAsPlayer("tp @s %d.5 -60 9600.5 0 2".formatted(x));
			tour.run("fill %d -60 9607 %d -55 9607 minecraft:spruce_planks".formatted(x - 8, x + 8));
			for (int i = 0; i < 5; i++) {
				String alloy = m + alloys[5 * half + i];
				StringBuilder worn = new StringBuilder("mainhand:{id:\"" + alloy + "_sword\"}");
				for (int p = 0; p < parts.length; p += 2) {
					worn.append(",%s:{id:\"%s_%s\"}".formatted(parts[p], alloy, parts[p + 1]));
				}
				tour.run("summon armor_stand %s -60 9604.7 {ShowArms:1b,NoBasePlate:1b,Rotation:[180f,0f],equipment:{%s}}".formatted(x + 3.7 - 1.6 * i, worn));
			}
			tour.shoot("alloys_worn_" + (half + 1), 40);
		}

		tour.runAsPlayer("tp @s 12800.5 -59 9599.5 0 -8");
		tour.run("fill 12794 -60 9605 12806 -49 9605 minecraft:spruce_planks");
		String[] pieces = {"sword", "pickaxe", "axe", "shovel", "hoe", "spear", "ingot", "nugget"};
		for (int i = 0; i < 10; i++) {
			for (int piece = 0; piece < 8; piece++) {
				tour.run("summon item_frame %d %d 9604 {Facing:2b,Item:{id:\"%s_%s\"}}".formatted(12804 - i, -53 - piece, m + alloys[i], pieces[piece]));
			}
		}
		tour.shoot("alloys_gear", 40);

		tour.runAsPlayer("tp @s 12840.5 -60 9599.5 0 4");
		for (int i = 0; i < 10; i++) {
			tour.run("setblock %d %d 9605 %s%s_block".formatted(12842 - i % 5, i < 5 ? -59 : -60, m, alloys[i]));
		}
		tour.shoot("alloys_blocks", 40);

		String[] trims = {"red_copper", "blue_gold", "emerald_silver", "netherite_bronze", "gilded_netherite"};
		String[] patterns = {"coast", "sentry", "wild", "vex", "spire"};
		tour.runAsPlayer("tp @s 12880.5 -60 9600.5 0 2");
		for (int i = 0; i < 5; i++) {
			StringBuilder worn = new StringBuilder("offhand:{}");
			for (int p = 0; p < parts.length; p += 2) {
				worn.append(",%s:{id:\"%s_%s\",components:{\"minecraft:trim\":{material:\"%s%s\",pattern:\"minecraft:%s\"}}}".formatted(parts[p], i == 4 ? m + "bronze" : "minecraft:iron", parts[p + 1], m, i == 4 ? "bronze" : trims[i], patterns[i]));
			}
			tour.run("summon armor_stand %s -60 9604.2 {NoBasePlate:1b,Rotation:[180f,0f],equipment:{%s}}".formatted(12880.5 + 3.4 - 1.7 * i, worn.toString().replace("offhand:{},", "")));
		}
		tour.shoot("alloys_trims_worn", 40);

		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("gamemode survival @a");
		for (int i = 0; i < 10; i++) {
			tour.run("item replace entity @p hotbar.%d with %s%s_pickaxe".formatted(Math.min(i, 8), m, alloys[i]), "item replace entity @p inventory.%d with %s%s_ingot 5".formatted(i, m, alloys[i]),
					"item replace entity @p inventory.%d with minecraft:iron_chestplate[minecraft:trim={material:\"%s%s\",pattern:\"minecraft:coast\"}]".formatted(i + 13, m, alloys[i]));
		}
		tour.run("item replace entity @p inventory.26 with %smuddled_metal[vailor_machina:muddle={copper:576,redstone:1152}]".formatted(m));
		tour.context.runOnClient(client -> client.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(client.player)));
		tour.shoot("alloys_in_the_bag", 30);
		tour.context.runOnClient(client -> client.gui.setScreen(null));
		tour.run("gamemode creative @a", "clear @a");
	}

	private static void engine(Tour tour, int x, int y, int z) {
		tour.run("setblock %d %d %d vailor_machina:cinderwheel".formatted(x, y, z), "item replace block %d %d %d container.0 with minecraft:coal 16".formatted(x, y, z));
	}

	/** The seven families of gremlins, four looks each, wild and with their tools, then some that look after a workshop. */
	private static void gremlins(Tour tour) {
		String[] kinds = {"mountain", "mesa", "cold", "swamp", "pale", "nether", "soul"};
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		for (int k = 0; k < kinds.length; k++) {
			for (int i = 0; i < 4; i++) {
				tour.run("summon vailor_machina:gremlin %s -60 %d {kind:\"%s\",look:%d,NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]}".formatted(15206.1 - 1.4 * i, 9601 + 40 * k, kinds[k], i, 175 + 7 * i));
			}
			tour.stand(15204, 0.8, 9597.6 + 40 * k, 0, 26);
			tour.shoot("gremlins_" + kinds[k], k == 0 ? 60 : 30);
		}
		tour.run("execute as @e[type=vailor_machina:gremlin] run data merge entity @s {laughing:1b}", "time set 18000");
		tour.stand(15204, 0.8, 9597.6 + 160, 0, 26);
		tour.shoot("gremlins_night", 30);
		tour.run("time set 2000");
		for (int k = 0; k < kinds.length; k++) {
			tour.stand(15204, 0.8, 9597.6 + 40 * k, 0, 26);
			tour.context.waitTicks(30); // those that were far away have to load before they can be given anything
			tour.run("execute as @e[type=vailor_machina:gremlin] run data merge entity @s {laughing:0b,Owner:[I;1,2,3,4]}");
			tour.shoot("gremlins_tools_" + kinds[k], 20);
		}
		tour.run("kill @e[type=vailor_machina:gremlin]", "kill @e[type=item]");

		tour.stand(15240, 2.2, 9597, 0, 22);
		engine(tour, 15239, -60, 9603);
		tour.run("setblock 15240 -60 9603 vailor_machina:gristjaw", "setblock 15238 -60 9603 vailor_machina:gristjaw", "setblock 15243 -60 9601 minecraft:chest[facing=west]",
				"item replace block 15243 -60 9601 container.0 with minecraft:raw_iron 40", "item replace block 15243 -60 9601 container.1 with minecraft:coal 20",
				"summon vailor_machina:gremlin 15241 -60 9600 {kind:\"swamp\",look:0,Owner:[I;1,2,3,4]}", "summon vailor_machina:gremlin 15237 -60 9600 {kind:\"nether\",look:1,Owner:[I;1,2,3,4]}");
		for (int i = 0; i < 6; i++) {
			tour.shoot("gremlins_at_work_" + i, 40);
		}
		tour.run("kill @e[type=vailor_machina:gremlin]");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Drawing bench, lathe and stamping press at work, from the front, closer, and from the side, and what they make. */
	private static void parts(Tour tour) {
		String m = "vailor_machina:";
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.stand(14300, 1.4, 9600.4, 0, 10);
		String[] row = {"drawing_bench", "lathe", "stamping_press"};
		String[] fed = {"minecraft:copper_ingot", "minecraft:oak_log", m + "iron_plate"};
		for (int i = 0; i < 3; i++) {
			int x = 14302 - 2 * i;
			tour.run("setblock %d -60 9604 %s%s[facing=north,half=lower]".formatted(x, m, row[i]), "item replace block %d -60 9604 container.0 with %s 60".formatted(x, fed[i]));
			engine(tour, x - 1, -60, 9604);
		}
		tour.shoot("parts_front", 60);
		for (int i = 0; i < 3; i++) {
			tour.shoot("parts_turning_" + i, 9);
		}
		for (int i = 0; i < 3; i++) {
			tour.stand(14302 - 2 * i + 0.8, 1.3, 9602.1, 20, 22);
			tour.shoot("parts_" + row[i], 12);
		}
		tour.stand(14304.2, 1.8, 9601.9, 50, 24);
		tour.shoot("parts_side", 12);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("item replace entity @a hotbar.0 with %siron_wire 3".formatted(m), "item replace entity @a hotbar.1 with %scopper_wire 3".formatted(m),
				"item replace entity @a hotbar.2 with minecraft:string", "item replace entity @a hotbar.3 with minecraft:iron_ingot",
				"item replace entity @a hotbar.4 with minecraft:iron_chain", "item replace entity @a hotbar.5 with %sdrawing_bench".formatted(m),
				"item replace entity @a hotbar.6 with %slathe".formatted(m), "item replace entity @a hotbar.7 with %sstamping_press".formatted(m),
				"item replace entity @a hotbar.8 with %strip_hammer".formatted(m));
		tour.shoot("parts_items", 20);
	}

	/** Our gear between the game's own, worn and in the hand. */
	private static void gear(Tour tour) {
		String m = "vailor_machina:";
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		String[] metals = {"minecraft:iron", m + "steel", m + "bronze", "minecraft:copper", m + "red_copper", m + "rose_gold", "minecraft:diamond", m + "diamond_steel", m + "blue_gold",
				m + "emerald_silver", m + "sterling_silver", m + "silicon_iron", "minecraft:netherite", m + "netherite_steel", m + "netherite_silver", m + "netherite_bronze", m + "gilded_netherite", m + "carbon_steel"};
		String[] tools = {"sword", "axe", "pickaxe"};
		for (int i = 0; i < metals.length; i++) {
			String id = metals[i];
			tour.run("summon armor_stand %s -60 %s {Rotation:[180f,0f],ShowArms:1b,equipment:{head:{id:\"%s_helmet\"},chest:{id:\"%s_chestplate\"},legs:{id:\"%s_leggings\"},feet:{id:\"%s_boots\"},mainhand:{id:\"%s_%s\"}}}"
					.formatted(14503 - 1.2 * (i % 6), 9604.5 + 40 * (i / 6), id, id, id, id, id, tools[i % 3]));
		}
		for (int row = 0; row < 3; row++) {
			tour.stand(14500, 0.9, 9600.6 + 40 * row, 0, 9);
			tour.shoot("gear_worn_" + row, 40);
		}
		tour.stand(14500, 0.9, 9608.4, 180, 9);
		tour.shoot("gear_back", 20);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		String[] kinds = {"sword", "pickaxe", "axe", "shovel", "hoe", "spear", "helmet", "chestplate", "leggings"};
		tour.stand(14500, 0, 9700, 0, 0);
		for (String id : List.of("minecraft:iron", m + "steel", "minecraft:diamond", m + "blue_gold")) {
			for (int i = 0; i < kinds.length; i++) {
				tour.run("item replace entity @a hotbar.%d with %s_%s".formatted(i, id, kinds[i]));
			}
			tour.shoot("gear_held_" + id.substring(id.indexOf(':') + 1), 60);
		}
	}

	/** Four baths over fires, armor with a coat and a trim, and plated tools in the hand. */
	private static void plating(Tour tour) {
		String m = "vailor_machina:";
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.stand(14400, 1.8, 9600.6, 0, 14);
		String[] metals = {m + "tin_ingot", m + "nickel_ingot", m + "silver_ingot", "minecraft:gold_ingot"};
		String[] coats = {"tin", "nickel", "silver", "gold"};
		String[] gear = {"iron_pickaxe", "diamond_chestplate", "netherite_sword", "netherite_chestplate"};
		for (int i = 0; i < 4; i++) {
			int x = 14403 - 2 * i;
			tour.run("setblock %d -60 9604 campfire".formatted(x), "setblock %d -59 9604 %splating_bath[facing=north,stand=true]".formatted(x, m),
					"item replace block %d -59 9604 container.0 with %s 9".formatted(x, metals[i]),
					"item replace block %d -59 9604 container.%d with minecraft:%s%s".formatted(x, i < 2 ? 1 : 2, gear[i], i < 2 ? "" : "[%splating=%s]".formatted(m, coats[i])));
		}
		tour.shoot("plating_front", 40);
		tour.stand(14402, 1.9, 9602, 0, 32);
		tour.shoot("plating_close_left", 10);
		tour.stand(14398, 1.9, 9602, 0, 32);
		tour.shoot("plating_close_right", 10);
		String[] made = {"iron", "diamond", "netherite", "iron", "diamond", "netherite"};
		String[] coat = {"gold", "gold", "gold", "silver", "nickel", "tin"};
		String[] trims = {"", "", "", "minecraft:redstone", "minecraft:gold", "minecraft:amethyst"};
		for (int i = 0; i < 6; i++) {
			String trim = trims[i].isEmpty() ? "" : ",\"minecraft:trim\":{pattern:\"minecraft:%s\",material:\"%s\"}".formatted(i == 4 ? "silence" : "sentry", trims[i]);
			String more = "count:1,components:{\"%splating\":\"%s\"%s}".formatted(m, coat[i], trim);
			tour.run("summon armor_stand %s -60 9624.5 {Rotation:[180f,0f],ShowArms:1b,equipment:{head:{id:\"%s_helmet\",%s},chest:{id:\"%s_chestplate\",%s},legs:{id:\"%s_leggings\",%s},feet:{id:\"%s_boots\",%s},mainhand:{id:\"%s_sword\",count:1,components:{\"%splating\":\"%s\"}}}}"
					.formatted(14403 - 1.2 * i, made[i], more, made[i], more, made[i], more, made[i], more, made[i], m, coat[i]));
		}
		tour.stand(14400, 1.4, 9620.4, 0, 12);
		tour.shoot("plating_worn", 40);
		tour.stand(14402, 0.6, 9621.6, 0, 14);
		tour.shoot("plating_worn_plain", 10);
		tour.stand(14398, 0.6, 9621.6, 0, 14);
		tour.shoot("plating_worn_trims", 10);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		String[] held = {"netherite_pickaxe", "iron_axe", "diamond_sword", "copper_spear", "mace", "iron_helmet", "diamond_chestplate", "netherite_leggings"};
		for (int i = 0; i < 8; i++) {
			String trim = i < 5 ? "" : ",minecraft:trim={pattern:\"minecraft:sentry\",material:\"minecraft:redstone\"}";
			tour.run("item replace entity @a hotbar.%d with minecraft:%s[%splating=%s%s]".formatted(i, held[i], m, coats[3 - i % 4], trim));
		}
		tour.run("item replace entity @a hotbar.8 with %splating_bath".formatted(m));
		tour.stand(14400, 0, 9640.4, 0, 0);
		tour.shoot("plating_items", 20);
	}

	/** The machines by themselves, pots over fires, and the shop that tools/showcase/shop.py lays out. */
	private static void shop(Tour tour) {
		String m = "vailor_machina:", h = "vailor_harvest:";
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());

		tour.stand(14000, 1.4, 9600.2, 0, 10);
		String[] row = {"coke_oven", "converter", "trip_hammer", "rolling_mill", "bloomery"};
		for (int i = 0; i < 5; i++) {
			tour.run("setblock %d -60 9604 %s%s[facing=north,half=lower]".formatted(14004 - 2 * i, m, row[i]));
		}
		tour.run("item replace block 14002 -60 9604 container.0 with %spig_iron_ingot 12".formatted(m), "data merge block 14002 -60 9604 {blown:420d}",
				"item replace block 14000 -60 9604 container.0 with %ssteel_ingot 32".formatted(m), "item replace block 13998 -60 9604 container.0 with minecraft:copper_ingot 32",
				"setblock 13996 -59 9604 %sbloomery[facing=north,half=upper]".formatted(m));
		engine(tour, 13999, -60, 9604);
		tour.shoot("shop_machines", 60);
		for (int i = 0; i < 4; i++) {
			tour.shoot("shop_turning_" + i, 7);
		}
		tour.stand(14001.6, 1.9, 9601.7, 0, 24);
		tour.run("setblock 14003 -60 9604 %shand_crank[facing=east]".formatted(m));
		tour.shoot("shop_machines_side", 20);

		tour.stand(14039.5, 1.2, 9600.8, 0, 18);
		String[] pots = {m + "crucible", h + "hearthpot[facing=north]", h + "skillet[facing=north]", m + "crucible"};
		for (int i = 0; i < 4; i++) {
			tour.run("setblock %d -60 9604 %s".formatted(14042 - 2 * i + (i > 1 ? 1 : 0), i == 3 ? "minecraft:soul_campfire" : "minecraft:campfire"),
					"setblock %d -59 9604 %s".formatted(14042 - 2 * i + (i > 1 ? 1 : 0), pots[i]));
		}
		tour.shoot("shop_stands", 60);

		List<String> lines;
		try (var in = ScreenshotTour.class.getResourceAsStream("/shop.txt")) {
			lines = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().toList();
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		tour.stand(14111.8, 3.8, 9615.4, 180, 11);
		for (String line : lines) {
			String[] part = line.split(" ", 4);
			tour.run("setblock %d %d %d %s".formatted(14100 + Integer.parseInt(part[0]), -61 + Integer.parseInt(part[1]), 9600 + Integer.parseInt(part[2]), part[3]));
		}
		int[][] engines = {{4, 3}, {11, 1}, {14, 2}, {19, 2}};
		for (int[] at : engines) {
			tour.run("item replace block %d -60 %d container.0 with minecraft:coal 32".formatted(14100 + at[0], 9600 + at[1]));
		}
		tour.run("item replace block 14110 -60 9602 container.0 with %spig_iron_ingot 12".formatted(m), "data merge block 14110 -60 9602 {blown:380d}",
				"item replace block 14113 -60 9602 container.0 with %ssteel_ingot 48".formatted(m), "item replace block 14115 -60 9602 container.0 with minecraft:iron_ingot 48",
				"item replace block 14118 -60 9602 container.0 with %siron_plate 60".formatted(m), "item replace block 14120 -60 9602 container.0 with minecraft:oak_log 60",
				"item replace block 14121 -60 9602 container.0 with minecraft:copper_ingot 60",
				"data merge block 14102 -60 9603 {burning:1b,heat:400}",
				"summon item 14107.5 -58 9605.5 {Item:{id:\"minecraft:copper_ingot\",count:3}}", "summon item 14107.5 -58 9605.5 {Item:{id:\"%stin_ingot\",count:1}}".formatted(m),
				"summon item 14110.5 -58 9605.5 {Item:{id:\"minecraft:gold_ingot\",count:4}}",
				"summon armor_stand 14115.4 -60 9605.6 {ShowArms:1b,NoBasePlate:1b,Rotation:[0f,0f],equipment:{mainhand:{id:\"%1$scarbon_steel_axe\"},head:{id:\"%1$scarbon_steel_helmet\"},chest:{id:\"%1$scarbon_steel_chestplate\"},legs:{id:\"%1$scarbon_steel_leggings\"},feet:{id:\"%1$scarbon_steel_boots\"}}}".formatted(m));
		tour.shoot("shop_front", 200);
		tour.shoot("shop_front_melted", 300);
		tour.stand(14102.5, 2.8, 9610.5, 222, 14);
		tour.shoot("shop_left", 30);
		tour.stand(14123.4, 2.4, 9608.6, 133, 12);
		tour.shoot("shop_right", 30);
		tour.stand(14111.5, 1.9, 9606.6, 178, 16);
		tour.shoot("shop_inside", 30);
		tour.run("time set 18000");
		tour.stand(14111.8, 3.4, 9615.0, 180, 9);
		tour.shoot("shop_night", 60);
		tour.run("time set 2000");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Steel: the blast tower at work, the converter by its stages and pouring, hammer, mill and trough, gear. */
	private static void steel(Tour tour) {
		String m = "vailor_machina:";
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());

		// The front of the tower looks north, to the camera.
		tour.stand(13003, 2.6, 9594.5, 25, 8);
		tour.run("fill 12999 -60 9600 13001 -56 9602 minecraft:bricks", "fill 13000 -60 9601 13000 -57 9601 minecraft:air",
				"setblock 13000 -60 9600 %stower_hearth[facing=north]".formatted(m), "setblock 13000 -56 9601 %stower_mouth".formatted(m),
				"setblock 13002 -60 9601 %sbellows[facing=west]".formatted(m));
		engine(tour, 13002, -60, 9600);
		tour.run("setblock 13002 -60 9602 minecraft:air", "summon item 13000.5 -54.6 9601.5 {Item:{id:\"minecraft:raw_iron\",count:16}}", "summon item 13000.5 -54.6 9601.5 {Item:{id:\"minecraft:charcoal\",count:16}}");
		tour.context.waitTicks(60);
		tour.run("data merge block 13000 -60 9600 {burning:1b,heat:400}");
		tour.shoot("steel_tower", 60);
		tour.stand(13000, 6.5, 9597, 0, 48);
		tour.shoot("steel_tower_mouth", 40);
		tour.run("time set 18000");
		tour.stand(13004, 2.2, 9592, 25, 2);
		tour.shoot("steel_tower_night", 40);
		tour.run("time set 2000", "data get block 13000 -60 9600", "data get block 13002 -60 9601");

		// Pig iron, steel, soft iron, and one that pours.
		tour.stand(13040.5, 1.5, 9600.8, 0, 12);
		double[] blown = {60, 420, 580, 420};
		for (int i = 0; i < 4; i++) {
			int x = 13043 - 2 * i;
			tour.run("setblock %d -60 9604 %sconverter[facing=north]".formatted(x, m), "item replace block %d -60 9604 container.0 with %spig_iron_ingot 12".formatted(x, m),
					"data merge block %d -60 9604 {blown:%sd}".formatted(x, blown[i]));
		}
		tour.shoot("steel_converters", 40);
		engine(tour, 13036, -60, 9604);
		for (int i = 0; i < 4; i++) {
			tour.shoot("steel_pouring_" + i, 12);
		}

		// Hammer, mill and trough, seen from the front with their engines beside them.
		tour.stand(13080.5, 1.4, 9601.2, 0, 10);
		tour.run("setblock 13082 -60 9604 %strip_hammer[facing=north]".formatted(m), "setblock 13079 -60 9604 %srolling_mill[facing=north]".formatted(m),
				"item replace block 13082 -60 9604 container.0 with %ssteel_ingot 16".formatted(m), "item replace block 13079 -60 9604 container.0 with minecraft:copper_ingot 16");
		engine(tour, 13081, -60, 9604);
		engine(tour, 13078, -60, 9604);
		tour.context.waitTicks(60);
		for (int i = 0; i < 6; i++) {
			tour.shoot("steel_hammer_mill_" + i, 7);
		}
		tour.stand(13120, 1.6, 9601, 0, 32);
		tour.run("fill 13118 -60 9605 13122 -59 9605 minecraft:stone", "setblock 13120 -59 9605 minecraft:water", "setblock 13120 -60 9604 %swash_trough[facing=north]".formatted(m),
				"item replace block 13120 -60 9604 container.0 with %siron_scree 16".formatted(m));
		tour.shoot("steel_trough", 80);

		String[] steels = {"steel", "carbon_steel", "diamond_steel", "netherite_steel"};
		String[] parts = {"head", "helmet", "chest", "chestplate", "legs", "leggings", "feet", "boots"};
		String[] pieces = {"sword", "pickaxe", "axe", "shovel", "hoe", "spear", "ingot", "plate"};

		// Our furnaces between the game's own, and the ores and blocks beside theirs.
		tour.stand(13200.5, 1.2, 9600.4, 0, 6);
		String[] row = {"minecraft:furnace", m + "bloomery", m + "coke_oven", m + "tower_hearth", "minecraft:blast_furnace"};
		for (int i = 0; i < 5; i++) {
			tour.run("setblock %d -60 9604 %s[facing=north,lit=true]".formatted(13202 - i, row[i]));
		}
		tour.run("setblock 13201 -59 9604 %sbloomery[facing=north,half=upper,lit=true,layers=6]".formatted(m), "setblock 13199 -59 9604 %stower_mouth[lit=true,fill=3]".formatted(m));
		tour.shoot("steel_furnaces", 40);
		tour.stand(13199.5, 3.2, 9601.8, 0, 50);
		tour.shoot("steel_furnaces_above", 20);
		String[][] wall = {{"minecraft:iron_ore", m + "tin_ore", m + "nickel_ore", m + "silver_ore", "minecraft:gold_ore", "minecraft:deepslate_iron_ore", m + "deepslate_tin_ore", m + "deepslate_nickel_ore", m + "deepslate_silver_ore"},
				{"minecraft:raw_iron_block", m + "raw_tin_block", m + "raw_nickel_block", m + "raw_silver_block", "minecraft:raw_gold_block", "minecraft:iron_block", m + "steel_block", m + "carbon_steel_block", m + "tin_block"},
				{m + "nickel_block", m + "silver_block", m + "pig_iron_block", "minecraft:gold_block", m + "bronze_block", m + "rose_gold_block", m + "blue_gold_block", m + "emerald_silver_block", m + "diamond_steel_block"},
				{"minecraft:netherite_block", m + "netherite_steel_block", m + "netherite_bronze_block", m + "netherite_silver_block", m + "gilded_netherite_block", "minecraft:copper_block", m + "red_copper_block", m + "sterling_silver_block", m + "silicon_iron_block"}};
		tour.stand(13239.5, 0.6, 9600.3, 0, 2);
		for (int y = 0; y < 4; y++) {
			for (int i = 0; i < 9; i++) {
				tour.run("setblock %d %d 9605 %s".formatted(13244 - i, -57 - y, wall[y][i]));
			}
		}
		tour.shoot("steel_wall", 40);

		tour.runAsPlayer("tp @s 13160.5 -60 9600.5 0 2");
		tour.run("fill 13152 -60 9606 13168 -55 9606 minecraft:spruce_planks");
		for (int i = 0; i < 4; i++) {
			StringBuilder worn = new StringBuilder("mainhand:{id:\"" + m + steels[i] + "_sword\"}");
			for (int p = 0; p < parts.length; p += 2) {
				worn.append(",%s:{id:\"%s_%s\"}".formatted(parts[p], m + steels[i], parts[p + 1]));
			}
			tour.run("summon armor_stand %s -60 9604.2 {ShowArms:1b,NoBasePlate:1b,Rotation:[180f,0f],equipment:{%s}}".formatted(13163.3 - 1.9 * i, worn));
			for (int p = 0; p < pieces.length; p++) {
				tour.run("summon item_frame %d %d 9605 {Facing:2b,Item:{id:\"%s_%s\"}}".formatted(13164 - p, -55 - i, m + steels[i], pieces[p]));
			}
		}
		tour.shoot("steel_gear", 40);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** The obsidian golem: beside others, at rest, following and striking, at night, in a door. */
	private static void obsidian(Tour tour) {
		Path file = Path.of("../../../../stonewake/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.runAsPlayer(section(file, "# -- 18."));
		tour.shoot("obsidian_row", 40);
		tour.runAsPlayer("tp @s 10116 -60 9606.3 0 8");
		tour.shoot("obsidian_close", 20);
		tour.runAsPlayer(section(file, "# -- 18b."));
		tour.shoot("obsidian_rest", 40);
		tour.runAsPlayer(section(file, "# -- 19."));
		tour.run("kill @e[type=vailor_stonewake:obsidian_golem]", "kill @e[type=zombie]");
		tour.runAsPlayer("""
				tp @s 10150.5 -60 9602.5 0 8
				summon vailor_stonewake:obsidian_golem 10148.6 -60 9605.5 {order:"FOLLOW",Rotation:[270f,0f]}
				data modify entity @e[type=vailor_stonewake:obsidian_golem,limit=1,sort=nearest] Owner set from entity @s UUID
				summon minecraft:zombie 10152.6 -60 9607.5 {PersistenceRequired:1b,equipment:{head:{id:"minecraft:leather_helmet",count:1}},Rotation:[180f,0f]}""");
		for (int i = 1; i <= 36; i++) {
			tour.shoot("obsidian_fight_" + i, 3);
		}
		tour.run("kill @e[type=vailor_stonewake:obsidian_golem]", "kill @e[type=item]");
		tour.runAsPlayer(section(file, "# -- 20."));
		tour.shoot("obsidian_night", 40);
		tour.runAsPlayer(section(file, "# -- 21."));
		for (int i = 1; i <= 12; i++) {
			tour.shoot("obsidian_door_" + i, 5);
		}
		tour.run("kill @e[type=vailor_stonewake:obsidian_golem]", "kill @e[type=item]");
		tour.runAsPlayer(section(file, "# -- 17."));
		for (int i = 1; i <= 4; i++) {
			tour.shoot("obsidian_herd_" + i, 200);
		}
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** A clay golem brings three strays home, and a guard finds its place beside its owner. */
	private static void penned(Tour tour) {
		Path file = Path.of("../../../../stonewake/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.runAsPlayer(section(file, "# -- 17."));
		tour.runAsPlayer("tp @s 10093.5 -55.5 9598.5 25 22");
		for (int i = 1; i <= 15; i++) {
			tour.shoot("penned_" + i, 60);
		}
		for (String kind : new String[] {"obsidian", "clay"}) {
			tour.run("kill @e[type=vailor_stonewake:clay_golem]");
			tour.runAsPlayer("""
					tp @s 10150.5 -60 9702.5 0 8
					summon vailor_stonewake:%s_golem 10150.5 -60 9714.5 {order:"FOLLOW",Rotation:[180f,0f]}
					data modify entity @e[type=vailor_stonewake:%s_golem,limit=1,sort=nearest] Owner set from entity @s UUID""".formatted(kind, kind));
			for (int i = 1; i <= 8; i++) {
				tour.shoot("penned_" + kind + "_" + i, 20);
			}
			// From above and behind, to see where it has gone.
			tour.runAsPlayer("tp @s ~ ~ ~ 180 8");
			tour.shoot("penned_" + kind + "_behind", 10);
			tour.run("kill @e[type=vailor_stonewake:obsidian_golem]");
		}
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	private static void guideNew(Tour tour) {
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 1700.5 -60 1702.5 0 10");
		tour.context.waitTicks(40);
		tour.context.getInput().resizeWindow(1720, 1130);
		for (int turns = 0; turns < 11; turns++) {
			page(tour, "stonewake_" + turns, "stonewake", turns, 0);
		}
		for (int turns = 0; turns < 6; turns++) {
			page(tour, "refrain_" + turns, "refrain", turns, 0);
		}
		tour.context.setScreen(() -> null);
		tour.context.getInput().resizeWindow(1280, 720);
	}

	private static void guideElves(Tour tour) {
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 1700.5 -60 1702.5 0 10");
		tour.context.waitTicks(40);
		tour.context.getInput().resizeWindow(1720, 1130);
		page(tour, "gears_first", "machina", 4, 0);
		page(tour, "gears_last", "machina", 4, 1335);
		for (int turns = 0; turns < 12; turns++) {
			page(tour, "household_" + turns, "household", turns, 0);
		}
		tour.context.setScreen(() -> null);
		tour.context.getInput().resizeWindow(1280, 720);
	}

	/** The book as a hand uses it: tooltips, links, tabs, wheel, the page it remembers, and every GUI scale. */
	private static void guideHands(Tour tour) {
		int left = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 1700.5 -60 1702.5 0 10");
		tour.context.waitTicks(40);
		tour.runAsPlayer("item replace entity @s weapon.mainhand with vailor_guide:guide");
		tour.context.getInput().resizeWindow(1720, 1130);
		page(tour, "hands_shackles", "household", 4, 0);
		tour.context.getInput().setCursorPos(518, 346);
		tour.shoot("hands_tooltip_part", 5);
		tour.context.getInput().setCursorPos(1313, 346);
		tour.shoot("hands_tooltip_result", 5);
		page(tour, "hands_list", "household", 1, 0);
		tour.context.getInput().setCursorPos(368, 441);
		tour.shoot("hands_link_pointed", 5);
		tour.context.getInput().pressMouse(left);
		tour.shoot("hands_link_followed", 5);
		tour.context.getInput().scroll(-1);
		tour.shoot("hands_wheel_on", 5);
		tour.context.getInput().scroll(1);
		tour.context.waitTicks(2);
		tour.context.getInput().scroll(1);
		tour.shoot("hands_wheel_back", 5);
		tour.context.setScreen(() -> null);
		tour.context.waitTicks(10);
		tour.context.getInput().pressKey(options -> options.keyUse);
		tour.shoot("hands_remembered", 15);
		tour.context.getInput().setCursorPos(1489, 790);
		tour.shoot("hands_tab_pointed", 5);
		tour.context.getInput().pressMouse(left);
		tour.shoot("hands_tab_followed", 5);
		tour.context.setScreen(() -> null);
		for (int[] size : new int[][] {{1280, 720, 1}, {1280, 720, 2}, {1280, 720, 3}, {1920, 1080, 4}, {854, 480, 2}}) {
			tour.context.getInput().resizeWindow(size[0], size[1]);
			tour.context.runOnClient(client -> client.options.guiScale().set(size[2]));
			page(tour, "scale_" + size[0] + "_" + size[2], "household", 7, 0);
		}
		tour.context.setScreen(() -> null);
		tour.context.runOnClient(client -> client.options.guiScale().set(0));
		tour.context.getInput().resizeWindow(1280, 720);
	}

	private static void goldenCheese(Tour tour) {
		Path file = Path.of("../../../../harvest/art/photo-commands-golden.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "tp @a 9200.5 -60 2.5 0 -5");
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(file, "# -- Golden cheese beside"));
		tour.shoot("cheese_frames", 25);
		tour.run("tp @a 9230.5 -59 1.5 0 30");
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(file, "# -- Hearthpot with golden milk"));
		tour.shoot("cheese_pot", 25);
		tour.shoot("cheese_pot_done", 420);
		tour.run("tp @a 9260.5 -60 0.5 0 0");
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(file, "# -- A first taste"));
		tour.context.waitTicks(5);
		tour.context.getInput().holdKeyFor(options -> options.keyUse, 45);
		tour.shoot("cheese_learned", 5);
		tour.runAsPlayer(section(file, "# -- Cookbook"));
		tour.context.waitTicks(5);
		tour.context.getInput().pressKey(options -> options.keyUse);
		tour.context.waitTicks(10);
		for (int turn = 0; turn < 90; turn++) {
			tour.context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_PAGEDOWN);
			tour.context.waitTicks(1);
			if (turn == 1) {
				tour.shoot("cookbook_soups", 5);
			}
		}
		tour.shoot("cookbook_golden", 10);
		tour.context.setScreen(() -> null);
	}

	private static void elfForests(Tour tour) {
		Path file = Path.of("../../../../household/art/photo-commands.txt");
		tour.run("gamemode creative @a", "weather clear", "tp @a 850.5 -58 775 180 10");
		tour.context.waitTicks(60);
		tour.runAsPlayer(section(file, "# -- A band in a Pale Garden"));
		tour.shoot("elves_pale", 40);
		tour.runAsPlayer(section(file, "# -- A band in a Dappled Forest"));
		tour.shoot("elves_dappled", 40);
		tour.runAsPlayer(section(file, "# -- Three kinds of elves"));
		tour.shoot("elves_three", 40);
	}

	private static void elfCaves(Tour tour) {
		Path file = Path.of("../../../../household/art/photo-commands.txt");
		tour.run("gamemode creative @a", "weather clear", "tp @a 849.5 -58 860 180 10");
		tour.context.waitTicks(60);
		for (int part = 1; part <= 2; part++) {
			tour.runAsPlayer(section(file, "# -- Cave elves " + part));
			tour.shoot("cave_elves_" + part, 40);
			for (String cave : part == 1 ? new String[] {"stone", "deepslate", "dripstone", "lush"} : new String[] {"sulfur", "ice", "sculk", "amethyst"}) {
				tour.runAsPlayer(section(file, "# -- Close to the elves of the " + cave + " caves"));
				tour.shoot("cave_close_" + cave, 20);
			}
		}
		for (String cave : new String[] {"stone", "deepslate", "dripstone", "lush", "sulfur", "ice", "sculk", "amethyst"}) {
			tour.runAsPlayer(section(file, "# -- A band of the " + cave + " caves"));
			tour.shoot("cave_band_" + cave, 40);
		}
	}

	private static void elfEnd(Tour tour) {
		tour.run("gamemode creative @a", "weather clear", "tp @a 849.5 -57 744.8 180 10");
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(Path.of("../../../../household/art/photo-commands.txt"), "# -- A band on an End island"));
		tour.run("setblock 849 -57 745 minecraft:barrier");
		view(tour, "elves_end", "849.5 -56 745.5 180 14");
	}

	private static void elfPlaces(Tour tour) {
		Path file = Path.of("../../../../household/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 6000", "weather clear", "tp @a 849.5 -58 680 180 0");
		tour.context.waitTicks(40);
		String[][] scenes = {{"elves_cave", "# -- A band in a cave"}, {"elves_nether", "# -- A band in the Nether"},
				{"elves_geode", "# -- A band in a geode"}, {"elves_end", "# -- A band on an End island"}, {"shackles_item", "# -- Shackles in a frame"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 25);
		}
		// The camera hangs beside the island, so it has to fly.
		tour.runAsPlayer(section(file, "# -- A band on an End island"));
		view(tour, "elves_end_flying", "849.5 -57 744.8 180 10");
		tour.run("time set 6000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Shackles, walking"));
		tour.shoot("shackles_walk", 25);
	}

	private static void view(Tour tour, String name, String camera) {
		tour.run("tp @a " + camera);
		tour.context.runOnClient(client -> client.player.getAbilities().flying = true);
		tour.shoot(name, 25);
	}

	private static void elfWeights(Tour tour) {
		Path file = Path.of("../../../../household/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 6000", "weather clear");
		String[][] scenes = {{"shackles", "# -- Shackles, from the front"}, {"shackles_close", "# -- Shackles, close up"},
				{"shackles_wild", "# -- A house elf and a wild one"}, {"shackles_walk", "# -- Shackles, walking"}, {"shackles_item", "# -- Shackles in a frame"}, {"elf_young", "# -- A young elf"},
				{"elf_band", "# -- A band on the way"}, {"elf_camp", "# -- A camp at night"}, {"elf_cold_fire", "# -- A cold fireplace"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 25);
		}
		tour.run("effect clear @a", "time set 6000");
	}

	private static void hiddenHungers(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear", "tp @a 1146.5 -57 632.5 0 35");
		tour.context.waitTicks(20);
		tour.runAsPlayer(section(file, "# -- Great Hungers hidden in five"));
		tour.shoot("hidden_hungers", 40);
	}

	/** The bears of every wood, their armour, alligators lying in wait, and the largest animals beside a person. */
	private static void bigBeasts(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String armoured = ",Owner:[I;0,0,0,1],equipment:{body:{id:\"vailor_wilds:bear_armor\",count:1}}";
		String person = "summon minecraft:mannequin %s -60 %s {Rotation:[180f,0f],immovable:1b}";
		tour.run("time set 2000", "weather clear", "clear @a");
		tour.stand(5600, 1, -1, 0, 10);
		for (int i = 0; i < 6; i++) {
			tour.run(animal.formatted("bear", 5594.6 + i * 2.2, "-60", "6", i < 3 ? 205 : 155, ",Variant:" + i));
		}
		tour.shoot("bears", 40);
		tour.stand(5700, 1, 0, 0, 12);
		tour.run(animal.formatted("bear", 5698, "-60", "6", 215, armoured), animal.formatted("bear", 5702.5, "-60", "7", 120, ",Variant:3" + armoured),
				person.formatted(5700.2, 7));
		tour.shoot("bear_armor", 40);
		tour.run("fillbiome 5784 -64 -4 5816 -50 26 minecraft:swamp", "fill 5788 -63 3 5812 -61 22 minecraft:water", "fill 5788 -64 3 5812 -64 22 minecraft:mud",
				"fill 5787 -61 0 5813 -61 2 minecraft:mud",
				"fill 5789 -60 14 5795 -60 18 minecraft:lily_pad", "setblock 5800 -60 9 minecraft:lily_pad", "setblock 5794 -60 6 minecraft:lily_pad");
		tour.stand(5800, 1.5, -2, 0, 18);
		tour.run(animal.formatted("alligator", 5797, "-60.93", "8", 215, ""), animal.formatted("alligator", 5803, "-60.93", "11", 150, ",Variant:2"),
				animal.formatted("alligator", 5804.5, "-60", "2.2", 110, ",Variant:3"), person.formatted(5806.5, 1.5));
		tour.shoot("alligators_hidden", 40);
		String[][] rows = {{"lion", "tiger", "gorilla", "bear"}, {"rhino", "hippo", "elephant", "giraffe"}};
		for (int row = 0; row < rows.length; row++) {
			int x = 5900 + row * 100;
			tour.stand(x, row == 0 ? 1 : 2, row == 0 ? 0 : -3, 0, row == 0 ? 10 : 5);
			for (int i = 0; i < 4; i++) {
				tour.run(animal.formatted(rows[row][i], x + (i - 1.5) * (row == 0 ? 2.7 : 4.2), "-60", row == 0 ? "6" : "8", 215, ""));
			}
			tour.run(person.formatted(x, row == 0 ? 4.8 : 6));
			tour.shoot("big_" + (row + 1), 40);
		}
	}

	/** The seven later breeds in all their coats, their tricks, and each at what it does best. */
	private static void newDogs(Tour tour) {
		String dog = "summon vailor_wilds:%s %s -60 %s {PersistenceRequired:1b,Rotation:[%df,0f],Variant:%d%s}";
		String[] kinds = {"pomeranian", "dachshund", "corgi", "stabyhoun", "husky", "doberman", "greyhound"};
		int[] coats = {4, 4, 3, 3, 4, 3, 4};
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 3000", "weather clear", "clear @a", "gamerule spawn_mobs false", "gamerule mob_drops false", "gamemode creative @a", "forceload add 15980 -16 16250 32");
		int x = 16000;
		for (int shot = 0; shot < 4; shot++) {
			tour.stand(x, shot == 3 ? 0.4 : 0, -1, 0, 14);
			wipe(tour);
			for (int i = 0; i < kinds.length; i++) {
				tour.run(dog.formatted(kinds[i], x + 0.5 + (3 - i) * 1.15, "3.4", shot == 1 ? 90 : shot == 2 ? 20 : 180 + (3 - i) * -10, 0, ",NoAI:1b" + (shot == 3 ? ",Age:-24000" : "")));
			}
			ownDogs(tour, shot == 2);
			tour.shoot("newdogs_" + new String[] {"front", "side", "sitting", "puppies"}[shot], 30);
		}
		wipe(tour);
		tour.stand(x, 3, -2, 0, 30);
		for (int i = 0; i < kinds.length; i++) {
			for (int coat = 0; coat < coats[i]; coat++) {
				tour.run(dog.formatted(kinds[i], x + 0.5 + (3 - i) * 1.5, 1.6 + coat * 1.7, 160, coat, ",NoAI:1b"));
			}
		}
		tour.shoot("newdogs_coats", 30);

		wipe(tour);
		String[] artists = {"corgi", "doberman", "pomeranian", "mountain_dog"};
		for (int i = 0; i < artists.length; i++) {
			tour.run(dog.formatted(artists[i], x + 0.5 + (1.5 - i) * 1.7, "2.4", 180, 0, ""));
		}
		// Told to sit, they come back to their places after each trick.
		ownDogs(tour, true);
		tour.stand(x, 0, -1, 0, 14);
		for (Trick trick : Trick.values()) {
			for (int moment = 0; moment < (trick == Trick.ROLL_OVER ? 3 : 1); moment++) {
				if (moment == 0) {
					tour.world.getServer().runOnServer(server -> dogs(server.overworld()).forEach(one -> one.perform(trick, server.getPlayerList().getPlayers().getFirst())));
				}
				tour.shoot("newdogs_trick_" + trick.name().toLowerCase(Locale.ROOT) + (moment == 0 ? "" : "_" + moment), moment == 0 ? 16 : 5);
			}
			tour.context.waitTicks(70);
		}

		// A stick for the husky.
		wipe(tour);
		tour.run(dog.formatted("husky", x + 0.5, "2", 110, 0, ""));
		ownDogs(tour, true);
		tour.world.getServer().runOnServer(server -> dogs(server.overworld()).getFirst().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK)));
		tour.stand(x, 0, 0, 0, 25);
		tour.shoot("newdogs_stick", 12);

		wipe(tour);
		tour.run("time set 14000", "effect give @a minecraft:night_vision 600 0 true", dog.formatted("doberman", x + 0.5, "4", 180, 0, ""));
		ownDogs(tour, false);
		tour.world.getServer().runOnServer(server -> dogs(server.overworld()).getFirst().keeping().order(Order.STAY_HOME));
		tour.run("summon minecraft:zombie %s -60 8 {PersistenceRequired:1b}".formatted(x + 2.5), "summon minecraft:creeper %s -60 8 {PersistenceRequired:1b,NoAI:1b}".formatted(x - 3.5));
		tour.stand(x, 2, -3, 0, 22);
		for (int i = 0; i < 7; i++) {
			tour.shoot("newdogs_guard_" + i, 16);
		}

		wipe(tour);
		tour.run("time set 3000", dog.formatted("pomeranian", x + 0.5, "2", 180, 0, ""), "fill %d -60 5 %d -58 5 minecraft:stone_bricks".formatted(x - 3, x + 1),
				"summon minecraft:creeper %s -60 8.5 {PersistenceRequired:1b,NoAI:1b}".formatted(x - 0.5));
		ownDogs(tour, true);
		tour.stand(x + 5, 3, -1, 45, 30);
		boolean barks = false;
		for (int i = 0; i < 60 && !barks; i++) {
			tour.context.waitTicks(2);
			barks = tour.world.getServer().computeOnServer(server -> dogs(server.overworld()).stream().anyMatch(one -> one.act() == Dog.Act.SPEAKS));
		}
		tour.shoot("newdogs_alarm", 6);
		tour.run("fill %d -60 5 %d -58 5 minecraft:air".formatted(x - 3, x + 1));

		points(tour, dog.formatted("stabyhoun", x + 0.5, "2", 180, 1, ""), "newdogs_pointer",
				"summon minecraft:rabbit %s -60 11.5 {PersistenceRequired:1b,NoAI:1b,Rotation:[90f,0f]}".formatted(x - 1.5), "fill %d -60 9 %d -60 13 minecraft:short_grass".formatted(x - 5, x + 4));
		tour.run("fill %d -60 9 %d -60 13 minecraft:air".formatted(x - 5, x + 4));
		points(tour, dog.formatted("dachshund", x + 0.5, "2", 180, 0, ""), "newdogs_nest", "fill %d -60 5 %d -59 5 minecraft:stone".formatted(x - 2, x + 1),
				"setblock %d -60 5 minecraft:infested_stone".formatted(x - 1));
		tour.run("fill %d -60 5 %d -59 5 minecraft:air".formatted(x - 2, x + 1));

		wipe(tour);
		tour.run(dog.formatted("greyhound", x + 9.5, "6", 90, 0, ""), "summon minecraft:rabbit %s -60 6 {PersistenceRequired:1b}".formatted(x + 3.5));
		ownDogs(tour, false);
		tour.stand(x, 1, -4, 0, 12);
		for (int i = 0; i < 5; i++) {
			tour.shoot("newdogs_chase_" + i, 7);
		}

		wipe(tour);
		tour.run(dog.formatted("corgi", x + 2.5, "0", 0, 0, ""));
		for (int i = 0; i < 3; i++) {
			tour.run("summon minecraft:cow %s -60 %d {PersistenceRequired:1b}".formatted(x + 6.5 - i * 6, 12 + i));
		}
		ownDogs(tour, false);
		tour.stand(x, 2, -3, 0, 16);
		tour.world.getServer().runOnServer(server -> dogs(server.overworld()).getFirst().sendToWork(new ItemStack(Items.WHEAT)));
		for (int i = 0; i < 4; i++) {
			tour.shoot("newdogs_herding_" + i, 60);
		}

		wipe(tour);
		tour.run("fill %d -60 -8 %d -60 16 minecraft:snow".formatted(x - 12, x + 12), dog.formatted("husky", x + 0.5, "3", 150, 1, ""), dog.formatted("husky", x + 2.1, "3.6", 170, 0, ""));
		ownDogs(tour, false);
		tour.stand(x, 0, -1, 0, 14);
		tour.world.getServer().runOnServer(server -> dogs(server.overworld()).forEach(one -> one.setLeashedTo(server.getPlayerList().getPlayers().getFirst(), true)));
		tour.shoot("newdogs_snow", 40);
		wipe(tour);
	}

	/** Everybody is gone at once, without the smoke that death leaves in the picture. */
	private static void wipe(Tour tour) {
		tour.world.getServer().runOnServer(server -> {
			List<Entity> all = new ArrayList<>();
			server.overworld().getAllEntities().forEach(all::add);
			all.stream().filter(entity -> !(entity instanceof Player)).forEach(Entity::discard);
		});
		tour.context.waitTicks(3);
	}

	private static void points(Tour tour, String dog, String name, String... around) {
		wipe(tour);
		tour.run(dog);
		tour.run(around);
		ownDogs(tour, false);
		tour.stand(16003, 1, -1, 25, 16);
		boolean points = false;
		for (int i = 0; i < 300 && !points; i++) {
			tour.context.waitTicks(2);
			points = tour.world.getServer().computeOnServer(server -> dogs(server.overworld()).stream().anyMatch(one -> one.act() == Dog.Act.POINT));
		}
		tour.shoot(name, 20);
	}

	private static List<? extends Dog> dogs(ServerLevel level) {
		return level.getEntitiesOfClass(Dog.class, new AABB(15950, -64, -40, 16050, -40, 40), Dog::isAlive);
	}

	private static void ownDogs(Tour tour, boolean sit) {
		tour.world.getServer().runOnServer(server -> dogs(server.overworld()).forEach(one -> {
			one.tame(server.getPlayerList().getPlayers().getFirst());
			one.setInSittingPose(sit);
			one.setOrderedToSit(sit);
		}));
	}

	/** The four dogs beside the game's own wolf: standing, from the side, sitting, and in all their coats. */
	private static void dogs(Tour tour) {
		String dog = "summon %s %s -60 %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f],Owner:[I;0,0,0,1]%s}";
		String[] kinds = {"minecraft:wolf", "vailor_wilds:sheepdog", "vailor_wilds:hound", "vailor_wilds:terrier", "vailor_wilds:mountain_dog"};
		tour.run("time set 2000", "weather clear", "clear @a");
		String[] names = {"dogs_front", "dogs_side", "dogs_sitting"};
		for (int shot = 0; shot < names.length; shot++) {
			int x = 6100 + shot * 80;
			tour.stand(x, 0, 0, 0, 16);
			for (int i = 0; i < kinds.length; i++) {
				tour.run(dog.formatted(kinds[i], x + (i - 2) * 1.5, shot == 1 ? "4" : "3.6", shot == 1 ? 90 : 180 + (i - 2) * 12, shot == 2 ? ",Sitting:1b" : ""));
			}
			boolean sits = shot == 2;
			// Taming puts the collar on.
			tour.world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				for (WildAnimal pet : server.overworld().getEntitiesOfClass(WildAnimal.class, new AABB(x - 8, -64, 0, x + 8, -50, 16))) {
					pet.tame(player);
					pet.setInSittingPose(sits);
				}
			});
			tour.shoot(names[shot], 40);
		}
		tour.stand(6400, 1, 0, 0, 22);
		for (int i = 0; i < 12; i++) {
			tour.run(dog.formatted(kinds[1 + i / 3], 6400 + (i % 6 - 2.5) * 1.3, i < 6 ? "5.2" : "3.2", 205, ",Variant:" + i % 3));
		}
		tour.shoot("dogs_coats", 40);
	}

	private static void forestLooks(Tour tour) {
		String animal = "summon vailor_wilds:%s %s -60 %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]}";
		tour.run("time set 2000", "weather clear");
		String[][] groups = {{"bear", "deer", "boar", "moose"}, {"raccoon", "owl", "skunk", "eagle", "duck", "snake"}};
		for (int g = 0; g < groups.length; g++) {
			int x = 5000 + g * 80;
			double step = g == 0 ? 3 : 1.2;
			tour.stand(x, 0, 0, 0, 12);
			for (int i = 0; i < groups[g].length; i++) {
				double at = x + (i - (groups[g].length - 1) / 2.0) * step;
				tour.run(animal.formatted(groups[g][i], at, g == 0 ? 6 : 3, i % 2 == 0 ? 215 : 150));
			}
			tour.shoot("forest_" + (g + 1), 40);
		}
	}

	/** Every animal of the plains alone, close, from the front and from the side; and all of them in one row with a cow for size. */
	private static void plainsLooks(Tour tour) {
		String animal = "summon %s %s -60 %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a");
		// Name, and how far away the camera stands.
		Object[][] kinds = {{"thrumhorn", 4.2}, {"duck", 1.9}, {"snake", 2.4}, {"skunk", 2.1}, {"hedgehog", 1.6}, {"ferret", 1.8}, {"hamster", 1.4}, {"snail", 1.4}, {"beetle", 1.4}, {"butterfly", 1.5}, {"sheepdog", 2.8}};
		for (int i = 0; i < kinds.length; i++) {
			int x = 7000 + i * 40;
			double far = (double) kinds[i][1];
			String kind = "vailor_wilds:" + kinds[i][0];
			tour.run("tp @a %s %s 0.5 180 22".formatted(x, -61.2 + far * 0.4), "forceload add %d -8 %d 8".formatted(x - 8, x + 8));
			tour.run(animal.formatted(kind, x - far * 0.33, 0.5 - far, 25, ""), animal.formatted(kind, x + far * 0.33, 0.5 - far, 100, ""));
			tour.shoot("plains_" + kinds[i][0], 30);
			tour.run("forceload remove %d -8 %d 8".formatted(x - 8, x + 8));
		}
		tour.run("tp @a 7600 -58.6 2 180 14");
		String[] row = {"minecraft:cow", "vailor_wilds:thrumhorn", "vailor_wilds:sheepdog", "vailor_wilds:snake", "vailor_wilds:duck", "vailor_wilds:skunk", "vailor_wilds:ferret", "vailor_wilds:hedgehog", "vailor_wilds:hamster", "vailor_wilds:snail", "vailor_wilds:beetle"};
		double[] at = {-5.4, -3.6, -2, -.8, .4, 1.3, 2.2, 3, 3.7, 4.3, 4.9};
		for (int i = 0; i < row.length; i++) {
			tour.run(animal.formatted(row[i], 7600 + at[i], -5, 20, ""));
		}
		tour.shoot("plains_row", 40);
		tour.run("gamemode creative @a");
	}

	/** Elves with lanterns: close by, one that carries a load as well, one that sits, and a walk in the dark. */
	private static void elfLanterns(Tour tour) {
		String elf = "summon vailor_household:elf %s -60 %s {looks:%d,CustomName:\"%s\",owner:[I;0,0,0,900],owner_name:\"householder\",food:1.0d,rest:1.0d,Rotation:[%df,0f],slips:[],wish:2,lantern:{id:\"minecraft:%s\",count:1}%s}";
		int[] looks = {131592, 263172, 197379, 65793};
		tour.run("kill @e[type=!minecraft:player]", "time set 6000", "weather clear", "gamemode spectator @a");
		tour.run("forceload add 9880 -20 9920 8", "tp @a 9900 -60.1 0.6 180 24");
		String still = ",NoAI:1b";
		tour.run(elf.formatted(9899.2, -1.6, looks[0], "Hob", 335, "lantern", still), elf.formatted(9900.7, -1.6, looks[1], "Marl", 20, "soul_lantern", still));
		tour.shoot("lantern_close", 25);
		tour.run("tp @a 9910 -60.1 0.6 180 24");
		tour.run(elf.formatted(9909.2, -1.4, looks[2], "Tansy", 335, "copper_lantern", still + ",bag:[{slot:0,stack:{id:\"minecraft:bread\",count:4}}]"), elf.formatted(9910.8, -1.4, looks[3], "Bodkin", 25, "lantern", still + ",sitting:1b"));
		tour.shoot("lantern_load", 25);
		tour.run("time set 18000", "tp @a 9890 -60 0.8 180 20");
		for (int i = 0; i < 4; i++) {
			tour.run(elf.formatted(9887.9 + i * 1.4, -2.6 - i % 2 * 1.2, looks[i], "Hob", 320 + i * 27, i == 1 ? "soul_lantern" : "lantern", ""));
		}
		tour.world.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(Elf.class, new AABB(9880, -64, -20, 9898, -50, 8))
				.forEach(one -> one.wish(Wish.WAIT)));
		tour.shoot("lantern_night", 60);
		tour.run("time set 6000");
	}

	/** Gazelles among zebras, and warthogs: posed, and then a family left to itself, which soon kneels to eat. */
	private static void smallGrazers(Tour tour) {
		String animal = "summon vailor_wilds:%s %s -60 %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String still = ",NoAI:1b";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a");
		tour.run("tp @a 9600 -60.1 0.5 180 10", "forceload add 9580 -20 9620 8");
		tour.run(animal.formatted("gazelle", 9599, -3, 30, still + ",Variant:0"), animal.formatted("gazelle", 9601.2, -3, 100, still + ",Variant:1"),
				animal.formatted("gazelle", 9600.3, -1.6, 60, still + ",Age:-24000"));
		tour.shoot("grazers_gazelles", 25);
		tour.run("tp @a 9640 -60.2 0.5 180 12", "forceload add 9620 -20 9660 8");
		tour.run(animal.formatted("warthog", 9639.1, -2.6, 30, still), animal.formatted("warthog", 9641, -2.9, 100, still),
				animal.formatted("warthog", 9640.2, -1.4, 60, still + ",Age:-24000"));
		tour.shoot("grazers_warthogs", 25);
		tour.run("tp @a 9700 -59.2 0.5 180 14", "forceload add 9680 -24 9720 8");
		for (int i = 0; i < 6; i++) {
			tour.run(animal.formatted("gazelle", 9695 + i * 1.9, -7 - i % 3 * 2.2, 40 + i * 50, still + ",Variant:" + (i % 3 == 0 ? 0 : 1)));
		}
		tour.run(animal.formatted("zebra", 9697, -12, 70, still), animal.formatted("zebra", 9702, -13, 120, still));
		tour.shoot("grazers_herd", 25);
		tour.run("forceload add 9780 -20 9820 8", "fill 9796 -60 -7 9804 -59 -1 minecraft:barrier", "fill 9797 -60 -6 9803 -59 -2 minecraft:air",
				"tp @a 9800 -60 2.2 180 20");
		for (int i = 0; i < 4; i++) {
			tour.run(animal.formatted("warthog", 9797.6 + i * 1.6, -3 - i % 2 * 1.5, 60 + i * 60, i == 3 ? ",Age:-24000" : ""));
		}
		for (int i = 0; i < 8; i++) {
			tour.shoot("grazers_alive_" + i, 60);
		}
		tour.run("gamemode creative @a");
	}

	/** The animals of the woods, among trees. */
	private static void jungle(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "tp @a 10500 -60.4 -0.2 180 10", "forceload add 10470 -34 10530 8");
		int[][] trees = {{10492, -10}, {10508, -9}, {10496, -16}, {10504, -17}, {10488, -18}, {10513, -16}, {10500, -22}};
		for (int[] tree : trees) {
			tour.run("place feature minecraft:%s %d -60 %d".formatted(tree[0] % 4 == 0 ? "jungle_tree" : "jungle_bush", tree[0], tree[1]));
		}
		String[] plants = {"short_grass", "fern", "vailor_wilds:bird_of_paradise", "short_grass", "vailor_wilds:moth_orchid", "vailor_wilds:tiger_orchid", "fern"};
		for (int i = 0; i < 42; i++) {
			String plant = plants[i % plants.length];
			tour.run("setblock %d -60 %d %s keep".formatted(10489 + i * 7 % 23, -7 - i * 5 % 11, plant.contains(":") ? plant : "minecraft:" + plant));
		}
		String[] clear = {"gamerule mob_drops false", "kill @e[type=!player]"};
		tour.run(animal.formatted("gorilla", 10502, -60, -5.4, 115, ",Variant:1"), animal.formatted("gorilla", 10498, -60, -5.2, 325, ",Variant:0"),
				animal.formatted("gorilla", 10499.8, -60, -3.6, 350, ",Age:-24000"));
		tour.shoot("jungle_gorillas", 30);
		tour.run(clear);
		tour.shoot("jungle_clear", 100);
		tour.run(animal.formatted("tiger", 10498, -60, -5, 300, ",Variant:0"), animal.formatted("tiger", 10502.2, -60, -5.4, 50, ",Variant:1"),
				animal.formatted("tiger", 10500, -60, -3.4, 350, ",Age:-24000"));
		tour.shoot("jungle_tigers", 30);
		tour.run(clear);
		tour.shoot("jungle_clear", 100);
		tour.run("tp @a 10500 -61 -0.4 180 10");
		for (int i = 0; i < 3; i++) {
			tour.run(animal.formatted("monkey", 10498.4 + 1.6 * i, -60, i == 1 ? -2.4 : -2.8, 335 + 25 * i, ",Variant:" + i));
		}
		tour.shoot("jungle_monkeys", 30);
		tour.run(clear);
		tour.shoot("jungle_clear", 100);
		tour.run("fill 10497 -60 -3 10503 -60 -3 minecraft:jungle_log[axis=x]", "tp @a 10500 -60.3 -0.2 180 6");
		for (int i = 0; i < 6; i++) {
			// Awake, or they hang in the air with their wings out.
			tour.run(animal.replace("NoAI:1b,", "").formatted(i < 4 ? "macaw" : "toucan", 10497.5 + 1.0 * i, -59, -2.5, i < 3 ? 310 : 50, ",Variant:" + i % 4));
		}
		tour.shoot("jungle_birds", 8);
		tour.shoot("jungle_birds_later", 12);
		tour.run(clear);
		tour.shoot("jungle_clear", 100);
		tour.run("fill 10497 -60 -3 10503 -60 -3 minecraft:air", "fill 10496 -61 -7 10504 -61 -5 minecraft:water", "tp @a 10500 -59.6 0.5 180 22",
				animal.formatted("anaconda", 10500, -60, -3.6, 70, ""));
		tour.shoot("jungle_anaconda", 30);
		tour.run(clear);
		tour.run("gamemode creative @a");
	}

	/** A bank with reeds, and every animal of the rivers on it or in the water. */
	private static void river(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,OnGround:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "tp @a 11100 -60.2 0.5 180 14", "forceload add 11070 -30 11130 8",
				"fill 11080 -63 -20 11120 -61 -7 minecraft:water", "fill 11080 -64 -20 11120 -64 -7 minecraft:clay", "fill 11080 -61 -6 11120 -61 -6 minecraft:mud");
		for (int i = 0; i < 30; i++) {
			tour.run("setblock %d -63 %d minecraft:seagrass".formatted(11085 + i * 7 % 29, -8 - i * 5 % 11),
					"setblock %d -60 %d minecraft:short_grass keep".formatted(11088 + i * 11 % 25, -3 - i % 3));
		}
		for (int x : new int[] {11091, 11092, 11094, 11107, 11108, 11110}) {
			tour.run("fill %d -60 -6 %d %d -6 minecraft:sugar_cane".formatted(x, x, -59 + x % 2));
		}
		String[] clear = {"gamerule mob_drops false", "kill @e[type=!player]"};
		String[][] shots = {
				{"hippos", "tp @a 11100 -60.2 0.5 180 14", animal.formatted("hippo", 11098, -60, -4.6, 325, ""), animal.formatted("hippo", 11102.4, -60, -3.6, 20, ",Age:-24000"),
						animal.formatted("hippo", 11103.5, -62.2, -9, 20, "")},
				{"alligators", "tp @a 11100 -59 1.6 180 24", animal.formatted("alligator", 11096.8, -60, -4, 320, ",Variant:0"), animal.formatted("alligator", 11100, -60, -4.6, 340, ",Variant:1"),
						animal.formatted("alligator", 11103.2, -60, -4, 30, ",Variant:2")},
				{"otters", "tp @a 11100 -61 0.4 180 14", animal.formatted("otter", 11098.6, -60, -1.9, 320, ""), animal.formatted("otter", 11099.9, -60, -2.2, 60, ""),
						animal.formatted("snapping_turtle", 11101.3, -60, -1.9, 40, ""), animal.formatted("otter", 11100.6, -60, -1.2, 350, ",Age:-24000")},
				{"capybaras", "tp @a 11100 -61 0.4 180 14", animal.formatted("capybara", 11098.7, -60, -2.8, 310, ""), animal.formatted("capybara", 11101, -60, -2.6, 40, ""),
						animal.formatted("capybara", 11099.8, -60, -1.7, 350, ",Age:-24000")},
				{"herons", "tp @a 11100 -60.8 0.4 180 8", animal.formatted("heron", 11098.8, -60, -2.4, 310, ",Variant:0"), animal.formatted("heron", 11101, -60, -2.6, 50, ",Variant:1")}};
		for (String[] shot : shots) {
			tour.run(java.util.Arrays.copyOfRange(shot, 1, shot.length));
			tour.shoot("river_" + shot[0], 30);
			tour.run(clear);
			tour.context.waitTicks(80);
		}
		tour.run("fill 11200 -62 -8 11212 -56 2 minecraft:water", "fill 11200 -63 -8 11212 -63 2 minecraft:sand", "fill 11200 -62 -9 11212 -56 -9 minecraft:mossy_cobblestone", "tp @a 11206 -60.9 0 180 6",
				"effect give @a minecraft:night_vision infinite 0 true", animal.formatted("catfish", 11204.8, -60, -3, 300, ""), animal.formatted("catfish", 11207.4, -60, -3.2, 60, ",Variant:1"),
				animal.formatted("piranha", 11205.6, -60.2, -1.7, 300, ""), animal.formatted("piranha", 11206.5, -60, -1.8, 70, ""));
		tour.shoot("river_fish", 30);
		tour.run("effect clear @a");
		tour.run(clear);
		tour.run("gamemode creative @a");
	}

	private static void woods(Tour tour) {
		String animal = "summon vailor_wilds:%s %s -60 %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "tp @a 9900 -60.2 0.5 180 8", "forceload add 9870 -30 9930 8");
		int[][] trees = {{9893, -8}, {9897, -13}, {9903, -12}, {9908, -7}, {9890, -14}, {9911, -14}, {9900, -18}};
		for (int[] tree : trees) {
			tour.run("place feature minecraft:%s %d -60 %d".formatted(tree[0] % 3 == 0 ? "birch" : "oak", tree[0], tree[1]));
		}
		for (int i = 0; i < 40; i++) {
			tour.run("setblock %d -60 %d minecraft:%s keep".formatted(9889 + i * 7 % 23, -4 - i * 5 % 13, i % 4 == 0 ? "fern" : i % 9 == 0 ? "oxeye_daisy" : "short_grass"));
		}
		tour.run(animal.formatted("deer", 9896.8, -4.6, 310, ",Variant:0"), animal.formatted("deer", 9899.2, -6, 60, ",Variant:1"),
				animal.formatted("deer", 9898.6, -3.6, 340, ",Age:-24000"), animal.formatted("boar", 9902.6, -4.2, 35, ""),
				animal.formatted("boar", 9904.2, -5.8, 60, ""), animal.formatted("boar", 9901.2, -3.4, 10, ",Age:-24000"));
		tour.shoot("woods_deer_boar", 30);
		tour.run("gamerule mob_drops false", "kill @e[type=!player]");
		tour.shoot("woods_clear", 100);
		tour.run("tp @a 9900 -61 0.5 180 14", animal.formatted("skunk", 9899.2, -1.9, 325, ""),
				animal.formatted("skunk", 9900.7, -2, 50, ""), animal.formatted("raccoon", 9902, -2.8, 30, ""), animal.formatted("raccoon", 9897.8, -3, 320, ""));
		tour.shoot("woods_skunks", 25);
		tour.run("gamerule mob_drops false", "kill @e[type=!player]");
		tour.shoot("woods_clear", 100);
		tour.run("tp @a 9900 -60.4 0.5 180 12", animal.formatted("bear", 9897.7, -4.6, 325, ",Variant:0"),
				animal.formatted("bear", 9902, -4.8, 35, ",Variant:1"), animal.formatted("bear", 9900, -3, 350, ",Variant:0,Age:-24000"));
		tour.shoot("woods_bears", 25);
		tour.run("kill @e[type=!player]", "gamemode creative @a");
	}

	/** What lives in a dappled forest, and in the water beside one. */
	private static void dappled(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,OnGround:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String free = "summon vailor_wilds:%s %s %s %s {PersistenceRequired:1b%s}";
		tour.run("time set 5000", "weather clear", "gamemode spectator @a", "tp @a 11600 -59.4 3 180 10", "forceload add 11570 -40 11630 20",
				"fillbiome 11576 -64 -36 11624 -50 6 minecraft:dappled_forest");
		String[] trees = {"red_poplar_leaf_litter", "orange_poplar_leaf_litter", "yellow_poplar_leaf_litter", "orange_poplar_leaf_litter", "red_poplar_leaf_litter"};
		int[][] places = {{11590, -8}, {11594, -12}, {11607, -9}, {11611, -13}, {11600, -16}, {11586, -14}, {11604, -20}, {11596, -21}, {11613, -5}, {11587, -3}, {11609, -24}, {11591, -26}};
		for (int i = 0; i < places.length; i++) {
			tour.run("place feature minecraft:%s %d -60 %d".formatted(trees[i % trees.length], places[i][0], places[i][1]));
		}
		tour.run("place feature minecraft:fallen_poplar_tree 11602 -60 -11");
		for (int i = 0; i < 40; i++) {
			tour.run("setblock %d -60 %d minecraft:short_grass keep".formatted(11588 + i * 7 % 25, -3 - i * 5 % 19));
		}
		tour.context.waitTicks(60);
		for (int i = 0; i < 26; i++) {
			tour.run("setblock %d -60 %d vailor_wilds:autumn_fern keep".formatted(11589 + i * 11 % 24, -4 - i * 7 % 18));
		}
		tour.context.waitTicks(60);
		tour.run("tp @a 11600 -60.4 0.2 180 8",
				animal.formatted("deer", 11597, -60, -4.4, 320, ",Variant:2"), animal.formatted("deer", 11595.6, -60, -5.4, 300, ",Variant:3"), animal.formatted("bear", 11603.6, -60, -4.4, 35, ",Variant:6"),
				animal.formatted("lynx", 11601.1, -60, -2.9, 20, ",Variant:0"), animal.formatted("turkey", 11599.4, -60, -3, 330, ",Variant:0"), animal.formatted("turkey", 11598.2, -60, -2.6, 320, ",Variant:1"),
				animal.formatted("squirrel", 11600.4, -60, -1.6, 340, ",Variant:2"), "setblock 11602 -60 -3 minecraft:oak_fence", animal.formatted("owl", 11602.5, -59, -2.5, 25, ",Variant:2"));
		tour.shoot("dappled_animals", 40);
		tour.run("gamerule mob_drops false", "kill @e[type=!player]", "setblock 11602 -60 -3 minecraft:air");
		tour.context.waitTicks(80);
		tour.run("fill 11588 -62 -9 11612 -61 -3 minecraft:water", "fill 11588 -63 -9 11612 -63 -3 minecraft:gravel", "fill 11588 -60 -9 11612 -56 -3 minecraft:air", "tp @a 11600.4 -60.4 -0.6 180 16");
		for (int i = 0; i < 18; i++) {
			tour.run("setblock %d -60 %d vailor_wilds:%s_drifting_leaves keep".formatted(11589 + i * 7 % 23, -4 - i * 3 % 6, List.of("red", "orange", "yellow").get(i % 3)));
		}
		for (int i = 0; i < 9; i++) {
			tour.run("setblock %d -60 %d vailor_wilds:cranberry[ripe=%b] keep".formatted(11592 + i * 2, -10 - i % 2, i % 3 != 0), "setblock %d -60 -10 vailor_wilds:autumn_cattail[half=lower]".formatted(11591 + i * 2),
					"setblock %d -59 -10 vailor_wilds:autumn_cattail[half=upper]".formatted(11591 + i * 2));
		}
		tour.run("setblock 11597 -60 -2 vailor_wilds:cranberry[ripe=true]", "setblock 11603 -60 -2 vailor_wilds:cranberry[ripe=true]", "setblock 11604 -60 -2 vailor_wilds:cranberry[ripe=false]",
				free.formatted("goose", 11598, -60.6, -5.2, ",Variant:0"), free.formatted("goose", 11599.6, -60.6, -5.8, ",Variant:0"), free.formatted("goose", 11598.8, -60.6, -4.6, ",Variant:0,Age:-24000"),
				free.formatted("goose", 11601, -60.6, -5, ",Variant:1"), free.formatted("duck", 11602.4, -60.6, -4.6, ",Variant:2"), free.formatted("duck", 11603.2, -60.6, -5.2, ",Variant:2"));
		for (int i = 0; i < 5; i++) {
			tour.shoot("dappled_water_" + i, 60);
		}
		tour.run("kill @e[type=!player]");
		tour.context.waitTicks(80);
		// Looking down into the shallows.
		tour.run("tp @a 11600.2 -63.2 -1.4 180 22", "effect give @a minecraft:night_vision 60 0 true", "fill 11588 -60 -9 11612 -60 -4 minecraft:air", "fill 11588 -64 -10 11612 -64 1 minecraft:clay", "fill 11588 -63 -9 11612 -61 0 minecraft:water",
				animal.formatted("giant_salamander", 11599, -63, -4.6, 300, ",Variant:0"), animal.formatted("giant_salamander", 11601.6, -63, -6, 60, ",Variant:1"),
				animal.formatted("crayfish", 11600.4, -63, -3.8, 340, ",Variant:0"), animal.formatted("crayfish", 11602, -63, -4.2, 20, ",Variant:1"),
				animal.formatted("red_salmon", 11599, -62.2, -6.8, 280, ""), animal.formatted("red_salmon", 11600.4, -61.9, -7.4, 280, ""), animal.formatted("red_salmon", 11601.8, -62.3, -8.2, 285, ""));
		tour.shoot("dappled_shallows", 60);
		tour.run("kill @e[type=!player]");
		tour.context.waitTicks(80);
		// The salmon run: a step in the river with a bear beside it.
		tour.run("fill 11588 -62 -2 11612 -61 1 minecraft:grass_block", "fill 11594 -62 -9 11606 -59 -3 minecraft:stone", "fill 11595 -62 -8 11600 -61 -4 minecraft:water", "fill 11601 -62 -8 11605 -60 -4 minecraft:water",
				"fill 11595 -60 -8 11600 -59 -4 minecraft:air", "fill 11594 -59 -9 11606 -59 -3 minecraft:air", "fill 11594 -60 -3 11600 -60 -3 minecraft:air", "tp @a 11598.6 -59.4 -0.4 205 22", free.formatted("bear", 11604, -60, -2.4, ",Variant:6"));
		for (int i = 0; i < 6; i++) {
			tour.run(free.formatted("red_salmon", 11597 + i * 0.6, -61.6, -6, ""));
		}
		for (int i = 0; i < 30; i++) {
			tour.shoot("dappled_run_" + i, 6);
		}
		tour.run("kill @e[type=!player]");
		tour.context.waitTicks(80);
		// A tom among his hens, and geese on the wing.
		tour.run("fill 11588 -62 -9 11612 -61 1 minecraft:grass_block", "fill 11594 -60 -9 11606 -57 -3 minecraft:air", "fill 11595 -61 -8 11605 -56 -1 minecraft:barrier hollow", "fill 11595 -61 -8 11605 -61 -1 minecraft:grass_block", "tp @a 11600 -60.6 -2.2 180 10", "effect clear @a");
		for (int i = 0; i < 3; i++) {
			tour.run(free.formatted("turkey", 11598.5 + i * 1.5, -60, -4.5, ",Variant:" + (i == 1 ? 0 : 1)));
		}
		for (int i = 0; i < 12; i++) {
			if (i == 1) {
				// Somebody they can see.
				tour.run("clear @a", "gamemode survival @a", "tp @a 11600 -60 -2 180 12");
				tour.context.runOnClient(client -> client.gui.hud.toggle());
			}
			tour.shoot("dappled_turkeys_" + i, 40);
		}
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("kill @e[type=!player]", "fill 11595 -60 -8 11605 -56 -1 minecraft:air", "gamemode spectator @a", "tp @a 11600 -50 20 180 -14");
		tour.context.waitTicks(80);
		for (int i = 0; i < 7; i++) {
			tour.run(free.formatted("goose", 11597 + i, -60, 6 + i % 2, ",Variant:0"));
		}
		tour.context.waitTicks(20);
		tour.world.getServer().runOnServer(server -> server.overworld().getEntities(DappledAnimals.GOOSE, goose -> true).getFirst().startFlying());
		for (int i = 0; i < 14; i++) {
			tour.shoot("dappled_geese_" + i, 20);
		}
		tour.run("kill @e[type=!player]", "gamemode creative @a");
	}

	/** Beavers at a finished lodge and kingfishers, posed first and then left to themselves. */
	private static void beavers(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {OnGround:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String still = ",NoAI:1b";
		String[] clear = {"gamerule mob_drops false", "kill @e[type=!player]"};
		tour.run("time set 9500", "weather clear", "gamemode spectator @a", "tp @a 11400.4 -60.9 -0.2 180 12", "forceload add 11370 -30 11430 8",
				"fill 11388 -62 -16 11412 -61 -5 minecraft:water", "fill 11388 -63 -16 11412 -63 -5 minecraft:clay", "fill 11388 -61 -4 11412 -61 -4 minecraft:mud");
		for (int x : new int[] {11391, 11392, 11408, 11410}) {
			tour.run("fill %d -60 -4 %d %d -4 minecraft:sugar_cane".formatted(x, x, -59 + x % 2));
		}
		tour.run("place feature minecraft:birch 11395 -60 -18", "place feature minecraft:oak 11405 -60 -19", "place feature minecraft:birch 11411 -60 -18");
		String lodge = "setblock %d %d %d vailor_wilds:beaver_lodge[layers=%d,waterlogged=%b]";
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				tour.run("setblock %d -62 %d minecraft:clay".formatted(11401 + x, -7 + z),
						lodge.formatted(11401 + x, -61, -7 + z, x != 0 && z != 0 ? 2 : 4, true));
				if (x == 0 || z == 0) {
					tour.run(lodge.formatted(11401 + x, -60, -7 + z, x == 0 && z == 0 ? 3 : 1, false));
				}
			}
		}
		tour.run(animal.formatted("beaver", 11399, -60, -2.9, 325, still), animal.formatted("beaver", 11400.3, -60, -2.2, 20, still + ",Age:-24000"),
				animal.formatted("beaver", 11401.7, -60, -3, 40, still), animal.formatted("beaver", 11398.4, -60.6, -5.6, 320, still));
		tour.shoot("beaver_lodge", 40);
		tour.run(clear);
		tour.context.waitTicks(80);
		tour.run("tp @a 11400.5 -60.4 -0.2 180 2", "setblock 11399 -60 -3 minecraft:oak_fence", "setblock 11400 -60 -3 minecraft:oak_fence", "setblock 11401 -60 -3 minecraft:oak_fence",
				animal.formatted("kingfisher", 11399.5, -59, -2.5, 320, still + ",Variant:0"), animal.formatted("kingfisher", 11401.5, -59, -2.5, 50, still + ",Variant:1"));
		tour.shoot("kingfishers", 30);
		tour.run(clear);
		tour.run("fill 11399 -60 -3 11401 -60 -3 minecraft:air", "fill 11394 -61 -11 11407 -52 1 minecraft:barrier hollow", "fill 11394 -61 -3 11407 -61 1 minecraft:grass_block",
				"fill 11394 -61 -11 11407 -61 -4 minecraft:water", "fill 11400 -61 -8 11402 -60 -6 minecraft:air", "fill 11400 -61 -8 11402 -61 -6 minecraft:water",
				"fill 11397 -56 -4 11399 -55 -2 minecraft:birch_leaves", "fill 11398 -60 -3 11398 -56 -3 minecraft:birch_log", "tp @a 11402.6 -60.6 -1.6 105 10", "time set 9500");
		tour.context.waitTicks(80);
		for (int i = 0; i < 3; i++) {
			tour.run(animal.formatted("beaver", 11400 + i, -60, -1.5 - i * 0.5, 90, ""));
		}
		tour.run(animal.formatted("kingfisher", 11403.5, -60, -1.5, 90, ",Variant:0"), animal.formatted("kingfisher", 11404.5, -60, -2.5, 90, ",Variant:0"));
		for (int i = 0; i < 24; i++) {
			tour.shoot("beaver_live_" + i, 30);
		}
		tour.run(clear);
		tour.run("gamemode creative @a");
	}

	/** Squirrels and woodpeckers going about their day on their own, so several pictures of each to choose from. */
	private static void trunks(Tour tour) {
		String animal = "summon vailor_wilds:%s %s -60 %s {PersistenceRequired:1b,Rotation:[%df,0f],Variant:%d}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "tp @a 10300 -60.6 0.5 180 -4", "forceload add 10280 -20 10320 8",
				"fill 10295 -61 -7 10305 -53 0 minecraft:barrier hollow", "fill 10295 -61 -7 10305 -61 0 minecraft:grass_block");
		int[][] trees = {{10298, -4}, {10302, -3}, {10300, -12}, {10292, -9}, {10308, -10}};
		for (int[] tree : trees) {
			tour.run("place feature minecraft:%s %d -60 %d".formatted(tree[0] % 4 == 2 ? "birch" : "oak", tree[0], tree[1]));
		}
		for (int i = 0; i < 3; i++) {
			tour.run(animal.formatted("squirrel", 10299 + i, -2.5, 20 * i, i % 2), animal.formatted("woodpecker", 10299 + i, -4.5, 20 * i, i % 2));
		}
		tour.shoot("trunks_ground", 30);
		tour.run("gamerule mob_drops false", "kill @e[type=!player]", "forceload add 10330 -20 10370 8");
		// One tall bare trunk with nowhere else to go.
		tour.run("fill 10347 -61 -7 10353 -55 -1 minecraft:barrier hollow", "fill 10347 -61 -7 10353 -61 -1 minecraft:grass_block");
		for (int[] tree : new int[][] {{10350, -4}, {10342, -14}, {10346, -17}, {10356, -15}, {10360, -12}}) {
			tour.run("fill %1$d -54 %2$d %3$d -52 %4$d minecraft:oak_leaves".formatted(tree[0] - 2, tree[1] - 2, tree[0] + 2, tree[1] + 2),
					"fill %1$d -60 %2$d %1$d -53 %2$d minecraft:oak_log".formatted(tree[0], tree[1]));
		}
		// Nobody climbs where the camera cannot see it.
		tour.run("fill 10350 -60 -5 10350 -55 -5 minecraft:barrier", "fill 10349 -60 -4 10349 -55 -4 minecraft:barrier", "tp @a 10353 -59.6 -1.3 136 -2");
		tour.run(animal.formatted("squirrel", 10351.5, -2.5, 90, 0), animal.formatted("squirrel", 10352.5, -4.5, 90, 1), animal.formatted("squirrel", 10350.5, -2.2, 90, 0),
				animal.formatted("squirrel", 10351.5, -5.5, 90, 1), animal.formatted("squirrel", 10348.5, -3.5, 90, 0));
		for (int i = 1; i <= 14; i++) {
			tour.shoot("squirrel_" + i, 40);
		}
		tour.run("kill @e[type=!player]");
		tour.context.waitTicks(60);
		tour.run(animal.formatted("woodpecker", 10351.5, -2.5, 90, 0), animal.formatted("woodpecker", 10352.5, -4.5, 90, 1), animal.formatted("woodpecker", 10350.5, -2.2, 90, 0),
				animal.formatted("woodpecker", 10351.5, -5.5, 90, 1), animal.formatted("woodpecker", 10348.5, -3.5, 90, 0));
		for (int i = 1; i <= 14; i++) {
			tour.shoot("woodpecker_" + i, 40);
		}
		tour.run("gamerule mob_drops false", "kill @e[type=!player]", "gamemode creative @a");
	}

	/** Feet, feelers and the ostrich, each kind from ahead and from the side. */
	private static void feet(Tour tour) {
		String animal = "summon %s %s %s %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a");
		// Name, how far away the camera stands, and its height above the ground.
		Object[][] kinds = {{"vailor_wilds:lion", 4.4, 1.6}, {"vailor_wilds:tiger", 4.2, 1.6}, {"vailor_wilds:hyena", 3.4, 1.4}, {"vailor_wilds:monkey", 2.4, 1.1},
				{"vailor_wilds:fennec", 2, .9}, {"vailor_wilds:butterfly", 1.2, .9}, {"vailor_wilds:zebra", 4.4, 1.8}, {"vailor_encore:ostrich", 5, 1.9}};
		for (int i = 0; i < kinds.length; i++) {
			int x = 9000 + i * 40;
			double far = ((Number) kinds[i][1]).doubleValue();
			double high = ((Number) kinds[i][2]).doubleValue();
			// A spectator's eyes are 1.62 above its feet.
			tour.run("tp @a %s %s 0.5 180 12".formatted(x, -61.62 + high), "forceload add %d -12 %d 8".formatted(x - 12, x + 12));
			String ground = i == 5 ? "-59.6" : "-60";
			tour.run(animal.formatted(kinds[i][0], x - far * 0.33, ground, 0.5 - far, 25), animal.formatted(kinds[i][0], x + far * 0.33, ground, 0.5 - far, 100));
			tour.shoot("feet_" + ((String) kinds[i][0]).split(":")[1], 25);
			tour.run("forceload remove %d -12 %d 8".formatted(x - 12, x + 12));
		}
		tour.run("gamemode creative @a");
	}

	/** Animals close enough to judge their eyes: one looks past the camera, one stands sideways. */
	private static void faces(Tour tour) {
		String animal = "summon vailor_wilds:%s %s -60 %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]}";
		tour.run("time set 6000", "weather clear", "gamemode spectator @a");
		// Name, how far away the camera stands, and its height above the ground.
		Object[][] kinds = {{"bison", 4.4, 1.9}, {"rattlesnake", 1.9, 1.1}, {"zebra", 3.6, 2.2}, {"rhino", 4.8, 2}, {"hyena", 3, 1.7}, {"elephant", 7, 3.6},
				{"giraffe", 6, 5}, {"tiger", 4, 1.7}, {"gorilla", 4, 1.9}, {"anaconda", 3, 1.3}, {"capybara", 2.6, 1.5}, {"heron", 2.2, 1.7}, {"hippo", 5, 2},
				{"walrus", 4.4, 2}, {"raccoon", 2.1, 1.2}, {"skunk", 1.9, 1.1}, {"duck", 1.7, 1.1}, {"otter", 2.1, 1.1}, {"tortoise", 2, 1.1}, {"guinea_pig", 1.4, .8},
				{"sheepdog", 2.4, 1.4}, {"mountain_dog", 2.8, 1.5}, {"lizard", 1.4, .8}, {"beetle", 1.2, .7}, {"red_panda", 2, 1.2}};
		for (int i = 0; i < kinds.length; i++) {
			int x = 8000 + i * 40;
			double far = ((Number) kinds[i][1]).doubleValue();
			double high = ((Number) kinds[i][2]).doubleValue();
			// A spectator's eyes are 1.62 above its feet.
			tour.run("tp @a %s %s 0.5 180 18".formatted(x, -61.62 + high), "forceload add %d -12 %d 8".formatted(x - 12, x + 12));
			tour.run(animal.formatted(kinds[i][0], x - far * 0.33, 0.5 - far, 25), animal.formatted(kinds[i][0], x + far * 0.33, 0.5 - far, 100));
			tour.shoot("face_" + kinds[i][0], 25);
			tour.run("forceload remove %d -12 %d 8".formatted(x - 12, x + 12));
		}
		tour.run("gamemode creative @a");
	}

	private static void builtMills(Tour tour) {
		Path file = Path.of("../../../../machina/art/photo-commands-mills.txt");
		tour.runAsPlayer(section(file, "# -- Nothing but wool, four arms"));
		tour.shoot("mill_four_1", 60);
		tour.shoot("mill_four_2", 15);
		tour.run("tp @a 3024.5 -52 16.5 125 0");
		tour.shoot("mill_four_side", 20);
		tour.run("data remove block 3000 -53 0 built_arms", "tp @a 3000.5 -57 20.5 180 -8");
		tour.shoot("mill_four_rest", 30);
		String[][] scenes = {{"mill_1", "# -- Two arms"}, {"mill_2", "# -- Coloured wool"}, {"mill_3", "# -- Half built: it must stand still, with the block at fault outlined in red once a second"}, {"mill_4", "# -- Log stocks, broad blades and a tower"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 60);
		}
	}

	private static void pets(Tour tour) {
		Path file = Path.of("../../../../wilds/art/pets-photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"dogs", "# -- Four breeds"}, {"dog_coats", "# -- Every coat"}, {"puppies", "# -- Puppies"}, {"pet_beds", "# -- Pet beds"},
				{"ferrets", "# -- Ferrets"}, {"hedgehogs", "# -- Hedgehogs"}, {"hedgehog_rolls_up", "# -- A hedgehog rolls"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], 60);
		}
		tour.run("kill @e[type=minecraft:husk]");
		collarsAndBeds(tour, "pets", 1540, "sheepdog", "hound", "terrier", "mountain_dog", "ferret", "monkey", "raccoon", "otter");
	}

	private static void homePets(Tour tour) {
		Path file = Path.of("../../../../wilds/art/pets-photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		String[][] scenes = {{"red_pandas", "# -- Red pandas", "60"}, {"red_panda_stands", "# -- A red panda stands", "60"}, {"fennecs", "# -- Fennecs", "60"},
				{"tortoises", "# -- Tortoises", "60"}, {"tortoise_shell", "# -- A tortoise in its shell", "50"}, {"chameleons", "# -- Chameleons", "220"},
				{"geckos", "# -- Geckos, four", "60"}, {"guinea_pigs", "# -- Guinea pigs", "60"}, {"hamsters", "# -- Hamsters", "60"}, {"hutch_and_wheels", "# -- Hutch", "80"}};
		for (String[] scene : scenes) {
			tour.runAsPlayer(section(file, scene[1]));
			tour.shoot(scene[0], Integer.parseInt(scene[2]));
		}
		tour.run("kill @e[type=minecraft:husk]");
		collarsAndBeds(tour, "home_pets", 1580, "red_panda", "fennec", "tortoise", "chameleon", "gecko", "guinea_pig", "hamster", "hedgehog");
		tour.run("time set 14500", "effect give @a minecraft:night_vision 600 0 true");
		tour.runAsPlayer(section(file, "# -- Geckos on the walls"));
		for (int i = 1; i <= 3; i++) {
			tour.shoot("geckos_walls_" + i, 500);
		}
		tour.run("time set 2000", "effect clear @a");
	}

	private static void collarsAndBeds(Tour tour, String name, int x, String... owned) {
		// Each has an owner here, so it wears a collar and knows its bed.
		tour.stand(x + 10, 1, 3, 0, 20);
		for (int i = 0; i < owned.length; i++) {
			tour.run("summon vailor_wilds:%s %s %s 7.5 {Rotation:[180f,0f]}".formatted(owned[i], x + 5.5 + i * 1.5, GROUND));
		}
		tour.world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			DyeColor[] colours = {DyeColor.RED, DyeColor.LIGHT_BLUE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK, DyeColor.ORANGE, DyeColor.CYAN, DyeColor.WHITE};
			for (WildAnimal pet : server.overworld().getEntitiesOfClass(WildAnimal.class, new AABB(x, -64, 0, x + 22, -50, 16))) {
				pet.tame(player);
				pet.keeping().order(Order.SIT);
				if (pet.collar() != null) {
					pet.setCollar(colours[Math.floorMod((int) pet.getX(), colours.length)]);
				}
			}
		});
		tour.shoot(name + "_with_collars", 40);
		for (int i = 0; i < owned.length; i++) {
			tour.run("setblock %d %s 10 vailor_wilds:pet_bed[color=%s]".formatted(x + 4 + i * 2, GROUND, List.of("red", "light_blue", "yellow", "lime", "pink", "orange", "cyan", "white").get(i)));
		}
		tour.run("time set 14500", "effect give @a minecraft:night_vision 600 0 true");
		tour.world.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(WildAnimal.class, new AABB(x, -64, 0, x + 22, -50, 16))
				.forEach(pet -> pet.keeping().order(Order.STAY_HOME)));
		tour.stand(x + 10, 2, 5, 0, 30);
		tour.shoot(name + "_in_bed", 400);
		tour.run("time set 2000", "effect clear @a");
	}

	/** Who sleeps where: the day's animals by night, the night's animals by day. */
	private static void petBeds(Tour tour) {
		String[] owned = {"red_panda", "fennec", "tortoise", "chameleon", "gecko", "guinea_pig", "hamster", "hedgehog"};
		int x = 1880;
		tour.run("gamemode spectator @a", "time set 14500", "weather clear");
		tour.stand(x + 11, 2, 5, 0, 32);
		tour.context.waitTicks(40);
		for (int i = 0; i < owned.length; i++) {
			tour.run("setblock %d %s 10 %s".formatted(x + 4 + i * 2, GROUND, i == 5 || i == 6 ? "vailor_wilds:pet_hutch" : "vailor_wilds:pet_bed[color=%s]"
					.formatted(List.of("red", "light_blue", "yellow", "lime", "pink", "orange", "cyan", "white").get(i))));
			tour.run("summon vailor_wilds:%s %s %s 7.5 {Rotation:[180f,0f]}".formatted(owned[i], x + 4.5 + i * 2, GROUND));
		}
		tour.world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			for (WildAnimal pet : server.overworld().getEntitiesOfClass(WildAnimal.class, new AABB(x, -64, 0, x + 24, -50, 16))) {
				pet.tame(player);
				pet.keeping().order(Order.STAY_HOME);
			}
		});
		tour.run("time set 16000", "effect give @a minecraft:night_vision 600 0 true");
		tour.shoot("beds_night", 1200);
		tour.run("time set 5500", "effect clear @a");
		tour.shoot("beds_day", 1200);
		tour.stand(x + 6, 1, 7, 0, 32);
		tour.shoot("beds_day_left", 10);
		tour.stand(x + 16, 1, 7, 0, 32);
		tour.shoot("beds_day_right", 10);
		tour.run("gamemode creative @a", "time set 2000");
		tour.runAsPlayer(section(Path.of("../../../../wilds/art/photo-commands-looks.txt"), "# -- Capybaras, otter"));
		tour.shoot("capybara", 40);
	}

	private static void golems(Tour tour) {
		Path file = Path.of("../../../../stonewake/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		// The number in the list, the name of the pictures, and the ticks before each of them.
		Object[][] scenes = {{1, "front", 40}, {2, "back", 20}, {3, "rest", 60}, {4, "bundles", 40}, {5, "names", 40}, {6, "night", 40},
				{8, "walk", 60, 70, 70}, {10, "healing", 40}, {11, "swamp", 5, 15, 40}, {12, "swamp_hunt", 20, 40, 60}, {13, "allays", 200, 200, 200},
				{14, "hay_close", 40}, {15, "field", 100, 150, 150, 200}, {16, "clay_leads", 40}, {17, "clay_herd", 200, 150, 150, 200, 200}};
		for (Object[] scene : scenes) {
			if (!scene[1].equals("night") && !scene[1].equals("swamp_hunt")) {
				tour.run("time set 2000");
			}
			tour.runAsPlayer(section(file, "# -- " + scene[0] + "."));
			for (int i = 2; i < scene.length; i++) {
				tour.shoot("golems_" + scene[1] + (scene.length > 3 ? "_" + (i - 1) : ""), (int) scene[i]);
			}
		}
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.runAsPlayer(section(file, "# -- 9."));
		tour.shoot("golems_eggs", 20);
		tour.run("clear @a");
	}

	/** All that shines, by night and beside what shines in the game itself. Each picture has a place of its own, 100 blocks from the next. */
	private static void glows(Tour tour) {
		String color = ",\"fabric:attachments\":{\"vailor_refrain:color\":\"%s\"%s}";
		String g = "vailor_stonewake:", d = "vailor_dread:", e = "vailor_encore:", m = "vailor_machina:";
		String home = ",look:\"%s\",order:\"HOME\"";
		tour.run("gamemode creative @a", "time set 18000", "weather clear", "clear @a", "effect clear @a", "gamerule spawn_mobs false");
		tour.context.runOnClient(client -> client.gui.hud.toggle());

		glowing(tour, 0, 3.4, 1, new String[][] {{"minecraft:allay", ""}, {"minecraft:allay", color.formatted("pink", "")}, {"minecraft:allay", color.formatted("red", "")},
				{"minecraft:allay", color.formatted("orange", "")}, {"minecraft:glow_squid", ""}}, 1.1);
		tour.shoot("glows_allays_forest", 40);
		glowing(tour, 1, 3.4, 1, new String[][] {{"minecraft:allay", ""}, {"minecraft:allay", color.formatted("yellow", "")}, {"minecraft:allay", color.formatted("green", "")},
				{"minecraft:allay", color.formatted("gray", "")}, {"minecraft:allay", color.formatted("gray", ",\"vailor_refrain:cheer\":{up:1b,since:0L}")}}, 1.1);
		tour.shoot("glows_allays_others", 40);
		tour.run("time set 6000");
		tour.shoot("glows_allays_others_day", 40);
		glowing(tour, 0, 3.4, 1, new String[0][], 1);
		tour.shoot("glows_allays_forest_day", 40);
		tour.run("time set 18000");

		glowing(tour, 2, 4, 0, new String[][] {{"minecraft:copper_golem", ""}, {g + "small_obsidian_golem", home.formatted("kid")}, {g + "small_obsidian_golem", home.formatted("cube")},
				{g + "small_obsidian_golem", home.formatted("ramling")}}, 1.5);
		tour.run("setblock 16203 -60 9604 minecraft:crying_obsidian");
		tour.shoot("glows_golems_small", 40);
		glowing(tour, 3, 5.5, 0, new String[][] {{g + "obsidian_golem", home.formatted("bull")}, {g + "obsidian_golem", home.formatted("stack")}, {g + "obsidian_golem", home.formatted("ram")}}, 2.4);
		tour.shoot("glows_golems_middle", 40);
		glowing(tour, 4, 8, 0, new String[][] {{g + "great_obsidian_golem", home.formatted("longhorn")}, {g + "great_obsidian_golem", home.formatted("yoke")}, {g + "great_obsidian_golem", home.formatted("demon")}}, 4);
		tour.shoot("glows_golems_great", 40);
		tour.run("time set 6000");
		tour.shoot("glows_golems_great_day", 40);
		tour.run("time set 18000");
		glowing(tour, 5, 6, 0, new String[][] {{g + "amethyst_golem", ""}, {g + "swamp_golem", ",lurking:0b"}, {g + "swamp_golem", ",lurking:1b"}}, 3);
		tour.run("setblock 16507 -60 9607 minecraft:amethyst_cluster");
		tour.shoot("glows_golems_others", 60);

		glowing(tour, 6, 5, 0, new String[][] {{"minecraft:enderman", ""}, {d + "tarrier", ""}, {d + "cortege", ""}, {d + "snuffwick", ",douse_stage:\"GROPING\""}, {"minecraft:spider", ""}}, 1.7);
		tour.shoot("glows_dread", 40);
		glowing(tour, 7, 7, 0, new String[][] {{d + "tall_wight", ",look:4,prowl_stage:\"HUNTING\""}, {d + "crawling_wight", ",look:8,prowl_stage:\"HUNTING\""},
				{d + "squatting_wight", ",look:12,prowl_stage:\"HUNTING\""}, {d + "latchwight", ",look:4,visit_stage:\"LET_IN\""}, {d + "undermire", ""}, {d + "semblant", ",disguise_stage:\"HUNTING\""}}, 2);
		tour.shoot("glows_wights", 40);
		glowing(tour, 8, 8, 0, new String[][] {{"minecraft:blaze", ""}, {e + "wildfire", ",shields:4"}, {e + "wildfire", ",shields:0"}, {e + "moobloom", ",pollinated:1b"}}, 2.4);
		tour.shoot("glows_encore", 80);
		String[] kinds = {"mountain", "mesa", "cold", "swamp", "pale", "nether", "soul"};
		glowing(tour, 9, 6, 0, IntStream.range(0, 7).mapToObj(i -> new String[] {m + "gremlin", ",kind:\"%s\",look:2".formatted(kinds[i])}).toArray(String[][]::new), 1.2);
		tour.shoot("glows_gremlins", 40);
		glowing(tour, 10, 4, 0, new String[][] {{"vailor_wilds:scorpion", ""}, {"vailor_wilds:scorpion", ",Variant:1"}}, 1.2);
		tour.shoot("glows_scorpions", 40);

		// Alive, in the open: they only fly while it is dark.
		tour.runAsPlayer("tp @s 17050.5 -60 9600.5 0 0\nsummon vailor_encore:firefly 17049.5 -59 9604.5 {NoAI:1b}\nsummon vailor_encore:firefly 17052 -59 9605.5 {NoAI:1b}");
		tour.shoot("glows_fireflies", 60);
		// What is molten or hot, from above: a crucible, a bath, a converter, then the tops of a bloomery and of a tower.
		tour.stand(17020, 3, 9600.4, 0, 42);
		tour.run("setblock 17024 -60 9604 minecraft:campfire", "setblock 17024 -59 9604 %scrucible".formatted(m), "summon item 17024.5 -57.9 9604.5 {Item:{id:\"minecraft:gold_ingot\",count:4}}",
				"setblock 17022 -60 9604 minecraft:campfire", "setblock 17022 -59 9604 %splating_bath[facing=north,stand=true]".formatted(m), "item replace block 17022 -59 9604 container.0 with minecraft:gold_ingot 9",
				"setblock 17020 -60 9604 %sconverter[facing=north]".formatted(m), "item replace block 17020 -60 9604 container.0 with %spig_iron_ingot 12".formatted(m), "data merge block 17020 -60 9604 {blown:420d}");
		tour.context.waitTicks(700);
		tour.run("tick freeze", "setblock 17018 -60 9604 %sbloomery[facing=north,half=lower,lit=true]".formatted(m), "setblock 17018 -59 9604 %sbloomery[facing=north,half=upper,lit=true,layers=5]".formatted(m),
				"setblock 17016 -60 9604 %stower_mouth[lit=true,fill=2]".formatted(m));
		tour.shoot("glows_molten", 40);
		tour.run("tick unfreeze");
		// What gives light. Four in a picture, far enough from each other to see whose light it is. Time stands still, or what has no fuel would go out.
		tour.run("tick freeze");
		String[][] lights = {{"minecraft:lantern", d + "cortege_lantern", d + "steadfast_candle", "minecraft:crying_obsidian"},
				{"minecraft:furnace[lit=true]", "vailor_harvest:clay_oven[facing=north,lit=true]", m + "cinderwheel[facing=north,lit=true]", m + "gristjaw[facing=north,lit=true]"},
				{"minecraft:brown_mushroom", "vailor_wilds:foxfire", e + "firefly_bottle", "minecraft:sea_pickle[waterlogged=false]"},
				{"minecraft:blast_furnace[lit=true]", m + "coke_oven[facing=north,half=lower,lit=true]", m + "tower_hearth[facing=north,lit=true]", "vailor_household:elf_fireplace[facing=north,lit=true]"},
				{"minecraft:campfire", m + "bloomery[facing=north,half=lower,lit=true]", m + "converter[facing=north,lit=true]", m + "plating_bath[facing=north,lit=true]"}};
		for (int row = 0; row < lights.length; row++) {
			int x = 17100 + 100 * row;
			tour.runAsPlayer("tp @s %s -59 9599.5 0 12".formatted(x + 0.5));
			tour.run("setblock %d -61 9606 minecraft:mycelium".formatted(x + 6), "setblock %d -61 9606 minecraft:mycelium".formatted(x + 2));
			for (int i = 0; i < 4; i++) {
				tour.run("setblock %d -60 9606 %s".formatted(x + 6 - 4 * i, lights[row][i]));
			}
			tour.shoot("glows_lights_" + (row + 1), 60);
		}
		tour.run("tick unfreeze");
		tour.run("time set 6000");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Creatures in a row, from left to right, all turned to the camera. */
	private static void glowing(Tour tour, int place, double off, double up, String[][] row, double apart) {
		double x = 16000.5 + 100 * place;
		tour.runAsPlayer("tp @s %s -60 9600.5 0 5".formatted(x));
		for (int i = 0; i < row.length; i++) {
			tour.runAsPlayer("summon %s %s %s %s {NoAI:1b,NoGravity:1b,OnGround:1b,PersistenceRequired:1b,Rotation:[180f,0f]%s}".formatted(row[i][0], x + ((row.length - 1) / 2.0 - i) * apart, -60 + up, 9600.5 + off, row[i][1]));
		}
	}

	private static void allays(Tour tour) {
		Path file = Path.of("../../../../refrain/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.runAsPlayer(section(file, "# -- All five"));
		tour.shoot("allays_front", 40);
		tour.run("time set 13000");
		tour.shoot("allays_dusk", 20);
		tour.run("time set 2000");
		tour.runAsPlayer(section(file, "# -- The same from behind"));
		tour.shoot("allays_back", 40);
		tour.runAsPlayer("tp @s 1880.5 -60 1800.5 0 15\n" + section(file, "# -- Each alone"));
		String[] colors = {"green", "red", "orange", "pink", "yellow"};
		for (int i = 0; i < colors.length; i++) {
			tour.runAsPlayer("tp @s " + (1860 + i * 10) + ".5 -60 1800.5 0 15");
			tour.shoot("allays_close_" + colors[i], 20);
		}
		// At home: the elves' dappled forest without the elves, then a corner of a lush cave.
		tour.runAsPlayer("tp @s 850.5 -59 791.5 180 2");
		tour.runAsPlayer(section(Path.of("../../../../household/art/photo-commands.txt"), "# -- A band in a Dappled Forest").lines()
				.filter(line -> !line.startsWith("summon") && !line.startsWith("tp") && !line.startsWith("time")).collect(Collectors.joining("\n")));
		tour.runAsPlayer("time set 5000\ntp @s 850.5 -59.6 790.5 180 0\n" + allay("red", 848.6, -58.9, 787.2) + allay("orange", 850.4, -58.4, 786.6) + allay("pink", 852.3, -58.9, 787.3));
		tour.shoot("allays_forest", 60);
		tour.runAsPlayer("""
				tp @s 1950.5 -60 1800.5 0 0
				fill 1943 -61 1797 1958 -52 1812 minecraft:stone
				fill 1944 -60 1798 1957 -55 1811 minecraft:air
				fill 1944 -61 1798 1957 -61 1811 minecraft:moss_block
				fill 1944 -60 1809 1957 -55 1811 minecraft:moss_block
				fill 1944 -54 1798 1957 -54 1811 minecraft:moss_block
				fill 1946 -55 1806 1946 -56 1806 minecraft:cave_vines_plant[berries=true]
				fill 1949 -55 1808 1949 -57 1808 minecraft:cave_vines_plant[berries=true]
				fill 1953 -55 1807 1953 -56 1807 minecraft:cave_vines_plant[berries=true]
				fill 1955 -55 1805 1955 -57 1805 minecraft:cave_vines_plant[berries=true]
				setblock 1950 -55 1803 minecraft:cave_vines_plant[berries=true]
				setblock 1947 -60 1807 minecraft:flowering_azalea
				setblock 1954 -60 1808 minecraft:azalea
				setblock 1951 -60 1807 minecraft:moss_carpet
				setblock 1952 -54 1800 minecraft:shroomlight
				setblock 1947 -54 1801 minecraft:shroomlight
				""" + allay("green", 1950.4, -58.9, 1804.2));
		tour.shoot("allays_lush", 60);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** The gray allay: beside the blue one, sad and cheered, then watching an elf in a cave. */
	private static void grayAllay(Tour tour) {
		Path file = Path.of("../../../../refrain/art/photo-commands.txt");
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.runAsPlayer(section(file, "# -- Blue, gray at rest"));
		tour.shoot("gray_beside_blue", 60);
		tour.runAsPlayer(section(file, "# -- A gray one watches"));
		tour.shoot("gray_watches_an_elf", 60);
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	private static String allay(String color, double x, double y, double z) {
		return "summon minecraft:allay %s %s %s {NoAI:1b,Rotation:[%df,0f],\"fabric:attachments\":{\"vailor_refrain:color\":\"%s\"}}%n"
				.formatted(x, y, z, z > 1000 ? 165 : 10, color);
	}

	private static void petJourneys(Tour tour) {
		String[] owned = {"sheepdog", "hound", "red_panda", "fennec", "ferret", "otter"};
		DyeColor[] colours = {DyeColor.RED, DyeColor.LIGHT_BLUE, DyeColor.YELLOW, DyeColor.LIME, DyeColor.PINK, DyeColor.ORANGE};
		int x = 8000;
		journeys(tour, "journey", x, () -> {
			for (int i = 0; i < owned.length; i++) {
				tour.run("summon vailor_wilds:%s %s %d %s {Rotation:[0f,0f]}".formatted(owned[i], x - 3 + i * 1.4, GROUND, i % 2 == 0 ? 1.5 : 2.7));
			}
			tour.world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				int i = 0;
				for (WildAnimal pet : server.overworld().getEntitiesOfClass(WildAnimal.class, new AABB(x - 8, -64, -4, x + 10, -50, 8))) {
					pet.tame(player);
					pet.keeping().order(Order.FOLLOW);
					if (pet.collar() != null) {
						pet.setCollar(colours[i++ % colours.length]);
					}
				}
			});
		});
	}

	private static void elfJourneys(Tour tour) {
		String[] names = {"Hob", "Marl", "Tansy", "Bodkin"};
		int[] looks = {131592, 263172, 197379, 65793};
		int x = 8400;
		// Pets of an earlier scene would come along too.
		tour.run("kill @e[type=!minecraft:player]");
		journeys(tour, "elf_journey", x, () -> {
			for (int i = 0; i < names.length; i++) {
				tour.run("summon vailor_household:elf %s %d 2 {looks:%d,CustomName:\"%s\",Tags:[\"traveler\"],owner:[I;0,0,0,900],owner_name:\"householder\",food:1.0d,rest:1.0d,Rotation:[0f,0f],slips:[],nook:[I;%d,-60,%d],nook_world:\"minecraft:overworld\",housed:1b,comfort:[1b,1b,1b]}"
						.formatted(x - 2 + i * 1.4, GROUND, looks[i], names[i], x + 3000, i * 3));
			}
			tour.run("execute as @e[tag=traveler] run data modify entity @s owner set from entity @p UUID");
			tour.world.getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(Elf.class, new AABB(x - 8, -64, -4, x + 10, -50, 8))
					.forEach(elf -> elf.wish(Wish.FOLLOW)));
		});
	}

	/** Real journeys: into the Nether through a portal, home again, and a new life far from where the last one ended. */
	private static void journeys(Tour tour, String who, int x, Runnable company) {
		int there = x / 8;
		String nether = "execute in minecraft:the_nether run ";
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "attribute @p minecraft:camera_distance base set 5.5");
		tour.stand(x - 3, 0, 0, 0, 20);
		tour.run(nether + "forceload add %d -20 %d 20".formatted(there - 20, there + 20));
		tour.context.waitTicks(200);
		tour.run(nether + "fill %d 69 -15 %d 69 15 minecraft:crimson_nylium".formatted(there - 15, there + 15),
				nether + "fill %d 70 -15 %d 80 15 minecraft:air".formatted(there - 15, there + 15));
		for (int side = -6; side <= 6; side += 4) {
			tour.run(nether + "setblock %d 69 8 minecraft:shroomlight".formatted(there + side), nether + "setblock %d 69 3 minecraft:shroomlight".formatted(there + side));
		}
		portal(tour, nether, there, 70, 0);
		portal(tour, "", x, GROUND, 5);
		company.run();
		tour.context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.shoot(who + "_1_before", 10);
		tour.run("tp @a %s %d 5.5 0 0".formatted(x + 1, GROUND));
		arrived(tour, who + "_2_nether", there + 1, 70, 4.5);
		tour.run(nether + "tp @a %d 70 0.5 0 0".formatted(there + 1));
		arrived(tour, who + "_3_home", x + 1, GROUND, 9.5);
		// Sixty blocks off is a leap, not a walk.
		tour.run("spawnpoint @a %d %d 60".formatted(x, GROUND), "kill @a");
		tour.context.waitTicks(30);
		tour.context.runOnClient(client -> client.player.respawn());
		tour.context.waitTicks(20);
		tour.context.setScreen(() -> null);
		tour.run("attribute @p minecraft:camera_distance base set 5.5");
		arrived(tour, who + "_4_new_life", x + 0.5, GROUND, 60.5);
		tour.context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run(nether + "forceload remove all", "attribute @p minecraft:camera_distance base reset");
	}

	/** A lit portal that faces north and south, two wide and three high, its lower left opening at x. */
	private static void portal(Tour tour, String where, int x, int y, int z) {
		tour.run(where + "fill %d %d %d %d %d %d minecraft:obsidian".formatted(x - 1, y - 1, z, x + 2, y + 3, z),
				where + "fill %d %d %d %d %d %d minecraft:nether_portal[axis=x]".formatted(x, y, z, x + 1, y + 2, z));
	}

	/** Waits for the land, then steps out in front and looks back at who came along. Moves only the owner. */
	private static void arrived(Tour tour, String name, double x, int y, double z) {
		tour.context.waitTicks(60);
		tour.world.getConnection().waitForChunksDownload();
		tour.world.getConnection().waitForChunksRender();
		tour.world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			List<Mob> company = company(player);
			System.out.println("JOURNEY " + name + " in " + player.level().dimension() + " at " + player.position() + ": " + company.size() + " came: " + company.stream()
					.map(one -> one.getName().getString()).collect(Collectors.joining(", ")));
		});
		tour.run("execute as @p at @s run tp @s %s %d %s 0 -18".formatted(x, y, z));
		tour.context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		tour.shoot(name + "_free", 40);
		// They have come by themselves and were counted. For the picture they sit down in a row, then follow again.
		sitInARow(tour, x, y, z, true);
		tour.shoot(name, 40);
		sitInARow(tour, x, y, z, false);
	}

	private static List<Mob> company(ServerPlayer owner) {
		return owner.level().getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(16), one -> one instanceof WildAnimal pet && pet.isOwnedBy(owner)
				|| one instanceof Elf elf && elf.isOwnedBy(owner)).stream().sorted(Comparator.comparing(one -> one.getName().getString())).toList();
	}

	private static void sitInARow(Tour tour, double x, int y, double z, boolean sit) {
		tour.world.getServer().runOnServer(server -> {
			var player = server.getPlayerList().getPlayers().getFirst();
			List<Mob> company = company(player);
			for (int i = 0; i < company.size(); i++) {
				Mob one = company.get(i);
				if (one instanceof WildAnimal pet) {
					pet.keeping().order(sit ? Order.SIT : Order.FOLLOW);
				} else {
					one.setNoAi(sit);
				}
				if (sit) {
					double side = (i - (company.size() - 1) / 2.0) * 1.1;
					one.getNavigation().stop();
					one.snapTo(x + side, y, z + 1.6 - Math.abs(side) * 0.3, 0, 0);
					one.setYHeadRot(0);
					one.setYBodyRot(0);
				}
			}
		});
	}

	private static void houseElves(Tour tour) {
		Path file = Path.of("../../../../household/art/photo-commands.txt");
		tour.runAsPlayer(section(file, "# -- Ten elves"));
		tour.run("tp @a 703.5 -60 606.5 180 12");
		tour.shoot("elves", 40);
		tour.run("tp @a 701.5 -60.6 603.9 180 8");
		tour.shoot("elf_close", 10);
		tour.run("tp @a 717 -60 606 180 12");
		tour.shoot("elves_pale", 10);
		tour.run("tp @a 717 -60.6 603.9 180 8");
		tour.shoot("elf_pale_close", 10);
		tour.run("tp @a 711.9 -60 606 180 12");
		tour.shoot("elf_moods", 10);
		tour.runAsPlayer(section(file, "# -- Nooks"));
		tour.run("tp @a 722.5 -60 605 180 20");
		tour.shoot("elf_nooks", 40);
		tour.runAsPlayer(section(file, "# -- A yard at work"));
		tour.stand(748, 6, 621, 180, 35);
		tour.run("effect give @a minecraft:night_vision infinite 0 true");
		tour.shoot("elf_yard_1", 100);
		for (int i = 2; i <= 6; i++) {
			tour.shoot("elf_yard_" + i, 100);
		}
		tour.runAsPlayer(section(file, "# -- A slip in the hand"));
		tour.shoot("elf_slip", 20);
		tour.context.getInput().pressKey(options -> options.keyUse);
		tour.shoot("elf_slip_screen", 10);
		tour.context.setScreen(() -> null);
		tour.run("clear @a", "effect clear @a", "time set 6000");
	}

	private static void encoreSmall(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Great Hungers"));
		tour.shoot("great_hunger_tuft", 40);
		tour.runAsPlayer(section(file, "# -- Great Hunger, its trick"));
		tour.shoot("great_hunger_rise_1", 1);
		for (int i = 2; i <= 5; i++) {
			tour.shoot("great_hunger_rise_" + i, 13);
		}
		tour.runAsPlayer(section(file, "# -- Termites:"));
		tour.shoot("termites", 40);
		tour.runAsPlayer(section(file, "# -- Termites, their trick"));
		tour.shoot("termites_work_1", 300);
		for (int i = 2; i <= 4; i++) {
			tour.shoot("termites_work_" + i, 200);
		}
		tour.runAsPlayer(section(file, "# -- A mound as the world makes it"));
		tour.shoot("termite_mound", 60);
		tour.runAsPlayer(section(file, "# -- Fireflies by night"));
		for (int i = 1; i <= 3; i++) {
			tour.shoot("fireflies_" + i, i == 1 ? 40 : 30);
		}
		tour.runAsPlayer(section(file, "# -- Fireflies, their trick"));
		tour.shoot("fireflies_frog", 60);
		tour.run("time set 2000");
	}

	private static void encoreTricks(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Rascals: hiding"));
		tour.shoot("rascals", 40);
		tour.runAsPlayer(section(file, "# -- Rascal, its trick"));
		tour.shoot("rascal_points", 20);
		tour.shoot("rascal_runs_1", 35);
		tour.shoot("rascal_runs_2", 20);
		tour.runAsPlayer(section(file, "# -- Meerkats: one"));
		tour.shoot("meerkats", 200);
		tour.runAsPlayer(section(file, "# -- Meerkats, their"));
		tour.shoot("meerkat_alarm_1", 40);
		tour.shoot("meerkat_alarm_2", 40);
		tour.runAsPlayer(section(file, "# -- Iceologer at rest"));
		tour.shoot("iceologer", 40);
		tour.runAsPlayer(section(file, "# -- Iceologer, its trick"));
		for (int i = 1; i <= 10; i++) {
			tour.shoot("iceologer_ice_" + i, 15);
		}
		tour.runAsPlayer(section(file, "# -- The camp"));
		tour.shoot("iceologer_camp", 60);
	}

	private static void encore(Tour tour) {
		Path file = Path.of("../../../../encore/art/photo-commands.txt");
		tour.run("time set 2000", "weather clear");
		tour.runAsPlayer(section(file, "# -- Tuff golems as statues"));
		tour.shoot("encore_golems", 40);
		tour.runAsPlayer(section(file, "# -- Its walk"));
		for (int i = 1; i <= 3; i++) {
			tour.shoot("encore_golem_walk_" + i, 50);
		}
		tour.runAsPlayer(section(file, "# -- Glare, content"));
		tour.shoot("encore_glare", 40);
		tour.runAsPlayer(section(file, "# -- Glare, grumpy"));
		tour.shoot("encore_glare_grumpy", 200);
		tour.runAsPlayer(section(file, "# -- Moobloom"));
		tour.shoot("encore_moobloom_1", 60);
		tour.shoot("encore_moobloom_2", 500);
	}

	/** Every sea animal for the owner to look at: posed in clear water, on the shore, and once left to itself. */
	private static void seaTour(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,OnGround:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String[] clear = {"gamerule mob_drops false", "kill @e[type=!player]"};
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "tp @a 12000 -52 2 0 6", "forceload add 11968 -16 12032 47", "effect give @a minecraft:night_vision 600 0 true",
				"effect give @a minecraft:conduit_power 600 0 true", "fillbiome 11976 -64 -8 12024 -40 40 minecraft:warm_ocean");
		for (int y = -60; y <= -42; y += 6) {
			tour.run("fill 11978 %d -4 12022 %d 34 minecraft:water".formatted(y, Math.min(y + 5, -42)));
		}
		tour.run("fill 11978 -61 -4 12022 -61 34 minecraft:sand");
		for (int i = 0; i < 40; i++) {
			tour.run("setblock %d -60 %d minecraft:%s".formatted(11980 + i * 17 % 41, 8 + i * 11 % 24, List.of("seagrass", "seagrass", "kelp_plant", "brain_coral_block", "fire_coral").get(i % 5)));
		}
		tour.context.waitTicks(80);
		tour.run(animal.formatted("great_white_shark", 12002.4, -52, 8, 75, ""), animal.formatted("hammerhead_shark", 11997.2, -53.6, 7, 290, ""));
		tour.shoot("sea_sharks", 60);
		tour.run(clear);
		tour.context.waitTicks(60);
		tour.run(animal.formatted("orca", 12004, -52, 11, 60, ",Variant:1"), animal.formatted("orca", 11997, -53, 10, 300, ",Variant:0"), animal.formatted("orca", 12000.5, -54.6, 8, 40, ",Age:-24000"));
		tour.shoot("sea_orcas", 60);
		tour.run(clear);
		tour.context.waitTicks(60);
		tour.run("tp @a 12000 -51 -2 0 4", animal.formatted("whale", 12003, -54, 16, 70, ""), animal.formatted("whale", 11995, -56, 12, 50, ",Age:-24000"));
		tour.shoot("sea_whale", 60);
		tour.run(clear);
		tour.context.waitTicks(60);
		tour.run("tp @a 12000 -52 2 0 6", animal.formatted("great_white_shark", 12002.4, -52, 8, 75, ",Variant:1"));
		tour.shoot("sea_tiger", 60);
		tour.run(clear);
		tour.context.waitTicks(60);
		tour.run("tp @a 12000 -59.6 2 0 22", animal.formatted("stingray", 12001.8, -59.9, 5.2, 160, ""), animal.formatted("stingray", 11998.4, -59.9, 5.4, 210, ",Variant:1"), animal.formatted("stingray", 12000.2, -59.4, 7, 190, ",Variant:2"));
		tour.shoot("sea_stingrays", 60);
		tour.run(clear);
		tour.context.waitTicks(60);
		// The cold shore.
		tour.run("tp @a 12100 -60.4 1 0 8", "effect clear @a", "forceload add 12080 -16 12120 31", "fill 12088 -61 -4 12112 -61 16 minecraft:snow_block", "fill 12106 -62 -4 12112 -61 16 minecraft:water",
				"fill 12088 -60 14 12096 -58 18 minecraft:packed_ice");
		tour.context.waitTicks(80);
		tour.run(animal.formatted("walrus", 12098.2, -60, 7, 200, ",Variant:0"), animal.formatted("walrus", 12094.6, -60, 8.5, 230, ",Variant:1"), animal.formatted("walrus", 12099.6, -60, 4.4, 180, ",Age:-24000"),
				animal.formatted("seal", 12102, -60, 5, 150, ",Variant:0"), animal.formatted("seal", 12103.6, -60, 7, 140, ",Variant:1"), animal.formatted("seal", 12105, -60, 9, 130, ",Variant:2"), animal.formatted("seal", 12101.2, -60, 3.6, 170, ",Age:-24000"));
		tour.shoot("sea_shore", 60);
		tour.run(clear);
		tour.run("gamemode creative @a", "forceload remove all");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** The sperm whale posed and hunting, and narwhals crossing tusks between the ice. */
	private static void whales(Tour tour) {
		String posed = "summon vailor_wilds:%s %s %s %s {NoAI:1b,OnGround:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String free = "summon vailor_wilds:%s %s %s %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "tp @a 13000 -52 0 0 6", "forceload add 12960 -16 13040 47",
				"effect give @a minecraft:night_vision 600 0 true", "effect give @a minecraft:conduit_power 600 0 true",
				"gamerule mob_drops false", "fillbiome 12970 -64 -8 13030 -40 44 minecraft:deep_ocean");
		for (int y = -60; y <= -42; y += 4) {
			tour.run("fill 12972 %d -8 13028 %d 40 minecraft:water".formatted(y, Math.min(y + 3, -42)));
		}
		tour.run("fill 12972 -61 -8 13028 -61 40 minecraft:gravel");
		tour.context.waitTicks(80);
		tour.run(posed.formatted("sperm_whale", 13003, -54, 16, 70, ""), posed.formatted("sperm_whale", 12995, -57, 12, 50, ",Age:-24000"));
		tour.shoot("sperm_whales", 60);
		tour.run("kill @e[type=!player]");
		tour.context.waitTicks(60);
		tour.run(free.formatted("sperm_whale", 12988, -56, 18, 270, ""));
		for (int i = 0; i < 5; i++) {
			tour.run("summon squid %d %d %d {PersistenceRequired:1b}".formatted(13000 + 2 * i, -54 + i, 13 + 2 * i));
		}
		for (int i = 0; i < 10; i++) {
			tour.shoot("sperm_whale_hunts_" + i, 15);
		}
		tour.run("kill @e[type=!player]", "fillbiome 12970 -64 -8 13030 -40 44 minecraft:frozen_ocean",
				"fill 12972 -42 14 13028 -42 40 minecraft:packed_ice", "fill 12972 -42 -8 12990 -42 40 minecraft:packed_ice",
				"fill 12984 -41 18 13010 -40 30 minecraft:packed_ice");
		tour.context.waitTicks(60);
		tour.run("tp @a 13000 -46 0 0 -4", posed.formatted("narwhal", 13001.4, -46, 5, 80, ",Variant:0"),
				posed.formatted("narwhal", 12998, -46.6, 6, 300, ",Variant:1"), posed.formatted("narwhal", 12999.6, -47.6, 4, 60, ",Age:-24000"));
		tour.shoot("narwhal_pod", 60);
		tour.run("kill @e[type=!player]", "effect clear @a minecraft:night_vision");
		tour.context.waitTicks(60);
		tour.run("tp @a 13000 -40.6 2.4 0 24", free.formatted("narwhal", 12997, -44, 7, 270, ",Variant:0"),
				free.formatted("narwhal", 13003, -44, 7, 90, ",Variant:0"), free.formatted("narwhal", 13006, -44, 10, 90, ",Variant:1"));
		tour.context.waitTicks(10);
		tour.world.getServer().runOnServer(server -> server.overworld().getEntities(OceanAnimals.NARWHAL, narwhal -> true)
				.forEach(Narwhal::crossTusks));
		for (int i = 0; i < 8; i++) {
			tour.shoot("narwhals_cross_" + i, 15);
		}
		tour.run("kill @e[type=!player]", "gamemode creative @a", "effect clear @a", "forceload remove all");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** The manta ray, whale shark, jellyfish and octopus, all alive, each in a short series of pictures. */
	private static void openSea(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String[] clear = {"gamerule mob_drops false", "kill @e[type=!player]"};
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 6000", "weather clear", "gamerule spawn_mobs false", "gamemode spectator @a", "tp @a 12400 -50 2 0 6", "forceload add 12368 -32 12432 47",
				"effect give @a minecraft:night_vision 1200 0 true", "effect give @a minecraft:conduit_power 1200 0 true");
		tour.context.waitTicks(60);
		tour.run("fillbiome 12376 -64 -24 12424 -40 0 minecraft:warm_ocean", "fillbiome 12376 -64 0 12424 -40 24 minecraft:warm_ocean");
		// Invisible walls, or the sea would run out.
		tour.run("fill 12377 -61 -23 12377 -42 23 minecraft:barrier", "fill 12423 -61 -23 12423 -42 23 minecraft:barrier",
				"fill 12377 -61 -23 12423 -42 -23 minecraft:barrier", "fill 12377 -61 23 12423 -42 23 minecraft:barrier", "fill 12378 -61 -22 12422 -61 22 minecraft:sand");
		for (int y = -60; y <= -43; y += 6) {
			tour.run("fill 12378 %d -22 12422 %d 22 minecraft:water".formatted(y, Math.min(y + 5, -43)));
		}
		String[] reef = {"fire_coral_block", "brain_coral_block", "horn_coral_block", "seagrass", "fire_coral", "brain_coral", "seagrass"};
		for (int i = 0; i < 60; i++) {
			tour.run("setblock %d -60 %d minecraft:%s".formatted(12380 + i * 17 % 41, -20 + i * 11 % 41, reef[i % reef.length]));
		}
		tour.run("fill 12404 -61 -4 12410 -61 4 minecraft:fire_coral_block", "fill 12396 -61 -4 12402 -61 4 minecraft:sand", "fill 12396 -60 -4 12410 -60 4 minecraft:water");
		tour.context.waitTicks(60);

		tour.run(animal.formatted("manta_ray", 12396, -50, -6, 270, ""), animal.formatted("manta_ray", 12394, -52, -1, 270, ",Variant:1"));
		tour.context.waitTicks(80);
		follow(tour, OpenSeaAnimals.MANTA_RAY, "manta_glide", 6, 9, new Vec3(3, 2, 5));
		tour.world.getServer().runOnServer(server -> server.overworld().getEntities(OpenSeaAnimals.MANTA_RAY, manta -> true).forEach(MantaRay::loop));
		follow(tour, OpenSeaAnimals.MANTA_RAY, "manta_loop", 9, 6, new Vec3(1, 0.5, 6.5));
		tour.world.getServer().runOnServer(server -> server.overworld().getEntities(OpenSeaAnimals.MANTA_RAY, manta -> true).forEach(MantaRay::leap));
		follow(tour, OpenSeaAnimals.MANTA_RAY, "manta_leap", 10, 5, new Vec3(2, 3.5, 7));
		tour.run(clear);
		tour.context.waitTicks(30);

		tour.run(animal.formatted("whale_shark", 12394, -50, 0, 270, ""), animal.formatted("whale_shark", 12391, -50, 4, 270, ",Age:-24000"));
		for (int i = 0; i < 8; i++) {
			tour.run("summon minecraft:%s %d -50 %d {PersistenceRequired:1b}".formatted(i % 3 == 2 ? "cod" : "tropical_fish", 12389 + i * 2, i % 2 == 0 ? -4 : 5));
		}
		tour.context.waitTicks(260);
		tour.world.getServer().runOnServer(server -> server.overworld().getEntities(OpenSeaAnimals.WHALE_SHARK, giant -> true).forEach(WhaleShark::feed));
		follow(tour, OpenSeaAnimals.WHALE_SHARK, "whale_shark", 6, 14, new Vec3(5, 1.5, 7));
		tour.run(clear);
		tour.context.waitTicks(30);

		for (int i = 0; i < 9; i++) {
			tour.run(animal.formatted("jellyfish", 12397 + i % 3 * 2.3 + i / 3 * 0.6, -52 + i * 5 % 4, i / 3 * 2.2, i * 40, ",Variant:" + i / 3));
		}
		tour.context.waitTicks(60);
		follow(tour, OpenSeaAnimals.JELLYFISH, "jellyfish_day", 6, 12, new Vec3(1.5, 0.6, -4));
		tour.run("time set 18000", "effect clear @a minecraft:night_vision", "effect clear @a minecraft:conduit_power");
		tour.context.waitTicks(60);
		follow(tour, OpenSeaAnimals.JELLYFISH, "jellyfish_night", 6, 12, new Vec3(1.5, 0.6, -5));
		follow(tour, OpenSeaAnimals.JELLYFISH, "jellyfish_night_close", 5, 14, new Vec3(0.8, 0.3, -1.8));
		tour.run("time set 6000", "effect give @a minecraft:night_vision 1200 0 true", "effect give @a minecraft:conduit_power 1200 0 true");
		tour.run(clear);
		tour.context.waitTicks(30);

		tour.run(animal.formatted("octopus", 12399.5, -60, 1, 160, ",Variant:0"), animal.formatted("octopus", 12406.5, -60, 1, 200, ",Variant:1"));
		// Until the first of them, the one that is followed, sets off by itself.
		for (int i = 0; i < 200; i++) {
			// The camera is no player to them, and without one nearby they soon stop walking about.
			tour.world.getServer().runOnServer(server -> server.overworld().getEntities(OpenSeaAnimals.OCTOPUS, one -> true).forEach(one -> one.setNoActionTime(0)));
			boolean walks = tour.world.getServer().computeOnServer(server -> server.overworld().getEntities(OpenSeaAnimals.OCTOPUS, one -> true).stream()
					.min(Comparator.comparingInt(OpenSeaAnimal::getId)).filter(one -> one.getDeltaMovement().horizontalDistance() > 0.01).isPresent());
			if (walks) {
				break;
			}
			tour.context.waitTicks(5);
		}
		follow(tour, OpenSeaAnimals.OCTOPUS, "octopus_walk", 6, 5, new Vec3(1, 1.4, -3));
		// Somebody it can see.
		tour.run("tp @e[type=vailor_wilds:octopus,limit=1,sort=nearest,x=12399,y=-60,z=1] 12399.5 -60 1", "tp @a 12403 -59.6 -3.5 0 15", "gamemode creative @a");
		tour.context.waitTicks(40);
		for (int i = 0; i < 2; i++) {
			tour.run("tp @a %s -59.4 -3.2 %d 22".formatted(i == 0 ? 12399.5 : 12406.5, 0));
			tour.shoot("octopus_hides_" + i, 30);
		}
		tour.run("tp @a 12400.6 -59.6 -4.5 0 12", "gamemode spectator @a", "tp @e[type=vailor_wilds:octopus,limit=1,sort=nearest,x=12399,y=-60,z=1] 12399.5 -60 0");
		tour.context.waitTicks(20);
		tour.run("damage @e[type=vailor_wilds:octopus,limit=1,sort=nearest,x=12399,y=-60,z=0] 1 minecraft:player_attack at 12397 -60 0");
		// It flees to the east, so this is its side.
		follow(tour, OpenSeaAnimals.OCTOPUS, "octopus_jet", 6, 4, new Vec3(0, 0.8, -3.5));
		tour.run(clear);
		tour.run("gamerule spawn_mobs true", "gamemode creative @a", "effect clear @a", "forceload remove all");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** The two great squids in deep water: alive, warning, holding somebody, off in a cloud of ink, and one with a sperm whale. */
	private static void deepSquid(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String[] clear = {"gamerule mob_drops false", "kill @e[type=!player]"};
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 6000", "weather clear", "gamerule spawn_mobs false", "gamemode spectator @a", "tp @a 14400 -50 2 0 6", "forceload add 14368 -32 14432 47",
				"effect give @a minecraft:night_vision 1200 0 true", "effect give @a minecraft:conduit_power 1200 0 true");
		tour.context.waitTicks(60);
		tour.run("fillbiome 14376 -64 -24 14424 -36 0 minecraft:deep_ocean", "fillbiome 14376 -64 0 14424 -36 24 minecraft:deep_ocean");
		// Invisible walls, or the sea would run out.
		tour.run("fill 14377 -61 -23 14377 -36 23 minecraft:barrier", "fill 14423 -61 -23 14423 -36 23 minecraft:barrier",
				"fill 14377 -61 -23 14423 -36 -23 minecraft:barrier", "fill 14377 -61 23 14423 -36 23 minecraft:barrier", "fill 14378 -61 -22 14422 -61 22 minecraft:gravel");
		for (int y = -60; y <= -37; y += 6) {
			tour.run("fill 14378 %d -22 14422 %d 22 minecraft:water".formatted(y, Math.min(y + 5, -37)));
		}
		tour.context.waitTicks(60);

		tour.run(animal.formatted("giant_squid", 14388, -54, 0, 270, ""));
		tour.context.waitTicks(80);
		follow(tour, OpenSeaAnimals.GIANT_SQUID, "giant_squid_swims", 8, 8, new Vec3(1, 1.5, 7));
		tour.run("damage @e[type=vailor_wilds:giant_squid,limit=1] 1 minecraft:player_attack at 14378 -54 0");
		follow(tour, OpenSeaAnimals.GIANT_SQUID, "giant_squid_flees", 8, 4, new Vec3(-2, 2, 8));
		tour.run(clear);
		tour.context.waitTicks(30);

		tour.run(animal.formatted("colossal_squid", 14390, -56, 0, 270, ""));
		tour.context.waitTicks(80);
		follow(tour, OpenSeaAnimals.COLOSSAL_SQUID, "colossal_squid_swims", 8, 10, new Vec3(1, 2, 9));
		// The camera itself hits it, looks at the warning, and is held: once seen from behind, once with its own eyes.
		for (String view : new String[] {"outside", "eyes"}) {
			boolean outside = view.equals("outside");
			tour.context.runOnClient(client -> client.options.setCameraType(outside ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON));
			tour.run("tp @e[type=vailor_wilds:colossal_squid,limit=1] 14400 -57 0 180 0", "tp @a 14400.5 -56.5 -6 0 0", "gamemode survival @a");
			tour.context.waitTicks(5);
			tour.run("damage @e[type=vailor_wilds:colossal_squid,limit=1] 1 minecraft:player_attack by @p");
			for (int i = 0; i < 16; i++) {
				tour.shoot("colossal_squid_warns_" + view + "_" + i, 5);
			}
			tour.run("gamemode spectator @a", "kill @e[type=vailor_wilds:colossal_squid]");
			// Nobody can be held twice within a few seconds.
			tour.context.waitTicks(outside ? 330 : 30);
			tour.run(animal.formatted("colossal_squid", 14400, -56, 0, 270, ""));
			tour.context.waitTicks(40);
		}

		tour.run("time set 18000", "effect clear @a minecraft:night_vision", "effect clear @a minecraft:conduit_power");
		tour.context.waitTicks(40);
		follow(tour, OpenSeaAnimals.COLOSSAL_SQUID, "colossal_squid_night", 4, 10, new Vec3(3, 1, 6));
		tour.run("time set 6000", "effect give @a minecraft:night_vision 1200 0 true", "effect give @a minecraft:conduit_power 1200 0 true");
		tour.run(clear);
		tour.context.waitTicks(30);

		tour.run(animal.formatted("giant_squid", 14392, -54, 0, 270, ""), animal.formatted("sperm_whale", 14410, -56, 0, 90, ""));
		boolean fights = false;
		for (int i = 0; i < 200 && !fights; i++) {
			// The camera is no player to them, and without one nearby they soon stop hunting.
			tour.world.getServer().runOnServer(server -> {
				server.overworld().getEntities(OpenSeaAnimals.GIANT_SQUID, one -> true).forEach(one -> one.setNoActionTime(0));
				server.overworld().getEntities(OceanAnimals.SPERM_WHALE, one -> true).forEach(one -> one.setNoActionTime(0));
			});
			fights = tour.world.getServer().computeOnServer(server -> server.overworld().getEntities(OpenSeaAnimals.GIANT_SQUID, one -> one.act() == OpenSeaAnimal.Act.WRAPPING).size() > 0);
			tour.context.waitTicks(3);
		}
		follow(tour, OpenSeaAnimals.GIANT_SQUID, "giant_squid_fights", 14, 8, new Vec3(1, 3, 10));
		tour.run(clear);
		tour.run("gamerule spawn_mobs true", "gamemode creative @a", "effect clear @a", "forceload remove all");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Pictures of one animal at regular times, always from the same side of it. */
	private static void follow(Tour tour, EntityType<? extends OpenSeaAnimal> type, String name, int pictures, int every, Vec3 from) {
		for (int i = 0; i < pictures; i++) {
			tour.world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				server.overworld().getEntities(type, one -> !one.isBaby()).stream().min(Comparator.comparingInt(OpenSeaAnimal::getId)).ifPresent(one -> {
					Vec3 middle = one.getBoundingBox().getCenter();
					Vec3 eye = middle.add(from);
					Vec3 look = middle.subtract(eye);
					float yaw = (float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90;
					float pitch = (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance()));
					player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, yaw, pitch);
				});
			});
			tour.shoot(name + "_" + i, 3);
			tour.context.waitTicks(Math.max(0, every - 3));
		}
	}

	/** The animals of the coast, all alive, in a bay with a beach. */
	private static void coastLife(Tour tour) {
		String free = "summon vailor_wilds:%s %s %s %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String clear = "kill @e[type=!player]";
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 6000", "weather clear", "gamerule spawn_mobs false", "gamerule mob_drops false", "gamemode spectator @a", "tp @a 13520 -44 4 0 10",
				"forceload add 13488 -16 13552 63", "effect give @a minecraft:conduit_power 1200 0 true");
		tour.context.waitTicks(40);
		for (int y = -60; y <= -48; y += 4) {
			tour.run("fill 13496 %d -8 13544 %d 24 minecraft:water".formatted(y, Math.min(y + 3, -48)), "fill 13496 %d 25 13544 %d 52 minecraft:sand".formatted(y, Math.min(y + 3, -48)));
		}
		tour.run("fill 13496 -61 -8 13544 -61 24 minecraft:gravel", "fill 13496 -51 22 13544 -49 24 minecraft:sand", "fillbiome 13496 -64 -8 13544 -40 52 minecraft:beach");
		for (int i = 0; i < 24; i++) {
			int x = 13500 + i * 7 % 16;
			int z = 4 + i * 5 % 12;
			tour.run("fill %d -60 %d %d -50 %d minecraft:kelp_plant".formatted(x, z, x, z), "setblock %d -49 %d minecraft:kelp".formatted(x, z));
		}
		tour.context.waitTicks(60);

		// The birds on the sand, and what they do of themselves.
		tour.run("tp @a 13520 -46 24 0 14");
		for (int i = 0; i < 4; i++) {
			tour.run(free.formatted("seagull", 13517 + 2 * i, -47, 29 + i % 2 * 2, 150 + 40 * i, i == 3 ? ",Age:-24000" : ""));
		}
		tour.run(free.formatted("pelican", 13522.5, -47, 32, 200, ",Variant:0"), free.formatted("pelican", 13516, -47, 33, 160, ",Variant:1"));
		tour.shoot("coast_beach_0", 40);
		tour.shoot("coast_beach_1", 60);
		film(tour, CoastAnimals.SEAGULL, one -> true, "coast_gull_walk", 6, 5, new Vec3(1.8, 0.7, -1.8), 0);
		// Somebody runs at them.
		tour.run("execute as @e[type=vailor_wilds:seagull] run damage @s 0.5 minecraft:player_attack at 13520 -47 26");
		film(tour, CoastAnimals.SEAGULL, one -> !one.isBaby(), "coast_gull_flies", 8, 3, new Vec3(2.4, 0.4, -2.4), 200);
		film(tour, CoastAnimals.SEAGULL, one -> !one.isBaby() && !one.onGround(), "coast_gull_lands", 6, 12, new Vec3(3, 1, -3), 200);

		// A pelican and its fish.
		tour.run(clear);
		tour.context.waitTicks(30);
		for (int i = 0; i < 8; i++) {
			tour.run("summon cod %d -49.5 %d {PersistenceRequired:1b}".formatted(13522 + i % 4, 12 + i / 4 * 2));
		}
		tour.run(free.formatted("pelican", 13524, -47, 28, 180, ",Variant:0"));
		film(tour, CoastAnimals.PELICAN, one -> !one.onGround(), "coast_pelican_flies", 5, 4, new Vec3(4, 0.8, -2), 900);
		film(tour, CoastAnimals.PELICAN, Pelican::isDiving, "coast_pelican_dives", 6, 2, new Vec3(5, 1.5, 0), 900);
		film(tour, CoastAnimals.PELICAN, one -> one.isFull() && !one.isInWater(), "coast_pelican_full", 3, 8, new Vec3(3.4, 0.6, -2), 300);
		film(tour, CoastAnimals.PELICAN, one -> one.isFull() && one.onGround(), "coast_pelican_sits", 6, 18, new Vec3(2.8, 0.5, -1.8), 600);

		// Otters at the surface and below.
		tour.run(clear);
		tour.context.waitTicks(30);
		tour.run(free.formatted("sea_otter", 13524, -50, 8, 90, ",Variant:0"), free.formatted("sea_otter", 13526, -50, 10, 90, ",Variant:1"), free.formatted("sea_otter", 13525, -50, 12, 90, ",Age:-24000"));
		film(tour, CoastAnimals.SEA_OTTER, one -> !one.isBaby() && !one.isFloating(), "coast_otter_swims", 8, 3, new Vec3(1.9, 0.9, -1.2), 300);
		film(tour, CoastAnimals.SEA_OTTER, SeaOtter::isFloating, "coast_otter_floats", 3, 15, new Vec3(1.6, 1.3, -1), 3000);
		film(tour, CoastAnimals.SEA_OTTER, one -> one.hasShell() && !one.isFloating(), "coast_otter_rises", 5, 6, new Vec3(1.9, 0.5, -1.2), 4000);
		film(tour, CoastAnimals.SEA_OTTER, one -> one.hasShell() && one.isFloating(), "coast_otter_knocks", 8, 4, new Vec3(1.3, 1.1, -0.9), 600);
		tour.run("time set 14000", "effect give @a minecraft:night_vision 1200 0 true");
		tour.context.waitTicks(700);
		film(tour, CoastAnimals.SEA_OTTER, SeaOtter::isResting, "coast_otters_sleep", 2, 40, new Vec3(2.4, 2, -2), 600);
		tour.run("time set 6000", clear);
		tour.context.waitTicks(30);

		// Two shoals.
		for (int i = 0; i < 12; i++) {
			tour.run(free.formatted("tuna", 13520 + i % 6, -54 - i / 6 * 2, i < 6 ? 2 : 14, 270, ",Variant:" + i / 6));
		}
		tour.context.waitTicks(80);
		tour.run("tp @a 13520 -53 -6 0 4");
		tour.shoot("coast_tuna_far_0", 20);
		tour.shoot("coast_tuna_far_1", 40);
		film(tour, CoastAnimals.TUNA, one -> true, "coast_tuna", 8, 4, new Vec3(4.5, 1.2, -4.5), 0);
		tour.run(clear, "gamerule spawn_mobs true", "gamemode creative @a", "effect clear @a", "forceload remove all");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	/** Pictures of one animal at regular times, the first that does what it is wanted for within {@code patience} ticks. */
	private static <T extends WildAnimal> void film(Tour tour, net.minecraft.world.entity.EntityType<T> type, java.util.function.Predicate<T> doing,
			String name, int pictures, int every, Vec3 from, int patience) {
		int star = -1;
		for (int waited = 0; star < 0 && waited <= patience; waited += 2) {
			star = tour.world.getServer().computeOnServer(server -> server.overworld().getEntities(type, doing).stream()
					.mapToInt(WildAnimal::getId).min().orElse(-1));
			tour.context.waitTicks(star < 0 ? 2 : 0);
		}
		int id = star;
		System.out.println("coastLife: " + name + (id < 0 ? " never happened" : " with " + id));
		for (int i = 0; i < pictures && id >= 0; i++) {
			tour.world.getServer().runOnServer(server -> {
				var one = server.overworld().getEntity(id);
				if (one != null) {
					Vec3 middle = one.getBoundingBox().getCenter();
					server.getPlayerList().getPlayers().getFirst().connection.teleport(middle.x + from.x, middle.y + from.y - 1.62, middle.z + from.z,
							(float) Math.toDegrees(Math.atan2(-from.z, -from.x)) - 90, (float) Math.toDegrees(Math.atan2(from.y, from.horizontalDistance())));
				}
			});
			tour.shoot(name + "_" + i, Math.min(every, 2));
			tour.context.waitTicks(Math.max(0, every - 2));
		}
	}

	/** What grows and lies in the sea: first in a clear basin, then as the generator leaves it in a natural world. */
	private static void seaScenery(Tour tour) {
		tour.context.runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 6000", "weather clear", "gamemode spectator @a", "forceload add 12500 -16 12532 31",
				"effect give @a minecraft:night_vision 1200 0 true", "effect give @a minecraft:conduit_power 1200 0 true",
				"fillbiome 12500 -64 -4 12532 -48 20 minecraft:warm_ocean", "fill 12502 -61 0 12530 -61 14 minecraft:sand",
				"fill 12502 -60 -4 12530 -54 14 minecraft:water", "fill 12504 -60 11 12528 -57 11 minecraft:stone");
		String set = "setblock %d %d %d vailor_wilds:%s";
		String[] row = {"pink_sea_anemone", "green_sea_anemone", "orange_sea_anemone", "orange_starfish", "red_starfish", "purple_starfish",
				"scallop_shell", "conch_shell"};
		for (int i = 0; i < row.length; i++) {
			tour.run(set.formatted(12520 - i, -60, 5, row[i]));
		}
		tour.run(set.formatted(12520, -58, 10, "orange_starfish[facing=north]"), set.formatted(12517, -58, 10, "red_starfish[facing=north]"),
				set.formatted(12514, -58, 10, "purple_starfish[facing=north]"), set.formatted(12519, -60, 8, "giant_clam"),
				set.formatted(12517, -60, 8, "giant_clam[open=true]"), set.formatted(12515, -60, 8, "giant_clam[open=true,pearl=true]"),
				set.formatted(12513, -60, 8, "pearl_lamp[waterlogged=true]"), "tp @a 12517 -58.6 1.6 0 18");
		tour.shoot("scenery_blocks", 80);
		tour.run("tp @a 12518.6 -59.6 3 0 20");
		tour.shoot("scenery_blocks_left", 20);
		tour.run("tp @a 12514.4 -59.6 3 0 20");
		tour.shoot("scenery_blocks_right", 20);

		// The lamp by night, on dry land.
		tour.run("effect clear @a", "time set 18000", "forceload add 12600 0", set.formatted(12600, -60, 4, "pearl_lamp[waterlogged=false]"),
				set.formatted(12602, -60, 5, "scallop_shell[waterlogged=false]"), set.formatted(12598, -60, 5, "pink_sea_anemone[waterlogged=false]"),
				"tp @a 12600.5 -60.4 1.4 0 22");
		tour.shoot("scenery_lamp_night", 80);
		tour.run("time set 6000", "effect give @a minecraft:night_vision 1200 0 true", "effect give @a minecraft:conduit_power 1200 0 true");

		var wilds = "vailor_wilds:";
		var clams = tour.world.getServer().computeOnServer(server -> found(server, Biomes.WARM_OCEAN, 40, 2, wilds + "giant_clam"));
		var anemones = tour.world.getServer().computeOnServer(server -> found(server, Biomes.WARM_OCEAN, 40, 2, wilds + "pink_sea_anemone"));
		var stars = tour.world.getServer().computeOnServer(server -> found(server, Biomes.WARM_OCEAN, 40, 2, wilds + "red_starfish"));
		var shells = tour.world.getServer().computeOnServer(server -> found(server, Biomes.STONY_SHORE, 60, 3, wilds + "conch_shell"));
		var beach = tour.world.getServer().computeOnServer(server -> found(server, Biomes.BEACH, 400, 3, wilds + "scallop_shell"));
		var whales = tour.world.getServer().computeOnServer(server -> found(server, Biomes.DEEP_OCEAN, 20, 2, "minecraft:suspicious_sand"));
		look(tour, "reef_clam", clams, 4, 2.5);
		look(tour, "reef_anemone", anemones, 5, 2.5);
		look(tour, "reef_starfish", stars, 4, 2);
		look(tour, "tide_pool", shells, 6, 5);
		look(tour, "tide_pool_beach", beach, 6, 5);
		look(tour, "whale_fall", whales, 13, 7);
		whales.forEach(whale -> wholeWhale(tour, whale, whales.indexOf(whale) + 1));
		tour.run("execute in minecraft:overworld run tp @a 12600 -58 0", "gamemode creative @a", "effect clear @a", "forceload remove all");
		tour.context.runOnClient(client -> client.gui.hud.toggle());
	}

	private static final ResourceKey<Level> PICTURES = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_pack_test", "pictures"));

	/** Where the generator put such a block, near places of that biome. A whale is so rare that it is asked for. */
	private static List<BlockPos> found(MinecraftServer server, ResourceKey<Biome> biome, int most, int wanted, String block) {
		ServerLevel level = server.getLevel(PICTURES);
		var generator = level.getChunkSource().getGenerator();
		var biomes = generator.getBiomeSource().createUncachedResolver(level.getChunkSource().randomState());
		var whale = level.registryAccess().lookupOrThrow(Registries.FEATURE).getValueOrThrow(ResourceKey.create(Registries.FEATURE,
				Identifier.fromNamespaceAndPath("vailor_wilds", "whale_fall")));
		List<BlockPos> found = new ArrayList<>();
		int tried = 0;
		for (int x = -9600; x < 9600 && tried < most && found.size() < wanted; x += 64) {
			for (int z = -9600; z < 9600 && tried < most && found.size() < wanted; z += 64) {
				BlockPos middle = new BlockPos(x + 8, 62, z + 8);
				if (!biomes.getNoiseBiome(QuartPos.fromBlock(x + 8), 15, QuartPos.fromBlock(z + 8)).is(biome)
						|| found.stream().anyMatch(other -> other.distManhattan(middle) < 200)) {
					continue;
				}
				tried++;
				level.getChunk(x >> 4, z >> 4);
				if (block.equals("minecraft:suspicious_sand")) {
					BlockPos floor = level.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, middle);
					for (int cx = -1; cx <= 1; cx++) {
						for (int cz = -1; cz <= 1; cz++) {
							level.getChunk((x >> 4) + cx, (z >> 4) + cz);
						}
					}
					if (whale.place(level, generator, level.getRandom(), floor)) {
						found.add(floor);
					}
					continue;
				}
				for (BlockPos pos : BlockPos.betweenClosed(x, 30, z, x + 15, 75, z + 15)) {
					if (BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString().equals(block)) {
						found.add(pos.immutable());
						break;
					}
				}
			}
		}
		System.out.println("SCENERY " + block + " at " + found + " after " + tried + " places");
		return found;
	}

	/** A whale from above, from the side and from the front, with the plants around it cleared away for the camera. */
	private static void wholeWhale(Tour tour, BlockPos place, int number) {
		record Views(Vec3 middle, Vec3 ahead, Vec3 aside) {
		}
		Views views = tour.world.getServer().computeOnServer(server -> {
			ServerLevel level = server.getLevel(PICTURES);
			List<BlockPos> bones = new ArrayList<>();
			for (BlockPos pos : BlockPos.betweenClosed(place.offset(-18, -5, -18), place.offset(18, 24, 18))) {
				var state = level.getBlockState(pos);
				if (state.is(Blocks.BONE_BLOCK)) {
					bones.add(pos.immutable());
				} else if (state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS)) {
					level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
				}
			}
			AABB box = AABB.encapsulatingFullBlocks(bones.getFirst(), bones.getLast());
			for (BlockPos bone : bones) {
				box = box.minmax(new AABB(bone));
			}
			boolean alongX = box.getXsize() > box.getZsize();
			Vec3 middle = box.getCenter();
			// The head is the heavy end.
			double lean = bones.stream().mapToDouble(b -> alongX ? b.getX() + 0.5 - middle.x : b.getZ() + 0.5 - middle.z).sum();
			Vec3 ahead = alongX ? new Vec3(Math.signum(lean), 0, 0) : new Vec3(0, 0, Math.signum(lean));
			return new Views(middle, ahead, new Vec3(-ahead.z, 0, ahead.x));
		});
		Vec3 middle = views.middle();
		shootFrom(tour, "whale_above_" + number, middle.add(0, 16, 0).add(views.aside().scale(0.5)), middle);
		shootFrom(tour, "whale_side_" + number, middle.add(views.aside().scale(14)).add(0, 4, 0), middle);
		Vec3 head = middle.add(views.ahead().scale(7));
		shootFrom(tour, "whale_head_" + number, head.add(views.ahead().scale(3)).add(views.aside().scale(11)).add(0, 4, 0), head);
	}

	private static void shootFrom(Tour tour, String name, Vec3 eye, Vec3 target) {
		tour.run("execute in vailor_pack_test:pictures run tp @a %.2f %.2f %.2f facing %.2f %.2f %.2f".formatted(
				eye.x, eye.y - 1.62, eye.z, target.x, target.y, target.z));
		tour.context.waitTicks(20);
		tour.world.getConnection().waitForChunksDownload();
		tour.world.getConnection().waitForChunksRender();
		tour.shoot(name, 40);
	}

	/** One picture of each place, from the first side that has a clear view of it. */
	private static void look(Tour tour, String name, List<BlockPos> places, double away, double above) {
		for (int i = 0; i < places.size(); i++) {
			BlockPos place = places.get(i);
			Vec3 target = Vec3.atCenterOf(place);
			Vec3 eye = tour.world.getServer().computeOnServer(server -> {
				ServerLevel level = server.getLevel(PICTURES);
				for (int turn = 0; turn < 16; turn++) {
					Vec3 spot = target.add(Math.sin(turn * Math.PI / 8) * away, above, Math.cos(turn * Math.PI / 8) * away);
					level.getChunk(BlockPos.containing(spot));
					var hit = level.clip(new ClipContext(spot, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
					boolean open = level.getBlockState(BlockPos.containing(spot)).getCollisionShape(level, BlockPos.containing(spot)).isEmpty();
					if (open && hit.getLocation().distanceTo(target) < 2) {
						return spot;
					}
				}
				return target.add(0, away, 0.5);
			});
			tour.run("execute in vailor_pack_test:pictures run tp @a %.2f %.2f %.2f facing %.2f %.2f %.2f".formatted(
					eye.x, eye.y - 1.62, eye.z, target.x, target.y, target.z));
			tour.context.waitTicks(20);
			tour.world.getConnection().waitForChunksDownload();
			tour.world.getConnection().waitForChunksRender();
			tour.shoot(name + "_" + (i + 1), 40);
		}
	}

	private static void oceanAnimals(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.stand(4000, 8, 0, 0, 10);
		tour.run("effect give @a minecraft:night_vision 600 0 true", "effect give @a minecraft:conduit_power 600 0 true",
				"fill 3980 -62 0 4020 -46 0 minecraft:glass", "fill 3980 -62 30 4020 -46 30 minecraft:glass",
				"fill 3980 -62 0 3980 -46 30 minecraft:glass", "fill 4020 -62 0 4020 -46 30 minecraft:glass",
				"fill 3981 -62 1 4019 -62 29 minecraft:sand", "fill 3981 -61 1 4019 -47 29 minecraft:water",
				animal.formatted("whale", "4004", "-56", "18", 100, ""),
				animal.formatted("orca", "4006", "-54", "11", 130, ",Variant:1"),
				animal.formatted("orca", "3996", "-55", "10", 230, ",Variant:0"),
				animal.formatted("orca", "3999.5", "-51", "9", 200, ",Age:-24000"),
				animal.formatted("stingray", "4001.5", "-58", "6", 160, ""),
				animal.formatted("seal", "3998", "-57", "6", 220, ""));
		tour.stand(4000, 4, 2, 0, 0);
		tour.shoot("ocean_animals", 200);
		tour.stand(4100, 0.6, -1, 0, 12);
		tour.run("fill 4088 -61 -4 4100 -61 16 minecraft:snow_block", "fill 4101 -61 -4 4112 -61 16 minecraft:sand",
				animal.formatted("walrus", "4097", "-60", "7.5", 200, ""),
				animal.formatted("walrus", "4093.5", "-60", "8.5", 220, ",Variant:1"),
				animal.formatted("penguin", "4099.6", "-60", "3.2", 190, "").replace("vailor_wilds", "vailor_encore"),
				animal.formatted("penguin", "4098.4", "-60", "3.6", 210, "").replace("vailor_wilds", "vailor_encore"),
				animal.formatted("penguin", "4099", "-60", "2.6", 200, ",Age:-24000").replace("vailor_wilds", "vailor_encore"),
				animal.formatted("seal", "4102.5", "-60", "6", 150, ""),
				animal.formatted("seal", "4105", "-60", "7.5", 140, ",Variant:1"),
				animal.formatted("crab", "4101.4", "-60", "2.2", 170, "").replace("vailor_wilds", "vailor_encore"),
				animal.formatted("crab", "4102.4", "-60", "2.6", 150, "").replace("vailor_wilds", "vailor_encore"),
				animal.formatted("crab", "4103.4", "-60", "3.2", 140, "").replace("vailor_wilds", "vailor_encore"));
		tour.shoot("cold_coast", 20);
		tour.run("kill @e[type=!player,x=4000,y=-55,z=15,distance=..60]", "summon vailor_wilds:orca 4000 -56 15");
		tour.stand(4000, 14.5, 1, 0, 0);
		tour.context.waitTicks(40);
		tour.world.getServer().runOnServer(server ->
				server.overworld().getEntitiesOfClass(Orca.class, new AABB(3980, -64, 0, 4020, -40, 30)).forEach(Orca::leap));
		for (int i = 1; i <= 12; i++) {
			tour.shoot("orca_leap_" + i, 9);
		}
		tour.run("effect clear @a");
	}

	private static void deathRoll(Tour tour) {
		tour.stand(4200, -2.6, 2.4, 0, 5);
		tour.run("effect give @a minecraft:night_vision 600 0 true", "effect give @a minecraft:conduit_power 600 0 true",
				"fill 4192 -63 1 4208 -61 15 minecraft:water",
				"summon vailor_wilds:alligator 4200.5 -61.2 6 {NoAI:1b,Rotation:[90f,0f]}");
		tour.stand(4199, -2.6, 2, 0, 5);
		tour.context.waitTicks(100);
		// The pig comes last and is the only one: a dying one would end the roll at once.
		tour.run("summon minecraft:pig 4199 -61.6 6");
		tour.world.getServer().runOnServer(server -> {
			var pool = new AABB(4190, -64, 0, 4210, -55, 16);
			var pig = server.overworld().getEntitiesOfClass(Pig.class, pool).getFirst();
			server.overworld().getEntitiesOfClass(Alligator.class, pool).getFirst().deathRoll(pig);
		});
		for (int i = 1; i <= 6; i++) {
			tour.shoot("death_roll_" + i, 6);
		}
		tour.run("effect clear @a");
	}

	private static void riverAnimals(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %s %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		tour.stand(2700, 1.8, -3, 0, 12);
		tour.run("fill 2688 %d 6 2712 %d 16 minecraft:water".formatted(GROUND - 3, GROUND - 1),
				animal.formatted("hippo", "2705", GROUND, "4", 140, ""),
				animal.formatted("hippo", "2702.3", GROUND, "3", 160, ",Age:-24000"),
				animal.formatted("hippo", "2701", "-61.4", "9", 180, ""),
				animal.formatted("otter", "2700.5", GROUND, "1.5", 150, ""),
				animal.formatted("capybara", "2698.5", GROUND, "3", 210, ""),
				animal.formatted("heron", "2696.5", GROUND, "3", 220, ""),
				animal.formatted("heron", "2695", GROUND, "4", 220, ",Variant:1"),
				animal.formatted("snapping_turtle", "2698.8", GROUND, "0.8", 200, ""));
		tour.shoot("river_animals", 20);
		tour.run("fill 2790 -63 0 2810 -52 14 minecraft:glass", "fill 2791 -62 0 2809 -53 13 minecraft:water");
		tour.stand(2800, 2.5, 1, 0, 5);
		tour.run(animal.formatted("catfish", "2803", "-59.5", "7", 110, ",Variant:1"),
				animal.formatted("catfish", "2798.5", "-59", "4", 230, ""),
				animal.formatted("piranha", "2797.5", "-57.5", "4.5", 230, ""),
				animal.formatted("piranha", "2799", "-57", "5", 250, ""),
				animal.formatted("piranha", "2800.5", "-57.3", "4", 110, ""));
		tour.shoot("river_fish", 20);
		tour.stand(2900, 0, 0, 0, 5);
		tour.run("fill 2894 %d 6 2906 %d 14 minecraft:water".formatted(GROUND - 3, GROUND - 1),
				"gamemode survival @a", "summon vailor_wilds:hippo 2900.5 -60 5 {Rotation:[180f,0f]}");
		tour.shoot("hippo_warning_1", 25);
		tour.shoot("hippo_warning_2", 15);
		tour.shoot("hippo_warning_3", 15);
		tour.run("gamemode creative @a", "kill @e[type=vailor_wilds:hippo]");
	}

	private static void desertAnimals(Tour tour) {
		String animal = "summon vailor_wilds:%s %s -60 %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f],Variant:%d}";
		tour.stand(3600, 0, 0, 0, 25);
		tour.run("fill 3585 -61 -5 3615 -61 20 minecraft:sand",
				animal.formatted("scorpion", "3602.3", "2.6", 150, 0),
				animal.formatted("scorpion", "3601.2", "3", 170, 1),
				animal.formatted("rattlesnake", "3599.9", "3.4", 200, 0),
				animal.formatted("lizard", "3598.8", "2.8", 220, 0),
				animal.formatted("lizard", "3598", "3.4", 220, 1),
				animal.formatted("lizard", "3602.6", "4", 130, 2),
				animal.formatted("roadrunner", "3599", "5.5", 220, 0));
		tour.shoot("desert_animals", 20);
		tour.stand(3650, 0, 0, 0, 40);
		for (int kind = 0; kind < 5; kind++) {
			tour.run(animal.formatted("beetle", 3651.7 - kind * 0.6, "2", 160 + kind * 10, kind));
		}
		for (int kind = 0; kind < 3; kind++) {
			tour.run(animal.formatted("snail", 3651.4 - kind * 0.8, "2.9", 120 + kind * 30, kind));
		}
		tour.shoot("beetles_snails", 20);
		tour.stand(3700, 0, 0, 0, 20);
		tour.run("fill 3690 -61 -5 3710 -61 15 minecraft:sand", "gamemode survival @a",
				"summon vailor_wilds:rattlesnake 3700.5 -60 3.5 {Rotation:[180f,0f]}");
		tour.shoot("rattlesnake_warning_1", 15);
		tour.shoot("rattlesnake_warning_2", 15);
		tour.run("gamemode creative @a", "time set midnight");
		tour.stand(3750, 0, 0, 0, 25);
		tour.run(animal.formatted("scorpion", "3751.2", "2.5", 150, 0), animal.formatted("scorpion", "3749.8", "2.8", 200, 1));
		tour.shoot("scorpion_glow", 40);
		tour.run("time set 6000");
	}

	private static void forestAnimals(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %d %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String saddled = ",Owner:[I;0,0,0,1],equipment:{saddle:{id:\"minecraft:saddle\",count:1}}";
		tour.stand(3000, 1.8, -3, 0, 10);
		tour.run(animal.formatted("bear", "3005", GROUND, "4", 145,
						",Owner:[I;0,0,0,1],equipment:{body:{id:\"vailor_wilds:bear_armor\",count:1}}"),
				animal.formatted("bear", "3002.7", GROUND, "3", 160, ",Variant:1,Age:-24000"),
				animal.formatted("moose", "3002.5", GROUND, "8", 160, ",Variant:0"),
				animal.formatted("moose", "2999", GROUND, "9", 200, ",Variant:1" + saddled),
				animal.formatted("deer", "3000.5", GROUND, "4", 190, ",Variant:0"),
				animal.formatted("deer", "2998", GROUND, "4", 210, ",Variant:1"),
				animal.formatted("boar", "2995.5", GROUND, "4", 220, ""));
		tour.shoot("forest_large", 20);
		tour.stand(3100, 1.2, 0, 0, 18);
		tour.run("fill 3103 %d 5 3103 %d 5 minecraft:oak_log".formatted(GROUND, GROUND),
				animal.formatted("owl", "3103.5", GROUND + 1, "5.5", 160, ",Variant:0"),
				animal.formatted("owl", "3102.2", GROUND, "4", 160, ",Variant:1"),
				animal.formatted("raccoon", "3101", GROUND, "3", 165, ""),
				animal.formatted("skunk", "3100", GROUND, "3", 150, ""),
				animal.formatted("snake", "3099", GROUND, "3", 200, ",Variant:0"),
				animal.formatted("snake", "3098", GROUND, "3.5", 215, ",Variant:1"),
				animal.formatted("duck", "3100.5", GROUND, "5", 170, ",Variant:0"),
				animal.formatted("duck", "3099", GROUND, "5", 200, ",Variant:1"),
				animal.formatted("duck", "3099.8", GROUND, "4.3", 190, ",Age:-24000"),
				animal.formatted("eagle", "3097", GROUND, "5", 220, ""));
		tour.shoot("forest_small", 20);
		tour.stand(3200, 0, 0, 0, 5);
		tour.run("gamemode survival @a", "summon vailor_wilds:bear 3200.5 %d 4 {Rotation:[180f,0f]}".formatted(GROUND));
		tour.shoot("bear_warning_1", 20);
		tour.shoot("bear_warning_2", 15);
		tour.run("kill @e[type=vailor_wilds:bear]", "gamemode creative @a", "time set 15000");
		tour.stand(3300, 0, 0, 0, 15);
		tour.run("effect give @a minecraft:night_vision 30 0 true", "gamemode survival @a",
				"summon vailor_wilds:skunk 3300.5 %d 2.8 {Rotation:[180f,0f]}".formatted(GROUND));
		tour.shoot("skunk_warning_1", 25);
		tour.shoot("skunk_warning_2", 15);
		tour.shoot("skunk_spray", 14);
		tour.run("kill @e[type=vailor_wilds:skunk]", "effect clear @a", "gamemode creative @a", "time set 6000");
	}

	private static void jungleAnimals(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %d %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f],Variant:%d}";
		tour.stand(3500, 1.6, -2, 0, 12);
		tour.run(animal.formatted("gorilla", "3504.5", GROUND, "5", 145, 1),
				animal.formatted("gorilla", "3502.8", GROUND, "4", 160, 0),
				animal.formatted("tiger", "3500.5", GROUND, "6", 150, 0),
				animal.formatted("tiger", "3498", GROUND, "7", 210, 1),
				animal.formatted("anaconda", "3500.5", GROUND, "2.5", 120, 0),
				animal.formatted("monkey", "3498.8", GROUND, "3", 200, 0),
				animal.formatted("monkey", "3497.8", GROUND, "3.5", 210, 1),
				animal.formatted("monkey", "3496.8", GROUND, "4", 220, 2));
		tour.shoot("jungle_animals", 20);
		tour.stand(3600, 0, 0, 0, 0);
		for (int look = 0; look < 8; look++) {
			tour.run(animal.formatted("butterfly", 3603.4 - look * 0.8, GROUND + 2, "4", 180, look));
			if (look < 4) {
				tour.run(animal.formatted("macaw", 3602.5 - look * 1.1, GROUND, "4", 180, look));
			}
		}
		tour.run(animal.formatted("toucan", "3598", GROUND, "4", 190, 0));
		tour.shoot("jungle_birds", 20);
		tour.stand(3700, 0, 0, 0, 5);
		tour.run("gamemode survival @a", "summon vailor_wilds:gorilla 3700.5 %d 4 {Variant:1,Rotation:[180f,0f]}".formatted(GROUND));
		tour.shoot("gorilla_warning_1", 25);
		tour.shoot("gorilla_warning_2", 20);
		tour.run("kill @e[type=vailor_wilds:gorilla]", "gamemode creative @a");
	}

	private static void shoulderPets(Tour tour) {
		String[][] pairs = {{"monkey", "macaw"}, {"owl", "raccoon"}};
		for (int i = 0; i < pairs.length; i++) {
			int x = 3800 + i * 100;
			tour.stand(x, 0, 0, 0, 0);
			tour.run("gamemode survival @a");
			for (String pet : pairs[i]) {
				tour.run("summon vailor_wilds:%s %s %d 1.5 {Owner:[I;0,0,0,1]}".formatted(pet, x + 0.5, GROUND),
						"execute as @p run data modify entity @e[type=vailor_wilds:%s,limit=1,sort=nearest] Owner set from entity @s UUID".formatted(pet));
				tour.context.waitTicks(2);
				tour.takeUp("vailor_wilds:" + pet);
				tour.context.waitTicks(5);
			}
			tour.context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			tour.shoot("shoulder_" + pairs[i][0] + "_" + pairs[i][1], 20);
			tour.context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			tour.run("gamemode creative @a");
		}
		tour.stand(4000, 0, 0, 0, 10);
		tour.context.waitTicks(10);
		tour.run("kill @e[type=vailor_wilds:owl]", "kill @e[type=vailor_wilds:raccoon]");
		tour.run("summon vailor_wilds:raccoon 4000.5 %d 2.5 {NoAI:1b,Rotation:[150f,0f],equipment:{mainhand:{id:\"minecraft:bread\",count:1}}}".formatted(GROUND),
				"summon vailor_wilds:monkey 3999.3 %d 2.5 {NoAI:1b,Rotation:[200f,0f],equipment:{mainhand:{id:\"minecraft:apple\",count:1}}}".formatted(GROUND));
		tour.shoot("pets_carrying", 20);
	}

	private static void savanna(Tour tour) {
		String animal = "summon vailor_wilds:%s %s %d %s {NoAI:1b,PersistenceRequired:1b,Rotation:[%df,0f]%s}";
		String saddled = ",Owner:[I;0,0,0,1],equipment:{saddle:{id:\"minecraft:saddle\",count:1}}";
		tour.stand(1900, 2, -3, 0, 5);
		tour.run(animal.formatted("elephant", "1905", GROUND, "8", 150, ",Variant:1"),
				animal.formatted("elephant", "1901.5", GROUND, "5", 160, ",Age:-24000"),
				animal.formatted("elephant", "1897.5", GROUND, "7", 215, ",Chest:1b" + saddled),
				animal.formatted("giraffe", "1893", GROUND, "11", 215, ""),
				animal.formatted("giraffe", "1910", GROUND, "11", 150, ",Age:-24000"));
		tour.shoot("elephants_giraffes", 20);
		tour.stand(2000, 1.6, -1, 0, 12);
		tour.run(animal.formatted("lion", "2004", GROUND, "5", 150, ",Variant:0"),
				animal.formatted("lion", "2001.5", GROUND, "4", 160, ",Variant:1"),
				animal.formatted("hyena", "1999", GROUND, "4", 200, ""),
				animal.formatted("vulture", "1997", GROUND, "4", 210, "").replace("vailor_wilds", "vailor_encore"),
				animal.formatted("rhino", "1995", GROUND, "7", 220, ""),
				animal.formatted("zebra", "2005", GROUND, "9", 150, ""),
				animal.formatted("zebra", "2001.5", GROUND, "9", 160, ""),
				animal.formatted("ostrich", "1998.5", GROUND, "8", 200, saddled).replace("vailor_wilds", "vailor_encore"));
		tour.shoot("savanna_animals", 20);
	}

	/** The towns to photograph: the same commands that Kingdom tests. Relative to the folder the game runs in. */
	private static final Path TOWN = Path.of("../../../../kingdom/art/photo-commands.txt");

	private static void kingdom(Tour tour) {
		tour.stand(620, 0, 604, 0, 0);
		tour.runAsPlayer(section(TOWN, "# -- A small town"));
		tour.context.waitTicks(600);
		tour.context.setScreen(() -> null);
		tour.stand(624, 10, 588, 0, 35);
		tour.shoot("town", 20);
		tour.stand(624, 1.5, 600, 0, 10);
		tour.shoot("town_hearth", 20);
		tour.runAsPlayer("realm");
		tour.shoot("town_screen", 10);
		tour.context.setScreen(() -> null);
		tour.runAsPlayer("realm book");
		tour.context.waitTicks(10);
		tour.context.getInput().pressKey(options -> options.keyUse);
		tour.shoot("town_book", 10);
		tour.context.setScreen(() -> null);
		tour.runAsPlayer("clear @s");
		workingTown(tour);
		guardedTown(tour);
		livingTown(tour);
		tour.stand(700, 1.5, 700, 0, 10);
		tour.runAsPlayer("""
				tp @s 700.5 -60 700.5
				summon vailor_kingdom:settler 696.5 -60 706.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 698.5 -60 706.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 700.5 -60 706.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 702.5 -60 706.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 704.5 -60 706.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 697.5 -60 708.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 699.5 -60 708.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 701.5 -60 708.5 {Rotation:[180f,0f]}
				summon vailor_kingdom:settler 703.5 -60 708.5 {Rotation:[180f,0f]}
				""");
		tour.stand(700, 1.5, 701, 0, 10);
		tour.shoot("townspeople", 20);
	}

	private static void works(Tour tour) {
		String coal = "{Items:[{Slot:0b,id:\"minecraft:coal\",count:64}]}";
		tour.stand(2100, 2, -2, 0, 15);
		for (int i = 0; i < 4; i++) {
			tour.run("setblock %d %d 3 vailor_machina:sawmill[facing=north,cut=%s]".formatted(2094 + i, GROUND, List.of("planks", "slabs", "stairs", "sticks").get(i)));
		}
		tour.run("setblock 2099 %d 3 vailor_machina:cinderwheel%s".formatted(GROUND, coal),
				"setblock 2100 %d 3 vailor_machina:bellows[facing=north]".formatted(GROUND),
				"setblock 2100 %d 2 furnace{Items:[{Slot:0b,id:\"minecraft:raw_iron\",count:64},{Slot:1b,id:\"minecraft:coal\",count:64}]}".formatted(GROUND),
				"setblock 2097 %d 7 chest{Items:[{Slot:0b,id:\"minecraft:apple\",count:64}]}".formatted(GROUND),
				"setblock 2098 %d 7 vailor_machina:belt[facing=east,rising=false]".formatted(GROUND),
				"setblock 2099 %d 7 vailor_machina:belt[facing=east,rising=true]".formatted(GROUND),
				"setblock 2100 %d 7 vailor_machina:belt[facing=east,rising=false]".formatted(GROUND + 1),
				"setblock 2101 %d 7 vailor_machina:belt[facing=west,rising=true]".formatted(GROUND),
				"setblock 2102 %d 7 vailor_machina:belt[facing=east,rising=false]".formatted(GROUND),
				"setblock 2103 %d 7 chest".formatted(GROUND),
				"setblock 2098 %d 8 vailor_machina:cinderwheel[facing=west]%s".formatted(GROUND, coal),
				"fill 2105 %d 7 2107 %d 7 spruce_fence".formatted(GROUND, GROUND + 2),
				"setblock 2106 %d 7 vailor_machina:windlass[axis=x]".formatted(GROUND + 6),
				"setblock 2105 %d 7 vailor_machina:cinderwheel%s".formatted(GROUND + 6, coal));
		tour.shoot("works", 60);
	}

	private static void shelves(Tour tour) {
		String[] woods = {"willow", "palm", "baobab"};
		tour.stand(2200, 0.6, 0, 0, 5);
		for (int i = 0; i < woods.length; i++) {
			int x = 2202 - i * 2;
			tour.run("setblock %d %d 4 vailor_wilds:%s_planks".formatted(x, GROUND, woods[i]),
					"setblock %d %d 4 vailor_wilds:%s_planks".formatted(x, GROUND + 1, woods[i]),
					"setblock %d %d 3 vailor_wilds:%s_shelf[facing=north]{Items:[{Slot:0b,id:\"minecraft:apple\",count:1},{Slot:1b,id:\"minecraft:clock\",count:1},{Slot:2b,id:\"minecraft:bread\",count:1}]}"
							.formatted(x, GROUND + 1, woods[i]));
		}
		tour.shoot("shelves", 10);
	}

	/** Every trade at its post, an evening at the hearth, and the realm's screens. */
	private static void livingTown(Tour tour) {
		// Only the hall and the start of the feast come from the list: each of the rest needs its own moment.
		String all = section(TOWN, "# -- A living town");
		tour.run("time set 6000");
		tour.stand(622, 0, 589, 0, 0);
		tour.runAsPlayer(all.substring(0, all.indexOf("realm decree")));
		tour.context.waitTicks(60);
		tour.stand(622, 1, 591, 180, 5);
		tour.shoot("life_throne", 20);
		tour.runAsPlayer("realm decree");
		tour.shoot("life_decree_screen", 10);
		tour.context.setScreen(() -> null);
		tour.stand(624, 1.5, 597, 0, 12);
		tour.shoot("life_banners", 60);
		// Only those of the watch have a weapon of their own. One is picked, and the camera keeps right behind them.
		String watch = "@e[type=vailor_kingdom:settler,tag=photo,limit=1]";
		tour.run("execute as @e[type=vailor_kingdom:settler] if data entity @s weapon run tag @s add photo");
		for (int i = 1; i <= 4; i++) {
			tour.context.waitTicks(60);
			tour.run("execute at " + watch + " rotated ~ 0 run tp @a ^" + (i % 2 == 0 ? "1.5" : "0.4") + " ^0.4 ^-2.6 facing entity " + watch + " eyes");
			tour.shoot("life_guard_banner_" + i, 2);
		}
		tour.run("time set 8000");
		tour.stand(624, 0, 600, 0, 0);
		tour.runAsPlayer("realm feast");
		tour.stand(624, 4, 595, 0, 25);
		tour.shoot("life_feast_gather", 600);
		tour.shoot("life_feast_eat", 500);
		tour.context.waitTicks(800);
		for (int i = 1; i <= 6; i++) {
			tour.shoot("life_feast_dance_" + i, 5);
		}
		tour.shoot("life_feast_stories", 1300);
		tour.run("time set 12500");
		tour.stand(624, 1.5, 597, 0, 12);
		tour.context.waitTicks(200);
		tour.runAsPlayer("realm quarrel");
		tour.shoot("life_quarrel", 40);
		tour.runAsPlayer("realm wish");
		tour.shoot("life_wish", 20);
		tour.runAsPlayer("realm");
		tour.shoot("life_town_screen", 10);
		tour.context.setScreen(() -> null);
	}

	private static void guardedTown(Tour tour) {
		tour.stand(612, 1.5, 619, 0, 15);
		tour.runAsPlayer(section(TOWN, "# -- A guarded town"));
		tour.context.waitTicks(600);
		tour.context.setScreen(() -> null);
		tour.stand(612, 1.5, 619, 0, 15);
		tour.runAsPlayer(section(TOWN, "# -- The watch in action"));
		tour.shoot("watch_barracks", 60);
		tour.stand(617, 0, 620, 0, 10);
		tour.runAsPlayer("realm building 610 -59 625");
		tour.shoot("watch_barracks_screen", 10);
		tour.context.setScreen(() -> null);
		tour.shoot("watch_patrol_1", 100);
		tour.shoot("watch_patrol_2", 200);
		tour.stand(620, 0, 600, 0, 0);
		tour.runAsPlayer("realm bell");
		tour.stand(624, 10, 588, 0, 35);
		tour.shoot("watch_alarm", 200);
		tour.run("summon minecraft:husk 628.5 -60 598.5");
		tour.stand(624, 3, 592, -15, 15);
		for (int i = 1; i <= 5; i++) {
			tour.shoot("watch_fight_" + i, 30);
		}
		tour.stand(620, 0, 600, 0, 0);
		tour.runAsPlayer("realm bell");
		tour.run("time set 14000");
		tour.context.waitTicks(1200);
		tour.stand(640, 9, 631, 145, 5);
		tour.run("effect give @a minecraft:night_vision infinite 0 true");
		tour.shoot("watch_archer", 20);
		tour.run("summon minecraft:husk 645.5 -60 612.5");
		for (int i = 1; i <= 4; i++) {
			tour.shoot("watch_archer_shot_" + i, 25);
		}
		tour.run("time set 6000", "kill @e[type=minecraft:husk]", "effect clear @a minecraft:night_vision");
	}

	private static void workingTown(Tour tour) {
		tour.runAsPlayer(section(TOWN, "# -- A working town"));
		tour.context.waitTicks(1200);
		tour.context.setScreen(() -> null);
		tour.stand(624, 26, 580, 0, 45);
		tour.shoot("town_starting", 20);
		tour.context.waitTicks(3800);
		tour.stand(624, 26, 580, 0, 45);
		tour.shoot("town_working", 20);
		tour.stand(646, 4, 606, 0, 25);
		tour.shoot("town_lumber_yard", 20);
		tour.stand(646, 6, 619, 0, 40);
		tour.shoot("town_quarry", 20);
		tour.stand(602, 5, 606, 0, 25);
		tour.shoot("town_pasture", 20);
		tour.stand(645, 1, 589, 25, 20);
		tour.shoot("town_smithy", 60);
		tour.stand(614, 1, 589, 40, 20);
		tour.shoot("town_bakery", 20);
		tour.runAsPlayer("realm stores");
		tour.shoot("town_stores_screen", 10);
		tour.runAsPlayer("realm keep");
		tour.shoot("town_keep_screen", 10);
		tour.context.setScreen(() -> null);
		tour.runAsPlayer("fill 611 -58 588 613 -58 588 minecraft:air");
		tour.context.waitTicks(100);
		tour.stand(612, 0, 590, 90, 3);
		tour.runAsPlayer("realm building 610 -59 589");
		tour.shoot("town_repair_screen", 10);
		tour.context.setScreen(() -> null);
		tour.stand(603, 0, 600, 0, 0);
		// The shopkeeper goes to the store for wares now and then, so ask until they are at the counter.
		for (int i = 0; i < 30 && !tour.context.computeOnClient(client -> client.player.hasContainerOpen()); i++) {
			tour.context.waitTicks(40);
			tour.runAsPlayer("realm shop");
		}
		tour.shoot("town_shop", 10);
		tour.context.setScreen(() -> null);
		tour.runAsPlayer("dialog show @s {type:\"minecraft:notice\",title:\"Not ours\"}");
		tour.shoot("town_foreign_dialog", 10);
		tour.context.setScreen(() -> null);
		tour.run("time set 12500");
		tour.stand(624, 1.5, 597, 0, 12);
		tour.shoot("town_evening_1", 500);
		tour.shoot("town_evening_2", 60);
		tour.shoot("town_evening_3", 60);
		tour.run("time set 6000");
	}

	private static void medievalTown(Tour tour) {
		Path town = Path.of("../../../../kingdom/art/medieval-town.txt");
		tour.stand(620, 0, 604, 0, 0);
		tour.runAsPlayer(section(town, "# -- A small town"));
		tour.context.waitTicks(100);
		tour.runAsPlayer(section(town, "# -- A working town"));
		tour.context.waitTicks(40);
		tour.runAsPlayer(section(town, "# -- A guarded town"));
		tour.run("clear @a");
		tour.context.waitTicks(1500);
		tour.context.setScreen(() -> null);
		// The file lists its own cameras, one a line: "#   tp @s x y z yaw pitch what it shows".
		try {
			for (String line : Files.readAllLines(town)) {
				if (line.startsWith("#   tp @s ")) {
					String[] camera = line.substring("#   tp @s ".length()).split(" ", 6);
					tour.run("tp @a " + String.join(" ", List.of(camera).subList(0, 5)));
					tour.shoot("mtown_" + camera[5].replaceAll("[^a-z]+", "_"), 40);
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		tour.run("time set 14000");
		tour.stand(624, 10, 583, 0, 25);
		tour.shoot("mtown_night", 600);
	}

	private static void medieval(Tour tour) {
		tour.stand(742, 3, 727, 180, 5);
		tour.runAsPlayer(section(Path.of("../../../../kingdom/art/style/building-blocks.txt"), "# Every building block"));
		tour.stand(727, 3, 725, 180, 5);
		tour.shoot("medieval_walls", 40);
		tour.stand(744, 3, 725, 180, 5);
		tour.shoot("medieval_windows", 20);
		tour.stand(764, 7, 727, 180, 20);
		tour.shoot("medieval_roofs", 20);
		tour.stand(774, 3, 722, 200, 5);
		tour.shoot("medieval_chimney", 200);
	}

	/** The commands under one heading of a list, up to the next heading. */
	private static String section(Path list, String heading) {
		try {
			return Files.readAllLines(list).stream().dropWhile(line -> !line.startsWith(heading)).skip(1)
					.takeWhile(line -> !line.startsWith("# -- ")).filter(line -> !line.isBlank() && !line.startsWith("#"))
					.collect(Collectors.joining("\n"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** Machina's own lists of commands, which its tests run too. */
	private static void readyMade(Tour tour) {
		String[] builds = {"mill", "mixed_gate", "belt_ride", "sails"};
		int[] ticks = {400, 160, 60, 60};
		for (int i = 0; i < builds.length; i++) {
			int x = 2300 + i * 100;
			tour.stand(x, 0, 0, 0, 0);
			tour.runAsPlayer(readyMade(builds[i]));
			tour.stand(x + 3, 3, i == 3 ? -9 : -6, 0, 8);
			tour.shoot("machina_" + builds[i], ticks[i]);
		}
	}

	private static String readyMade(String build) {
		try {
			Path lists = Path.of("../../../../machina/src/gametest/resources/ready_made");
			return Files.readAllLines(lists.resolve(build + ".txt")).stream()
					.filter(line -> !line.isBlank() && !line.startsWith("#")).collect(Collectors.joining("\n"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void requireNames() {
		List<String> missing = new ArrayList<>();
		BuiltInRegistries.ITEM.entrySet().stream().filter(e -> isOurs(e.getKey().identifier().getNamespace()))
				.forEach(e -> requireName(e.getValue().getDescriptionId(), missing));
		BuiltInRegistries.BLOCK.entrySet().stream().filter(e -> isOurs(e.getKey().identifier().getNamespace()))
				.forEach(e -> requireName(e.getValue().getDescriptionId(), missing));
		BuiltInRegistries.ENTITY_TYPE.entrySet().stream().filter(e -> isOurs(e.getKey().identifier().getNamespace()))
				.forEach(e -> requireName(e.getValue().getDescriptionId(), missing));
		if (!missing.isEmpty()) {
			throw new AssertionError("No English name for " + missing);
		}
	}

	private static boolean isOurs(String namespace) {
		return namespace.startsWith("vailor_");
	}

	private static void requireName(String key, List<String> missing) {
		if (!Language.getInstance().has(key)) {
			missing.add(key);
		}
	}

	record Tour(ClientGameTestContext context, TestSingleplayerContext world) {
		void run(String... commands) {
			for (String command : commands) {
				world.getServer().runCommand(command);
			}
		}

		/** One command a line, each run where the player stands, with a moment for a teleport to take hold. */
		void runAsPlayer(String commands) {
			for (String command : commands.strip().split("\n")) {
				run("execute as @p at @s run " + command.strip());
				context.waitTicks(command.contains("tp ") || command.contains("realm ") ? 10 : 1);
			}
		}

		void stand(double x, double height, double z, int yaw, int pitch) {
			run("tp @a %s %s %s %d %d".formatted(x + 0.5, GROUND + height, z + 0.5, yaw, pitch));
			world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
			});
			context.waitTicks(5);
			world.getConnection().waitForChunksDownload();
			world.getConnection().waitForChunksRender();
		}

		void open(BlockPos pos) {
			world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				var state = server.overworld().getBlockState(pos);
				MenuProvider menu = state.getMenuProvider(server.overworld(), pos);
				player.openMenu(menu);
			});
		}

		/** Uses the nearest creature of a kind with an empty hand, as a click would. */
		void useNearest(String kind) {
			useNearest(kind, false);
		}

		/** The same while crouching, which puts a pet on a shoulder. */
		void takeUp(String kind) {
			useNearest(kind, true);
		}

		private void useNearest(String kind, boolean crouching) {
			world.getServer().runOnServer(server -> {
				var player = server.getPlayerList().getPlayers().getFirst();
				server.overworld().getEntities(player, player.getBoundingBox().inflate(4)).stream()
						.filter(entity -> BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals(kind))
						.min(Comparator.comparingDouble(player::distanceToSqr))
						.ifPresent(entity -> {
							player.setShiftKeyDown(crouching);
							player.interactOn(entity, InteractionHand.MAIN_HAND, entity.position());
							player.setShiftKeyDown(false);
						});
			});
		}

		void shoot(String name, int afterTicks) {
			context.waitTicks(afterTicks);
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
			context.takeScreenshot(TestScreenshotOptions.of(name));
		}
	}
}
