package com.vailor.household.gametest;

import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.band.Journey;
import com.vailor.household.domain.elf.Day;
import com.vailor.household.domain.elf.Kind;
import com.vailor.household.domain.elf.Looks;
import com.vailor.household.domain.elf.Voice;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.band.Bands;
import com.vailor.household.infrastructure.band.FireplaceBlock;
import com.vailor.household.infrastructure.band.Land;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfSounds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.FullChunkStatus;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.phys.Vec3;

/** The five kinds of land, and how a band gets there. */
public final class HauntsGameTest {
	private static final String DAY = "vailor_household_test:wild_day";
	private static final BlockPos MIDDLE = new BlockPos(16, 1, 16);
	private static final String MARK = "vailor_household:thrown_for_elves";
	/** Every throw brings a band. */
	private static final RandomGenerator LUCK = () -> 0L;

	private static TestHouse yard(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, TestHouse.SIZE - 1, 6, TestHouse.SIZE - 1)) {
			helper.setBlock(pos, Blocks.AIR);
		}
		t.owner.setGameMode(GameType.SPECTATOR);
		return t;
	}

	/** Ground of one kind, and a roof and walls of it if it is to be a cave. */
	private static TestHouse land(GameTestHelper helper, Block block, boolean closed) {
		TestHouse t = yard(helper);
		int last = TestHouse.SIZE - 1;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, last, 6, last)) {
			boolean wall = pos.getX() == 0 || pos.getZ() == 0 || pos.getX() == last || pos.getZ() == last;
			if (pos.getY() == 0 || closed && (wall || pos.getY() > 4)) {
				helper.setBlock(pos, block, Block.UPDATE_CLIENTS);
			}
		}
		return t;
	}

	private static List<Elf> come(TestHouse t, BlockPos there, Haunt haunt) {
		return Bands.come(t.level(), t.helper.absolutePos(there), haunt, new Random(5));
	}

	private static void comes(TestHouse t, BlockPos there, Haunt haunt, String where) {
		List<Elf> band = come(t, there, haunt);
		t.helper.assertTrue(!band.isEmpty() && band.stream().allMatch(elf -> !elf.isInWall() && elf.wandering().journey().haunt() == haunt), "none came " + where);
		band.forEach(Elf::discard);
	}

	private static void refused(TestHouse t, BlockPos there, Haunt haunt, String where) {
		t.helper.assertTrue(come(t, there, haunt).isEmpty(), "a band came " + where);
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void inCavesTheyComeUnderARoofAndNotToLava(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.DEEPSLATE, true);
		comes(t, MIDDLE, Haunt.CAVES, "to a cave");
		refused(t, MIDDLE, Haunt.SURFACE, "to a cave as if it were open land");
		helper.setBlock(MIDDLE.offset(1, -1, 1), Blocks.LAVA);
		refused(t, MIDDLE, Haunt.CAVES, "beside lava");
		helper.setBlock(MIDDLE.offset(1, -1, 1), Blocks.COBBLESTONE);
		refused(t, MIDDLE.offset(1, 0, 1), Haunt.CAVES, "to a floor somebody has laid");
		helper.setBlock(MIDDLE.offset(1, -1, 1), Blocks.DEEPSLATE);
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-2, 0, -2), MIDDLE.offset(2, 0, 2))) {
			if (Math.max(Math.abs(pos.getX() - MIDDLE.getX()), Math.abs(pos.getZ() - MIDDLE.getZ())) == 2) {
				helper.setBlock(pos, Blocks.DEEPSLATE);
				helper.setBlock(pos.above(), Blocks.DEEPSLATE);
			}
		}
		refused(t, MIDDLE, Haunt.CAVES, "to a hole too small to walk about in");
		t.finish();
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 200)
	public void inTheNetherTheyComeToNetherrackAndNotToLava(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.NETHERRACK, true);
		comes(t, MIDDLE, Haunt.NETHER, "to netherrack");
		helper.setBlock(MIDDLE.offset(-1, -1, 1), Blocks.LAVA);
		refused(t, MIDDLE, Haunt.NETHER, "beside lava");
		helper.setBlock(MIDDLE.offset(-1, -1, 1), Blocks.NETHERRACK);
		helper.setBlock(MIDDLE.below(), Blocks.NETHER_BRICKS);
		refused(t, MIDDLE, Haunt.NETHER, "to a fortress");
		t.finish();
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 200)
	public void inTheEndTheyComeToAnIslandAndNotToItsEdge(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.END_STONE, false);
		comes(t, MIDDLE, Haunt.END, "to an island");
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(4, -1, -8), MIDDLE.offset(15, -1, 15))) {
			helper.setBlock(pos, Blocks.AIR, Block.UPDATE_CLIENTS);
		}
		refused(t, MIDDLE, Haunt.END, "to the edge of the void");
		t.finish();
	}

	/** A hollow like that of a geode: basalt, calcite and amethyst round a little room, in stone. */
	private static void geode(GameTestHelper helper, BlockPos middle) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-6, -6, -6), middle.offset(6, 6, 6))) {
			double far = Math.sqrt(pos.distSqr(middle));
			if (pos.getY() >= 0 && far < 6.5) {
				helper.setBlock(pos, far < 3.6 ? Blocks.AIR : far < 4.5 ? (pos.getX() + pos.getZ()) % 4 == 0 ? Blocks.BUDDING_AMETHYST : Blocks.AMETHYST_BLOCK : far < 5.5 ? Blocks.CALCITE : Blocks.SMOOTH_BASALT, Block.UPDATE_CLIENTS);
			}
		}
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 1500)
	public void inAGeodeTheyLiveInItsHollow(GameTestHelper helper) {
		TestHouse t = yard(helper);
		BlockPos middle = new BlockPos(16, 7, 16);
		LevelChunk chunk = t.level().getChunkAt(helper.absolutePos(middle));
		helper.assertTrue(Land.search(t.level(), chunk, Haunt.GEODE, new Random(5)) == null, "a geode was found where there is none");
		geode(helper, middle);
		BlockPos found = null;
		// The crystals may stand in any of the chunks it reaches into.
		for (BlockPos side : List.of(middle, middle.offset(-5, 0, -5), middle.offset(5, 0, 5), middle.offset(-5, 0, 5), middle.offset(5, 0, -5))) {
			found = found == null ? Land.search(t.level(), t.level().getChunkAt(helper.absolutePos(side)), Haunt.GEODE, new Random(5)) : found;
		}
		helper.assertTrue(found != null && found.closerThan(helper.absolutePos(middle), 4), "no place in the hollow: " + found);
		List<Elf> band = t.comes(found.subtract(helper.absolutePos(BlockPos.ZERO)), Haunt.GEODE, 2, 9);
		helper.assertTrue(band.size() >= 2, "none came to the geode");
		t.each(() -> helper.assertTrue(band.stream().allMatch(elf -> elf.isAlive() && elf.blockPosition().closerThan(helper.absolutePos(middle), 5)), "one has left the hollow"));
		t.after(1200, t::finish);
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void aPlaceIsFoundInTheChunkThatWasThrown(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.STONE, true);
		LevelChunk chunk = t.level().getChunkAt(helper.absolutePos(MIDDLE));
		BlockPos inside = Land.search(t.level(), chunk, Haunt.NETHER, new Random(5));
		helper.assertTrue(inside == null || chunk.getPos().equals(ChunkPos.containing(inside)), "it is in another chunk");
		// Under the roof the open land is on top of it.
		BlockPos above = Land.search(t.level(), chunk, Haunt.SURFACE, new Random(5));
		helper.assertTrue(above == null || chunk.getPos().equals(ChunkPos.containing(above)) && t.level().canSeeSky(above), "that is no open land");
		helper.assertTrue(inside != null || above != null, "no place at all");
		t.finish();
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 100)
	public void aChunkIsThrownOnceAlsoAfterSaving(GameTestHelper helper) {
		TestHouse t = yard(helper);
		// Another test may have led somebody past this chunk. As it was long ago, so to say.
		LevelChunk used = t.level().getChunkAt(helper.absolutePos(MIDDLE));
		CompoundTag earlier = SerializableChunkData.copyOf(t.level(), used).write();
		age(earlier, 60L * Day.LENGTH);
		LevelChunk chunk = loaded(t, earlier, used.getPos());
		helper.assertValueEqual(Bands.thrown(t.level(), chunk, LUCK), List.of(Haunt.SURFACE, Haunt.CAVES, Haunt.GEODE), "what was thrown first");
		helper.assertTrue(Bands.thrown(t.level(), chunk, LUCK).isEmpty(), "it was thrown again at once");
		CompoundTag saved = SerializableChunkData.copyOf(t.level(), chunk).write();
		helper.assertTrue(Bands.thrown(t.level(), loaded(t, saved, chunk.getPos()), LUCK).isEmpty(), "it was thrown again after loading");
		helper.assertTrue(age(saved, 60L * Day.LENGTH), "there is no mark on the saved chunk");
		helper.assertValueEqual(Bands.thrown(t.level(), loaded(t, saved, chunk.getPos()), LUCK).size(), 3, "throws after sixty days");
		t.finish();
	}

	/** The numbers and the looks of the two forests, on top and underneath. */
	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void twoForestsHaveElvesOfTheirOwn(GameTestHelper helper) {
		TestHouse t = yard(helper);
		refused(t, MIDDLE, Haunt.PALE_GARDEN, "of the Pale Garden to a desert");
		forest(t, "pale_garden", Haunt.PALE_GARDEN, Kind.PALE);
		forest(t, "dappled_forest", Haunt.DAPPLED_FOREST, Kind.DAPPLED);
		refused(t, MIDDLE, Haunt.PALE_GARDEN, "of the Pale Garden to the Dappled Forest");
		// Between trunks and under leaves there is room enough. In a cave below they are like all others.
		t.isIn("pale_garden");
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-8, 5, -8), MIDDLE.offset(8, 5, 8))) {
			helper.setBlock(pos, Blocks.PALE_OAK_LEAVES);
		}
		helper.setBlock(MIDDLE.offset(3, 0, 3), Blocks.PALE_OAK_LOG);
		comes(t, MIDDLE, Haunt.PALE_GARDEN, "under the leaves");
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-8, 5, -8), MIDDLE.offset(8, 5, 8))) {
			helper.setBlock(pos, Blocks.STONE);
		}
		List<Elf> below = come(t, MIDDLE, Haunt.CAVES);
		helper.assertTrue(!below.isEmpty() && below.stream().allMatch(elf -> elf.looks().kind() == Kind.COMMON), "pale elves in a cave");
		t.finish();
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void noFallHurtsAnElf(GameTestHelper helper) {
		TestHouse t = yard(helper);
		Elf wild = t.wild(helper.absoluteVec(new Vec3(10.5, 1, 10.5))), ours = t.wild(helper.absoluteVec(new Vec3(22.5, 1, 10.5)));
		ours.putShacklesOn(t.owner, new ItemStack(HouseholdContent.SHACKLES));
		var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(16.5, 1, 22.5));
		for (var one : List.of(wild, ours, pig)) {
			one.teleportTo(one.getX(), one.getY() + 20, one.getZ());
		}
		t.until(200, () -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth() || !pig.isAlive(), "the pig has not come down"), () -> t.after(20, () -> {
			for (Elf elf : List.of(wild, ours)) {
				helper.assertTrue(elf.isAlive() && elf.onGround() && elf.getHealth() == elf.getMaxHealth(), "it is hurt, or still up there: " + t.about(elf));
			}
			t.finish();
		}));
	}

	/** Ten of them side by side for an hour of the game: a noise now and then, and never two at once. */
	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 100)
	public void elvesAreSeldomHeard(GameTestHelper helper) {
		TestHouse t = yard(helper);
		for (Voice voice : Voice.values()) {
			for (Voice.Noise noise : Voice.Noise.values()) {
				String id = BuiltInRegistries.SOUND_EVENT.getKey(ElfSounds.of(voice, noise)).getPath(), file = "/assets/vailor_household/sounds/entity/elf/" + id.substring(11).replace('.', '/');
				helper.assertTrue(Elf.class.getResource(file + ".ogg") != null || Elf.class.getResource(file + "1.ogg") != null, "no file for " + id);
			}
		}
		var elves = new ArrayList<Elf>();
		for (int i = 0; i < 10; i++) {
			elves.add(t.wild(helper.absoluteVec(new Vec3(11.5 + i, 1, 16.5))));
		}
		int heard = 0, last = -Voice.SILENCE, hour = 72_000;
		var dice = new Random(3);
		for (int tick = 0; tick < hour; tick++) {
			for (Elf elf : elves) {
				// As the game does it for every animal.
				if (dice.nextInt(1000) < elf.ambientSoundTime++) {
					elf.playAmbientSound();
					helper.assertTrue(tick - last > Voice.SILENCE / 2, "two spoke within " + (tick - last) + " ticks");
					last = tick;
					heard++;
				}
			}
		}
		System.out.printf("COMPLETE voices: ten elves were heard %d times in an hour%n", heard);
		helper.assertTrue(heard > 25 && heard < 100, "heard " + heard + " times in an hour");
		t.finish();
	}

	/** Each on the ground its cave is made of, as wild ones and out of an egg. */
	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 400)
	public void everyCaveHasElvesOfItsOwn(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.STONE, true);
		cave(t, "plains", Blocks.STONE, Kind.STONE);
		cave(t, "plains", Blocks.TUFF, Kind.DEEPSLATE);
		cave(t, "plains", Blocks.DEEPSLATE, Kind.DEEPSLATE);
		cave(t, "dripstone_caves", Blocks.DRIPSTONE_BLOCK, Kind.DRIPSTONE);
		cave(t, "lush_caves", Blocks.MOSS_BLOCK, Kind.LUSH);
		cave(t, "lush_caves", Blocks.CLAY, Kind.LUSH);
		cave(t, "sulfur_caves", Blocks.SULFUR, Kind.SULFUR);
		cave(t, "sulfur_caves", Blocks.CINNABAR, Kind.SULFUR);
		cave(t, "ice_caves", Blocks.PACKED_ICE, Kind.ICE);
		cave(t, "deep_dark", Blocks.SCULK, Kind.SCULK);
		// Crystals speak louder than the cave around them.
		helper.setBlock(MIDDLE.offset(4, 1, 0), Blocks.BUDDING_AMETHYST);
		helper.assertValueEqual(Land.kindAt(t.level(), helper.absolutePos(MIDDLE)), Kind.AMETHYST, "who lives by crystals");
		helper.setBlock(MIDDLE.offset(4, 1, 0), Blocks.AIR);
		// Under a roof somebody has built they are like all others.
		t.isIn("plains");
		helper.setBlock(MIDDLE.below(), Blocks.OAK_PLANKS);
		helper.assertValueEqual(Land.kindAt(t.level(), helper.absolutePos(MIDDLE)), Kind.COMMON, "who comes out of an egg in a house");
		t.finish();
	}

	private static void cave(TestHouse t, String biome, Block ground, Kind kind) {
		t.isIn(biome);
		for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-8, -1, -8), MIDDLE.offset(8, -1, 8))) {
			t.helper.setBlock(pos, ground, Block.UPDATE_CLIENTS);
		}
		List<Elf> band = come(t, MIDDLE, Haunt.CAVES);
		t.helper.assertTrue(!band.isEmpty() && band.stream().allMatch(elf -> elf.looks().kind() == kind && elf.dampensVibrations() == (kind == Kind.SCULK) && elf.canFreeze() == (kind != Kind.ICE)),
				"on " + ground + " in " + biome + ": " + band.stream().map(Elf::looks).toList());
		Elf again = t.reload(band.getFirst());
		t.helper.assertTrue(again.looks().kind() == kind, "it is another elf after loading");
		again.discard();
		band.forEach(Elf::discard);
	}

	/** By itself, because reading the saved chunk disturbs the light in it. */
	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void twoForestsHaveThrowsOfTheirOwn(GameTestHelper helper) {
		TestHouse t = yard(helper);
		isThrownFor(t, "pale_garden", Haunt.PALE_GARDEN);
		isThrownFor(t, "dappled_forest", Haunt.DAPPLED_FOREST);
		t.finish();
	}

	private static void isThrownFor(TestHouse t, String biome, Haunt haunt) {
		t.isIn(biome);
		LevelChunk used = t.level().getChunkAt(t.helper.absolutePos(MIDDLE));
		CompoundTag earlier = SerializableChunkData.copyOf(t.level(), used).write();
		age(earlier, 60L * Day.LENGTH);
		t.helper.assertValueEqual(Bands.thrown(t.level(), loaded(t, earlier, used.getPos()), LUCK), List.of(haunt, Haunt.CAVES, Haunt.GEODE), "what is thrown in a " + biome);
	}

	private static void forest(TestHouse t, String biome, Haunt haunt, Kind kind) {
		t.isIn(biome);
		List<Elf> band = t.comes(MIDDLE, haunt, 3, 9);
		t.helper.assertTrue(band.size() >= 3 && band.stream().allMatch(elf -> elf.looks().kind() == kind), "no elves of its own in a " + biome);
		Elf again = t.reload(band.getFirst());
		t.helper.assertTrue(again.looks().kind() == kind, "it is another elf after loading");
		again.discard();
		band.forEach(Elf::discard);
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void creakingsFrightenOnlyStrangersInTheirGarden(GameTestHelper helper) {
		TestHouse t = yard(helper);
		Elf pale = t.wild(helper.absoluteVec(new Vec3(10.5, 1, 10.5))), common = t.wild(helper.absoluteVec(new Vec3(22.5, 1, 10.5)));
		pale.looks(Looks.any(Kind.PALE, new Random(1)));
		common.looks(Looks.any(Kind.COMMON, new Random(1)));
		helper.spawnWithNoFreeWill(EntityTypes.CREAKING, new Vec3(10.5, 1, 6.5));
		var other = helper.spawnWithNoFreeWill(EntityTypes.CREAKING, new Vec3(22.5, 1, 6.5));
		t.each(() -> helper.assertTrue(!pale.isGathering() && pale.position().distanceTo(helper.absoluteVec(new Vec3(10.5, 1, 10.5))) < 9, "the pale one flees"));
		t.until(200, () -> helper.assertTrue(common.distanceTo(other) > 11, "the common one stays"), t::finish);
	}

	private static LevelChunk loaded(TestHouse t, CompoundTag saved, ChunkPos pos) {
		var data = SerializableChunkData.parse(t.level(), t.level().palettedContainerFactory(), saved);
		return new LevelChunk(t.level(), data.read(t.level(), t.level().getPoiManager(), null, pos), null);
	}

	/** Makes the mark so much older, wherever it is kept. */
	private static boolean age(CompoundTag tag, long by) {
		for (String key : List.copyOf(tag.keySet())) {
			if (key.equals(MARK)) {
				tag.putLong(key, tag.getLongOr(key, 0) - by);
				return true;
			}
			if (tag.getCompound(key).isPresent() && age(tag.getCompoundOrEmpty(key), by)) {
				return true;
			}
		}
		return false;
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void theirDaysCountFromTheFirstMeeting(GameTestHelper helper) {
		TestHouse t = yard(helper);
		List<Elf> band = t.comes(MIDDLE, Haunt.SURFACE, 3, 9);
		helper.assertTrue(band.size() >= 3, "none came");
		t.after(60, () -> {
			helper.assertTrue(band.stream().noneMatch(elf -> elf.wandering().journey().isMet()), "their days count though nobody has come near");
			Elf again = t.reload(band.getFirst());
			helper.assertValueEqual(again.wandering().journey(), band.get(1).wandering().journey(), "its journey after loading");
			Vec3 near = helper.absoluteVec(new Vec3(16.5, 1, 1.5));
			t.owner.setGameMode(GameType.CREATIVE);
			t.owner.teleportTo(near.x, near.y, near.z);
			long now = t.level().getGameTime();
			t.after(40, () -> {
				Journey journey = again.wandering().journey();
				helper.assertTrue(journey.isMet() && journey.leaves() >= now + 3L * Day.LENGTH && journey.leaves() <= now + 5L * Day.LENGTH + 40, "it stays until " + journey.leaves() + ", and it is " + now);
				helper.assertTrue(band.stream().skip(1).allMatch(elf -> elf.wandering().journey().leaves() == journey.leaves()), "they do not leave together");
				t.finish();
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = DAY, padding = TestHouse.APART, skyAccess = true, maxTicks = 500)
	public void anEndermanFrightensThemOnlyWhenItIsAngry(GameTestHelper helper) {
		TestHouse t = yard(helper);
		Elf elf = t.wild(helper.absoluteVec(new Vec3(16.5, 1, 10.5)));
		Enderman enderman = (Enderman) helper.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new Vec3(16.5, 1, 7.5));
		t.each(() -> helper.assertTrue(enderman.isAngry() || !elf.isGathering(), "it flees from a quiet enderman"));
		t.after(100, () -> {
			enderman.setTimeToRemainAngry(400);
			t.until(200, () -> helper.assertTrue(elf.distanceTo(enderman) > 11, "it stays by an angry one"), t::finish);
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:cave_days", padding = TestHouse.APART, skyAccess = true, maxTicks = 6000)
	public void aDayAndANightInACave(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.STONE, true);
		aDayAndANight(t, Haunt.CAVES);
	}

	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:nether_days", padding = TestHouse.APART, skyAccess = true, maxTicks = 6000)
	public void aDayAndANightInTheNether(GameTestHelper helper) {
		TestHouse t = land(helper, Blocks.NETHERRACK, true);
		for (BlockPos pos : BlockPos.betweenClosed(4, 0, 4, 8, 0, 9)) {
			helper.setBlock(pos.below(), Blocks.NETHERRACK);
			helper.setBlock(pos, Blocks.LAVA);
		}
		aDayAndANight(t, Haunt.NETHER);
	}

	/** They walk, sit by a fire, sleep and walk again, and nobody burns or gets out through the wall. */
	private static void aDayAndANight(TestHouse t, Haunt haunt) {
		GameTestHelper helper = t.helper;
		List<Elf> band = t.comes(MIDDLE, haunt, 3, 4);
		helper.assertTrue(band.size() >= 3, "none came");
		List<Vec3> from = band.stream().map(Elf::position).toList();
		var farthest = new double[band.size()];
		t.each(() -> {
			for (int i = 0; i < band.size(); i++) {
				Elf elf = band.get(i);
				farthest[i] = Math.max(farthest[i], elf.position().distanceTo(from.get(i)));
				BlockPos at = t.place(elf);
				helper.assertTrue(elf.isAlive() && !elf.isOnFire() && at.getX() > 0 && at.getZ() > 0 && at.getX() < 31 && at.getZ() < 31 && at.getY() < 5, "it did not keep to the cave: " + t.about(elf));
			}
		});
		// The last in the line sets out only when the one before it is four blocks away, and so on up to the first.
		t.until(3500, () -> {
			for (double far : farthest) {
				helper.assertTrue(far > 4, "one only stands about: " + Arrays.toString(farthest) + ", " + band.stream().map(elf -> t.about(elf) + " heading %.1f".formatted(elf.wandering().journey().heading())).toList());
			}
		}, () -> {
			clock(t, 12_500);
			t.until(900, () -> helper.assertTrue(band.stream().allMatch(Elf::isSitting) && fires(t) == 1, "they do not sit by a fire"), () -> {
				clock(t, 19_000);
				t.until(300, () -> helper.assertTrue(band.stream().allMatch(Elf::isAsleep), "somebody is awake"), () -> {
					clock(t, 24_000);
					t.until(300, () -> helper.assertTrue(band.stream().noneMatch(elf -> elf.isAsleep() || elf.isSitting()) && fires(t) == 0, "they do not get up"), t::finish);
				});
			});
		});
	}

	private static long fires(TestHouse t) {
		return BlockPos.betweenClosedStream(0, 1, 0, TestHouse.SIZE - 1, 3, TestHouse.SIZE - 1).filter(pos -> t.helper.getBlockState(pos).is(HouseholdContent.FIREPLACE) && t.helper.getBlockState(pos).getValue(FireplaceBlock.LIT)).count();
	}

	private static void clock(TestHouse t, long time) {
		t.level().getServer().clockManager().setTotalTicks(t.level().registryAccess().getOrThrow(WorldClocks.OVERWORLD), time);
	}

	/** Faster than anybody flies, over land nobody has seen. What it costs is measured round our own part of the event. */
	@GameTest(structure = TestHouse.YARD, environment = "vailor_household_test:flight", padding = TestHouse.APART, skyAccess = true, maxTicks = 900)
	public void flyingFastOverNewLandCostsNextToNothing(GameTestHelper helper) {
		TestHouse t = yard(helper);
		t.owner.setGameMode(GameType.CREATIVE);
		Identifier before = Identifier.fromNamespaceAndPath("vailor_household_test", "before"), after = Identifier.fromNamespaceAndPath("vailor_household_test", "after");
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.addPhaseOrdering(before, Event.DEFAULT_PHASE);
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.addPhaseOrdering(Event.DEFAULT_PHASE, after);
		var began = new long[1];
		var spent = new long[1];
		var chunks = new int[1];
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register(before, (level, chunk, was, now) -> began[0] = System.nanoTime());
		ServerChunkEvents.FULL_CHUNK_STATUS_CHANGE.register(after, (level, chunk, was, now) -> {
			if (now == FullChunkStatus.ENTITY_TICKING) {
				spent[0] += System.nanoTime() - began[0];
				chunks[0]++;
			}
		});
		// The test server lets nothing live farther than the chunk one stands in.
		var players = t.level().getServer().getPlayerList();
		int view = players.getViewDistance(), simulated = players.getSimulationDistance();
		players.setViewDistance(10);
		players.setSimulationDistance(10);
		Vec3 from = t.owner.position();
		var tick = new int[1];
		var last = new ChunkPos[1];
		t.each(() -> {
			t.owner.teleportTo(from.x, from.y + 60, from.z - 2 * ++tick[0]);
			ChunkPos here = ChunkPos.containing(t.owner.blockPosition());
			// The test server does not wait for the land to be made, so it is made here.
			for (int side = -12; side <= 12 && !here.equals(last[0]); side++) {
				t.level().getChunk(here.x() + side, here.z() - 12);
			}
			last[0] = here;
			t.level().getChunkSource().move(t.owner);
		});
		t.after(800, () -> {
			players.setViewDistance(view);
			players.setSimulationDistance(simulated);
			System.out.printf("COMPLETE flight: %d chunks came within reach in 800 ticks, at 40 blocks a second; %.4f ms a tick, %.1f microseconds a chunk%n", chunks[0], spent[0] / 1e6 / 800, spent[0] / 1e3 / Math.max(1, chunks[0]));
			helper.assertTrue(chunks[0] > 300, "only " + chunks[0] + " chunks");
			helper.assertTrue(spent[0] / 1e6 / 800 < 0.05, "it costs too much");
			long start = System.nanoTime();
			LevelChunk here = t.level().getChunkAt(helper.absolutePos(MIDDLE));
			for (int i = 0; i < 20; i++) {
				Land.search(t.level(), here, Haunt.CAVES, new Random(i));
			}
			System.out.printf("COMPLETE search: %.2f ms for a chunk without a cave, asked only after a hit%n", (System.nanoTime() - start) / 1e6 / 20);
			t.finish();
		});
	}
}
