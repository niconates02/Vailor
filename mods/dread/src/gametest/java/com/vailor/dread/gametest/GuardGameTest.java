package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.floor;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.DisguiseStage;
import com.vailor.dread.domain.LurkStage;
import com.vailor.dread.domain.StalkPhase;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.Tarrier;
import com.vailor.dread.infrastructure.Undermire;
import com.vailor.dread.infrastructure.guard.BoneChimeBlock;
import com.vailor.dread.infrastructure.guard.BoneChimeBlock.Sway;
import com.vailor.dread.infrastructure.guard.HearthSaltBlock;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Bone chime and hearth salt, tried on the real creatures. Same rooms and players as {@link DreadGameTest}. */
public final class GuardGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;
	private static final int LONGEST_SIEGE = 700;
	private static final Vec3 MIDDLE = new Vec3(3.5, 1, 3.5);
	private static final Vec3 OUTSIDE = new Vec3(7.3, 1, 7.3);
	private static final BlockPos CHIME = new BlockPos(3, 4, 3);

	@GameTest(environment = NIGHT, padding = APART, maxTicks = LONGEST_SIEGE)
	public void saltHoldsAHuntingTarrierUntilTheLineIsBroken(GameTestHelper helper) {
		Tarrier[] tarrier = new Tarrier[1];
		besiege(helper, DreadContent.TARRIER, "stalk_phase", tarrier, () -> tarrier[0].stalk().phase() == StalkPhase.HUNTING);
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = LONGEST_SIEGE)
	public void saltHoldsAHuntingSemblantUntilTheLineIsBroken(GameTestHelper helper) {
		Semblant[] semblant = new Semblant[1];
		besiege(helper, DreadContent.SEMBLANT, "disguise_stage", semblant, () -> semblant[0].disguise().stage() == DisguiseStage.HUNTING);
	}

	/** A ring of salt round a terrified player. Once it has hunted for a while in vain, one block of the ring goes. */
	private static <T extends Mob> void besiege(GameTestHelper helper, EntityType<T> type, String stageKey, T[] horror,
			BooleanSupplier hunting) {
		floor(helper);
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 5, 1, 5)) {
			if (pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 1 || pos.getZ() == 5) {
				helper.setBlock(pos, DreadItems.HEARTH_SALT);
			}
		}
		ServerPlayer player = survivalPlayer(helper, 100);
		Vec3 middle = helper.absoluteVec(MIDDLE);
		player.teleportTo(middle.x, middle.y, middle.z);
		horror[0] = helper.spawn(type, OUTSIDE);
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		horror[0].saveWithoutId(saved);
		CompoundTag tag = saved.buildResult();
		tag.putString(stageKey, "HUNTING");
		horror[0].load(input(helper, tag));
		AABB inside = new AABB(helper.absolutePos(new BlockPos(3, 1, 3))).inflate(1.4, 2, 1.4);
		int[] hunted = new int[1];
		helper.runAtTickTime(LONGEST_SIEGE - 10, () -> helper.fail("hunted for " + hunted[0] + " ticks, now "
				+ (hunting.getAsBoolean() ? "hunting" : "not hunting") + " at " + helper.relativeVec(horror[0].position())));
		helper.onEachTick(() -> {
			PlayerDread.set(player, new Dread(100));
			faceAwayFrom(player, horror[0].position());
			if (hunting.getAsBoolean()) {
				hunted[0]++;
			}
			if (hunted[0] < 100) {
				helper.assertFalse(horror[0].getBoundingBox().intersects(inside), "crossed the salt");
				helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health behind salt");
			} else if (hunted[0] == 100) {
				hunted[0]++;
				helper.setBlock(new BlockPos(5, 1, 3), Blocks.AIR);
			} else if (player.getHealth() < player.getMaxHealth()) {
				finish(helper, player);
			}
		});
	}

	/** It goes for a noise it hears again and again. Its size needs the whole side of the ring gone, not one block. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 200)
	public void saltHoldsAHuntingUndermireUntilTheLineIsBroken(GameTestHelper helper) {
		floor(helper);
		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 5, 1, 5)) {
			if (pos.getX() == 1 || pos.getX() == 5 || pos.getZ() == 1 || pos.getZ() == 5) {
				helper.setBlock(pos, DreadItems.HEARTH_SALT);
			}
		}
		ServerPlayer player = survivalPlayer(helper, 0);
		player.setPos(helper.absoluteVec(MIDDLE));
		Undermire undermire = helper.spawn(DreadContent.UNDERMIRE, new Vec3(7.1, 1, 3.5));
		faceAwayFrom(player, undermire.position());
		double line = helper.absolutePos(new BlockPos(6, 1, 0)).getX();
		int[] hunted = new int[1];
		helper.onEachTick(() -> {
			if (helper.getTick() % 5 == 0) {
				player.gameEvent(GameEvent.BLOCK_PLACE);
			}
			if (undermire.lurk().stage() == LurkStage.CLOSING) {
				hunted[0]++;
			}
			if (hunted[0] < 60) {
				helper.assertTrue(undermire.getBoundingBox().minX > line - 0.01, "crossed the salt");
				helper.assertTrue(undermire.lurk().stage() != LurkStage.RISING, "rose behind salt");
			} else if (hunted[0] == 60) {
				hunted[0]++;
				for (int z = 1; z <= 5; z++) {
					helper.setBlock(new BlockPos(5, 1, z), Blocks.AIR);
				}
			} else if (player.getHealth() < player.getMaxHealth()) {
				finish(helper, player);
			}
		});
	}

	@GameTest(environment = DAY, padding = APART)
	public void onlyFreshSaltCanBeTakenUpAgain(GameTestHelper helper) {
		floor(helper);
		BlockPos salt = helper.absolutePos(new BlockPos(3, 1, 3));
		for (int wear = 0; wear <= HearthSaltBlock.MOST_WORN; wear++) {
			BlockState state = DreadItems.HEARTH_SALT.defaultBlockState().setValue(HearthSaltBlock.WEAR, wear);
			List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), salt, null, null, ItemStack.EMPTY);
			helper.assertValueEqual(drops.size(), wear == 0 ? 1 : 0, "drops of salt worn " + wear);
		}
		helper.succeed();
	}

	/** Pushed at the line by main force, as an Undermire pushes itself when it finds no path. */
	@GameTest(environment = NIGHT, padding = APART)
	public void noHorrorCanBePushedAcrossSaltAndAnyoneElseCan(GameTestHelper helper) {
		floor(helper);
		for (int z = 0; z < 8; z++) {
			helper.setBlock(new BlockPos(5, 1, z), DreadItems.HEARTH_SALT);
		}
		double line = helper.absolutePos(new BlockPos(5, 1, 0)).getX();
		for (EntityType<? extends Mob> type : List.of(DreadContent.TARRIER, DreadContent.SEMBLANT, DreadContent.UNDERMIRE)) {
			helper.assertTrue(pushed(helper, type).maxX < line + 0.01, type + " crossed");
		}
		helper.assertTrue(pushed(helper, EntityTypes.COW).minX > line + 0.9, "a cow could not cross");
		helper.assertTrue(pushed(helper, EntityTypes.ZOMBIE).minX > line + 0.9, "a zombie could not cross");
		helper.succeed();
	}

	private static AABB pushed(GameTestHelper helper, EntityType<? extends Mob> type) {
		Mob mob = helper.spawnWithNoFreeWill(type, new Vec3(2.5, 1, 3.5));
		for (int i = 0; i < 40; i++) {
			mob.move(MoverType.SELF, new Vec3(0.12, 0, 0));
		}
		AABB box = mob.getBoundingBox();
		mob.discard();
		return box;
	}

	/** Rain is switched on for the length of one call, so no other test gets wet. */
	@GameTest(environment = DAY, padding = APART, skyAccess = true, maxTicks = 60)
	public void rainWearsSaltAwayAndFreshSaltMendsIt(GameTestHelper helper) {
		floor(helper);
		// The test world has no weather of its own.
		FillBiomeCommand.fill(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(7, 7, 7)),
				helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
		BlockPos open = new BlockPos(2, 1, 2);
		BlockPos roofed = new BlockPos(5, 1, 5);
		helper.setBlock(open, DreadItems.HEARTH_SALT);
		helper.setBlock(roofed, DreadItems.HEARTH_SALT);
		helper.setBlock(roofed.above(2), Blocks.STONE);
		// Daylight needs a moment to reach the floor.
		helper.runAfterDelay(20, () -> rainOn(helper, open, roofed));
	}

	private static void rainOn(GameTestHelper helper, BlockPos open, BlockPos roofed) {
		randomTick(helper, open);
		helper.assertBlockProperty(open, HearthSaltBlock.WEAR, 0);
		rain(helper, open, roofed);
		helper.assertBlockProperty(open, HearthSaltBlock.WEAR, 1);
		helper.assertBlockProperty(roofed, HearthSaltBlock.WEAR, 0);

		ServerPlayer player = survivalPlayer(helper, 0);
		player.teleportTo(player.getX() + 4, player.getY(), player.getZ());
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(DreadItems.HEARTH_SALT, 2));
		helper.useBlock(open, player);
		helper.assertBlockProperty(open, HearthSaltBlock.WEAR, 0);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "salt left after mending");

		for (int i = 0; i <= HearthSaltBlock.MOST_WORN; i++) {
			rain(helper, open);
		}
		helper.assertBlockPresent(Blocks.AIR, open);
		helper.assertBlockPresent(DreadItems.HEARTH_SALT, roofed);
		finish(helper, player);
	}

	private static void rain(GameTestHelper helper, BlockPos... on) {
		ServerLevel level = helper.getLevel();
		float before = level.getRainLevel(1);
		level.setRainLevel(1);
		try {
			helper.assertTrue(level.isRainingAt(helper.absolutePos(on[0])), "it does not rain here");
			for (BlockPos pos : on) {
				randomTick(helper, pos);
			}
		} finally {
			level.setRainLevel(before);
		}
	}

	private static void randomTick(GameTestHelper helper, BlockPos pos) {
		helper.getBlockState(pos).randomTick(helper.getLevel(), helper.absolutePos(pos), helper.getLevel().getRandom());
	}

	@GameTest(environment = DAY, padding = APART)
	public void feetWearSaltAwayUnlessTheyTreadWithCare(GameTestHelper helper) {
		floor(helper);
		BlockPos salt = new BlockPos(3, 1, 3);
		helper.setBlock(salt, DreadItems.HEARTH_SALT);
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MIDDLE);
		cow.setOnGround(true);
		tread(helper, salt, cow);
		helper.assertBlockProperty(salt, HearthSaltBlock.WEAR, 0);
		cow.setDeltaMovement(0.1, 0, 0);
		cow.setShiftKeyDown(true);
		tread(helper, salt, cow);
		helper.assertBlockProperty(salt, HearthSaltBlock.WEAR, 0);
		cow.setShiftKeyDown(false);
		tread(helper, salt, cow);
		helper.assertBlockPresent(Blocks.AIR, salt);
		helper.succeed();
	}

	/** Far longer than three marks could take by any luck. */
	private static void tread(GameTestHelper helper, BlockPos pos, Entity entity) {
		for (int i = 0; i < 5000; i++) {
			BlockState state = helper.getBlockState(pos);
			state.entityInside(helper.getLevel(), helper.absolutePos(pos), entity, InsideBlockEffectApplier.NOOP, true);
		}
	}

	@GameTest(environment = DAY, padding = APART)
	public void saltJoinsUpAlsoOverAStep(GameTestHelper helper) {
		floor(helper);
		BlockPos low = new BlockPos(2, 1, 3);
		BlockPos high = new BlockPos(4, 2, 3);
		helper.setBlock(high.below(), Blocks.STONE);
		helper.setBlock(low, DreadItems.HEARTH_SALT);
		helper.setBlock(low.east(), DreadItems.HEARTH_SALT);
		helper.setBlock(high, DreadItems.HEARTH_SALT);
		helper.assertBlockProperty(low, HearthSaltBlock.EAST, true);
		helper.assertBlockProperty(low, HearthSaltBlock.WEST, false);
		helper.assertBlockProperty(low.east(), HearthSaltBlock.WEST, true);
		helper.assertBlockProperty(low.east(), HearthSaltBlock.EAST, true);
		helper.assertBlockProperty(high, HearthSaltBlock.WEST, true);
		helper.setBlock(high, Blocks.AIR);
		helper.assertBlockProperty(low.east(), HearthSaltBlock.EAST, false);
		helper.setBlock(low.below(), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, low);
		helper.succeed();
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 100)
	public void chimeRingsForAHorrorInRangeAndCalmsDown(GameTestHelper helper) {
		hangChime(helper);
		Mob tarrier = hovering(helper, DreadContent.TARRIER, 22);
		Set<Sway> seen = swaysSeen(helper);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(seen.contains(Sway.LEFT) && seen.contains(Sway.RIGHT), "did not ring, only " + seen);
			helper.assertFalse(seen.contains(Sway.TREMBLING), "trembled for a horror in plain sight");
			helper.assertBlockProperty(CHIME, BoneChimeBlock.WARNED, true);
			tarrier.discard();
		});
		helper.runAfterDelay(80, () -> {
			helper.assertBlockProperty(CHIME, BoneChimeBlock.WARNED, false);
			helper.assertBlockProperty(CHIME, BoneChimeBlock.SWAY, Sway.STILL);
			helper.succeed();
		});
	}

	@GameTest(environment = DAY, padding = APART, maxTicks = 100)
	public void chimeIsStillForCowsAndForHorrorsOutOfRange(GameTestHelper helper) {
		hangChime(helper);
		hovering(helper, EntityTypes.COW, 5);
		hovering(helper, DreadContent.TARRIER, 26);
		Set<Sway> seen = swaysSeen(helper);
		helper.runAfterDelay(60, () -> {
			helper.assertValueEqual(seen, EnumSet.of(Sway.STILL), "how it hung");
			helper.succeed();
		});
	}

	/** It must not ring for a worn one, and must for the same one once it is hurt. */
	@GameTest(environment = DAY, padding = APART, maxTicks = 200)
	public void chimeOnlyTremblesForAWornSemblant(GameTestHelper helper) {
		hangChime(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Semblant semblant = (Semblant) hovering(helper, DreadContent.SEMBLANT, 8);
		semblant.setNoAi(false);
		Set<Sway> seen = swaysSeen(helper);
		helper.runAfterDelay(60, () -> {
			helper.assertValueEqual(seen, EnumSet.of(Sway.STILL, Sway.TREMBLING), "how it hung near a worn Semblant");
			semblant.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 1);
		});
		helper.runAfterDelay(100, () -> {
			helper.assertTrue(seen.contains(Sway.LEFT), "did not ring for its true form");
			finish(helper, player);
		});
	}

	@GameTest
	public void everyHorrorHasItsOwnNote(GameTestHelper helper) {
		Set<Float> notes = new HashSet<>();
		List<EntityType<?>> horrors = List.of(DreadContent.TARRIER, DreadContent.SEMBLANT, DreadContent.UNDERMIRE);
		horrors.forEach(horror -> notes.add(BoneChimeBlock.note(horror)));
		notes.add(BoneChimeBlock.note(EntityTypes.COW));
		helper.assertValueEqual(notes.size(), horrors.size() + 1, "different notes");
		helper.succeed();
	}

	@GameTest(environment = DAY, padding = APART)
	public void chimeFallsWithoutItsRoof(GameTestHelper helper) {
		hangChime(helper);
		helper.setBlock(CHIME.relative(Direction.UP), Blocks.AIR);
		helper.assertBlockPresent(Blocks.AIR, CHIME);
		helper.succeed();
	}

	private static void hangChime(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(CHIME.above(), Blocks.STONE);
		helper.setBlock(CHIME, DreadItems.BONE_CHIME);
	}

	private static Mob hovering(GameTestHelper helper, EntityType<? extends Mob> type, int blocksAway) {
		Mob mob = helper.spawnWithNoFreeWill(type, new Vec3(CHIME.getX() + 0.5 + blocksAway, CHIME.getY(), CHIME.getZ() + 0.5));
		mob.setNoGravity(true);
		return mob;
	}

	private static Set<Sway> swaysSeen(GameTestHelper helper) {
		Set<Sway> seen = EnumSet.noneOf(Sway.class);
		helper.onEachTick(() -> seen.add(helper.getBlockState(CHIME).getValue(BoneChimeBlock.SWAY)));
		return seen;
	}
}
