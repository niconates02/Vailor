package com.vailor.pack.gametest;

import com.vailor.pack.gametest.ScreenshotTour.Tour;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.function.Consumer;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** The breeds of cats, budgie and cockatiel with their cages, the rabbits with their hutch; each kind beside the game's own. */
final class NewPetsScene {
	private static final int X = 16400;
	private static final int GROUND = -60;
	private static final String PET = "summon %s %s %s %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";
	private static final String STILL = ",NoAI:1b";

	private NewPetsScene() {
	}

	static void tour(Tour tour) {
		tour.context().runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 3000", "weather clear", "clear @a", "gamerule spawn_mobs false", "gamerule mob_drops false", "gamemode creative @a",
				"forceload add %d -16 %d 32".formatted(X - 32, X + 32));
		cats(tour);
		birds(tour);
		rabbits(tour);
		cages(tour);
		hutch(tour);
		shoulders(tour);
		clear(tour);
		tour.run("gamerule spawn_mobs true", "gamerule mob_drops true", "time set 6000", "effect clear @a", "forceload remove all");
		tour.context().runOnClient(client -> client.gui.hud.toggle());
	}

	private static void summon(Tour tour, String kind, double x, double y, double z, int yaw, String more) {
		tour.run(PET.formatted(kind.contains(":") ? kind : "vailor_wilds:" + kind, x, y, z, yaw, more));
	}

	/** Without the smoke of a death. */
	private static void clear(Tour tour) {
		tour.world().getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(Entity.class, new AABB(X - 60, -64, -50, X + 60, 0, 60),
				entity -> !(entity instanceof Player)).forEach(Entity::discard));
		tour.context().waitTicks(2);
	}

	private static void own(Tour tour, Consumer<WildAnimal> then) {
		tour.context().waitTicks(2);
		tour.world().getServer().runOnServer(server -> server.overworld().getEntitiesOfClass(WildAnimal.class, new AABB(X - 30, -64, -20, X + 30, -40, 30))
				.forEach(pet -> {
					pet.tame(server.getPlayerList().getPlayers().getFirst());
					then.accept(pet);
				}));
	}

	private static void cats(Tour tour) {
		String[] kinds = {"minecraft:cat", "maine_coon", "sphynx", "bengal", "scottish_fold"};
		String[] shots = {"front", "side", "sitting", "kittens"};
		for (int shot = 0; shot < shots.length; shot++) {
			boolean sits = shot == 2;
			clear(tour);
			tour.stand(X, 0, -0.6, 0, 16);
			for (int i = 0; i < kinds.length; i++) {
				summon(tour, kinds[i], X + 0.5 + (2 - i) * 1.05, GROUND, 2.6, shot == 1 ? 90 : 170 + (2 - i) * -8, STILL + (shot == 3 ? ",Age:-24000" : ""));
			}
			own(tour, pet -> {
				pet.setInSittingPose(sits);
				pet.setOrderedToSit(sits);
			});
			tour.shoot("newpets_cats_" + shots[shot], 30);
		}
		clear(tour);
		tour.stand(X, 1.6, -1.2, 0, 32);
		for (int i = 1; i < kinds.length; i++) {
			for (int coat = 0; coat < 3; coat++) {
				summon(tour, kinds[i], X + 0.5 + (2.5 - i) * 1.4, GROUND, 1.6 + coat * 1.3, 150, STILL + ",Variant:" + coat);
			}
		}
		tour.shoot("newpets_cats_coats", 30);
	}

	private static void birds(Tour tour) {
		for (int side = 0; side < 2; side++) {
			clear(tour);
			tour.stand(X, 0.5, -0.4, 0, 6);
			tour.run("fill %d %d 2 %d %d 2 minecraft:oak_fence".formatted(X - 2, GROUND, X + 2, GROUND));
			for (int i = 0; i < 6; i++) {
				String kind = i == 0 ? "minecraft:parrot" : i < 4 ? "budgie" : "cockatiel";
				summon(tour, kind, X + 2.3 - i * 0.72, GROUND + 1.5, 2.5, side == 1 ? 90 : 140, STILL + ",Variant:" + (i == 0 ? 0 : i < 4 ? i - 1 : i - 4));
			}
			tour.shoot("newpets_birds_" + (side == 1 ? "side" : "front"), 30);
		}
		clear(tour);
		summon(tour, "cockatiel", X + 0.5, GROUND + 1.5, 2.5, 120, ",Variant:0");
		own(tour, pet -> pet.keeping().order(Order.SIT));
		tour.stand(X - 1, 0.3, 1, -30, 5);
		tour.shoot("newpets_crest_flat", 60);
		tour.run("summon minecraft:husk %d %d 9 {NoAI:1b,Silent:1b}".formatted(X + 4, GROUND));
		tour.shoot("newpets_crest_up", 60);
		clear(tour);
		tour.run("fill %d %d 2 %d %d 2 minecraft:air".formatted(X - 2, GROUND, X + 2, GROUND));
	}

	private static void rabbits(Tour tour) {
		for (int side = 0; side < 2; side++) {
			clear(tour);
			tour.stand(X, -0.4, 0, 0, 22);
			for (int i = 0; i < 7; i++) {
				String kind = i == 0 ? "minecraft:rabbit" : i < 4 ? "lop_rabbit" : "angora_rabbit";
				summon(tour, kind, X + 2.75 - i * 0.75, GROUND, 2.4, side == 1 ? 90 : 170 + (3 - i) * -6, STILL + (i == 0 ? "" : ",Variant:" + (i < 4 ? i - 1 : i - 4)));
			}
			tour.shoot("newpets_rabbits_" + (side == 1 ? "side" : "front"), 30);
		}
		clear(tour);
	}

	private static void night(Tour tour, boolean night) {
		tour.run("time set " + (night ? 16000 : 3000), night ? "effect give @a minecraft:night_vision 600 0 true" : "effect clear @a");
	}

	private static void cages(Tour tour) {
		String cage = "setblock %d %d 3 vailor_wilds:bird_cage[facing=north,hanging=%s,open=%s]";
		clear(tour);
		tour.run("fill %d %d 5 %d %d 5 minecraft:oak_planks".formatted(X - 4, GROUND, X + 4, GROUND + 3),
				"fill %d %d 2 %d %d 5 minecraft:spruce_planks".formatted(X - 4, GROUND + 4, X + 4, GROUND + 4),
				"setblock %d %d 3 minecraft:lantern[hanging=true]".formatted(X - 1, GROUND + 3), "setblock %d %d 3 minecraft:iron_bars".formatted(X + 3, GROUND),
				cage.formatted(X + 1, GROUND, false, false), cage.formatted(X, GROUND + 3, true, false), cage.formatted(X - 2, GROUND, false, true));
		summon(tour, "budgie", X + 1.4, GROUND + 0.3, 3.4, 180, ",Variant:0");
		summon(tour, "cockatiel", X + 1.6, GROUND + 0.3, 3.4, 180, ",Variant:0");
		summon(tour, "budgie", X + 0.5, GROUND + 3.3, 3.4, 180, ",Variant:1");
		own(tour, pet -> pet.keeping().settleIn(pet.blockPosition()));
		tour.stand(X, 0.4, -1.6, 0, 4);
		tour.shoot("newpets_cages", 60);
		tour.stand(X + 1, -0.6, 1.2, 0, 22);
		tour.shoot("newpets_cage_close", 30);
		night(tour, true);
		tour.shoot("newpets_cage_night", 80);
		night(tour, false);
		clear(tour);
		tour.run("fill %d %d 2 %d %d 5 minecraft:air".formatted(X - 4, GROUND, X + 4, GROUND + 4));
	}

	private static void hutch(Tour tour) {
		for (int open = 0; open < 2; open++) {
			String hutch = "setblock %d %d 3 vailor_wilds:rabbit_hutch[facing=north,open=%s,right=%s]";
			int left = X + 1 - open * 3;
			tour.run(hutch.formatted(left, GROUND, open == 1, false), hutch.formatted(left - 1, GROUND, open == 1, true));
		}
		tour.run("setblock %d %d 3 minecraft:hay_block".formatted(X + 3, GROUND));
		summon(tour, "lop_rabbit", X + 1.5, GROUND + 0.2, 3.5, 180, ",Variant:0");
		summon(tour, "angora_rabbit", X + 0.5, GROUND + 0.2, 3.5, 180, ",Variant:0");
		own(tour, pet -> pet.keeping().settleIn(BlockPos.containing(pet.getX(), GROUND, 3)));
		String item = "summon minecraft:item_display %s %s 3 {item:{id:\"vailor_wilds:%s\",count:1},item_display:\"gui\"}";
		tour.run(item.formatted(X + 1.2, GROUND + 1.8, "rabbit_hutch"), item.formatted(X - 0.2, GROUND + 1.8, "bird_cage"));
		tour.stand(X, 0.2, -0.6, 0, 10);
		tour.shoot("newpets_hutch", 60);
		tour.stand(X + 0.5, -0.8, 1, 0, 15);
		tour.shoot("newpets_hutch_close", 30);
		night(tour, true);
		tour.shoot("newpets_hutch_night", 80);
		night(tour, false);
		clear(tour);
		tour.run("fill %d %d 3 %d %d 3 minecraft:air".formatted(X - 4, GROUND, X + 4, GROUND));
	}

	private static void shoulders(Tour tour) {
		tour.stand(X, 0, 0, 0, 0);
		tour.run("gamemode survival @a");
		for (String bird : new String[] {"budgie", "cockatiel"}) {
			summon(tour, bird, X + 0.5, GROUND, 1.5, 0, ",Variant:0");
			own(tour, pet -> {
			});
			tour.takeUp("vailor_wilds:" + bird);
			tour.context().waitTicks(5);
		}
		tour.context().runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		tour.shoot("newpets_shoulders", 20);
		tour.context().runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		tour.run("gamemode creative @a");
	}
}
