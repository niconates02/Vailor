package com.vailor.pack.gametest;

import com.vailor.pack.gametest.ScreenshotTour.Tour;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Every metal's armor and sword worn: from the front, the side and the back, trimmed, plated, on babies and on piglins. */
final class MetalGear {
	private static final String M = "vailor_machina:";
	private static final String[] METALS = {"bronze", "steel", "carbon_steel", "diamond_steel", "silicon_iron", "sterling_silver", "emerald_silver",
			"rose_gold", "blue_gold", "red_copper", "netherite_silver", "netherite_bronze", "gilded_netherite", "netherite_steel"};
	private static final int Z = 9604;

	private MetalGear() {
	}

	static void tour(Tour tour) {
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context().runOnClient(client -> client.gui.hud.toggle());
		String[] views = {"front", "side", "back"};
		int[] turns = {180, 235, 0};
		int x = 15000;
		for (int half = 0; half < 2; half++) {
			for (int view = 0; view < 3; view++, x += 40) {
				tour.stand(x, 1.2, Z - 4.1, 0, 10);
				for (int i = 0; i < 7; i++) {
					stand(tour, x + 3.6 - 1.2 * i, turns[view], METALS[half * 7 + i], "");
				}
				tour.shoot("metal_worn_" + views[view] + "_" + half, 40);
			}
			tour.stand(x, 1.2, Z - 4.1, 0, 10);
			String[] patterns = {"sentry", "vex", "coast", "silence", "spire", "wild", "ward"};
			String[] materials = {"redstone", "gold", "emerald", "netherite", "copper", "amethyst", "quartz"};
			for (int i = 0; i < 7; i++) {
				stand(tour, x + 3.6 - 1.2 * i, 180, METALS[half * 7 + i], "\"minecraft:trim\":{pattern:\"minecraft:%s\",material:\"minecraft:%s\"}".formatted(patterns[i], materials[i]));
			}
			tour.shoot("metal_worn_trims_" + half, 40);
			x += 40;
			tour.stand(x, 1.2, Z - 4.1, 0, 10);
			for (int i = 0; i < 7; i++) {
				stand(tour, x + 3.6 - 1.2 * i, 180, METALS[half * 7 + i], "\"%splating\":\"%s\"".formatted(M, new String[] {"gold", "silver", "tin", "nickel"}[i % 4]));
			}
			tour.shoot("metal_worn_plated_" + half, 40);
			x += 40;
			tour.stand(x, 0.9, Z - 2.8, 0, 20);
			for (int i = 0; i < 7; i++) {
				mob(tour, "zombie", x + 2.7 - 0.9 * i, METALS[half * 7 + i], "IsBaby:1b,");
			}
			tour.shoot("metal_worn_babies_" + half, 40);
			x += 40;
		}
		tour.stand(x, 1.2, Z - 4.1, 0, 10);
		String[] kinds = {"piglin", "zombie", "skeleton", "piglin", "zombie_villager", "piglin", "zombie"};
		String[] wear = {"steel", "steel", "bronze", "silicon_iron", "silicon_iron", "gilded_netherite", "sterling_silver"};
		for (int i = 0; i < 7; i++) {
			mob(tour, kinds[i], x + 3.6 - 1.2 * i, wear[i], kinds[i].equals("piglin") ? "IsImmuneToZombification:1b," : "");
		}
		tour.shoot("metal_worn_mobs", 40);
		tour.run("kill @e[type=!player,x=%d,y=-60,z=%d,distance=..60]".formatted(x, Z));
		tour.context().runOnClient(client -> client.gui.hud.toggle());
	}

