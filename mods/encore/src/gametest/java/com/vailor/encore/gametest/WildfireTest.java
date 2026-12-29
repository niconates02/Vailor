package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.domain.wildfire.ShieldRing;
import com.vailor.encore.domain.wildfire.WildfireFight;
import com.vailor.encore.domain.wildfire.WildfireFight.Stage;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.wildfire.EmberWave;
import com.vailor.encore.infrastructure.wildfire.FortressGuests;
import com.vailor.encore.infrastructure.wildfire.Wildfire;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.structures.NetherFortressStructure;
import net.minecraft.world.phys.Vec3;

public final class WildfireTest {
	private static final int BETWEEN_BLOWS = 12;

	private static Wildfire onBricks(GameTestHelper helper, double x, double z) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.NETHER_BRICKS);
		return helper.spawn(EncoreContent.WILDFIRE, new Vec3(x, 1, z));
	}

	private static Mob still(GameTestHelper helper, EntityType<? extends Mob> type, double x, double z) {
		Mob mob = helper.spawn(type, new Vec3(x, 1, z));
		mob.setNoAi(true);
		return mob;
	}

	private static void strike(GameTestHelper helper, TestPlayer player, Wildfire wildfire, float damage) {
		wildfire.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), damage);
	}

	/** Even a blow that would kill it ten times over takes one shield and no more. */
	@GameTest(padding = 40, maxTicks = 200)
	public void fourShieldsThenItReelsThenItBleeds(GameTestHelper helper) {
		Wildfire wildfire = onBricks(helper, 1.5, 1.5);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		helper.onEachTick(() -> player.setHealth(player.getMaxHealth()));
		for (int i = 0; i < ShieldRing.COUNT; i++) {
			int broken = i + 1;
			helper.runAfterDelay(20 + i * BETWEEN_BLOWS, () -> {
				strike(helper, player, wildfire, 500);
				check(helper, wildfire.shields() == ShieldRing.COUNT - broken, wildfire.shields() + " shields after " + broken + " blows");
				check(helper, wildfire.getHealth() == wildfire.getMaxHealth(), "Hurt through a shield");
			});
		}
		helper.runAfterDelay(20 + 4 * BETWEEN_BLOWS, () -> {
			check(helper, wildfire.stage() == Stage.STAGGERS, "It does not reel but " + wildfire.stage());
			strike(helper, player, wildfire, 10);
			check(helper, wildfire.getHealth() < wildfire.getMaxHealth(), "Not hurt without shields");
			strike(helper, player, wildfire, 5000);
			check(helper, wildfire.isDeadOrDying() && Scene.has(player, "defeat_wildfire"), "Not dead, or no advancement");
			check(helper, helper.getEntities(EntityTypes.ITEM).stream().anyMatch(item -> item.getItem().is(EncoreContent.EMBER_HEART)), "No heart");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 40)
	public void rainAndCactiDoNotWearDownAShieldButKillDoes(GameTestHelper helper) {
		Wildfire wildfire = onBricks(helper, 3.5, 3.5);
		wildfire.hurtServer(helper.getLevel(), helper.getLevel().damageSources().cactus(), 100);
		check(helper, wildfire.shields() == ShieldRing.COUNT && wildfire.getHealth() == wildfire.getMaxHealth(), "A cactus did it");
		wildfire.kill(helper.getLevel());
		check(helper, wildfire.isDeadOrDying(), "The kill command does not work on it");
		helper.succeed();
	}

	/** Announced for as long as promised, hits who stands, and not a pet that stands by. */
	@GameTest(padding = 40, maxTicks = 300)
	public void theWaveIsAnnouncedAndHitsWhoStandsStill(GameTestHelper helper) {
		Wildfire wildfire = onBricks(helper, 2.5, 2.5);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 5.5);
		Wolf pet = (Wolf) still(helper, EntityTypes.WOLF, 5.5, 2.5);
		pet.tame(player);
		int[] warned = {0};
		helper.onEachTick(() -> {
			boolean wave = !helper.getEntities(EncoreContent.EMBER_WAVE).isEmpty();
			if (wildfire.stage() == Stage.WARNS_OF_WAVE) {
				warned[0]++;
			}
			check(helper, !wave || warned[0] >= WildfireFight.TICKS_TO_WARN_OF_WAVE - 2, "Only " + warned[0] + " ticks of warning");
			check(helper, wave || player.getHealth() == player.getMaxHealth() || player.isOnFire() || warned[0] >= WildfireFight.TICKS_TO_WARN_OF_WAVE - 2, "Hurt by something unannounced");
		});
		helper.succeedWhen(() -> {
			check(helper, player.getHealth() < player.getMaxHealth(), "Not hit");
			check(helper, player.isAlive(), "One wave should not kill");
			check(helper, pet.getHealth() == pet.getMaxHealth(), "The pet was hit");
			wildfire.discard();
			player.leave();
		});
	}

	@GameTest(padding = 40, maxTicks = 300)
	public void aJumpClearsTheWave(GameTestHelper helper) {
		Wildfire wildfire = onBricks(helper, 2.5, 2.5);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 5.5);
		boolean[] jumped = {false};
		helper.onEachTick(() -> {
			for (EmberWave wave : helper.getEntities(EncoreContent.EMBER_WAVE)) {
				double left = Math.hypot(wave.getX() - player.getX(), wave.getZ() - player.getZ()) - wave.tickCount * 0.4;
				if (!jumped[0] && left < 1.8) {
					jumped[0] = true;
					player.jumpFromGround();
				}
			}
		});
		helper.succeedWhen(() -> {
			check(helper, jumped[0] && helper.getEntities(EncoreContent.EMBER_WAVE).isEmpty(), "The wave is not over");
			check(helper, player.getHealth() == player.getMaxHealth(), "Hit in the air");
			wildfire.discard();
			player.leave();
		});
	}

	/** From behind a fence, on protected ground: five shots, all announced, and no fire left behind. */
	@GameTest(padding = 40, maxTicks = 400)
	public void theVolleyIsAnnouncedAndLeavesNoFireOnProtectedGround(GameTestHelper helper) {
		Scene.protect(helper);
		Wildfire wildfire = onBricks(helper, 0.8, 3.5);
		Scene.fill(helper, 2, 1, 0, 2, 1, 7, Blocks.NETHER_BRICK_FENCE);
		TestPlayer player = TestPlayer.join(helper, 7.3, 1, 3.5);
		Set<Integer> shots = new HashSet<>();
		int[] warned = {0};
		helper.onEachTick(() -> {
			if (wildfire.stage() == Stage.WARNS_OF_VOLLEY) {
				warned[0]++;
			}
			helper.getEntities(EntityTypes.SMALL_FIREBALL).stream().map(SmallFireball::getId).forEach(shots::add);
			check(helper, shots.isEmpty() || warned[0] >= WildfireFight.TICKS_TO_WARN_OF_VOLLEY - 2, "Only " + warned[0] + " ticks of warning");
			if (wildfire.stage() == Stage.VOLLEY) {
				Vec3 at = helper.absoluteVec(new Vec3(7.3, 1, helper.getTick() / 5 % 2 == 0 ? 1 : 6.5));
				player.teleportTo(at.x, at.y, at.z);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, shots.size() >= 3 && wildfire.stage() == Stage.STALKS && helper.getEntities(EntityTypes.SMALL_FIREBALL).isEmpty(), shots.size() + " shots so far");
			for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 7, 7, 7)) {
				check(helper, !helper.getBlockState(pos).is(Blocks.FIRE), "Fire at " + pos);
			}
			wildfire.discard();
			player.leave();
		});
	}

	/** Shoots at a player before a wooden wall, who steps aside. */
	private static void volleyAtAWall(GameTestHelper helper, Consumer<Set<Integer>> end) {
		Wildfire wildfire = onBricks(helper, 0.8, 3.5);
		Scene.fill(helper, 2, 1, 0, 2, 1, 7, Blocks.NETHER_BRICK_FENCE);
		Scene.fill(helper, 7, 1, 0, 7, 5, 7, Blocks.OAK_PLANKS);
		TestPlayer player = TestPlayer.join(helper, 5.5, 1, 3.5);
		Set<Integer> shots = new HashSet<>();
		helper.onEachTick(() -> {
			player.setHealth(player.getMaxHealth());
			helper.getEntities(EntityTypes.SMALL_FIREBALL).stream().map(SmallFireball::getId).forEach(shots::add);
			if (wildfire.stage() == Stage.VOLLEY) {
				Vec3 at = helper.absoluteVec(new Vec3(5.5, 1, helper.getTick() / 5 % 2 == 0 ? 1 : 6.5));
				player.teleportTo(at.x, at.y, at.z);
			}
		});
		helper.succeedWhen(() -> {
			end.accept(shots);
			wildfire.discard();
			player.leave();
		});
	}

	private static boolean burns(GameTestHelper helper) {
		return BlockPos.betweenClosedStream(0, 1, 0, 7, 7, 7).anyMatch(pos -> helper.getBlockState(pos).is(Blocks.FIRE));
	}

	@GameTest(padding = 40, maxTicks = 1500)
	public void awayFromGuardedGroundTheVolleySetsAWallAlight(GameTestHelper helper) {
		volleyAtAWall(helper, shots -> check(helper, burns(helper), shots.size() + " shots and no fire"));
	}

	@GameTest(padding = 40, maxTicks = 1500)
	public void onGuardedGroundTheVolleySetsNothingAlight(GameTestHelper helper) {
		Claim claim = Claim.overAll(helper);
		helper.onEachTick(() -> check(helper, !burns(helper), "Fire on somebody's land"));
		volleyAtAWall(helper, shots -> {
			check(helper, claim.asked() >= 3 && helper.getEntities(EntityTypes.SMALL_FIREBALL).isEmpty(), "Only " + claim.asked() + " shots have hit");
			check(helper, claim.asked() <= shots.size(), "Asked " + claim.asked() + " times for " + shots.size() + " shots");
		});
	}

	@GameTest(padding = 40, maxTicks = 200)
	public void blazesFollowItsLead(GameTestHelper helper) {
		Wildfire wildfire = onBricks(helper, 1.5, 1.5);
		// With its back to the player and a wall between, it would never find them alone.
		Blaze blaze = helper.spawn(EntityTypes.BLAZE, new Vec3(1.5, 1, 6.5));
		Scene.fill(helper, 3, 1, 4, 3, 5, 7, Blocks.NETHER_BRICKS);
		Scene.fill(helper, 0, 1, 4, 3, 5, 4, Blocks.NETHER_BRICKS);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 1.5);
		helper.succeedWhen(() -> {
			check(helper, blaze.getTarget() == player, "The blaze does not follow");
			wildfire.discard();
			blaze.discard();
			player.leave();
		});
	}

	/** In a run of its own, because the others of these tests stand within its area. */
	@GameTest(padding = 140, environment = "vailor_encore_test:night")
	public void onlyOneToAFortress(GameTestHelper helper) {
		BlockPos spot = helper.absolutePos(new BlockPos(5, 1, 5));
		check(helper, Wildfire.isAlone(helper.getLevel(), spot), "Another one is near");
		Wildfire wildfire = onBricks(helper, 1.5, 1.5);
		check(helper, !Wildfire.isAlone(helper.getLevel(), spot.offset(100, 0, 0)), "Two in one fortress");
		wildfire.discard();
		var guests = FortressGuests.withWildfire(NetherFortressStructure.FORTRESS_ENEMIES);
		check(helper, guests.unwrap().stream().anyMatch(entry -> entry.value().type() == EncoreContent.WILDFIRE), "Not in fortresses");
		check(helper, guests.unwrap().size() == NetherFortressStructure.FORTRESS_ENEMIES.unwrap().size() + 1, "The others are gone");
		var other = WeightedList.<MobSpawnSettings.SpawnerData>of();
		check(helper, FortressGuests.withWildfire(other) == other, "It lives elsewhere too");
		check(helper, !EncoreContent.WILDFIRE.isAllowedInPeaceful(), "Not even peaceful keeps it away");
		helper.succeed();
	}

	@GameTest(padding = 40)
	public void itRemembersItsShields(GameTestHelper helper) {
		Wildfire wildfire = onBricks(helper, 3.5, 3.5);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		strike(helper, player, wildfire, 10);
		check(helper, Scene.saveAndLoad(helper, wildfire).shields() == ShieldRing.COUNT - 1, "Forgotten");
		wildfire.discard();
		player.leave();
		helper.succeed();
	}

	@GameTest(padding = 24, maxTicks = 80)
	public void theHeartBurnsMonstersAndNobodysPets(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 3.5, 1, 3.5);
		Mob monster = still(helper, EntityTypes.HUSK, 6.5, 3.5);
		Mob hidden = still(helper, EntityTypes.HUSK, 3.5, 6.5);
		Scene.fill(helper, 2, 1, 5, 5, 2, 5, Blocks.STONE);
		Mob villager = still(helper, EntityTypes.VILLAGER, 0.8, 3.5);
		Wolf pet = (Wolf) still(helper, EntityTypes.WOLF, 3.5, 0.8);
		pet.tame(player);
		ItemStack heart = new ItemStack(EncoreContent.EMBER_HEART);
		Scene.hold(player, heart);
		heart.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
		check(helper, player.getMainHandItem().getDamageValue() == 1 && player.getCooldowns().isOnCooldown(player.getMainHandItem()), "It costs nothing");
		helper.runAfterDelay(40, () -> {
			check(helper, monster.getHealth() < monster.getMaxHealth(), "The monster is unharmed");
			check(helper, hidden.getHealth() == hidden.getMaxHealth(), "It went through a wall");
			check(helper, villager.getHealth() == villager.getMaxHealth() && pet.getHealth() == pet.getMaxHealth(), "It burnt a friend");
			check(helper, player.getHealth() == player.getMaxHealth(), "It burnt its owner");
			player.leave();
			helper.succeed();
		});
	}
}
