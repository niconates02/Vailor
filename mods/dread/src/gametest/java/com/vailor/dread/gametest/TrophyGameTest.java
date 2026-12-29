package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.floor;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.StalkPhase;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Semblant;
import com.vailor.dread.infrastructure.Tarrier;
import com.vailor.dread.infrastructure.Undermire;
import com.vailor.dread.infrastructure.trophy.BorrowedCloak;
import com.vailor.dread.infrastructure.trophy.CortegeLantern;
import com.vailor.dread.infrastructure.trophy.WatchingLens;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The trophies, tried on the creatures they come from. Same rooms and players as {@link DreadGameTest}. */
public final class TrophyGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final int APART = 64;
	/** Within the 48 blocks at which they notice a player, and beyond the half of it that a cloak leaves. */
	private static final int FAR = 27;

	@GameTest(environment = NIGHT, padding = APART)
	public void trophiesAreForPlayersOnly(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Map<EntityType<? extends Mob>, Item> trophies = Map.of(DreadContent.TARRIER, DreadItems.AMBER_EYE,
				DreadContent.SEMBLANT, DreadItems.BORROWED_HIDE, DreadContent.UNDERMIRE, DreadItems.MIRE_HEART);
		ServerLevel level = helper.getLevel();
		trophies.forEach((type, trophy) -> {
			Mob fallen = helper.spawn(type, new Vec3(4.5, 1, 4.5));
			fallen.hurtServer(level, level.damageSources().genericKill(), 10_000);
			helper.assertFalse(fallen.isAlive(), type + " survived");
			helper.assertValueEqual(drops(helper).size(), 0, "drops of a " + type + " no player killed");
			Mob slain = helper.spawn(type, new Vec3(4.5, 1, 4.5));
			slain.hurtServer(level, level.damageSources().playerAttack(player), 10_000);
			helper.assertFalse(slain.isAlive(), type + " survived a player");
			List<ItemEntity> drops = drops(helper);
			helper.assertValueEqual(drops.size(), 1, "drops of a " + type + " a player killed");
			helper.assertTrue(drops.getFirst().getItem().is(trophy), type + " dropped " + drops.getFirst().getItem());
			drops.getFirst().discard();
		});
		finish(helper, player);
	}

	@GameTest
	public void everythingHereCanBeCraftedAndIsInTheRecipeBook(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		for (String made : List.of("watching_lens", "borrowed_cloak", "hushed_boots", "bone_chime", "hearth_salt", "door_bar", "steadfast_candle", "night_book")) {
			var key = ResourceKey.create(Registries.RECIPE, DreadMod.id(made));
			helper.assertTrue(server.getRecipeManager().byKey(key).isPresent(), "no recipe for " + made);
			var unlock = server.getAdvancements().get(DreadMod.id("recipes/" + made));
			helper.assertTrue(unlock != null && unlock.value().rewards().recipes().contains(key), "nothing unlocks " + made);
		}
		helper.succeed();
	}

	/** The creature turns its real head. A wall ends it, and so does turning away. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void lensFindsAWatchingTarrier(GameTestHelper helper) {
		findsWatcher(helper, DreadContent.TARRIER);
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void lensFindsAStaringSemblant(GameTestHelper helper) {
		findsWatcher(helper, DreadContent.SEMBLANT);
	}

	private static void findsWatcher(GameTestHelper helper, EntityType<? extends Mob> type) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Mob watcher = cell(helper, type, 20, 1);
		// The barrier round the test room is as good as a wall to them.
		for (BlockPos pos : BlockPos.betweenClosed(8, 1, 1, 18, 4, 1)) {
			helper.setBlock(pos, Blocks.AIR);
		}
		faceAwayFrom(player, watcher.position());
		ServerLevel level = helper.getLevel();
		ChunkPos beyondTheRoom = ChunkPos.containing(watcher.blockPosition());
		level.setChunkForced(beyondTheRoom.x(), beyondTheRoom.z(), true);
		// It starts to live when its chunk is ready, and then turns its head first and its body after it.
		helper.runAfterDelay(140, () -> {
			level.setChunkForced(beyondTheRoom.x(), beyondTheRoom.z(), false);
			helper.assertTrue(WatchingLens.isLookingAt(watcher, player), "missed it after " + watcher.tickCount + " ticks, head at "
					+ watcher.getYHeadRot() + " and " + watcher.getXRot());
			watcher.setNoAi(true);
			float yaw = watcher.getYHeadRot();
			watcher.setYHeadRot(yaw + 90);
			helper.assertFalse(WatchingLens.isLookingAt(watcher, player), "found it looking elsewhere");
			watcher.setYHeadRot(yaw);
			helper.assertTrue(WatchingLens.isLookingAt(watcher, player), "lost it");
			for (int y = 1; y <= 4; y++) {
				helper.setBlock(new BlockPos(3, y, 1), Blocks.STONE);
			}
			helper.assertFalse(WatchingLens.isLookingAt(watcher, player), "found it through a wall");
			finish(helper, player);
		});
	}

	/** It turns towards a noise, and has nothing to look with. */
	@GameTest(environment = NIGHT, padding = APART)
	public void lensDoesNotShowTheBlindUndermire(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Mob tarrier = helper.spawnWithNoFreeWill(DreadContent.TARRIER, new Vec3(5.5, 1, 1.5));
		Mob undermire = helper.spawnWithNoFreeWill(DreadContent.UNDERMIRE, new Vec3(5.5, 1, 1.5));
		for (Mob mob : List.of(tarrier, undermire)) {
			mob.setYHeadRot(90);
			mob.setYRot(90);
			mob.setXRot(0);
		}
		helper.assertTrue(WatchingLens.isLookingAt(tarrier, player), "missed a Tarrier in the same place");
		helper.assertFalse(WatchingLens.isLookingAt(undermire, player), "says the blind one looks");
		finish(helper, player);
	}

	/** The game's own fleeing, asked many times over, because it also needs to find somewhere to go. */
	@GameTest(environment = NIGHT, padding = APART)
	public void animalsDoNotFleeTheCloakButStillFollowFood(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		PathfinderMob rabbit = helper.spawn(EntityTypes.RABBIT, new Vec3(3.5, 1, 3.5));
		rabbit.setOnGround(true);
		helper.assertTrue(flees(rabbit), "a rabbit should flee a bare player");
		wear(player, EquipmentSlot.CHEST, DreadItems.BORROWED_CLOAK);
		helper.assertFalse(flees(rabbit), "fled a cloaked player");
		helper.assertTrue(TargetingConditions.forNonCombat().range(10).test(helper.getLevel(), rabbit, player), "would not follow food");
		finish(helper, player);
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void monstersNoticeTheCloakAtHalfTheDistance(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new Vec3(6.5, 1, 1.5));
		TargetingConditions within8 = TargetingConditions.forCombat().range(8);
		helper.assertTrue(within8.test(helper.getLevel(), zombie, player), "did not notice a bare player");
		wear(player, EquipmentSlot.CHEST, DreadItems.BORROWED_CLOAK);
		helper.assertFalse(within8.test(helper.getLevel(), zombie, player), "noticed the cloak from 5 of 8 blocks");
		zombie.setPos(helper.absoluteVec(new Vec3(4.5, 1, 1.5)));
		helper.assertTrue(within8.test(helper.getLevel(), zombie, player), "did not notice the cloak from 3 of 8 blocks");
		finish(helper, player);
	}

	/** It notices the same player from the same place as soon as the cloak is off. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void aTarrierNoticesTheCloakLaterToo(GameTestHelper helper) {
		Tarrier[] tarrier = new Tarrier[1];
		noticesCloakLater(helper, DreadContent.TARRIER, tarrier, () -> tarrier[0].stalk().phase() == StalkPhase.WATCHING);
	}

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void aSemblantNoticesTheCloakLaterToo(GameTestHelper helper) {
		Semblant[] semblant = new Semblant[1];
		noticesCloakLater(helper, DreadContent.SEMBLANT, semblant, () -> semblant[0].disguise().isStaring());
	}

	/** One at a time: no two of them ever go for the same player. */
	@SuppressWarnings("unchecked")
	private static <T extends Mob> void noticesCloakLater(GameTestHelper helper, EntityType<T> type, T[] horror, BooleanSupplier noticed) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		wear(player, EquipmentSlot.CHEST, DreadItems.BORROWED_CLOAK);
		horror[0] = (T) cell(helper, type, FAR, 1);
		ServerLevel level = helper.getLevel();
		ChunkPos beyondTheRoom = ChunkPos.containing(horror[0].blockPosition());
		level.setChunkForced(beyondTheRoom.x(), beyondTheRoom.z(), true);
		faceAwayFrom(player, horror[0].position());
		helper.runAfterDelay(60, () -> {
			helper.assertTrue(horror[0].tickCount > 20, "has not lived yet");
			helper.assertFalse(noticed.getAsBoolean(), "noticed a cloaked player");
			player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
		});
		helper.runAfterDelay(90, () -> {
			helper.assertTrue(noticed.getAsBoolean(), "did not notice a bare player");
			level.setChunkForced(beyondTheRoom.x(), beyondTheRoom.z(), false);
			finish(helper, player);
		});
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void strikingSpoilsTheCloakForAMinute(GameTestHelper helper) {
		floor(helper);
		ServerLevel level = helper.getLevel();
		ServerPlayer player = survivalPlayer(helper, 0);
		wear(player, EquipmentSlot.CHEST, DreadItems.BORROWED_CLOAK);
		Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, new Vec3(4.5, 1, 4.5));
		cow.hurtServer(level, level.damageSources().fall(), 1);
		helper.assertTrue(BorrowedCloak.disguises(player), "spoiled by a cow's own fall");
		cow.damageCooldownTime = 0;
		cow.hurtServer(level, level.damageSources().playerAttack(player), 1);
		helper.assertFalse(BorrowedCloak.disguises(player), "still works after a blow");
		pass(player, 59 * 20);
		helper.assertFalse(BorrowedCloak.disguises(player), "back too soon");
		pass(player, 2 * 20);
		helper.assertTrue(BorrowedCloak.disguises(player), "not back after a minute");
		cow.damageCooldownTime = 0;
		Arrow arrow = new Arrow(level, player, new ItemStack(Items.ARROW), null);
		cow.hurtServer(level, level.damageSources().arrow(arrow, player), 10_000);
		helper.assertFalse(cow.isAlive(), "the cow survived");
		helper.assertFalse(BorrowedCloak.disguises(player), "still works after a kill from afar");
		finish(helper, player);
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void anUndermireDoesNotHearHushedBoots(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 0);
		wear(player, EquipmentSlot.FEET, DreadItems.HUSHED_BOOTS);
		Undermire undermire = helper.spawn(DreadContent.UNDERMIRE, new Vec3(4.5, 1, 1.5));
		List<Holder<GameEvent>> feet = List.of(GameEvent.STEP, GameEvent.SWIM, GameEvent.SPLASH, GameEvent.HIT_GROUND);
		for (Holder<GameEvent> event : feet) {
			player.gameEvent(event);
			helper.assertValueEqual(undermire.lurk().certainty(), 0.0, "certainty after " + event.getRegisteredName());
		}
		player.gameEvent(GameEvent.BLOCK_PLACE);
		double hands = undermire.lurk().certainty();
		helper.assertTrue(hands > 0, "boots should not silence hands");
		player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
		for (Holder<GameEvent> event : feet) {
			undermire.discard();
			undermire = helper.spawn(DreadContent.UNDERMIRE, new Vec3(4.5, 1, 1.5));
			player.gameEvent(event);
			helper.assertTrue(undermire.lurk().certainty() > 0, "did not hear bare feet: " + event.getRegisteredName());
		}
		finish(helper, player);
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void theCortegeGiftIsALanternThatCanBeCarried(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper, 0);
		ServerLevel level = helper.getLevel();
		var table = level.getServer().reloadableRegistries()
				.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, DreadMod.id("gameplay/cortege_gift")));
		List<ItemStack> gift = table.getRandomItems(new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, player.position())
				.withParameter(LootContextParams.THIS_ENTITY, player).create(LootContextParamSets.GIFT));
		helper.assertValueEqual(gift.size(), 1, "gifts");
		helper.assertFalse(CortegeLantern.isCarriedBy(player), "carries nothing yet");
		player.setItemSlot(EquipmentSlot.OFFHAND, gift.getFirst());
		helper.assertTrue(CortegeLantern.isCarriedBy(player), "does not count in the off hand");
		finish(helper, player);
	}

	private static boolean flees(PathfinderMob animal) {
		var goal = new AvoidEntityGoal<>(animal, Player.class, 8, 1, 1);
		for (int i = 0; i < 200; i++) {
			if (goal.canUse()) {
				return true;
			}
		}
		return false;
	}

	/** Test players do not tick, so time passes for their items here. */
	private static void pass(ServerPlayer player, int ticks) {
		for (int i = 0; i < ticks; i++) {
			player.getCooldowns().tick();
		}
	}

	static void wear(LivingEntity wearer, EquipmentSlot slot, Item item) {
		wearer.setItemSlot(slot, new ItemStack(item));
	}

	/** One creature, free to turn and to think, behind glass it cannot leave. */
	private static Mob cell(GameTestHelper helper, EntityType<? extends Mob> type, int x, int z) {
		BlockPos stand = new BlockPos(x, 1, z);
		helper.setBlock(stand.below(), Blocks.STONE);
		for (int y = 0; y < 4; y++) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				helper.setBlock(stand.relative(side).above(y), Blocks.GLASS);
			}
		}
		return helper.spawn(type, new Vec3(x + 0.5, 1, z + 0.5));
	}

	private static List<ItemEntity> drops(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(new BlockPos(4, 1, 4))).inflate(8));
	}
}
