package com.vailor.wilds.gametest;

import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.domain.HerdMoodChanged;
import com.vailor.wilds.domain.Temperament;
import com.vailor.wilds.infrastructure.LevelHerds;
import com.vailor.wilds.infrastructure.Thrumhorn;
import com.vailor.wilds.infrastructure.WildsEntities;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class WildsGameTest {
	/** 32 x 8 x 24, walled in by the test framework. Padding keeps neighbouring tests out of sense range. */
	private static final String FIELD = "vailor_wilds_test:field";
	private static final int APART = 24;
	private static final List<HerdMoodChanged> CHANGES = new CopyOnWriteArrayList<>();

	static {
		LevelHerds.onMoodChanged((level, change) -> CHANGES.add(change));
	}

	private static void grass(GameTestHelper helper) {
		for (int x = 0; x < 32; x++) {
			for (int z = 0; z < 24; z++) {
				helper.setBlock(x, 0, z, Blocks.GRASS_BLOCK);
			}
		}
	}

	private static List<Thrumhorn> herd(GameTestHelper helper, int x, int adults, int young, double boldness) {
		UUID herdId = UUID.randomUUID();
		List<Thrumhorn> herd = new ArrayList<>();
		for (int i = 0; i < adults + young; i++) {
			Thrumhorn animal = helper.spawn(WildsEntities.THRUMHORN, new BlockPos(x, 1, 8 + 2 * i));
			animal.setBaby(i >= adults);
			animal.setHerdId(herdId);
			animal.setTemperament(new Temperament(boldness));
			herd.add(animal);
		}
		return herd;
	}

	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	private static void checkMood(GameTestHelper helper, List<Thrumhorn> herd, HerdMood mood) {
		for (Thrumhorn animal : herd) {
			check(helper, animal.mood() == mood, "expected " + mood + " but was " + animal.mood());
		}
	}

	private static long silences(UUID herdId) {
		return CHANGES.stream().filter(c -> c.herdId().equals(herdId) && c.fellSilent()).count();
	}

	@GameTest
	public void modLoadsInARealServer(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("vailor_wilds")) {
			throw new IllegalStateException("vailor_wilds is not loaded");
		}
		helper.succeed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 400)
	public void undisturbedHerdGrazesWithHeadsDown(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 16, 3, 0, 0.5);
		helper.succeedWhen(() -> {
			checkMood(helper, herd, HerdMood.GRAZING);
			check(helper, herd.stream().anyMatch(Thrumhorn::isHeadDown), "nobody is grazing yet");
		});
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 500)
	public void herdFallsSilentWatchesAndCalmsAgain(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 6, 3, 0, 1.0);
		LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(20, 1, 10));
		UUID id = herd.getFirst().herdId();
		helper.startSequence()
				.thenWaitUntil(() -> checkMood(helper, herd, HerdMood.WATCHING))
				.thenExecute(() -> check(helper, silences(id) == 1, "silence should be announced once"))
				.thenExecute(husk::discard)
				.thenWaitUntil(() -> checkMood(helper, herd, HerdMood.GRAZING))
				.thenExecute(() -> check(helper,
						CHANGES.stream().filter(c -> c.herdId().equals(id) && c.calmed()).count() == 1, "calm once"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 300)
	public void timidHerdRunsFromAMonster(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 20, 4, 0, 0.1);
		LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(26, 1, 11));
		helper.startSequence()
				.thenWaitUntil(() -> checkMood(helper, herd, HerdMood.FLEEING))
				.thenWaitUntil(() -> {
					double distance = herd.stream().mapToDouble(a -> a.distanceTo(husk)).average().orElse(0);
					check(helper, distance > 11, "only got " + distance + " blocks away");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 300)
	public void boldAdultsDefendTheirYoung(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 14, 3, 1, 0.9);
		LivingEntity husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(19, 1, 12));
		helper.startSequence()
				.thenWaitUntil(() -> checkMood(helper, herd, HerdMood.DEFENDING))
				.thenWaitUntil(() -> check(helper, husk.getHealth() < husk.getMaxHealth(), "the husk is unhurt"))
				.thenExecute(() -> check(helper, herd.getLast().getTarget() == null, "the calf must not fight"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void hurtingOneAlarmsTheWholeHerd(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 16, 4, 0, 0.5);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.snapTo(herd.getFirst().position().add(2, 0, 0));
		helper.startSequence()
				.thenIdle(5)
				.thenExecute(() -> helper.hurt(herd.getFirst(), helper.getLevel().damageSources().playerAttack(player), 1))
				.thenIdle(2)
				.thenExecute(() -> checkMood(helper, herd, HerdMood.FLEEING))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void aMonsterBehindAWallGoesUnnoticed(GameTestHelper helper) {
		grass(helper);
		for (int z = 0; z < 24; z++) {
			for (int y = 1; y < 8; y++) {
				helper.setBlock(16, y, z, Blocks.STONE);
			}
		}
		List<Thrumhorn> herd = herd(helper, 12, 2, 0, 0.0);
		helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(19, 1, 9));
		helper.runAfterDelay(80, () -> {
			checkMood(helper, herd, HerdMood.GRAZING);
			check(helper, herd.getFirst().alarm() == 0, "alarmed through a wall");
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 300)
	public void herdAndAlarmSurviveSavingAndLoading(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 8, 2, 0, 0.73);
		UUID id = herd.getFirst().herdId();
		helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(20, 1, 9));
		List<Thrumhorn> loaded = new ArrayList<>();
		helper.startSequence()
				.thenWaitUntil(() -> checkMood(helper, herd, HerdMood.WATCHING))
				.thenExecute(() -> {
					for (Thrumhorn before : herd) {
						TagValueOutput output = TagValueOutput.createWithContext(
								ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
						before.saveWithoutId(output);
						before.discard();
						Thrumhorn after = WildsEntities.THRUMHORN.create(helper.getLevel(), EntitySpawnReason.LOAD);
						after.load(TagValueInput.create(
								ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
						check(helper, after.herdId().equals(id), "herd lost");
						check(helper, Math.abs(after.temperament().boldness() - 0.73) < 1e-9, "temperament lost");
						check(helper, before.alarm() > 0 && after.alarm() == before.alarm(), "alarm lost");
						loaded.add(after);
					}
				})
				.thenIdle(2)
				.thenExecute(() -> loaded.forEach(a -> check(helper, helper.getLevel().addFreshEntity(a), "not added")))
				.thenIdle(15)
				.thenExecute(() -> {
					checkMood(helper, loaded, HerdMood.WATCHING);
					loaded.forEach(a -> check(helper, a.herdId().equals(id), "herd split up by loading"));
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 400)
	public void feedingTwoAdultsBreedsACalfIntoTheHerd(GameTestHelper helper) {
		grass(helper);
		List<Thrumhorn> herd = herd(helper, 16, 2, 0, 0.5);
		Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
		check(helper, herd.getFirst().isFood(new ItemStack(Items.WHEAT)), "wheat should be food");
		check(helper, !herd.getFirst().isFood(new ItemStack(Items.STICK)), "sticks are not food");
		herd.forEach(a -> a.setInLove(player));
		helper.succeedWhen(() -> {
			List<Thrumhorn> all = helper.getEntities(WildsEntities.THRUMHORN);
			check(helper, all.size() == 3, "no calf yet");
			Thrumhorn calf = all.stream().filter(Thrumhorn::isBaby).findFirst().orElseThrow();
			check(helper, calf.herdId().equals(herd.getFirst().herdId()), "the calf is in another herd");
		});
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void spawnEggAnimalsFormOneHerd(GameTestHelper helper) {
		grass(helper);
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		for (int i = 0; i < 3; i++) {
			ItemStack egg = new ItemStack(WildsEntities.THRUMHORN_SPAWN_EGG);
			player.setItemInHand(InteractionHand.MAIN_HAND, egg);
			helper.placeAt(player, egg, new BlockPos(12 + 3 * i, 0, 12), Direction.UP);
		}
		helper.succeedWhen(() -> {
			List<Thrumhorn> all = helper.getEntities(WildsEntities.THRUMHORN);
			check(helper, all.size() == 3, "expected 3 animals, found " + all.size());
			check(helper, all.stream().map(Thrumhorn::herdId).distinct().count() == 1, "not one herd yet");
		});
	}

	@GameTest(structure = FIELD, padding = APART, maxTicks = 100)
	public void dropsLeatherAndMeat(GameTestHelper helper) {
		grass(helper);
		Thrumhorn animal = herd(helper, 16, 1, 0, 0.5).getFirst();
		helper.kill(animal);
		helper.succeedWhen(() -> {
			helper.assertItemEntityPresent(Items.LEATHER);
			helper.assertItemEntityPresent(Items.MUTTON);
		});
	}

	@GameTest(structure = FIELD, padding = APART)
	public void spawnsNaturallyInOpenCountryAsOneHerd(GameTestHelper helper) {
		grass(helper);
		check(helper, spawnsIn(helper, Biomes.PLAINS) && spawnsIn(helper, Biomes.SAVANNA) && spawnsIn(helper, Biomes.MEADOW),
				"missing from open biomes");
		check(helper, !spawnsIn(helper, Biomes.DESERT) && !spawnsIn(helper, Biomes.DARK_FOREST), "in the wrong biome");

		BlockPos onGrass = helper.absolutePos(new BlockPos(5, 1, 5));
		check(helper, SpawnPlacements.isSpawnPositionOk(WildsEntities.THRUMHORN, helper.getLevel(), onGrass), "cannot stand");
		check(helper, SpawnPlacements.checkSpawnRules(WildsEntities.THRUMHORN, helper.getLevel(),
				EntitySpawnReason.SPAWNER, onGrass, helper.getLevel().getRandom()), "refuses grass");
		helper.setBlock(5, 0, 5, Blocks.STONE);
		check(helper, !SpawnPlacements.checkSpawnRules(WildsEntities.THRUMHORN, helper.getLevel(),
				EntitySpawnReason.SPAWNER, onGrass, helper.getLevel().getRandom()), "spawns on stone");

		SpawnGroupData group = null;
		UUID herdId = null;
		for (int i = 0; i < 5; i++) {
			Thrumhorn animal = WildsEntities.THRUMHORN.create(helper.getLevel(), EntitySpawnReason.NATURAL);
			group = animal.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(onGrass),
					EntitySpawnReason.NATURAL, group);
			check(helper, herdId == null || herdId.equals(animal.herdId()), "a spawned group must be one herd");
			herdId = animal.herdId();
		}
		helper.succeed();
	}

	private static boolean spawnsIn(GameTestHelper helper, ResourceKey<Biome> key) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		MobSpawnSettings settings = biome.getAttributes()
				.applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
		return settings.getMobsToSpawn(MobCategory.CREATURE).unwrap().stream()
				.anyMatch(entry -> entry.value().type() == WildsEntities.THRUMHORN);
	}
}
