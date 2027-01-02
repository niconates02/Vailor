package com.vailor.pack.gametest;

import com.vailor.core.CoreMod;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.Tarrier;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.harvest.application.SoilPlot;
import com.vailor.harvest.application.TendSoil;
import com.vailor.harvest.domain.CropYield;
import com.vailor.harvest.infrastructure.HarvestContent;
import com.vailor.harvest.infrastructure.SoilStorage;
import com.vailor.harvest.infrastructure.crop.CropContent;
import com.vailor.harvest.infrastructure.crop.FieldCropBlock;
import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.band.Bands;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.pack.gametest.RealWorld.Walker;
import com.vailor.pack.gametest.TogetherGameTest.Home;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.amethyst.AmethystGolem;
import com.vailor.stonewake.infrastructure.base.GuardGolem;
import com.vailor.stonewake.infrastructure.clay.ClayGolem;
import com.vailor.stonewake.infrastructure.hay.HayGolem;
import com.vailor.stonewake.infrastructure.mossy.MossyGolem;
import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import com.vailor.stonewake.infrastructure.swamp.SwampGolem;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Stonewake's golems among the crops, elves, pets, monsters and guarded ground of the other mods. */
public final class GolemsTogetherGameTest {
	private static final String YARD = TogetherGameTest.YARD;
	private static final String DAY = TogetherGameTest.DAY;
	private static final String NIGHT = TogetherGameTest.NIGHT;
	/** Hay golems and house elves are both at work then: later in the day the elves nap. */
	private static final String MORNING = "vailor_pack_test:morning";
	private static final int APART = TogetherGameTest.APART;
	private static final BlockPos CHEST = TogetherGameTest.CHEST;
	private static final BlockPos STORE = TogetherGameTest.STORE;

	/** Ground that belongs to one of our own mods' sanctuaries. */
	private static final Set<BlockPos> HALLOWED = new HashSet<>();

	static {
		CoreMod.sanctuaries().add(place -> !HALLOWED.isEmpty() && HALLOWED.contains(BlockPos.containing(place.x(), place.y(), place.z())));
	}

	// ---- Hay

	/** Pulled, picked, crowded and grown in water: a golem knows them all, sows them all again, and their soil tires as under a player. */
	@GameTest(structure = YARD, environment = MORNING, padding = APART, skyAccess = true, maxTicks = 3000)
	public void aHayGolemBringsInEveryCropOfHarvestAndSowsItAgain(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		helper.setBlock(STORE, Blocks.BARREL);
		Field field = new Field(helper);
		List<CropBlock> kinds = new ArrayList<>(CropContent.CROPS);
		kinds.remove(CropContent.RICE_CROP);
		kinds.add((CropBlock) HarvestContent.WICKROOT_CROP);
		for (int row = 0; row < kinds.size(); row++) {
			for (int x = 0; x < 3; x++) {
				field.sow(new BlockPos(9 + x, 1, 5 + 2 * row), kinds.get(row));
			}
		}
		for (BlockPos pos : BlockPos.betweenClosed(4, 1, 11, 6, 1, 15)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		for (int z = 12; z <= 14; z++) {
			field.sow(new BlockPos(5, 1, z), CropContent.RICE_CROP);
		}
		HayGolem golem = golem(helper, StonewakeContent.HAY_GOLEM, null, 14.5, 11.5);
		Container store = helper.getBlockEntity(STORE, BarrelBlockEntity.class);
		boolean[] over = {false};
		helper.onEachTick(() -> {
			if (!over[0]) {
				field.look();
				helper.assertValueEqual(field.all(List.of(store), golem, null), field.due, "what was cut and what there is of it");
			}
		});
		helper.succeedWhen(() -> {
			helper.assertValueEqual(field.cuts, 21, "plants brought in");
			helper.assertTrue(golem.bundle().isEmpty() && field.lying().isEmpty(), "not everything is in the barrel yet: " + golem.bundle().getItems());
			field.assertStanding();
			over[0] = true;
		});
	}

	/** Both want the same plants, over and over. Nothing may be cut twice, lost or doubled, and neither may give up. */
	@GameTest(structure = YARD, environment = MORNING, padding = APART, skyAccess = true, maxTicks = 4000)
	public void aHayGolemAndAnElfShareAField(GameTestHelper helper) {
		Home home = new Home(helper);
		Field field = new Field(helper);
		BlockPos from = new BlockPos(9, 0, 13), to = new BlockPos(14, 0, 17);
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			field.sow(pos.above().immutable(), CropContent.CABBAGE_CROP);
		}
		HayGolem golem = golem(helper, StonewakeContent.HAY_GOLEM, null, 7.5, 15.5);
		home.elf.told(from, to, STORE);
		List<Container> stores = List.of(home.store, helper.getBlockEntity(CHEST, BarrelBlockEntity.class));
		int[] rounds = {1};
		boolean[] seen = {false, false, false};
		helper.onEachTick(() -> {
			if (seen[2]) {
				return;
			}
			field.look();
			helper.assertValueEqual(field.all(stores, golem, home.elf.elf()), field.due, "what was cut and what there is of it, " + home.elf.about());
			seen[0] |= !golem.bundle().isEmpty();
			seen[1] |= !home.elf.elf().bag().isEmpty();
			if (field.ripe() == 0 && rounds[0] < 4) {
				rounds[0]++;
				field.ripen();
			}
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(rounds[0] == 4 && field.ripe() == 0, field.ripe() + " are ripe in round " + rounds[0] + ", the golem has " + golem.bundle().getItems() + ", " + home.elf.about());
			helper.assertTrue(golem.bundle().isEmpty() && home.elf.elf().bag().isEmpty(), "somebody still carries something");
			helper.assertTrue(seen[0] && seen[1], "worked: golem " + seen[0] + ", elf " + seen[1]);
			field.assertStanding();
			seen[2] = true;
			home.leave();
		});
	}

