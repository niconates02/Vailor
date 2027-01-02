package com.vailor.pack.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What must hold whichever mods are in: {@code ./gradlew :pack:runGameTest --rerun -Pwithout=arcana,kingdom}.
 * So this class names everything by id and imports none of the mods. A link is only asked for if both its ends are there.
 */
public final class AnyPackGameTest {
	private static final int HUNT = 160;

	/** Who eats what of another mod. Asked of the animal itself, not of its tag. */
	private static final Map<String, List<String>> EATS = Map.ofEntries(
			Map.entry("vailor_wilds:deer", List.of("vailor_harvest:corn", "vailor_harvest:cabbage")),
			Map.entry("vailor_wilds:boar", List.of("vailor_harvest:corn", "vailor_harvest:wickroot")),
			Map.entry("vailor_wilds:bear", List.of("vailor_harvest:corn")),
			Map.entry("vailor_wilds:duck", List.of("vailor_harvest:corn_kernels", "vailor_harvest:rice")),
			Map.entry("vailor_wilds:elephant", List.of("vailor_harvest:cabbage")),
			Map.entry("vailor_wilds:guinea_pig", List.of("vailor_harvest:cabbage_leaves")),
			Map.entry("vailor_wilds:hamster", List.of("vailor_harvest:corn_kernels")),
			Map.entry("vailor_wilds:raccoon", List.of("vailor_harvest:corn", "vailor_encore:crab_meat")),
			Map.entry("vailor_wilds:otter", List.of("vailor_encore:crab_meat")),
			Map.entry("vailor_wilds:thrumhorn", List.of("vailor_harvest:cabbage")),
			Map.entry("vailor_wilds:tortoise", List.of("vailor_harvest:tomato")),
			Map.entry("vailor_encore:ostrich", List.of("vailor_harvest:corn_kernels")),
			Map.entry("vailor_encore:penguin", List.of("vailor_wilds:catfish")),
			Map.entry("minecraft:cow", List.of("vailor_harvest:corn")),
			Map.entry("minecraft:pig", List.of("vailor_harvest:corn", "vailor_harvest:cabbage")),
			Map.entry("minecraft:sheep", List.of("vailor_harvest:cabbage")),
			Map.entry("minecraft:rabbit", List.of("vailor_harvest:cabbage_leaves")),
			Map.entry("minecraft:chicken", List.of("vailor_harvest:corn_kernels", "vailor_harvest:rice")));

	/** What counts as what in the dishes, larders and machines of the others. */
	private static final Map<String, List<String>> COUNTS_AS = Map.of(
			"c:foods/raw_fish", List.of("vailor_wilds:catfish", "vailor_wilds:piranha", "vailor_encore:crab_meat"),
			"c:foods/cooked_fish", List.of("vailor_wilds:cooked_catfish", "vailor_encore:cooked_crab_meat"),
			"c:foods/berry", List.of("vailor_wilds:prickly_pear_fruit"),
			"c:foods/fruit", List.of("vailor_wilds:prickly_pear_fruit"),
			"c:dusts/salt", List.of("vailor_harvest:salt"),
			"vailor_household:elf_courting_food", List.of("vailor_harvest:golden_cheese"),
			"vailor_household:not_a_meal", List.of("vailor_harvest:golden_cheese", "vailor_harvest:burnt_food"));

	/** Everybody who hunts or fights, and those they must leave alone unless provoked. */
	private static final List<String> HUNTERS = List.of("vailor_wilds:bear", "vailor_wilds:lion", "vailor_wilds:tiger", "vailor_wilds:hyena",
			"vailor_wilds:alligator", "vailor_wilds:anaconda", "vailor_wilds:eagle", "vailor_wilds:rattlesnake", "minecraft:wolf",
			"minecraft:fox", "minecraft:polar_bear");
	private static final List<String> SPARED = List.of("vailor_household:elf", "vailor_encore:glare", "vailor_encore:moobloom", "vailor_encore:meerkat",
			"minecraft:allay", "vailor_stonewake:hay_golem", "vailor_stonewake:mossy_golem", "vailor_stonewake:amethyst_golem");

	private static boolean isIn(String id) {
		return FabricLoader.getInstance().isModLoaded(Identifier.parse(id).getNamespace());
	}

