package com.vailor.pack.gametest;

import com.vailor.pack.gametest.ScreenshotTour.Tour;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.drylife.Bighorn;
import com.vailor.wilds.infrastructure.drylife.DrylifeAnimals;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.phys.Vec3;

/** Coyotes, jackals and bighorns, all alive, doing what they do of themselves. */
final class DryLifeScene {
	private static final int X = 14520;
	private static final int GROUND = -60;
	private static final String CLEAR = "kill @e[type=!player]";
	private static final String FREE = "summon %s %s %s %s {PersistenceRequired:1b,Rotation:[%df,0f]%s}";

	private DryLifeScene() {
	}

	static void tour(Tour tour) {
		tour.context().runOnClient(client -> client.gui.hud.toggle());
		tour.run("time set 12700", "weather clear", "gamerule spawn_mobs false", "gamerule mob_drops false", "gamemode spectator @a", "tp @a %d -56 -8 0 15".formatted(X),
				"forceload add 14488 -32 14552 47", "effect give @a minecraft:night_vision 1200 0 true", "sandstorm stop");
		tour.context().waitTicks(40);
		tour.run("fillbiome 14488 -64 -32 14552 -40 40 minecraft:badlands", "fill 14488 -61 -32 14552 -61 40 minecraft:red_sand", CLEAR);
		tour.context().waitTicks(60);
		dogs(tour);
		sheep(tour);
		tour.run(CLEAR, "gamerule spawn_mobs true", "gamerule mob_drops true", "time set 6000", "gamemode creative @a", "effect clear @a", "forceload remove all");
		tour.context().runOnClient(client -> client.gui.hud.toggle());
	}

	private static void dogs(Tour tour) {
		// A meal behind them, so that they have time to sing.
		String fed = ",HungryAt:999999999L";
		for (int i = 0; i < 3; i++) {
			tour.run(FREE.formatted("vailor_wilds:coyote", X - 3 + 3 * i, GROUND, 4 + i % 2 * 2, 150 + 30 * i, ",Variant:%d%s".formatted(i / 2, fed)));
		}
		tour.run("tp @a %d -59 -2 0 8".formatted(X));
		tour.shoot("dry_coyotes_0", 30);
		tour.shoot("dry_coyotes_1", 60);
		film(tour, DrylifeAnimals.COYOTE, one -> one.hasPose(Gestures.HIGH), "dry_coyote_howl", 8, 6, one -> beside(one, 2.3, 0.5), 9000);
		tour.run("time set 6000");
		film(tour, DrylifeAnimals.COYOTE, WildAnimal::isResting, "dry_coyote_sleep", 2, 20, one -> beside(one, 2.2, 0.8), 1500);

		tour.run(CLEAR, "time set 12700");
		tour.context().waitTicks(20);
		for (int i = 0; i < 4; i++) {
			tour.run(FREE.formatted("minecraft:rabbit", X - 3 + 2 * i, GROUND, 16 + i % 2, 0, ""));
		}
		tour.run(FREE.formatted("vailor_wilds:coyote", X, GROUND, 1, 0, ""));
		film(tour, DrylifeAnimals.COYOTE, one -> one.hasPose(Gestures.LOW), "dry_coyote_creep", 5, 6, one -> beside(one, 2.4, 0.5), 900);
		film(tour, DrylifeAnimals.COYOTE, one -> one.getTarget() != null && !one.onGround(), "dry_coyote_pounce", 8, 2, one -> beside(one, 3.2, 0.4), 900);

		tour.run(CLEAR);
		tour.context().waitTicks(20);
		tour.run(FREE.formatted("vailor_wilds:jackal", X - 1, GROUND, 6, 170, ",Variant:0" + fed), FREE.formatted("vailor_wilds:jackal", X + 1, GROUND, 6, 190, ",Variant:0" + fed),
				FREE.formatted("vailor_wilds:jackal", X, GROUND, 7, 180, ",Variant:0,Age:-24000"), FREE.formatted("vailor_wilds:jackal", X + 4, GROUND, 9, 180, ",Variant:1" + fed));
		tour.run("tp @a %d -59 1 0 14".formatted(X));
		tour.shoot("dry_jackals_0", 30);
		tour.shoot("dry_jackals_1", 60);
		film(tour, DrylifeAnimals.JACKAL, one -> one.hasPose(Gestures.HIGH), "dry_jackal_yip", 5, 6, one -> beside(one, 2, 0.4), 4000);
		tour.run("execute at @e[type=vailor_wilds:jackal,nbt={Age:-24000},limit=1] run summon minecraft:fox ~3 ~ ~ {NoAI:1b,PersistenceRequired:1b}",
				"execute at @e[type=vailor_wilds:jackal,limit=1] unless entity @e[type=minecraft:fox] run summon minecraft:fox ~3 ~ ~ {NoAI:1b,PersistenceRequired:1b}");
		film(tour, DrylifeAnimals.JACKAL, one -> one.hasPose(Gestures.THREAT), "dry_jackal_snarl", 6, 8, one -> beside(one, 2.6, 0.6), 600);
		tour.run(CLEAR);
		tour.context().waitTicks(20);
	}