	/** A plant that another mod guards, one in a sanctuary of ours, and a barrel that is somebody's. The others show that it was at work. */
	@GameTest(structure = YARD, environment = MORNING, padding = APART, skyAccess = true, maxTicks = 1600)
	public void aHayGolemKeepsOffGuardedGround(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Field field = new Field(helper);
		for (int x = 9; x < 15; x++) {
			field.sow(new BlockPos(x, 1, 14), CropContent.CABBAGE_CROP);
		}
		helper.setBlock(CHEST, Blocks.BARREL);
		helper.setBlock(STORE, Blocks.BARREL);
		BlockPos others = new BlockPos(10, 1, 14), holy = new BlockPos(13, 1, 14);
		BlockPos claimed = helper.absolutePos(others), hallowed = helper.absolutePos(holy), chest = helper.absolutePos(CHEST);
		TogetherGameTest.CLAIMED.addAll(List.of(claimed, chest));
		HALLOWED.add(hallowed);
		HayGolem golem = golem(helper, StonewakeContent.HAY_GOLEM, null, 8.5, 11.5);
		Container store = helper.getBlockEntity(STORE, BarrelBlockEntity.class), closed = helper.getBlockEntity(CHEST, BarrelBlockEntity.class);
		boolean[] over = {false};
		helper.onEachTick(() -> {
			if (!over[0]) {
				field.look();
				helper.assertTrue(field.isRipe(others), "it cut what another mod guards");
				helper.assertTrue(field.isRipe(holy), "it cut in a sanctuary");
				helper.assertTrue(closed.isEmpty(), "it opened somebody's barrel");
			}
		});
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(field.cuts == 4 && golem.bundle().isEmpty() && store.countItem(CropContent.CABBAGE) > 0, field.cuts + " are in"))
				// It has nothing else to do now and could think of the others.
				.thenIdle(300).thenExecute(() -> {
					over[0] = true;
					TogetherGameTest.CLAIMED.removeAll(List.of(claimed, chest));
					HALLOWED.remove(hallowed);
				}).thenSucceed();
	}

	// ---- Clay

	/** A moobloom and a duck come home on its leads. Whoever belongs to somebody else, is no farm animal, or stands on guarded ground stays. */
	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 8000)
	public void aClayGolemFetchesMoobloomAndDuckAndNobodysPet(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		// An island no larger than the yard would count as a pen, and nobody is fetched out of a pen.
		for (BlockPos pos : BlockPos.betweenClosed(24, 0, 0, 36, 0, 23)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		Walker owner = walker(helper, 2.5, 12.5), other = walker(helper, 2.5, 20.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 3.5, 12.5);
		give(owner, golem, 4);
		Mob moobloom = animal(helper, EncoreContent.MOOBLOOM, 15.5, 9.5), duck = animal(helper, ForestAnimals.DUCK, 15.5, 14.5);
		Mob guarded = still(animal(helper, EncoreContent.MOOBLOOM, 17.5, 4.5));
		BlockPos ground = guarded.blockPosition();
		TogetherGameTest.CLAIMED.add(ground);
		List<Mob> stay = new ArrayList<>(List.of(guarded, still(elf(helper, 17.5, 1.5)), still(pet(helper, ForestAnimals.DUCK, other, 15.5, 19.5)), still(pet(helper, PetAnimals.SHEEPDOG, other, 13.5, 21.5)),
				still(pet(helper, AnimalContent.OSTRICH, other, 18.5, 18.5)), still(pet(helper, AnimalContent.OSTRICH, owner, 20.5, 15.5)), still(pet(helper, EncoreContent.GLARE, owner, 13.5, 3.5)),
				still(animal(helper, ForestAnimals.DEER, 20.5, 7.5))));
		// Nobody who stands still is on the way home: what cannot be pushed aside stops a golem for good.
		List<Mob> strays = List.of(moobloom, duck);
		Set<Mob> led = new HashSet<>(), home = new HashSet<>();
		helper.onEachTick(() -> {
			for (Mob stray : strays) {
				if (stray.getLeashHolder() == golem) {
					led.add(stray);
				} else if (led.contains(stray) && fromHome(stray, golem) < 9) {
					// It would walk off again, and the golem would fetch that one for ever.
					home.add(stray);
					stray.discard();
				}
			}
			stay.forEach(one -> helper.assertFalse(one.isLeashed(), "it took " + one + " on a lead"));
			helper.assertValueEqual(golem.leads() + golem.led().size() + lying(helper, Items.LEAD), 4, "leads");
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(home.size() == 2, "led " + led + ", brought home " + home + ", " + golem.leads() + " leads, it is " + golem.doing()))
				.thenIdle(300).thenExecute(() -> {
					TogetherGameTest.CLAIMED.remove(ground);
					stay.clear();
					leave(owner, other);
				}).thenSucceed();
	}

	/** The only creature of ours that hunts villagers. Everybody around who does no harm is safe from the golem. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1200)
	public void aClayGolemFightsTheIceologerAndNobodyElse(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker owner = walker(helper, 2.5, 2.5);
		ClayGolem golem = golem(helper, StonewakeContent.CLAY_GOLEM, owner, 9.5, 12.5);
		// It would rather hunt people, and a golem on guard here has nothing to do with that.
		owner.setGameMode(GameType.CREATIVE);
		animal(helper, EntityTypes.VILLAGER, 5.5, 12.5);
		List<Mob> around = List.of(still(elf(helper, 12.5, 9.5)), pet(helper, PetAnimals.SHEEPDOG, owner, 8.5, 9.5), animal(helper, AnimalContent.OSTRICH, 8.5, 16.5),
				animal(helper, EncoreContent.MOOBLOOM, 11.5, 17.5), animal(helper, AnimalContent.CRAB, 11.5, 15.5), animal(helper, EncoreContent.TUFF_GOLEM, 13.5, 14.5), animal(helper, EncoreContent.MEERKAT, 6.5, 8.5));
		Mob iceologer = animal(helper, EncoreContent.ICEOLOGER, 18.5, 12.5);
		helper.onEachTick(() -> {
			helper.assertTrue(golem.getTarget() == null || golem.getTarget() == iceologer, "it is after " + golem.getTarget());
			around.forEach(one -> helper.assertFalse(one.getLastHurtByMob() == golem, "it hit " + one));
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(iceologer.getLastHurtByMob() == golem && !iceologer.isAlive(), "the iceologer has " + iceologer.getHealth() + " health and is after " + iceologer.getTarget() + ", the golem after " + golem.getTarget());
			leave(owner);
		});
	}

	/** Dread's monsters never name whom they hunt the way the game's own do. A golem told to follow has to see it all the same. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1200)
	public void aClayGolemStandsUpToATarrierThatStrikesItsOwner(GameTestHelper helper) {
		standsUpToATarrier(helper, StonewakeContent.CLAY_GOLEM);
	}

	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1200)
	public void anObsidianGolemStandsUpToATarrierThatStrikesItsOwner(GameTestHelper helper) {
		standsUpToATarrier(helper, StonewakeContent.OBSIDIAN_GOLEM);
	}

	private static void standsUpToATarrier(GameTestHelper helper, EntityType<? extends GuardGolem> kind) {
		TogetherGameTest.floor(helper);
		Walker owner = walker(helper, 12.5, 12.5);
		GuardGolem golem = golem(helper, kind, owner, 10.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		Tarrier tarrier = helper.spawn(DreadContent.TARRIER, new Vec3(18.5, 1, 12.5));
		tarrier.setPersistenceRequired();
		int[] strikes = {0, 0};
		helper.onEachTick(() -> {
			PlayerDread.set(owner, new Dread(100));
			lookAwayFrom(owner, tarrier);
			if (owner.getLastHurtByMob() == tarrier && owner.getLastHurtByMobTimestamp() != strikes[1]) {
				strikes[0]++;
				strikes[1] = owner.getLastHurtByMobTimestamp();
			}
			// Who only stalks is not given away.
			helper.assertTrue(strikes[0] > 0 || golem.getTarget() == null, "it is after " + golem.getTarget() + " before the first blow");
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(strikes[0] > 0 && tarrier.getLastHurtByMob() == golem, "the owner was struck " + strikes[0] + " times, and the golem is after " + golem.getTarget());
			leave(owner);
		});
	}

	/** A golem that went for a cow which is no cow would tell its owner what it is. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 800)
	public void aClayGolemDoesNotGiveASemblantAway(GameTestHelper helper) {
		doesNotGiveASemblantAway(helper, StonewakeContent.CLAY_GOLEM);
	}

	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 800)
	public void anObsidianGolemDoesNotGiveASemblantAway(GameTestHelper helper) {
		doesNotGiveASemblantAway(helper, StonewakeContent.OBSIDIAN_GOLEM);
	}

	private static void doesNotGiveASemblantAway(GameTestHelper helper, EntityType<? extends GuardGolem> kind) {
		TogetherGameTest.floor(helper);
		Walker owner = walker(helper, 12.5, 12.5);
		GuardGolem golem = golem(helper, kind, owner, 10.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		Semblant semblant = animal(helper, DreadContent.SEMBLANT, 16.5, 12.5);
		boolean[] over = {false};
		helper.onEachTick(() -> {
			if (over[0]) {
				return;
			}
			PlayerDread.set(owner, new Dread(0));
			helper.assertTrue(semblant.isAlive() && semblant.isWorn(), "it showed itself, so nothing was tested");
			helper.assertTrue(golem.getTarget() == null && semblant.getLastHurtByMob() == null, "the golem is after " + golem.getTarget());
		});
		helper.runAfterDelay(600, () -> {
			over[0] = true;
			leave(owner);
			helper.succeed();
		});
	}

	/** Its owner's hand may slip. A friend it leaves alone all the same, a boar it does not. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1200)
	public void anObsidianGolemHitsWhatItsOwnerHitsButNoFriend(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker owner = walker(helper, 12.5, 12.5), other = walker(helper, 3.5, 3.5);
		ObsidianGolem golem = golem(helper, StonewakeContent.OBSIDIAN_GOLEM, owner, 10.5, 12.5);
		golem.setOrder(Order.FOLLOW);
		List<Mob> friends = List.of(still(elf(helper, 12.5, 9.5)), still(pet(helper, PetAnimals.SHEEPDOG, owner, 9.5, 9.5)), still(pet(helper, AnimalContent.OSTRICH, other, 15.5, 9.5)),
				still(animal(helper, EncoreContent.TUFF_GOLEM, 15.5, 14.5)), still(animal(helper, EntityTypes.VILLAGER, 9.5, 15.5)));
		List<Mob> bystanders = List.of(still(animal(helper, EncoreContent.MOOBLOOM, 12.5, 17.5)), still(animal(helper, EntityTypes.ENDERMAN, 16.5, 17.5)));
		Mob boar = still(animal(helper, ForestAnimals.BOAR, 17.5, 12.5));
		boolean[] over = {false};
		helper.onEachTick(() -> {
			if (!over[0]) {
				friends.forEach(one -> helper.assertTrue(golem.getTarget() != one && one.getLastHurtByMob() != golem, "it is after " + one));
				bystanders.forEach(one -> helper.assertTrue(golem.getTarget() != one && one.getLastHurtByMob() != golem, "it is after " + one));
			}
		});
		for (int i = 0; i < friends.size(); i++) {
			Mob friend = friends.get(i);
			helper.runAfterDelay(20 + 40 * i, () -> owner.setLastHurtMob(friend));
		}
		helper.startSequence().thenIdle(20 + 40 * friends.size())
				.thenExecute(() -> {
					helper.assertTrue(golem.getTarget() == null && boar.getLastHurtByMob() == null, "it is after " + golem.getTarget() + " of its own accord");
					owner.setLastHurtMob(boar);
				})
				.thenWaitUntil(() -> helper.assertTrue(boar.getLastHurtByMob() == golem, "it lets its owner fight alone, and is after " + golem.getTarget()))
				.thenExecute(() -> {
					over[0] = true;
					leave(owner, other);
				}).thenSucceed();
	}

	// ---- Mossy

	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 3000)
	public void aMossyGolemHealsPetsAndTheTuffGolem(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker owner = walker(helper, 2.5, 2.5), other = walker(helper, 21.5, 21.5);
		heals(helper, List.of(pet(helper, PetAnimals.SHEEPDOG, owner, 9.5, 9.5), pet(helper, EncoreContent.GLARE, other, 15.5, 9.5), pet(helper, AnimalContent.OSTRICH, other, 9.5, 15.5),
				animal(helper, EncoreContent.TUFF_GOLEM, 15.5, 15.5), animal(helper, EncoreContent.MOOBLOOM, 12.5, 16.5)), owner, other);
	}

	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1200)
	public void aMossyGolemHealsAWildElf(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		heals(helper, List.of(elf(helper, 15.5, 12.5)));
	}

	/** None of them can do anything but heal by the golem: nobody moves, and before the golem gets up nobody gets better. */
	private static void heals(GameTestHelper helper, List<Mob> patients, Walker... players) {
		MossyGolem golem = golem(helper, StonewakeContent.MOSSY_GOLEM, null, 12.5, 12.5);
		golem.setOrder(Order.REST);
		patients.forEach(one -> still(one).setHealth(one.getMaxHealth() - 4));
		helper.runAfterDelay(100, () -> {
			patients.forEach(one -> helper.assertValueEqual(one.getHealth(), one.getMaxHealth() - 4, "health of " + one + " without the golem"));
			golem.setOrder(Order.HOME);
		});
		helper.runAfterDelay(110, () -> helper.succeedWhen(() -> {
			patients.forEach(one -> helper.assertTrue(one.getHealth() > one.getMaxHealth() - 1.01F, one + " has only " + one.getHealth() + " of " + one.getMaxHealth()));
			leave(players);
		}));
	}

	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 600)
	public void aMossyGolemHealsNoMonsterOfOurs(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		MossyGolem golem = golem(helper, StonewakeContent.MOSSY_GOLEM, null, 12.5, 12.5);
		List<Mob> monsters = new ArrayList<>();
		List<EntityType<? extends Mob>> kinds = List.of(DreadContent.TARRIER, DreadContent.SNUFFWICK, DreadContent.SEMBLANT, EncoreContent.ICEOLOGER, StonewakeContent.SWAMP_GOLEM);
		for (int i = 0; i < kinds.size(); i++) {
			// Walls between them, so that not the fear of one keeps it from another.
			for (BlockPos pos : BlockPos.betweenClosed(4 * i + 4, 1, 5, 4 * i + 4, 3, 8)) {
				helper.setBlock(pos, Blocks.STONE);
			}
			Mob one = still(animal(helper, kinds.get(i), 4 * i + 2.5, 6.5));
			one.setHealth(one.getMaxHealth() / 2);
			monsters.add(one);
		}
		helper.onEachTick(() -> {
			helper.assertFalse(golem.isHealing(), "it heals somebody");
			monsters.forEach(one -> helper.assertTrue(one.getHealth() <= one.getMaxHealth() / 2, one + " got better"));
		});
		helper.runAfterDelay(500, helper::succeed);
	}

	// ---- Amethyst

	/** A real band, as it comes into the world. It goes on with its own day while the golem comes after it. */
	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1400)
	public void anAmethystGolemFollowsAWildBandThatDoesNotMind(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 23, 0, 23)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK);
		}
		List<Elf> band = band(helper, new BlockPos(16, 1, 16));
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 23, 4, 23)) {
			if (pos.getX() % 23 == 0 || pos.getZ() % 23 == 0) {
				helper.setBlock(pos, Blocks.GLASS);
			}
		}
		AmethystGolem golem = golem(helper, StonewakeContent.AMETHYST_GOLEM, null, 2.5, 2.5);
		boolean[] hummed = {false};
		helper.onEachTick(() -> {
			hummed[0] |= golem.isHumming();
			band.forEach(elf -> helper.assertFalse(elf.isGathering(), "an elf steps away from the golem at " + elf.distanceTo(golem)));
		});
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.elf() instanceof Elf elf && band.contains(elf) && golem.distanceTo(elf) < 11 && hummed[0], "it sees " + golem.elf() + ", hummed: " + hummed[0]))
				.thenIdle(600).thenExecute(() -> helper.assertTrue(golem.elf() instanceof Elf elf && band.contains(elf) && golem.distanceTo(elf) < 14 && band.stream().allMatch(Elf::isAlive), "it lost them: " + golem.elf()))
				.thenExecute(() -> band.forEach(Elf::discard)).thenSucceed();
	}

	/** One that is shut in behind stone on the other side of the yard: seen all the same, and looked at from a polite distance. */
	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1400)
	public void anAmethystGolemAtHomeStopsAFewStepsFromAnElf(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Elf elf = shutIn(helper, 20, 20);
		AmethystGolem golem = golem(helper, StonewakeContent.AMETHYST_GOLEM, null, 3.5, 3.5);
		helper.startSequence().thenWaitUntil(() -> helper.assertTrue(golem.elf() == elf && golem.distanceTo(elf) < 11, "it sees " + golem.elf() + " from " + golem.distanceTo(elf)))
				.thenExecuteFor(300, () -> helper.assertTrue(golem.elf() == elf && golem.distanceTo(elf) > 5.5 && golem.distanceTo(elf) < 12, "it stands " + golem.distanceTo(elf) + " from the elf"))
				.thenSucceed();
	}

	/** With its owner it stays, and says it once for each elf. */
	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1000)
	public void anAmethystGolemThatFollowsOnlyPointsAtAnElf(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker owner = walker(helper, 4.5, 4.5);
		AmethystGolem golem = golem(helper, StonewakeContent.AMETHYST_GOLEM, owner, 6.5, 4.5);
		golem.setOrder(Order.FOLLOW);
		Elf first = shutIn(helper, 20, 20);
		Elf[] now = {first};
		helper.onEachTick(() -> helper.assertTrue(golem.distanceTo(owner) < 9, "it left its owner"));
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(golem.elf() == first && golem.isHumming(), "it does not point"))
				.thenIdle(200).thenExecute(() -> {
					helper.assertValueEqual(told(owner), 1L, "times it told of the first elf");
					first.discard();
					now[0] = shutIn(helper, 20, 12);
				})
				.thenWaitUntil(() -> helper.assertTrue(golem.elf() == now[0], "it does not see the second"))
				.thenIdle(200).thenExecute(() -> {
					helper.assertValueEqual(told(owner), 2L, "times it told of both elves");
					leave(owner);
				}).thenSucceed();
	}

	private static long told(Walker owner) {
		return owner.shown.stream().filter(key -> key.equals("message.vailor_stonewake.amethyst_golem.elf")).count();
	}

	private static Elf shutIn(GameTestHelper helper, int x, int z) {
		for (BlockPos pos : BlockPos.betweenClosed(x - 1, 1, z - 1, x + 1, 4, z + 1)) {
			if (pos.getX() != x || pos.getZ() != z || pos.getY() == 4) {
				helper.setBlock(pos, Blocks.STONE);
			}
		}
		return still(elf(helper, x + 0.5, z + 0.5));
	}

	// ---- Swamp

	/** Among elves, pets and animals it stays a mound of mud, and its long arm spares them when it goes for the tuff golem beside them. It harms no block. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 1600)
	public void aSwampGolemIsAfterGolemsAndNotAfterElvesOrPets(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		Walker far = walker(helper, 1.5, 22.5);
		// It hunts people too, but not one it cannot harm.
		far.setGameMode(GameType.CREATIVE);
		SwampGolem golem = animal(helper, StonewakeContent.SWAMP_GOLEM, 12.5, 12.5);
		List<Mob> spared = List.of(still(elf(helper, 14.5, 12.5)), still(pet(helper, PetAnimals.SHEEPDOG, far, 14.5, 14.5)), still(pet(helper, AnimalContent.OSTRICH, far, 10.5, 14.5)),
				still(animal(helper, EncoreContent.MOOBLOOM, 12.5, 9.5)), still(animal(helper, EntityTypes.FROG, 11.5, 11.5)), still(animal(helper, AnimalContent.CRAB, 13.5, 11.5)));
		Map<BlockPos, BlockState> before = new HashMap<>();
		BlockPos.betweenClosed(0, 0, 0, 23, 7, 23).forEach(pos -> before.put(pos.immutable(), helper.getBlockState(pos)));
		Mob[] tuff = {null};
		boolean[] over = {false};
		helper.onEachTick(() -> {
			if (over[0]) {
				return;
			}
			helper.assertTrue(golem.getTarget() == null || golem.getTarget() == tuff[0], "it is after " + golem.getTarget());
			spared.forEach(one -> helper.assertTrue(one.getHealth() == one.getMaxHealth() && one.isAlive(), one + " was hit"));
		});
		helper.runAfterDelay(200, () -> {
			helper.assertTrue(golem.isLurking(), "it got up for nobody it hunts");
			tuff[0] = still(animal(helper, EncoreContent.TUFF_GOLEM, 15.5, 13.5));
		});
		helper.runAfterDelay(210, () -> helper.succeedWhen(() -> {
			helper.assertTrue(tuff[0].getLastHurtByMob() == golem, "the tuff golem stands there with " + tuff[0].getHealth());
			before.forEach((pos, state) -> helper.assertTrue(helper.getBlockState(pos) == state, "it changed the ground at " + pos.toShortString()));
			over[0] = true;
			leave(far);
		}));
	}

	// ---- On a journey

	/** Everybody who was told to follow, there and back again: each exactly once in all worlds, and a cow on its lead. */
	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1600)
	public void golemsPetsAndAnElfComeAlongToTheNetherAndBack(GameTestHelper helper) {
		Home home = new Home(helper);
		ServerPlayer owner = home.owner;
		ServerLevel here = helper.getLevel(), nether = here.getServer().getLevel(Level.NETHER);
		Map<String, UUID> all = new LinkedHashMap<>();
		List<EntityType<? extends Golem>> kinds = List.of(StonewakeContent.HAY_GOLEM, StonewakeContent.CLAY_GOLEM, StonewakeContent.MOSSY_GOLEM, StonewakeContent.AMETHYST_GOLEM, StonewakeContent.OBSIDIAN_GOLEM);
		for (int i = 0; i < kinds.size(); i++) {
			Golem golem = golem(helper, kinds.get(i), owner, 10.5 + i, 8.5);
			all.put(EntityType.getKey(golem.getType()).getPath(), golem.getUUID());
			if (golem instanceof ClayGolem clay) {
				give(owner, clay, 2);
			}
			golem.setOrder(Order.FOLLOW);
		}
		Mob cow = animal(helper, EntityTypes.COW, 11.5, 10.5);
		all.put("cow", cow.getUUID());
		all.put("dog", pet(helper, PetAnimals.SHEEPDOG, owner, 13.5, 10.5).getUUID());
		all.put("glare", pet(helper, EncoreContent.GLARE, owner, 14.5, 10.5).getUUID());
		all.put("ostrich", pet(helper, AnimalContent.OSTRICH, owner, 15.5, 9.5).getUUID());
		home.elf.elf().wish(Wish.FOLLOW);
		all.put("elf", home.elf.elf().getUUID());
		Vec3 before = owner.position();
		BlockPos floor = new BlockPos(helper.absolutePos(BlockPos.ZERO).getX() / 8, 100, helper.absolutePos(BlockPos.ZERO).getZ() / 8);
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(here.getEntity(all.get("clay_golem")) instanceof ClayGolem clay && clay.led().contains(cow), "the cow is not on a lead yet"))
				.thenExecute(() -> {
					for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-8, 0, -8), floor.offset(8, 5, 8))) {
						nether.setBlockAndUpdate(pos, (pos.getY() == 100 ? Blocks.STONE : Blocks.AIR).defaultBlockState());
					}
					owner.teleportTo(nether, floor.getX() + 0.5, 101, floor.getZ() + 0.5, Set.of(), 0, 0, true);
				})
				.thenWaitUntil(() -> assertTogether(helper, all, owner, nether))
				.thenIdle(100)
				.thenExecute(() -> assertTogether(helper, all, owner, nether))
				.thenExecute(() -> owner.teleportTo(here, before.x, before.y, before.z, Set.of(), 0, 0, true))
				.thenWaitUntil(() -> assertTogether(helper, all, owner, here))
				.thenIdle(100)
				.thenExecute(() -> {
					assertTogether(helper, all, owner, here);
					all.values().forEach(id -> here.getEntity(id).discard());
					home.leave();
				}).thenSucceed();
	}

	private static void assertTogether(GameTestHelper helper, Map<String, UUID> all, ServerPlayer owner, ServerLevel there) {
		all.forEach((name, id) -> {
			List<Entity> found = new ArrayList<>();
			for (ServerLevel level : there.getServer().getAllLevels()) {
				for (Entity entity : level.getAllEntities()) {
					if (entity.getUUID().equals(id) && !entity.isRemoved()) {
						found.add(entity);
					}
				}
			}
			helper.assertTrue(found.size() == 1, name + " is there " + found.size() + " times");
			helper.assertTrue(found.getFirst().level() == there && found.getFirst().distanceTo(owner) < 20, name + " is in " + found.getFirst().level().dimension().identifier() + " at " + found.getFirst().position());
		});
		helper.assertTrue(there.getEntity(all.get("clay_golem")) instanceof ClayGolem clay && clay.led().size() == 1 && clay.leads() == 1, "the cow is off its lead");
	}

	// ---- Who is who

	static <G extends Golem> G golem(GameTestHelper helper, EntityType<G> type, LivingEntity owner, double x, double z) {
		G golem = animal(helper, type, x, z);
		golem.setOwner(owner);
		golem.setOrder(Order.HOME);
		return golem;
	}

	static <M extends Mob> M animal(GameTestHelper helper, EntityType<M> type, double x, double z) {
		M one = helper.spawn(type, new Vec3(x, 1, z));
		one.setPersistenceRequired();
		return one;
	}

	private static <T extends TamableAnimal> T pet(GameTestHelper helper, EntityType<T> type, ServerPlayer owner, double x, double z) {
		T pet = animal(helper, type, x, z);
		pet.tame(owner);
		return pet;
	}

	private static Elf elf(GameTestHelper helper, double x, double z) {
		return animal(helper, HouseholdContent.ELF, x, z);
	}

	private static <M extends Mob> M still(M one) {
		one.setNoAi(true);
		return one;
	}

	/** The first band of some size that the dice bring. */
	private static List<Elf> band(GameTestHelper helper, BlockPos at) {
		var dice = new Random(5);
		for (int i = 0; i < 200; i++) {
			List<Elf> band = Bands.come(helper.getLevel(), helper.absolutePos(at), Haunt.SURFACE, dice);
			if (band.size() >= 3) {
				return band;
			}
			band.forEach(Elf::discard);
		}
		throw helper.assertionException("no band came");
	}

	static Walker walker(GameTestHelper helper, double x, double z) {
		return RealWorld.join(helper, new Vec3(x, 1, z));
	}

	static void leave(Walker... players) {
		for (Walker player : players) {
			player.leave();
		}
	}

	private static void give(ServerPlayer player, ClayGolem golem, int leads) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD, leads));
		for (int i = 0; i < leads; i++) {
			player.interactOn(golem, InteractionHand.MAIN_HAND, Vec3.ZERO);
		}
	}

	private static void lookAwayFrom(ServerPlayer player, Entity from) {
		Vec3 away = player.position().subtract(from.position());
		player.setYRot((float) Math.toDegrees(Math.atan2(-away.x, away.z)));
		player.setYHeadRot(player.getYRot());
	}

	private static double fromHome(Entity one, Golem golem) {
		return one.position().subtract(Vec3.atBottomCenterOf(golem.home())).horizontalDistance();
	}

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** Harvest's crops, and a book about what came off them: what is due is what their soil promised at the moment before the cut. */
	private static final class Field {
		private final GameTestHelper helper;
		private final Map<BlockPos, CropBlock> plants = new LinkedHashMap<>();
		private final Map<BlockPos, CropYield> promised = new HashMap<>();
		private final Map<BlockPos, Integer> points = new HashMap<>();
		private final Map<String, Integer> due = new java.util.TreeMap<>();
		private int cuts;

		private Field(GameTestHelper helper) {
			this.helper = helper;
		}

		private void sow(BlockPos pos, CropBlock crop) {
			helper.setBlock(pos.below(), crop == CropContent.RICE_CROP ? Blocks.DIRT.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
			helper.setBlock(pos, crop.getStateForAge(crop.getMaxAge()));
			plants.put(pos, crop);
			look();
		}

		private boolean isRipe(BlockPos pos) {
			BlockState state = helper.getBlockState(pos);
			return state.is(plants.get(pos)) && plants.get(pos).isMaxAge(state);
		}

		private int ripe() {
			return (int) plants.keySet().stream().filter(this::isRipe).count();
		}

		private void ripen() {
			plants.forEach((pos, crop) -> helper.getLevel().setBlock(helper.absolutePos(pos), crop.getStateForAge(crop.getMaxAge()), Block.UPDATE_CLIENTS));
			look();
		}

		/** Once a tick. */
		private void look() {
			plants.forEach((pos, crop) -> {
				SoilPlot plot = SoilStorage.plot(helper.getLevel(), helper.absolutePos(pos).below());
				if (isRipe(pos)) {
					points.put(pos, TendSoil.inspect(plot).points());
					promised.put(pos, crop instanceof FieldCropBlock field ? TendSoil.expectedYield(plot, field.kind()) : TendSoil.expectedYield(plot));
				} else if (promised.remove(pos) instanceof CropYield gave) {
					cuts++;
					int left = TendSoil.inspect(plot).points(), before = points.get(pos);
					helper.assertTrue(crop instanceof FieldCropBlock field ? left == Math.max(0, before - field.kind().soilCost()) : left < before, "the soil of " + crop + " went from " + before + " to " + left);
					add(crop instanceof FieldCropBlock field ? field.produce() : HarvestContent.WICKROOT, gave.produce());
					// One seed went back into the ground.
					add(crop.defaultBlockState().getCloneItemStack(helper.getLevel(), helper.absolutePos(pos), false).getItem(), gave.seeds() - 1);
				}
			});
		}

		private void add(Item item, int many) {
			if (many != 0) {
				due.merge(item.toString(), many, Integer::sum);
			}
		}

		private List<ItemStack> lying() {
			return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).toList();
		}

		/** Everything there is of it: in barrels, on backs, in hands and on the ground. */
		private Map<String, Integer> all(List<Container> stores, HayGolem golem, Elf elf) {
			List<ItemStack> stacks = new ArrayList<>(lying());
			stores.forEach(store -> store.forEach(stacks::add));
			stacks.addAll(golem.bundle().getItems());
			if (elf != null) {
				elf.bag().loads().forEach(load -> stacks.add(load.stack()));
			}
			Map<String, Integer> goods = new java.util.TreeMap<>();
			stacks.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> goods.merge(stack.getItem().toString(), stack.getCount(), Integer::sum));
			return goods;
		}

		private void assertStanding() {
			plants.forEach((pos, crop) -> helper.assertTrue(helper.getBlockState(pos).is(crop), crop + " was not sown again at " + pos.toShortString()));
		}
	}
}