	private static ItemStack stack(GameTestHelper helper, String id) {
		return new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> helper.assertionException("no item " + id)));
	}

	private static EntityType<?> type(GameTestHelper helper, String id) {
		return BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.parse(id)).orElseThrow(() -> helper.assertionException("no creature " + id));
	}

	@GameTest
	public void animalsEatWhatTheOtherModsGrowAndCatch(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		EATS.forEach((eater, foods) -> foods.stream().filter(food -> isIn(eater) && isIn(food)).forEach(food -> {
			Animal animal = (Animal) type(helper, eater).create(helper.getLevel(), EntitySpawnReason.COMMAND);
			if (!animal.isFood(stack(helper, food))) {
				wrong.add(eater + " does not eat " + food);
			}
		}));
		helper.assertTrue(wrong.isEmpty(), String.join(", ", wrong));
		helper.succeed();
	}

	/** The game takes away animals that are far from everybody, so none that can be fed, and so won over, may still be one of those once it belongs to somebody. */
	@GameTest
	public void whatIsTamedOrNamedNeverGoesAway(GameTestHelper helper) {
		var owner = helper.makeMockPlayer(GameType.SURVIVAL);
		List<String> wrong = new ArrayList<>();
		int tamed = 0;
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			Identifier id = EntityType.getKey(type);
			if (!id.getNamespace().startsWith("vailor_")) {
				continue;
			}
			if (type.create(helper.getLevel(), EntitySpawnReason.COMMAND) instanceof TamableAnimal pet && BuiltInRegistries.ITEM.stream().anyMatch(food -> pet.isFood(new ItemStack(food)))) {
				tamed++;
				pet.tame(owner);
				if (goesAway(pet)) {
					wrong.add(id + " tamed");
				}
			}
			if (type.create(helper.getLevel(), EntitySpawnReason.COMMAND) instanceof Mob mob) {
				ItemStack tag = new ItemStack(Items.NAME_TAG);
				tag.set(DataComponents.CUSTOM_NAME, Component.literal("Somebody"));
				tag.getItem().interactLivingEntity(tag, owner, mob, InteractionHand.MAIN_HAND);
				if (mob.hasCustomName() && goesAway(mob)) {
					wrong.add(id + " named");
				}
			}
		}
		helper.assertTrue(wrong.isEmpty(), "they go away: " + wrong);
		helper.assertTrue(tamed > 0 || !isIn("vailor_wilds:hound"), "no pet was looked at");
		helper.succeed();
	}

	private static boolean goesAway(Mob mob) {
		return !mob.isPersistenceRequired() && !mob.requiresCustomPersistence() && mob.removeWhenFarAway(1.0E8);
	}

	@GameTest
	public void thingsCountAsWhatTheyAreInTheOtherMods(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		COUNTS_AS.forEach((tag, things) -> {
			boolean asked = tag.startsWith("c:") || isIn(tag);
			TagKey<Item> key = TagKey.create(Registries.ITEM, Identifier.parse(tag));
			things.stream().filter(thing -> asked && isIn(thing) && !stack(helper, thing).is(key)).forEach(thing -> wrong.add(thing + " is not in " + tag));
		});
		helper.assertTrue(wrong.isEmpty(), String.join(", ", wrong));
		helper.succeed();
	}

	/** An ingredient that nothing fits is a recipe that lost its mod. */
	@GameTest
	public void noRecipeAsksForSomethingThatDoesNotExist(GameTestHelper helper) {
		List<String> wrong = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
				.filter(recipe -> !recipe.value().isSpecial() && recipe.value().placementInfo().ingredients().stream().anyMatch(i -> i.items().findAny().isEmpty()))
				.map(recipe -> recipe.id().identifier().toString()).toList();
		helper.assertTrue(wrong.isEmpty(), "nothing fits an ingredient of " + wrong);
		helper.succeed();
	}

	/** Where the game has few animals of its own, ours must not crowd them out. */
	@GameTest
	public void theGamesOwnAnimalsKeepTheirPlace(GameTestHelper helper) {
		for (var place : Map.of(Biomes.MEADOW, 0.5, Biomes.MANGROVE_SWAMP, 0.7, Biomes.FROZEN_OCEAN, 0.5, Biomes.DEEP_FROZEN_OCEAN, 0.5,
				Biomes.PLAINS, 0.5, Biomes.FOREST, 0.45, Biomes.SAVANNA, 0.35, Biomes.DESERT, 0.45).entrySet()) {
			double share = share(helper, place.getKey());
			helper.assertTrue(share >= place.getValue(), place.getKey().identifier() + ": only " + Math.round(share * 100) + "% are the game's own");
		}
		helper.succeed();
	}

	/** The swamp golem has dice of its own. On the list that all monsters share it would come instead of one of the others. */
	@GameTest
	public void theSwampGolemTakesNobodysPlace(GameTestHelper helper) {
		for (var land : List.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP)) {
			List<String> monsters = whoLivesIn(helper, land, MobCategory.MONSTER), animals = whoLivesIn(helper, land, MobCategory.CREATURE);
			helper.assertFalse(monsters.contains("vailor_stonewake:swamp_golem"), "a swamp golem takes another monster's place in " + land.identifier());
			for (String wanted : List.of("minecraft:slime", "minecraft:zombie", "vailor_dread:undermire")) {
				helper.assertTrue(!isIn(wanted) || monsters.contains(wanted), "no " + wanted + " in " + land.identifier());
			}
			for (String wanted : land == Biomes.SWAMP ? List.of("minecraft:frog") : List.of("minecraft:frog", "vailor_encore:crab")) {
				helper.assertTrue(!isIn(wanted) || animals.contains(wanted), "no " + wanted + " in " + land.identifier());
			}
		}
		helper.succeed();
	}

	private static List<String> whoLivesIn(GameTestHelper helper, ResourceKey<Biome> key, MobCategory category) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		return biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY).getMobsToSpawn(category).unwrap().stream()
				.map(entry -> EntityType.getKey(entry.value().type()).toString()).toList();
	}

	private static double share(GameTestHelper helper, ResourceKey<Biome> key) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		var creatures = biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY)
				.getMobsToSpawn(MobCategory.CREATURE).unwrap();
		double all = creatures.stream().mapToInt(entry -> entry.weight()).sum();
		return creatures.stream().filter(entry -> EntityType.getKey(entry.value().type()).getNamespace().equals("minecraft"))
				.mapToInt(entry -> entry.weight()).sum() / all;
	}

	/** One hunter after another stands among them, all of it by day and by its own choice. */
	@GameTest(structure = "vailor_pack_test:yard", environment = "vailor_pack_test:day", padding = 80, skyAccess = true, maxTicks = 11 * HUNT + 100)
	public void hungryHuntersLeaveElvesAndRareAnimalsAlone(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 23, 3, 23)) {
			boolean wall = pos.getX() % 23 == 0 || pos.getZ() % 23 == 0;
			helper.setBlock(pos, pos.getY() == 0 ? Blocks.GRASS_BLOCK : wall ? Blocks.GLASS : Blocks.AIR);
		}
		List<String> here = Stream.concat(HUNTERS.stream(), SPARED.stream()).filter(AnyPackGameTest::isIn).toList();
		List<Mob> spared = new ArrayList<>();
		for (String id : SPARED) {
			if (here.contains(id)) {
				spared.add(add(helper, id, new Vec3(6 + 4 * (spared.size() % 4), 1, 8 - 3 * (spared.size() / 4))));
			}
		}
		if (spared.isEmpty()) {
			helper.succeed();
			return;
		}
		List<String> hunters = HUNTERS.stream().filter(here::contains).toList();
		Mob[] now = new Mob[1];
		helper.onEachTick(() -> {
			// The end clears the yard, and this is asked once more afterwards.
			if (helper.getTick() > (long) hunters.size() * HUNT) {
				return;
			}
			LivingEntity target = now[0] == null ? null : now[0].getTarget();
			helper.assertFalse(target instanceof Mob mob && spared.contains(mob), now[0] + " is after " + target);
			spared.forEach(mob -> helper.assertTrue(mob.isAlive(), mob + " died beside " + now[0]));
		});
		for (int i = 0; i < hunters.size(); i++) {
			String id = hunters.get(i);
			helper.runAfterDelay(1 + (long) i * HUNT, () -> {
				if (now[0] != null) {
					now[0].discard();
				}
				now[0] = add(helper, id, new Vec3(12, 1, 13));
			});
		}
		helper.runAfterDelay(1 + (long) hunters.size() * HUNT, helper::succeed);
	}

	private static Mob add(GameTestHelper helper, String id, Vec3 at) {
		Mob mob = (Mob) type(helper, id).create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 spot = helper.absoluteVec(at);
		mob.snapTo(spot.x, spot.y, spot.z, 0, 0);
		// Nobody is near, and some of them go away then.
		mob.setPersistenceRequired();
		helper.assertTrue(helper.getLevel().addFreshEntity(mob), id + " did not come");
		return mob;
	}
}
