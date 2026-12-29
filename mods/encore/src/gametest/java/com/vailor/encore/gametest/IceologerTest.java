package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.iceologer.IceFall.Stage;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.iceologer.ConjuredIce;
import com.vailor.encore.infrastructure.iceologer.Iceologer;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class IceologerTest {
	private static final double WALK = 0.216;
	private static final int REACTION = 8;

	private static Iceologer onSnow(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SNOW_BLOCK);
		Iceologer iceologer = helper.spawn(EncoreContent.ICEOLOGER, new Vec3(1.5, 1, 1.5));
		iceologer.setPersistenceRequired();
		return iceologer;
	}

	private static @Nullable ConjuredIce ice(GameTestHelper helper) {
		return helper.getEntities(EncoreContent.CONJURED_ICE).stream().findFirst().orElse(null);
	}

	private static List<BlockState> blocks(GameTestHelper helper) {
		List<BlockState> all = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 7, 7)) {
			all.add(helper.getBlockState(pos));
		}
		return all;
	}

	@GameTest(padding = 32, maxTicks = 600)
	public void whoStandsStillIsHitAndNothingElse(GameTestHelper helper) {
		Iceologer iceologer = onSnow(helper);
		helper.setBlock(5, 1, 7, Blocks.GLASS);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 5.5);
		LivingEntity stand = helper.spawn(EntityTypes.ARMOR_STAND, new Vec3(5.5, 1, 5.8));
		Mob ally = helper.spawn(EntityTypes.VINDICATOR, new Vec3(5.8, 1, 5.5));
		ally.setNoAi(true);
		List<BlockState> before = blocks(helper);
		helper.succeedWhen(() -> {
			check(helper, player.getHealth() < player.getMaxHealth(), "Not hit");
			check(helper, player.isAlive(), "One hit should not kill");
			check(helper, ice(helper) == null, "The ice is still there");
			check(helper, stand.isAlive() && ally.getHealth() == ally.getMaxHealth(), "It broke an armor stand or hit an ally");
			check(helper, blocks(helper).equals(before), "The ice changed blocks");
			iceologer.discard();
			player.leave();
		});
	}

	/** From when the ice stops, waits as long as a slow player would and then walks. */
	@GameTest(padding = 32, maxTicks = 600)
	public void aWalkGetsYouOutFromUnderIt(GameTestHelper helper) {
		Iceologer iceologer = onSnow(helper);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 6.5);
		int[] warned = {0};
		boolean[] fell = {false};
		helper.onEachTick(() -> {
			ConjuredIce ice = ice(helper);
			if (ice == null || ice.stage() != Stage.LOCKS && ice.stage() != Stage.FALLS) {
				return;
			}
			fell[0] |= ice.stage() == Stage.FALLS;
			if (++warned[0] > REACTION && helper.relativeVec(player.position()).x > 2.5) {
				player.setPos(player.position().add(-WALK, 0, 0));
			}
		});
		helper.succeedWhen(() -> {
			check(helper, fell[0] && ice(helper) == null, "It has not fallen yet");
			check(helper, player.getHealth() == player.getMaxHealth(), "Hit although it walked away");
			check(helper, Scene.has(player, "dodge_iceologer"), "No advancement for the dodge");
			iceologer.discard();
			player.leave();
		});
	}

	@GameTest(padding = 32, maxTicks = 500)
	public void aLowRoofIsShelter(GameTestHelper helper) {
		Iceologer iceologer = onSnow(helper);
		Scene.fill(helper, 3, 4, 3, 7, 4, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 5.5);
		helper.onEachTick(() -> check(helper, ice(helper) == null, "Ice under a roof"));
		helper.runAfterDelay(400, () -> {
			check(helper, iceologer.getTarget() == player, "It never went for the player");
			iceologer.discard();
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 600)
	public void killingItBreaksTheIce(GameTestHelper helper) {
		Iceologer iceologer = onSnow(helper);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 5.5);
		boolean[] killed = {false};
		helper.onEachTick(() -> {
			ConjuredIce ice = ice(helper);
			if (ice != null && ice.stage() == Stage.HANGS && !killed[0]) {
				killed[0] = true;
				iceologer.kill(helper.getLevel());
			}
		});
		helper.succeedWhen(() -> {
			check(helper, killed[0] && ice(helper) == null, "The ice outlives its maker");
			check(helper, player.getHealth() == player.getMaxHealth(), "It fell all the same");
			player.leave();
		});
	}

	@GameTest(padding = 32)
	public void itKeepsOutOfRaids(GameTestHelper helper) {
		Iceologer iceologer = onSnow(helper);
		iceologer.setCanJoinRaid(true);
		check(helper, !iceologer.canJoinRaid() && !iceologer.canJoinPatrol(), "It would join");
		for (int i = 0; i < 200; i++) {
			iceologer.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(iceologer.blockPosition()), EntitySpawnReason.NATURAL, null);
		}
		check(helper, iceologer.getItemBySlot(EquipmentSlot.HEAD).isEmpty() && !iceologer.isPatrolLeader(), "It carries the banner");
		iceologer.discard();
		helper.succeed();
	}

	private static boolean pitchCamp(GameTestHelper helper) {
		var camp = helper.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE)
				.getOrThrow(ResourceKey.create(Registries.FEATURE, EncoreMod.id("iceologer_camp"))).value();
		return camp.place(helper.getLevel(), helper.getLevel().getChunkSource().getGenerator(), helper.getLevel().getRandom(), helper.absolutePos(new BlockPos(4, 1, 4)));
	}

	@GameTest(padding = 40, skyAccess = true)
	public void aCampHasATentAFireAndItsPeople(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SNOW_BLOCK);
		check(helper, pitchCamp(helper), "No camp on level ground");
		check(helper, helper.getBlockState(new BlockPos(4, 1, 3)).is(Blocks.CAMPFIRE), "No fire");
		BarrelBlockEntity barrel = helper.getBlockEntity(new BlockPos(6, 1, 4), BarrelBlockEntity.class);
		barrel.unpackLootTable(null);
		check(helper, !barrel.isEmpty(), "The barrel is empty");
		List<? extends Mob> people = java.util.stream.Stream.of(EncoreContent.ICEOLOGER, EntityTypes.VINDICATOR, EntityTypes.PILLAGER)
				.flatMap(type -> helper.getEntities(type).stream()).map(Mob.class::cast).toList();
		check(helper, people.size() == 3 && people.stream().allMatch(Mob::isPersistenceRequired), people.size() + " people in the camp");
		people.forEach(person -> check(helper, helper.getLevel().noCollision(person), person + " stands in a wall"));
		people.forEach(Mob::discard);
		helper.succeed();
	}

	@GameTest(padding = 40, skyAccess = true)
	public void noCampOnACliff(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SNOW_BLOCK);
		Scene.fill(helper, 1, 1, 1, 2, 4, 7, Blocks.STONE);
		List<BlockState> before = blocks(helper);
		check(helper, !pitchCamp(helper) && blocks(helper).equals(before), "A camp on a cliff");
		helper.succeed();
	}

	@GameTest(padding = 110, maxTicks = 100, skyAccess = true, environment = "vailor_encore_test:night")
	public void itLivesOnColdPeaksAlone(GameTestHelper helper) {
		for (var peak : List.of(Biomes.SNOWY_SLOPES, Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS)) {
			check(helper, Scene.spawnsIn(helper, EncoreContent.ICEOLOGER, MobCategory.MONSTER, peak), "Not in " + peak);
		}
		check(helper, !Scene.spawnsIn(helper, EncoreContent.ICEOLOGER, MobCategory.MONSTER, Biomes.PLAINS), "Not only on cold peaks");
		check(helper, !EncoreContent.ICEOLOGER.isAllowedInPeaceful(), "Not even peaceful keeps it away");
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.SNOW_BLOCK);
		BlockPos spot = helper.absolutePos(new BlockPos(3, 1, 3));
		helper.runAfterDelay(20, () -> {
			check(helper, mayAppear(helper, spot), "It cannot appear at night");
			Iceologer other = onSnow(helper);
			check(helper, !mayAppear(helper, spot), "Two on one mountain");
			other.discard();
			helper.succeed();
		});
	}

	/** Often enough that the luck in the light rule does not matter. */
	private static boolean mayAppear(GameTestHelper helper, BlockPos spot) {
		for (int i = 0; i < 200; i++) {
			if (SpawnPlacements.checkSpawnRules(EncoreContent.ICEOLOGER, helper.getLevel(), EntitySpawnReason.NATURAL, spot, helper.getLevel().getRandom())) {
				return true;
			}
		}
		return false;
	}
}