	/** Enchanted, with an elytra, held in the hand by the player and by others, and trimmed in the inventory. */
	static void more(Tour tour) {
		tour.run("gamemode creative @a", "time set 2000", "weather clear", "clear @a");
		tour.context().runOnClient(client -> client.gui.hud.toggle());
		String[] three = {"steel", "bronze", "netherite_steel"};
		String[] wear = {"bronze", "steel", "silicon_iron", "sterling_silver", "rose_gold", "gilded_netherite", "netherite_steel"};
		int x = 15800;
		tour.stand(x, 1.2, Z - 4.1, 0, 10);
		for (int i = 0; i < 7; i++) {
			stand(tour, x + 3.6 - 1.2 * i, 180, wear[i], "\"minecraft:enchantments\":{\"minecraft:unbreaking\":3}");
		}
		tour.shoot("metal_more_enchanted", 40);
		x += 40;
		tour.stand(x, 1.2, Z - 4.1, 0, 10);
		for (int i = 0; i < 7; i++) {
			stand(tour, x + 3.6 - 1.2 * i, i % 2 == 0 ? 0 : 35, wear[i], "");
		}
		tour.run("item replace entity @e[type=armor_stand,x=%d,y=-60,z=%d,distance=..12] armor.chest with minecraft:elytra".formatted(x, Z));
		tour.shoot("metal_more_elytra", 40);
		x += 40;
		String[] tools = {"axe", "spear", "pickaxe"};
		for (String metal : three) {
			tour.stand(x, 0.6, Z - 2.9, 0, 8);
			for (int i = 0; i < 3; i++) {
				tour.run("summon armor_stand %s -60 %d.5 {Rotation:[90f,0f],ShowArms:1b,equipment:{mainhand:{id:\"%s%s_%s\",count:1}}}"
						.formatted(x + 3 - 2.2 * i, Z, M, metal, tools[i]));
			}
			tour.shoot("metal_more_held_" + metal, 40);
			x += 40;
		}
		String[] rest = {"shovel", "hoe", "sword"};
		for (String metal : three) {
			tour.stand(x, 0.6, Z - 2.9, 0, 8);
			for (int i = 0; i < 3; i++) {
				tour.run("summon armor_stand %s -60 %d.5 {Rotation:[90f,0f],ShowArms:1b,equipment:{mainhand:{id:\"%s%s_%s\",count:1,components:{\"%splating\":\"%s\"}}}}"
						.formatted(x + 3 - 2.2 * i, Z, M, metal, metal.equals("bronze") ? tools[i] : rest[i], M, metal.equals("bronze") ? "silver" : "gold"));
			}
			tour.shoot("metal_more_plated_" + metal, 40);
			x += 40;
		}
		tour.run("advancement grant @a everything", "recipe give @a *");
		tour.stand(x, 0, Z, 0, 0);
		tour.context().runOnClient(client -> client.gui.hud.toggle());
		tour.context().waitTicks(200);
		for (String metal : three) {
			tour.run("item replace entity @a armor.head with %s%s_helmet".formatted(M, metal), "item replace entity @a armor.chest with %s%s_chestplate".formatted(M, metal),
					"item replace entity @a armor.legs with %s%s_leggings".formatted(M, metal), "item replace entity @a armor.feet with %s%s_boots".formatted(M, metal));
			for (String tool : tools) {
				tour.run("item replace entity @a weapon.mainhand with %s%s_%s".formatted(M, metal, tool));
				tour.shoot("metal_more_first_%s_%s".formatted(metal, tool), 40);
				tour.context().runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				tour.shoot("metal_more_third_%s_%s".formatted(metal, tool), 5);
				tour.context().runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			}
		}
		tour.run("gamemode survival @a", "clear @a");
		String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
		String[] materials = {"redstone", "gold", "emerald", "netherite", "copper", "amethyst", "quartz", "lapis", "diamond"};
		String[] rows = {"bronze", "steel", "silicon_iron", "sterling_silver", "rose_gold", "netherite_silver", "netherite_bronze", "gilded_netherite", "netherite_steel"};
		for (int slot = 0; slot < 36; slot++) {
			tour.run("item replace entity @a %s with %s%s_%s[minecraft:trim={pattern:\"minecraft:sentry\",material:\"minecraft:%s\"}]".formatted(
					slot < 27 ? "inventory." + slot : "hotbar." + (slot - 27), M, rows[slot % 9], pieces[slot / 9], materials[slot % 9]));
		}
		tour.context().waitTicks(10);
		tour.context().runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
		tour.shoot("metal_more_trimmed_icons", 10);
		tour.context().setScreen(() -> null);
		tour.run("clear @a", "gamemode creative @a");
	}

	private static String gear(String metal, String components) {
		String more = "count:1,components:{%s}".formatted(components);
		String piece = "%s:{id:\"" + M + metal + "_%s\"," + more + "}";
		String sword = "mainhand:{id:\"" + M + metal + "_sword\",count:1" + (components.contains("plating") ? ",components:{" + components + "}" : "") + "}";
		return "equipment:{" + String.join(",", piece.formatted("head", "helmet"), piece.formatted("chest", "chestplate"), piece.formatted("legs", "leggings"),
				piece.formatted("feet", "boots"), sword) + "}";
	}

	private static void stand(Tour tour, double x, int turn, String metal, String components) {
		tour.run("summon armor_stand %s -60 %d.5 {Rotation:[%df,0f],ShowArms:1b,%s}".formatted(x, Z, turn, gear(metal, components)));
	}

	private static void mob(Tour tour, String kind, double x, String metal, String more) {
		tour.run("summon %s %s -60 %d.5 {Rotation:[180f,0f],NoAI:1b,Silent:1b,PersistenceRequired:1b,%s%s}".formatted(kind, x, Z, more, gear(metal, "")));
	}
}
