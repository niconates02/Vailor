package com.vailor.stonewake.gametest;

import static com.vailor.stonewake.gametest.Scene.APART;
import static com.vailor.stonewake.gametest.Scene.DAY;
import static com.vailor.stonewake.gametest.Scene.FIELD;
import static com.vailor.stonewake.gametest.Scene.NIGHT;
import static com.vailor.stonewake.gametest.Scene.check;
import static com.vailor.stonewake.gametest.Scene.fill;
import static com.vailor.stonewake.gametest.Scene.finish;
import static com.vailor.stonewake.gametest.Scene.meadow;
import static com.vailor.stonewake.gametest.Scene.spawn;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.swamp.SwampGolem;
import com.vailor.stonewake.infrastructure.swamp.SwampSpawning;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The one that nobody built. */
public final class SwampTest {
	private static final String NIGHT_ALONE = "vailor_stonewake_test:night_alone";
	private static final EntityType<SwampGolem> SWAMP = StonewakeContent.SWAMP_GOLEM;

	private static void go(GameTestHelper helper, TestPlayer player, double x, double z) {
		player.snapTo(helper.absoluteVec(new Vec3(x, 1, z)));
	}

	/** As the land makes them. Those that tests spawn are never taken away. */
	private static SwampGolem passing(GameTestHelper helper, double x, double z) {
		SwampGolem golem = SWAMP.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		golem.snapTo(helper.absoluteVec(new Vec3(x, 1, z)));
		helper.getLevel().addFreshEntity(golem);
		return golem;
	}

	private static String sky(GameTestHelper helper) {
		return ", dark " + helper.getLevel().isDarkOutside() + ", rain " + helper.getLevel().isRaining() + ", clock " + helper.getLevel().getOverworldClockTime();
	}

	private static boolean stands(SwampGolem golem) {
		return !golem.isLurking() && !golem.isRising();
	}