	private static void sheep(Tour tour) {
		tour.run("time set 2000", "fill %d -60 14 %d -59 34 minecraft:orange_terracotta".formatted(X - 14, X + 14),
				"fill %d -58 20 %d -57 34 minecraft:terracotta".formatted(X - 14, X + 14), "fill %d -56 26 %d -55 34 minecraft:yellow_terracotta".formatted(X - 14, X + 14));
		herd(tour, 6, 5);
		tour.run("tp @a %d -58 -3 0 14".formatted(X));
		tour.shoot("dry_bighorns_0", 40);
		tour.shoot("dry_bighorns_1", 80);
		film(tour, DrylifeAnimals.BIGHORN, WildAnimal::isBaby, "dry_bighorn_lamb", 3, 20, one -> beside(one, 2.4, 0.7), 100);
		film(tour, DrylifeAnimals.BIGHORN, one -> one.hasPose(Gestures.HIGH) && one.rival() != null, "dry_bighorn_clash", 14, 4, DryLifeScene::besideBoth, 9000);
		// Somebody strikes one, and all are off, up the cliff.
		tour.run("execute as @e[type=vailor_wilds:bighorn] run damage @s 0.5 minecraft:player_attack at %d -60 -4".formatted(X),
				"execute as @e[type=vailor_wilds:bighorn,limit=1] at @s run summon minecraft:wolf ~ ~ ~-5 {PersistenceRequired:1b}");
		film(tour, DrylifeAnimals.BIGHORN, one -> !one.onGround() && one.getDeltaMovement().y > 0.3, "dry_bighorn_leap", 8, 2, one -> beside(one, 4, 0.6), 1200);
		tour.run("tp @a %d -54 0 0 12".formatted(X));
		tour.shoot("dry_bighorns_up", 100);
		tour.run("kill @e[type=wolf]", "time set 14000");
		film(tour, DrylifeAnimals.BIGHORN, WildAnimal::isResting, "dry_bighorn_sleep", 2, 60, one -> beside(one, 3.4, 1.2), 2400);
		tour.run("tp @a %d -54 0 0 12".formatted(X));
		tour.shoot("dry_bighorns_night", 200);
	}

	/** As they come of themselves: rams, ewes and lambs of one herd. */
	private static void herd(Tour tour, int size, int z) {
		tour.world().getServer().runOnServer(server -> {
			var level = server.overworld();
			SpawnGroupData group = null;
			for (int i = 0; i < size; i++) {
				Bighorn one = DrylifeAnimals.BIGHORN.create(level, EntitySpawnReason.NATURAL);
				one.snapTo(X - 5 + 2 * i, GROUND, z + i % 2 * 3, 180, 0);
				group = one.finalizeSpawn(level, level.getCurrentDifficultyAt(one.blockPosition()), EntitySpawnReason.NATURAL, group);
				one.setBaby(i == 5);
				one.setPersistenceRequired();
				level.addFreshEntity(one);
			}
		});
	}

	/** From its left, a little ahead. */
	private static Vec3[] beside(WildAnimal one, double far, double above) {
		Vec3 middle = one.getBoundingBox().getCenter();
		return new Vec3[] {middle.add(new Vec3(far, above, far * 0.45).yRot(-one.yBodyRot * (float) Math.PI / 180)), middle};
	}

	private static Vec3[] besideBoth(Bighorn one) {
		if (one.rival() == null) {
			return beside(one, 5, 0.6);
		}
		Vec3 middle = one.position().lerp(one.rival().position(), 0.5).add(0, 0.8, 0);
		Vec3 way = one.rival().position().subtract(one.position()).multiply(1, 0, 1).normalize();
		// From the open side, never out of the cliff.
		Vec3 side = way.x > 0 ? new Vec3(way.z, 0, -way.x) : new Vec3(-way.z, 0, way.x);
		return new Vec3[] {middle.add(side.scale(4.2)).add(0, 1.9, 0), middle};
	}

	private static <T extends WildAnimal> void film(Tour tour, EntityType<T> type, Predicate<T> doing, String name, int pictures, int every,
			Function<T, Vec3[]> camera, int patience) {
		int star = -1;
		for (int waited = 0; star < 0 && waited <= patience; waited += 2) {
			star = tour.world().getServer().computeOnServer(server -> server.overworld().getEntities(type, doing).stream().mapToInt(WildAnimal::getId).min().orElse(-1));
			tour.context().waitTicks(star < 0 ? 2 : 0);
		}
		int id = star;
		System.out.println("dryLife: " + name + (id < 0 ? " never happened" : " with " + id));
		for (int i = 0; i < pictures && id >= 0; i++) {
			tour.world().getServer().runOnServer(server -> {
				@SuppressWarnings("unchecked")
				T one = (T) server.overworld().getEntity(id);
				if (one != null) {
					Vec3[] view = camera.apply(one);
					Vec3 look = view[1].subtract(view[0]);
					server.getPlayerList().getPlayers().getFirst().connection.teleport(view[0].x, view[0].y - 1.62, view[0].z,
							(float) Math.toDegrees(Math.atan2(look.z, look.x)) - 90, (float) -Math.toDegrees(Math.atan2(look.y, look.horizontalDistance())));
				}
			});
			tour.shoot(name + "_" + i, Math.min(every, 2));
			tour.context().waitTicks(Math.max(0, every - 2));
		}
	}
}
