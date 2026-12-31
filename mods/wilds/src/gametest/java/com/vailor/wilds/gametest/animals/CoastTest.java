package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.APART;
import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fed;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.saveAndLoad;
import static com.vailor.wilds.gametest.animals.Animals.sea;
import static com.vailor.wilds.gametest.animals.Animals.spawn;
import static com.vailor.wilds.gametest.animals.Animals.spawnsIn;

import com.vailor.wilds.domain.animal.Appetite;
import com.vailor.wilds.infrastructure.coast.CoastAnimals;
import com.vailor.wilds.infrastructure.coast.CoastFood;
import com.vailor.wilds.infrastructure.coast.Pelican;
import com.vailor.wilds.infrastructure.coast.SeaOtter;
import com.vailor.wilds.infrastructure.coast.Seagull;
import com.vailor.wilds.infrastructure.coast.Tuna;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.ocean.OceanAnimals;
import com.vailor.wilds.reef.infrastructure.ReefContent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.fish.Cod;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Sea otters, seagulls, pelicans and tuna. */
public final class CoastTest {
	private static final Set<GlobalPos> GUARDED = new HashSet<>();

	static {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) ->
				!GUARDED.contains(GlobalPos.of(level.dimension(), pos.immutable())));
	}

	/** Lets the birds live on where they fly past the walls. Else they would hang there in the air for good. */
	private static void wakeAround(GameTestHelper helper) {
		ChunkPos middle = ChunkPos.containing(helper.absolutePos(new BlockPos(16, 0, 12)));
		for (int x = -4; x <= 4; x++) {
			for (int z = -4; z <= 4; z++) {
				helper.getLevel().setChunkForced(middle.x() + x, middle.z() + z, true);
			}
		}
	}

	private static void beach(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
	}

	/** Sand at height 4 to x 11, then water four deep. */
	private static void bay(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.SAND);
		fill(helper, 12, 1, 0, 31, 4, 23, Blocks.WATER);
		fill(helper, 11, 4, 0, 11, 4, 23, Blocks.SANDSTONE);
		fill(helper, 0, 4, 0, 10, 4, 23, Blocks.SAND);
	}

	private static void kelp(GameTestHelper helper, int x, int z) {
		fill(helper, x, 1, z, x, 4, z, Blocks.KELP_PLANT);
		helper.setBlock(new BlockPos(x, 5, z), Blocks.KELP);
	}

	private static ItemEntity lay(GameTestHelper helper, ItemStack stack, double x, double y, double z) {
		Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
		ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0, 0, 0);
		helper.getLevel().addFreshEntity(item);
		return item;
	}

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static int carried(List<Seagull> gulls, Item item) {
		return gulls.stream().filter(gull -> gull.isAlive() && gull.carried().is(item)).mapToInt(gull -> gull.carried().getCount()).sum();
	}

	// ---- Sea otter ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 9000)
	public void anOtterFetchesAShellKnocksItOpenAndEats(GameTestHelper helper) {
		sea(helper);
		SeaOtter otter = spawn(helper, CoastAnimals.SEA_OTTER, 15.5, 5.5, 11.5);
		otter.setHealth(8);
		double bed = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, otter.hasShell(), "no shell"))
				.thenExecute(() -> check(helper, otter.getY() < bed + 1.5, "found a shell in mid-water"))
				.thenWaitUntil(() -> check(helper, otter.isFloating(), "does not lie down to eat"))
				.thenExecute(() -> check(helper, otter.hasShell() && otter.getY() > bed + 4.5, "eats under water"))
				.thenWaitUntil(() -> check(helper, !otter.hasShell(), "never eats"))
				.thenExecute(() -> {
					check(helper, otter.isFloating() && otter.getHealth() > 8, "the meal did it no good");
					for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 31, 0, 23)) {
						check(helper, helper.getBlockState(pos).is(Blocks.SAND), "dug up the bottom");
					}
					check(helper, helper.getEntities(EntityTypes.ITEM).isEmpty(), "left something behind");
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 2400)
	public void ottersSleepAfloatCloseTogetherInTheKelp(GameTestHelper helper) {
		sea(helper);
		for (int x = 20; x < 24; x++) {
			for (int z = 8; z < 16; z++) {
				kelp(helper, x, z);
			}
		}
		List<SeaOtter> raft = List.of(spawn(helper, CoastAnimals.SEA_OTTER, 11.5, 4, 8.5), spawn(helper, CoastAnimals.SEA_OTTER, 14.5, 4, 12.5),
				spawn(helper, CoastAnimals.SEA_OTTER, 12.5, 4, 15.5));
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, raft.stream().allMatch(otter -> otter.isResting() && otter.isFloating()), "not all asleep"))
				.thenIdle(400)
				.thenExecute(() -> {
					for (SeaOtter otter : raft) {
						check(helper, otter.isResting() && otter.isFloating(), "woke up");
						check(helper, raft.stream().anyMatch(other -> other != otter && other.distanceTo(otter) < 2.5), "sleeps alone: " + raft.stream().map(one -> helper.relativeVec(one.position())).toList());
					}
					Vec3 first = helper.relativeVec(raft.getFirst().position());
					check(helper, first.x > 15 && first.x < 28, "far from the kelp: " + first);
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 6000)
	public void aPupFloatsBesideItsMother(GameTestHelper helper) {
		sea(helper);
		SeaOtter mother = spawn(helper, CoastAnimals.SEA_OTTER, 15.5, 5, 11.5);
		SeaOtter pup = spawn(helper, CoastAnimals.SEA_OTTER, 18.5, 5, 11.5);
		pup.setBaby(true);
		helper.succeedWhen(() -> check(helper, mother.isFloating() && pup.isFloating() && pup.distanceTo(mother) < 2.2, "not side by side"));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void aFedOtterLeavesAtMostOneShellADay(GameTestHelper helper) {
		sea(helper);
		SeaOtter otter = spawn(helper, CoastAnimals.SEA_OTTER, 15.5, 5, 11.5);
		TestPlayer player = TestPlayer.join(helper, 15.5, 6, 12.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COD, 64));
		feed(otter, player, 50);
		Item shell = ReefContent.SCALLOP_SHELL.asItem();
		check(helper, lying(helper, shell) == 1, lying(helper, shell) + " shells for fifty fish");
		check(helper, player.getMainHandItem().getCount() == 14, "fish not eaten");
		SeaOtter loaded = saveAndLoad(helper, otter);
		otter.discard();
		helper.getLevel().addFreshEntity(loaded);
		feed(loaded, player, 14);
		check(helper, lying(helper, shell) == 1, "forgot its gift when saved");
		player.leave();
		helper.succeed();
	}

	private static void feed(SeaOtter otter, TestPlayer player, int times) {
		for (int i = 0; i < times; i++) {
			otter.resetLove();
			otter.mobInteract(player, InteractionHand.MAIN_HAND);
		}
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 1200)
	public void allThreeBreedWithRawFish(GameTestHelper helper) {
		bay(helper);
		TestPlayer player = TestPlayer.join(helper, 2.5, 5, 2.5);
		List<WildAnimal> parents = new ArrayList<>();
		for (int i = 0; i < 2; i++) {
			parents.add(spawn(helper, CoastAnimals.SEA_OTTER, 20.5 + 2 * i, 3.5, 11.5));
			parents.add(fed(spawn(helper, CoastAnimals.PELICAN, 4.5 + 2 * i, 5, 9.5)));
			parents.add(spawn(helper, CoastAnimals.SEAGULL, 4.5 + 2 * i, 5, 15.5));
		}
		for (WildAnimal parent : parents) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CoastFood.RAW_TUNA));
			parent.mobInteract(player, InteractionHand.MAIN_HAND);
			check(helper, parent.isInLove(), "refuses fish: " + parent);
		}
		player.leave();
		helper.succeedWhen(() -> {
			for (EntityType<? extends WildAnimal> type : List.of(CoastAnimals.SEA_OTTER, CoastAnimals.PELICAN, CoastAnimals.SEAGULL)) {
				check(helper, helper.getEntities(type).stream().anyMatch(WildAnimal::isBaby), "no young: " + type);
			}
		});
	}

	// ---- Seagull ----

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 4000)
	public void aGullStealsOnePieceAndDropsItWhenStruck(GameTestHelper helper) {
		beach(helper);
		TestPlayer player = TestPlayer.join(helper, 22.5, 1, 11.5);
		ItemEntity bread = lay(helper, new ItemStack(Items.BREAD, 5), 14.5, 1, 11.5);
		List<Seagull> gulls = List.of(spawn(helper, CoastAnimals.SEAGULL, 8.5, 1, 9.5), spawn(helper, CoastAnimals.SEAGULL, 7.5, 1, 12.5));
		helper.startSequence()
				.thenWaitUntil(() -> {
					int all = lying(helper, Items.BREAD) + carried(gulls, Items.BREAD);
					check(helper, all == 5, all + " pieces of five");
					check(helper, gulls.stream().anyMatch(Seagull::isCarrying), "steals nothing");
				})
				.thenExecuteFor(100, () -> check(helper, bread.getItem().getCount() == 4 && carried(gulls, Items.BREAD) == 1, "took more than one"))
				.thenExecute(() -> {
					Seagull thief = gulls.stream().filter(Seagull::isCarrying).findFirst().orElseThrow();
					thief.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
					check(helper, !thief.isCarrying() && lying(helper, Items.BREAD) == 5, "did not give it back");
					player.leave();
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 5000)
	public void aGullLeavesWhatIsNotLeftForIt(GameTestHelper helper) {
		beach(helper);
		TestPlayer player = TestPlayer.join(helper, 16.5, 1, 18.5);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF, 3));
		ItemStack named = new ItemStack(Items.BREAD);
		named.set(DataComponents.CUSTOM_NAME, Component.literal("Lunch"));
		lay(helper, named, 12.5, 1, 9.5);
		lay(helper, new ItemStack(Items.DIAMOND), 14.5, 1, 9.5);
		lay(helper, new ItemStack(Items.GOLDEN_APPLE), 16.5, 1, 9.5);
		helper.setBlock(new BlockPos(20, 0, 9), Blocks.HOPPER);
		helper.setBlock(new BlockPos(20, 1, 9), Blocks.OAK_SLAB);
		lay(helper, new ItemStack(Items.APPLE), 21.5, 1, 9.5);
		helper.setBlock(new BlockPos(9, 0, 14), Blocks.WATER);
		lay(helper, new ItemStack(Items.CARROT), 9.5, 0.5, 14.5);
		GUARDED.add(GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(new BlockPos(12, 1, 14))));
		lay(helper, new ItemStack(Items.BAKED_POTATO), 12.5, 1, 14.5);
		Seagull gull = spawn(helper, CoastAnimals.SEAGULL, 14.5, 1, 12.5);
		helper.startSequence()
				.thenExecuteFor(1200, () -> check(helper, !gull.isCarrying() && player.getMainHandItem().getCount() == 3, "stole " + gull.carried()))
				.thenExecute(() -> lay(helper, new ItemStack(Items.COOKED_COD), 16.5, 1, 13.5))
				.thenWaitUntil(() -> check(helper, gull.carried().is(Items.COOKED_COD), "does not take what it may"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 1500)
	public void aGullIgnoresFoodWithNobodyNear(GameTestHelper helper) {
		beach(helper);
		lay(helper, new ItemStack(Items.BREAD), 14.5, 1, 11.5);
		Seagull gull = spawn(helper, CoastAnimals.SEAGULL, 11.5, 1, 11.5);
		helper.startSequence()
				.thenExecuteFor(1000, () -> check(helper, !gull.isCarrying(), "robs an empty beach"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 2500)
	public void whatAGullHoldsIsSavedDroppedOnceAndEatenInTheEnd(GameTestHelper helper) {
		beach(helper);
		Seagull gull = spawn(helper, CoastAnimals.SEAGULL, 10.5, 1, 11.5);
		gull.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.PUMPKIN_PIE));
		check(helper, gull.requiresCustomPersistence() || !gull.removeWhenFarAway(1e6), "would vanish with its loot");
		Seagull loaded = saveAndLoad(helper, gull);
		gull.discard();
		check(helper, loaded.carried().is(Items.PUMPKIN_PIE) && loaded.carried().getCount() == 1, "lost it when saved");
		helper.getLevel().addFreshEntity(loaded);
		loaded.kill(helper.getLevel());
		check(helper, lying(helper, Items.PUMPKIN_PIE) == 1 && !loaded.isCarrying(), "dropped " + lying(helper, Items.PUMPKIN_PIE));
		Seagull other = spawn(helper, CoastAnimals.SEAGULL, 20.5, 1, 11.5);
		other.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.MELON_SLICE));
		helper.startSequence()
				.thenIdle(500)
				.thenExecute(() -> check(helper, other.isCarrying(), "eats at once"))
				.thenWaitUntil(() -> check(helper, !other.isCarrying(), "never eats"))
				.thenExecute(() -> check(helper, lying(helper, Items.MELON_SLICE) == 0 && lying(helper, Items.PUMPKIN_PIE) == 1, "left something"))
				.thenSucceed();
	}

	@GameTest(skyAccess = true, structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 700)
	public void gullsFlyFromRunnersNotFromWhoWalksSoftly(GameTestHelper helper) {
		wakeAround(helper);
		beach(helper);
		List<Seagull> gulls = List.of(spawn(helper, CoastAnimals.SEAGULL, 14.5, 1, 11.5), spawn(helper, CoastAnimals.SEAGULL, 16.5, 1, 12.5),
				spawn(helper, CoastAnimals.SEAGULL, 12.5, 1, 12.5), spawn(helper, CoastAnimals.SEAGULL, 17.5, 1, 11.5));
		TestPlayer player = TestPlayer.join(helper, 14.5, 1, 15.5);
		double ground = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		boolean[] cameTooNear = {false};
		helper.startSequence()
				.thenIdle(10)
				.thenExecuteFor(60, () -> {
					player.setKnownMovement(new Vec3(0, 0, -0.06));
					// One that wanders up to the player's feet is startled all the same, and the others go with it.
					cameTooNear[0] |= gulls.stream().anyMatch(gull -> gull.distanceTo(player) < 2);
					// Some may take a turn in the air of their own accord. Fright takes them all.
					check(helper, cameTooNear[0] || gulls.stream().anyMatch(gull -> gull.getY() < ground + 2.5), "flees from someone who creeps");
				})
				.thenExecute(() -> {
					for (Seagull gull : gulls) {
						Vec3 near = player.position().add(gulls.indexOf(gull) - 1.5, 0, -3.5);
						gull.snapTo(near.x, near.y, near.z);
						gull.setDeltaMovement(Vec3.ZERO);
					}
				})
				.thenWaitUntil(() -> {
					player.setKnownMovement(new Vec3(0, 0, -0.28));
					check(helper, gulls.stream().allMatch(gull -> gull.getY() > ground + 2.5 && gull.distanceTo(player) > 6), "not all took off");
				})
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(skyAccess = true, structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 4000)
	public void aGullTrailsABoatForAWhile(GameTestHelper helper) {
		wakeAround(helper);
		bay(helper);
		Seagull gull = spawn(helper, CoastAnimals.SEAGULL, 9.5, 5, 11.5);
		AbstractBoat boat = helper.spawn(EntityTypes.OAK_BOAT, new Vec3(20.5, 5, 11.5));
		TestPlayer player = TestPlayer.join(helper, 20.5, 5, 11.5);
		player.startRiding(boat);
		int[] behind = {0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					behind[0] = !gull.onGround() && gull.distanceTo(boat) < 9 && gull.getY() > boat.getY() + 2 ? behind[0] + 1 : 0;
					check(helper, behind[0] > 60, "does not stay with the boat");
				})
				.thenWaitUntil(() -> check(helper, gull.onGround(), "never has enough of it"))
				.thenExecute(player::leave)
				.thenSucceed();
	}

	@GameTest(skyAccess = true, structure = FIELD, padding = APART, environment = DAY, maxTicks = 8000)
	public void aGullCirclesOverTheShoreAndLandsAgain(GameTestHelper helper) {
		wakeAround(helper);
		beach(helper);
		fill(helper, 18, 0, 0, 31, 0, 23, Blocks.WATER);
		Seagull gull = spawn(helper, CoastAnimals.SEAGULL, 12.5, 1, 11.5);
		double sand = helper.absolutePos(new BlockPos(0, 1, 0)).getY();
		int[] aloft = {0, 0};
		helper.startSequence()
				.thenWaitUntil(() -> {
					aloft[0] = gull.getY() > sand + 4 ? aloft[0] + 1 : 0;
					check(helper, aloft[0] > 100, "does not circle");
					aloft[1] = gull.tickCount;
				})
				.thenWaitUntil(() -> check(helper, gull.onGround() && !gull.isInWater(), "does not come back since " + aloft[1] + ": " + helper.relativeVec(gull.position())))
				.thenSucceed();
	}

	// ---- Pelican ----

	@GameTest(skyAccess = true, structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 3000)
	public void aPelicanDivesForAFishAndSwallowsItAshore(GameTestHelper helper) {
		wakeAround(helper);
		bay(helper);
		List<Cod> shoal = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			shoal.add(helper.spawn(EntityTypes.COD, new Vec3(18.5 + i, 2.5, 9.5 + i % 3)));
		}
		Pelican pelican = spawn(helper, CoastAnimals.PELICAN, 6.5, 5, 11.5);
		pelican.setAppetite(new Appetite(0));
		boolean[] dived = {false};
		helper.onEachTick(() -> dived[0] |= pelican.isDiving());
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, pelican.isFull(), "catches nothing"))
				.thenExecute(() -> {
					check(helper, dived[0], "did not dive");
					check(helper, shoal.stream().filter(Cod::isAlive).count() == 5, "should take one fish");
					check(helper, !pelican.isHungry(), "still hungry");
				})
				.thenWaitUntil(() -> check(helper, pelican.isFull() && pelican.onGround() && !pelican.isInWater(), "does not bring it ashore: " + helper.relativeVec(pelican.position())))
				.thenWaitUntil(() -> check(helper, !pelican.isFull(), "never swallows"))
				.thenExecute(() -> {
					check(helper, !pelican.isDiving() && !pelican.isNoGravity(), "still thinks it falls");
					check(helper, lying(helper, Items.COD) == 0, "the fish was dropped as well as eaten");
				})
				.thenSucceed();
	}

	@GameTest(skyAccess = true, structure = FIELD, padding = APART, environment = DAY, maxTicks = 6000)
	public void aPelicanGlidesLowOverTheWater(GameTestHelper helper) {
		wakeAround(helper);
		bay(helper);
		Pelican pelican = fed(spawn(helper, CoastAnimals.PELICAN, 8.5, 5, 11.5));
		double surface = helper.absolutePos(new BlockPos(0, 5, 0)).getY();
		int[] low = {0};
		helper.succeedWhen(() -> {
			boolean skims = !pelican.onGround() && !pelican.isInWater() && pelican.getY() < surface + 3.5 && helper.relativeVec(pelican.position()).x > 12;
			low[0] = skims ? low[0] + 1 : 0;
			check(helper, low[0] > 50, "does not skim the water");
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = NIGHT, maxTicks = 800)
	public void bothBirdsSleepOnTheBeach(GameTestHelper helper) {
		bay(helper);
		Pelican pelican = fed(spawn(helper, CoastAnimals.PELICAN, 5.5, 5, 9.5));
		Seagull gull = spawn(helper, CoastAnimals.SEAGULL, 7.5, 5, 13.5);
		helper.succeedWhen(() -> check(helper, pelican.isResting() && gull.isResting() && pelican.onGround() && gull.onGround(), "still up"));
	}

	// ---- Tuna ----

	private static List<Tuna> shoal(GameTestHelper helper, int count) {
		List<Tuna> shoal = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			shoal.add(spawn(helper, CoastAnimals.TUNA, 10.5 + i, 3.5, 9.5 + i % 3 * 2));
			shoal.getLast().setVariant(Tuna.BLUEFIN);
		}
		return shoal;
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 700)
	public void tunaNeverStopAndStayTogether(GameTestHelper helper) {
		sea(helper);
		List<Tuna> shoal = shoal(helper, 6);
		double[] sums = new double[2];
		helper.startSequence()
				.thenIdle(60)
				.thenExecuteFor(400, () -> {
					Vec3 middle = shoal.stream().map(Tuna::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / shoal.size());
					sums[0] += shoal.stream().mapToDouble(tuna -> tuna.getDeltaMovement().length()).average().orElse(0);
					sums[1] += shoal.stream().mapToDouble(tuna -> tuna.position().distanceTo(middle)).average().orElse(0);
					check(helper, shoal.stream().allMatch(Tuna::isInWater), "leaves the water");
				})
				.thenExecute(() -> {
					check(helper, shoal.stream().filter(tuna -> tuna.removeWhenFarAway(1e4)).count() == 1, "only the first may decide to vanish");
					check(helper, sums[0] / 400 > 0.1, "too slow: " + sums[0] / 400);
					check(helper, sums[1] / 400 < 4.5, "spread out: " + sums[1] / 400);
				})
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 900)
	public void theWholeShoalFleesFromSharksAndSwimmers(GameTestHelper helper) {
		sea(helper);
		List<Tuna> shoal = shoal(helper, 5);
		TestPlayer player = TestPlayer.join(helper, 2.5, 7.2, 2.5);
		helper.startSequence()
				.thenIdle(40)
				.thenExecute(() -> {
					check(helper, shoal.stream().noneMatch(Tuna::isFleeing), "flees from nothing");
					Vec3 near = shoal.getFirst().position();
					player.teleportTo(near.x + 2, near.y, near.z);
				})
				.thenWaitUntil(() -> check(helper, shoal.stream().allMatch(Tuna::isFleeing), "not all flee from a swimmer"))
				.thenExecute(player::leave)
				.thenIdle(120)
				.thenExecute(() -> check(helper, shoal.stream().noneMatch(Tuna::isFleeing), "never calms down"))
				.thenExecute(() -> {
					Vec3 near = helper.relativeVec(shoal.getFirst().position());
					fed(spawn(helper, OceanAnimals.GREAT_WHITE_SHARK, Math.clamp(near.x + 3, 4, 28), 3, Math.clamp(near.z, 4, 20)));
				})
				.thenWaitUntil(() -> check(helper, shoal.stream().allMatch(Tuna::isFleeing), "not all flee from a shark"))
				.thenSucceed();
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 6500)
	public void aSharkCatchesATunaInTheEnd(GameTestHelper helper) {
		sea(helper);
		List<Tuna> shoal = shoal(helper, 6);
		WildAnimal shark = spawn(helper, OceanAnimals.GREAT_WHITE_SHARK, 24.5, 3, 11.5);
		shark.setAppetite(new Appetite(0));
		helper.succeedWhen(() -> check(helper, shoal.stream().anyMatch(tuna -> !tuna.isAlive()), "catches none"));
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 60)
	public void tunaCanBeEatenCookedAndFedToPets(GameTestHelper helper) {
		ItemStack raw = new ItemStack(CoastFood.RAW_TUNA);
		ItemStack cooked = new ItemStack(CoastFood.COOKED_TUNA);
		for (String tag : List.of("foods/raw_fish", "foods/cooked_fish")) {
			check(helper, (tag.contains("raw") ? raw : cooked).is(TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", tag))), "not in " + tag);
		}
		check(helper, raw.is(ItemTags.FISHES) && cooked.is(ItemTags.FISHES) && raw.is(ItemTags.CAT_FOOD) && raw.is(ItemTags.OCELOT_FOOD), "no fish to vanilla");
		int nutrition = cooked.get(DataComponents.FOOD).nutrition();
		check(helper, nutrition > new ItemStack(Items.COOKED_COD).get(DataComponents.FOOD).nutrition()
				&& nutrition < new ItemStack(Items.COOKED_BEEF).get(DataComponents.FOOD).nutrition(), "feeds too little or too much");
		for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
			check(helper, helper.getLevel().recipeAccess().getRecipeFor(type, new SingleRecipeInput(raw), helper.getLevel())
					.filter(recipe -> recipe.value().assemble(new SingleRecipeInput(raw)).is(CoastFood.COOKED_TUNA)).isPresent(), "cannot be cooked");
		}
		beach(helper);
		Tuna tuna = spawn(helper, CoastAnimals.TUNA, 10.5, 1, 11.5);
		tuna.kill(helper.getLevel());
		check(helper, lying(helper, CoastFood.RAW_TUNA) == 1, "drops no tuna");
		helper.succeed();
	}

	// ---- All of them ----

	@GameTest(structure = FIELD, padding = APART, environment = DAY)
	public void looksComeInTheRightSharesAndAreSaved(GameTestHelper helper) {
		int dark = 0;
		int brown = 0;
		int yellow = 0;
		for (int i = 0; i < 400; i++) {
			dark += look(helper, CoastAnimals.SEA_OTTER, null) == SeaOtter.DARK ? 1 : 0;
			brown += look(helper, CoastAnimals.PELICAN, null) == Pelican.BROWN ? 1 : 0;
			yellow += look(helper, CoastAnimals.TUNA, null) == Tuna.YELLOWFIN ? 1 : 0;
		}
		check(helper, dark > 60 && dark < 145, dark + " of 400 otters dark");
		check(helper, brown > 90 && brown < 180, brown + " of 400 pelicans brown");
		check(helper, yellow > 90 && yellow < 180, yellow + " of 400 tuna yellowfin");
		for (EntityType<? extends WildAnimal> type : List.of(CoastAnimals.PELICAN, CoastAnimals.TUNA)) {
			for (int i = 0; i < 20; i++) {
				SpawnGroupData group = null;
				Set<Integer> looks = new HashSet<>();
				for (int member = 0; member < 4; member++) {
					WildAnimal animal = type.create(helper.getLevel(), EntitySpawnReason.NATURAL);
					animal.setPos(helper.absoluteVec(new Vec3(5, 2, 5)));
					group = animal.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(animal.blockPosition()), EntitySpawnReason.NATURAL, group);
					looks.add(animal.variant());
				}
				check(helper, looks.size() == 1, "mixed group of " + type);
			}
			WildAnimal animal = spawn(helper, type, 5, 2, 5);
			animal.setVariant(1);
			check(helper, saveAndLoad(helper, animal).variant() == 1, "forgets its look");
		}
		helper.succeed();
	}

	private static int look(GameTestHelper helper, EntityType<? extends WildAnimal> type, SpawnGroupData group) {
		WildAnimal animal = type.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		animal.setPos(helper.absoluteVec(new Vec3(5, 2, 5)));
		animal.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(animal.blockPosition()), EntitySpawnReason.NATURAL, group);
		return animal.variant();
	}

	@GameTest(structure = FIELD, padding = APART)
	public void coastAnimalsLiveWhereTheyShould(GameTestHelper helper) {
		for (var biome : List.of(Biomes.OCEAN, Biomes.COLD_OCEAN)) {
			check(helper, spawnsIn(helper, CoastAnimals.SEA_OTTER, MobCategory.CREATURE, biome), "no sea otters in " + biome);
		}
		for (var biome : List.of(Biomes.WARM_OCEAN, Biomes.RIVER, Biomes.BEACH)) {
			check(helper, !spawnsIn(helper, CoastAnimals.SEA_OTTER, MobCategory.CREATURE, biome), "sea otters in " + biome);
		}
		for (var biome : List.of(Biomes.BEACH, Biomes.STONY_SHORE)) {
			check(helper, spawnsIn(helper, CoastAnimals.SEAGULL, MobCategory.CREATURE, biome), "no gulls in " + biome);
		}
		check(helper, !spawnsIn(helper, CoastAnimals.SEAGULL, MobCategory.CREATURE, Biomes.PLAINS), "gulls in the plains");
		for (var biome : List.of(Biomes.BEACH, Biomes.MANGROVE_SWAMP)) {
			check(helper, spawnsIn(helper, CoastAnimals.PELICAN, MobCategory.CREATURE, biome), "no pelicans in " + biome);
		}
		check(helper, !spawnsIn(helper, CoastAnimals.PELICAN, MobCategory.CREATURE, Biomes.SNOWY_BEACH), "pelicans in the snow");
		for (var biome : List.of(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN)) {
			check(helper, spawnsIn(helper, CoastAnimals.TUNA, MobCategory.WATER_AMBIENT, biome), "no tuna in " + biome);
		}
		check(helper, !spawnsIn(helper, CoastAnimals.TUNA, MobCategory.WATER_AMBIENT, Biomes.RIVER), "tuna in rivers");
		bay(helper);
		check(helper, fits(helper, CoastAnimals.SEA_OTTER, new BlockPos(20, 4, 11)), "otters refuse the water");
		check(helper, !fits(helper, CoastAnimals.SEA_OTTER, new BlockPos(5, 5, 11)), "otters on dry land");
		check(helper, fits(helper, CoastAnimals.SEAGULL, new BlockPos(5, 5, 11)), "gulls refuse the sand");
		check(helper, !fits(helper, CoastAnimals.SEAGULL, new BlockPos(20, 4, 11)), "gulls under water");
		check(helper, fits(helper, CoastAnimals.TUNA, new BlockPos(20, 2, 11)), "tuna refuse the water");
		helper.succeed();
	}

	private static boolean fits(GameTestHelper helper, EntityType<? extends WildAnimal> type, BlockPos at) {
		BlockPos pos = helper.absolutePos(at);
		return SpawnPlacements.isSpawnPositionOk(type, helper.getLevel(), pos)
				&& SpawnPlacements.checkSpawnRules(type, helper.getLevel(), EntitySpawnReason.SPAWNER, pos, helper.getLevel().getRandom());
	}
}