	/** Out of the mud at once, by a prick that does it no harm. */
	private static SwampGolem awake(GameTestHelper helper, double x, double z) {
		SwampGolem golem = spawn(helper, SWAMP, x, 1, z);
		golem.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 0.01F);
		return golem;
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 500)
	public void itLiesInWaitAndGetsUpSlowly(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 25.5, 1, 12.5);
		SwampGolem golem = spawn(helper, SWAMP, 10.5, 1, 12.5);
		Vec3 at = golem.position();
		Vec3[] lies = {at};
		int[] rises = {0};
		helper.onEachTick(() -> {
			rises[0] += golem.isRising() ? 1 : 0;
			player.setHealth(20);
			if (stands(golem)) {
				lies[0] = golem.position();
			}
			check(helper, golem.position().distanceTo(lies[0]) < 0.1, "it moves while it is a mound");
		});
		helper.startSequence()
				.thenIdle(80)
				.thenExecute(() -> {
					check(helper, golem.isLurking() && golem.getBbHeight() < 1.1, "it does not lie in wait");
					go(helper, player, 16.5, 12.5);
				})
				.thenWaitUntil(() -> check(helper, golem.isRising(), "it does not see who comes"))
				.thenWaitUntil(() -> check(helper, stands(golem), "it does not get up"))
				.thenExecute(() -> {
					check(helper, rises[0] >= 38 && rises[0] <= 42, "it took " + rises[0] + " ticks");
					check(helper, golem.getBbHeight() > 2.6, "it is still low");
					check(helper, stands(Scene.saveAndLoad(helper, golem)), "it forgets that it is up");
					go(helper, player, 24.5, 12.5);
				})
				.thenIdle(60)
				.thenExecute(() -> {
					double went = golem.position().distanceTo(at);
					check(helper, went > 2 && went < 9, "in 60 ticks it went " + went + " blocks, a person goes 13");
					player.leave();
				})
				.thenWaitUntil(() -> check(helper, golem.isLurking(), "with nobody left it does not lie down again"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 200)
	public void underALowRoofItCannotGetUp(GameTestHelper helper) {
		meadow(helper);
		fill(helper, 8, 3, 10, 13, 3, 15, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 12.5);
		SwampGolem golem = awake(helper, 10.5, 12.5);
		float before = golem.getHealth();
		helper.startSequence()
				.thenIdle(80)
				.thenExecute(() -> {
					check(helper, golem.isLurking() && golem.getHealth() == before, "it got up into the roof");
					fill(helper, 8, 3, 10, 13, 3, 15, Blocks.AIR);
				})
				.thenWaitUntil(() -> check(helper, stands(golem) && golem.getHealth() == before, "the roof is gone, and it still lies there"))
				.thenExecute(() -> finish(helper, player));
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 500)
	public void itsBlowHurtsAndSlowsWhoeverStandsStill(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 13, 1, 12.5);
		LivingEntity cow = spawn(helper, EntityTypes.COW, 12.5, 1, 11.8);
		((Mob) cow).setNoAi(true);
		SwampGolem golem = awake(helper, 10.5, 12.5);
		helper.onEachTick(() -> check(helper, player.getHealth() == player.getMaxHealth() || golem.swingTicks() <= 10, "it hits before its arm is down"));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, player.getHealth() < player.getMaxHealth(), "it does not hit"))
				.thenExecute(() -> {
					int muddy = player.hasEffect(MobEffects.SLOWNESS) ? player.getEffect(MobEffects.SLOWNESS).getDuration() : 0;
					check(helper, muddy > 20 && muddy <= 60, "mud on its feet for " + muddy);
					check(helper, cow.getHealth() == cow.getMaxHealth(), "it hit a cow");
					finish(helper, player);
				});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 500)
	public void whoStepsAsideIsNotHit(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 13, 1, 12.5);
		SwampGolem golem = awake(helper, 10.5, 12.5);
		int[] blows = {0};
		helper.onEachTick(() -> {
			check(helper, player.getHealth() == player.getMaxHealth(), "hit all the same, blow " + blows[0]);
			// Two blocks to the side in half a second, as fast as one walks.
			if (golem.swingTicks() == 15) {
				blows[0]++;
				Vec3 off = player.position().subtract(golem.position());
				player.snapTo(player.position().add(new Vec3(-off.z, 0, off.x).normalize().scale(2)));
			}
			if (blows[0] == 4 && golem.swingTicks() == 0) {
				finish(helper, player);
			}
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 600)
	public void itGoesForVillagersAndGolemsOfAllKinds(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		List<EntityType<? extends Mob>> prey = List.of(EntityTypes.VILLAGER, StonewakeContent.HAY_GOLEM, StonewakeContent.CLAY_GOLEM, StonewakeContent.AMETHYST_GOLEM, StonewakeContent.MOSSY_GOLEM, EntityTypes.IRON_GOLEM);
		List<Mob> victims = prey.stream().<Mob>map(type -> {
			int i = prey.indexOf(type), x = 10 * (i % 3), z = 12 * (i / 3);
			fill(helper, x, 1, z, x + 7, 4, z + 7, Blocks.STONE);
			fill(helper, x + 1, 1, z + 1, x + 6, 4, z + 6, Blocks.AIR);
			spawn(helper, SWAMP, x + 2.5, 1, z + 2.5);
			Mob one = spawn(helper, type, x + 5.5, 1, z + 5.5);
			if (one instanceof Golem golem) {
				golem.setOrder(Order.REST);
			} else {
				// An iron golem would be done with it first.
				one.setNoAi(true);
			}
			return one;
		}).toList();
		helper.startSequence().thenWaitUntil(() -> victims.forEach(one -> check(helper, one.getHealth() < one.getMaxHealth(), "it leaves alone " + one))).thenSucceed();
	}

	@GameTest(structure = FIELD, environment = NIGHT, maxTicks = 100)
	public void axeAndFireHurtItMoreOnLand(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 1.5, 1, 1.5);
		fill(helper, 16, 0, 0, 31, 0, 23, Blocks.STONE);
		fill(helper, 16, 1, 0, 31, 1, 23, Blocks.WATER);
		var sources = helper.getLevel().damageSources();
		SwampGolem[] golems = new SwampGolem[6];
		for (int i = 0; i < 6; i++) {
			golems[i] = spawn(helper, SWAMP, (i < 3 ? 5.5 : 25.5), 1, 4.5 + 6 * (i % 3));
		}
		helper.runAfterDelay(3, () -> {
			for (int i = 0; i < 6; i++) {
				Scene.hold(player, new ItemStack(i % 3 == 1 ? Items.IRON_AXE : Items.IRON_SWORD));
				golems[i].hurtServer(helper.getLevel(), i % 3 == 2 ? sources.onFire() : sources.playerAttack(player), 10);
				float lost = golems[i].getMaxHealth() - golems[i].getHealth();
				check(helper, lost == (i == 1 || i == 2 ? 15 : 10), i + " lost " + lost);
			}
			finish(helper, player);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void byDayItSinksAwayUnlessSomebodyIsNear(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		SwampGolem unseen = passing(helper, 30.5, 22.5), seen = passing(helper, 12.5, 6.5), named = spawn(helper, SWAMP, 28.5, 1, 22.5);
		named.setCustomName(Component.literal("Bog"));
		check(helper, unseen.distanceTo(player) > 33, "too near for this test");
		// Before the game's own dice may take it, which they do after some 200 ticks of daylight.
		helper.runAfterDelay(180, () -> {
			check(helper, unseen.isRemoved(), "it lies there in broad daylight" + sky(helper));
			check(helper, seen.isAlive() && named.isAlive(), "it goes before somebody's eyes, or though it has a name");
			finish(helper, player);
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 300)
	public void byNightItStays(GameTestHelper helper) {
		meadow(helper);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		SwampGolem unseen = passing(helper, 30.5, 22.5);
		helper.runAfterDelay(250, () -> {
			check(helper, unseen.isAlive(), "it is gone in the middle of the night");
			finish(helper, player);
		});
	}

	@GameTest(structure = FIELD, environment = NIGHT, maxTicks = 100)
	public void itDropsWhatItIsMadeOf(GameTestHelper helper) {
		meadow(helper);
		for (int i = 0; i < 40; i++) {
			spawn(helper, SWAMP, 15.5, 1, 12.5).hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000);
		}
		helper.runAfterDelay(5, () -> {
			for (Item item : List.of(Items.MUD, Items.MOSS_BLOCK, Items.VINE, Items.CLAY_BALL)) {
				check(helper, Scene.lying(helper, item) > 0, "no " + item);
			}
			check(helper, Scene.lying(helper, Items.MUD) >= 40 && Scene.lying(helper, Items.CLAY_BALL) < 30, "too much or too little");
			Set<Item> known = Set.of(Items.MUD, Items.MOSS_BLOCK, Items.VINE, Items.CLAY_BALL);
			for (ItemEntity item : helper.getEntities(EntityTypes.ITEM)) {
				check(helper, known.contains(item.getItem().getItem()), "it dropped " + item.getItem());
			}
			helper.succeed();
		});
	}

	// ---- Where it appears

	/** In how many of ten thousand chances it comes up. */
	private static int chances(GameTestHelper helper, int x, int y, int z) {
		BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
		int found = 0;
		for (int i = 0; i < 10_000; i++) {
			found += SpawnPlacements.isSpawnPositionOk(SWAMP, helper.getLevel(), pos) && SpawnPlacements.checkSpawnRules(SWAMP, helper.getLevel(), EntitySpawnReason.NATURAL, pos, helper.getLevel().getRandom()) ? 1 : 0;
		}
		return found;
	}

	private static void swamp(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.STONE);
		fill(helper, 0, 1, 0, 31, 3, 23, Blocks.MUD);
		fill(helper, 6, 3, 2, 8, 3, 4, Blocks.WATER);
		fill(helper, 12, 2, 2, 14, 3, 4, Blocks.WATER);
		fill(helper, 18, 1, 2, 20, 3, 4, Blocks.WATER);
		fill(helper, 24, 3, 2, 26, 3, 4, Blocks.GRASS_BLOCK);
		fill(helper, 24, 7, 10, 26, 7, 12, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 4, 12), Blocks.TORCH);
	}

	/** Light is reckoned beside the server's ticks. It can be late, and in a place that is still being loaded it can be lost, so a dark torch is set anew. */
	private static void torchShines(GameTestHelper helper) {
		BlockPos torch = new BlockPos(3, 4, 12);
		boolean shines = helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(new BlockPos(5, 4, 12))) > 0;
		if (!shines && helper.getTick() % 40 == 0) {
			helper.setBlock(torch, Blocks.AIR);
			helper.setBlock(torch, Blocks.TORCH);
		}
		check(helper, shines, "no light, and there is " + helper.getBlockState(torch));
	}

	@GameTest(structure = FIELD, environment = NIGHT_ALONE, skyAccess = true, maxTicks = 1500)
	public void byNightItComesUpInMudAndShallowsOnly(GameTestHelper helper) {
		swamp(helper);
		helper.startSequence().thenIdle(60).thenWaitUntil(() -> torchShines(helper)).thenExecute(() -> {
			check(helper, chances(helper, 25, 4, 18) > 20, "not on mud" + sky(helper) + ", others near " + helper.getLevel().getEntitiesOfClass(SwampGolem.class, new net.minecraft.world.phys.AABB(helper.absolutePos(new BlockPos(25, 4, 18))).inflate(80)).size());
			check(helper, chances(helper, 7, 3, 3) > 20, "not in water a block deep");
			check(helper, chances(helper, 13, 2, 3) > 20, "not in water two blocks deep");
			check(helper, chances(helper, 19, 1, 3) == 0, "in deep water");
			check(helper, chances(helper, 13, 3, 3) == 0, "in the middle of the water");
			check(helper, chances(helper, 25, 4, 3) == 0, "on grass");
			check(helper, chances(helper, 25, 4, 11) == 0, "under a roof");
			check(helper, chances(helper, 5, 4, 12) == 0, "beside a torch");
			spawn(helper, SWAMP, 2.5, 4, 20.5);
			check(helper, chances(helper, 25, 4, 18) == 0, "a second one");
			check(helper, !SWAMP.isAllowedInPeaceful() && spawn(helper, SWAMP, 5.5, 4, 20.5) instanceof Enemy, "it is no monster");
			helper.succeed();
		});
	}

	/** The rain of an earlier test takes a while to end. */
	@GameTest(structure = FIELD, environment = DAY, skyAccess = true, maxTicks = 200)
	public void byDayItDoesNotComeUp(GameTestHelper helper) {
		swamp(helper);
		helper.runAfterDelay(130, () -> {
			check(helper, chances(helper, 25, 4, 18) + chances(helper, 7, 3, 3) == 0, "by day" + sky(helper));
			helper.succeed();
		});
	}

	@GameTest(structure = FIELD, environment = MossyTest.RAIN, skyAccess = true, maxTicks = 1500)
	public void inRainItComesUpAtAnyHour(GameTestHelper helper) {
		swamp(helper);
		helper.startSequence().thenIdle(40).thenWaitUntil(() -> torchShines(helper)).thenExecute(() -> {
			check(helper, chances(helper, 25, 4, 18) > 20 && chances(helper, 7, 3, 3) > 20, "not in the rain");
			check(helper, chances(helper, 5, 4, 12) == 0, "beside a torch");
			helper.succeed();
		});
	}

	/** In a corner there is just room enough for it to be far off. */
	@GameTest(structure = FIELD, padding = APART, environment = "vailor_stonewake_test:monster_night", skyAccess = true, maxTicks = 300)
	public void itComesUpAroundPeopleInSwampsWhereMonstersMay(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		// The other monsters of the night find no ground.
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.MUD);
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		helper.startSequence()
				.thenIdle(60)
				.thenExecute(() -> {
					check(helper, comesUp(level, player) == null, "in a desert");
					biome(helper, Biomes.MANGROVE_SWAMP);
					level.getServer().setDifficulty(Difficulty.PEACEFUL, true);
					SwampGolem inPeace = comesUp(level, player);
					level.getServer().setDifficulty(Difficulty.NORMAL, true);
					check(helper, inPeace == null, "in peaceful");
					level.getGameRules().set(GameRules.SPAWN_MONSTERS, false, level.getServer());
					SwampGolem forbidden = comesUp(level, player);
					level.getGameRules().set(GameRules.SPAWN_MONSTERS, true, level.getServer());
					check(helper, forbidden == null, "though the game rule forbids monsters");
					SwampGolem golem = comesUp(level, player);
					check(helper, golem != null && golem.distanceTo(player) >= 23 && golem.isLurking(), "it does not come up: " + golem);
					check(helper, comesUp(level, player) == null, "a second one");
					golem.discard();
					biome(helper, Biomes.DESERT);
					finish(helper, player);
				});
	}

	private static void biome(GameTestHelper helper, ResourceKey<Biome> biome) {
		FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(31, 7, 23)), helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome));
	}

	/** The one that came in many tries, if any did. */
	private static @Nullable SwampGolem comesUp(ServerLevel level, TestPlayer player) {
		for (int i = 0; i < 400; i++) {
			if (SwampSpawning.comeUpNear(level, player)) {
				return level.getEntitiesOfClass(SwampGolem.class, player.getBoundingBox().inflate(48)).getFirst();
			}
		}
		return null;
	}
}
