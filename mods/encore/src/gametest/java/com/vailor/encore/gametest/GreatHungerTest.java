package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.domain.hunger.HungerLife;
import com.vailor.encore.domain.hunger.HungerLife.Stage;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.hunger.GreatHunger;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class GreatHungerTest {
	private static final Vec3 SPOT = new Vec3(3.5, 1, 3.5);
	private static final int STARS = 3;
	private static final int WOUNDED = 5;

	/** Without anyone near, wild monsters vanish. Nobody bites this one. */
	private static TestPlayer onlooker(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		player.setMode(GameType.CREATIVE);
		return player;
	}

	private static GreatHunger inTheGrass(GameTestHelper helper) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		return helper.spawn(EncoreContent.GREAT_HUNGER, SPOT);
	}

	/** As the world makes it: what a test spawns the usual way is marked never to vanish. */
	private static Mob wild(GameTestHelper helper, EntityType<? extends Mob> type) {
		Mob mob = type.create(helper.getLevel(), EntitySpawnReason.NATURAL);
		Vec3 at = helper.absoluteVec(SPOT);
		mob.snapTo(at.x, at.y, at.z, 0, 0);
		mob.setNoAi(true);
		helper.getLevel().addFreshEntity(mob);
		return mob;
	}

	private static ItemEntity drop(GameTestHelper helper, Item item, int count) {
		Vec3 at = helper.absoluteVec(SPOT);
		ItemEntity drop = new ItemEntity(helper.getLevel(), at.x, at.y + 0.1, at.z, new ItemStack(item, count), 0, 0, 0);
		helper.getLevel().addFreshEntity(drop);
		return drop;
	}

	private static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** Lets it swallow three nether stars and a wounded spider, does something to it, and wants all of that back. */
	private static void swallowThen(GameTestHelper helper, Consumer<GreatHunger> end) {
		GreatHunger hunger = inTheGrass(helper);
		TestPlayer onlooker = onlooker(helper);
		drop(helper, Items.NETHER_STAR, STARS);
		Mob spider = wild(helper, EntityTypes.SPIDER);
		spider.setHealth(WOUNDED);
		UUID id = spider.getUUID();
		boolean[] full = {false};
		helper.onEachTick(() -> {
			if (!full[0] && hunger.stomach().creatures() == 1 && !hunger.stomach().things().isEmpty()) {
				full[0] = true;
				check(helper, spider.isRemoved() && lying(helper, Items.NETHER_STAR) == 0, "Swallowed, and yet still there");
				end.accept(hunger);
			}
		});
		helper.succeedWhen(() -> {
			check(helper, full[0], "Nothing swallowed yet");
			check(helper, hunger.isRemoved() || hunger.isDeadOrDying(), "Not gone yet");
			check(helper, lying(helper, Items.NETHER_STAR) == STARS, lying(helper, Items.NETHER_STAR) + " stars came back");
			var back = helper.getEntities(EntityTypes.SPIDER);
			check(helper, back.size() == 1 && back.getFirst().getUUID().equals(id) && back.getFirst().getHealth() == WOUNDED, back.size() + " spiders, or another one");
			for (ItemEntity item : helper.getEntities(EntityTypes.ITEM)) {
				Vec3 at = helper.relativeVec(item.position());
				check(helper, at.y > 0.9 && at.x > 0 && at.x < 8 && at.z > 0 && at.z < 8, "Lost at " + at);
			}
			back.getFirst().discard();
			onlooker.leave();
		});
	}

	@GameTest(padding = 32, maxTicks = 700)
	public void killedItGivesEverythingBack(GameTestHelper helper) {
		swallowThen(helper, hunger -> hunger.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1000));
	}

	@GameTest(padding = 32, maxTicks = 700)
	public void removedByACommandItGivesEverythingBack(GameTestHelper helper) {
		swallowThen(helper, hunger -> hunger.discard());
	}

	@GameTest(padding = 32, maxTicks = 700)
	public void theKillCommandGivesEverythingBack(GameTestHelper helper) {
		swallowThen(helper, hunger -> hunger.kill(helper.getLevel()));
	}

	@GameTest(padding = 32, maxTicks = 900)
	public void inTheVoidItGivesEverythingBackWhereItLastStood(GameTestHelper helper) {
		swallowThen(helper, hunger -> hunger.setPos(hunger.getX(), helper.getLevel().getMinY() - 80, hunger.getZ()));
	}

	/** Thrown into a pool of it: everything comes back on the last dry spot. */
	@GameTest(padding = 32, maxTicks = 1200)
	public void inLavaItGivesEverythingBackWhole(GameTestHelper helper) {
		swallowThen(helper, hunger -> {
			// Its own corner stays dry, and it is thrown into the pool next to it.
			Scene.fill(helper, 6, 0, 0, 7, 0, 7, Blocks.LAVA);
			Vec3 pool = helper.absoluteVec(new Vec3(7, 0.2, 3.5));
			hunger.setHealth(6);
			hunger.setNoAi(true);
			hunger.setPos(pool);
		});
	}

	@GameTest(padding = 32, maxTicks = 500)
	public void thingsThatComeBackInLavaDoNotBurn(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		drop(helper, Items.OAK_LOG, 7);
		long[] died = {0};
		helper.onEachTick(() -> {
			if (died[0] == 0 && !hunger.stomach().things().isEmpty()) {
				died[0] = helper.getTick();
				Scene.fill(helper, 0, 1, 0, 7, 1, 7, Blocks.LAVA);
				hunger.kill(helper.getLevel());
			}
		});
		helper.succeedWhen(() -> {
			check(helper, died[0] > 0 && helper.getTick() > died[0] + 100, "Waiting whether they burn");
			check(helper, lying(helper, Items.OAK_LOG) == 7, "Burnt");
		});
	}

	/** Unloaded, or on its way to another world, it keeps everything, and nothing exists twice. */
	@GameTest(padding = 32, maxTicks = 400)
	public void unloadedItKeepsEverything(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		drop(helper, Items.NETHER_STAR, STARS);
		helper.succeedWhen(() -> {
			check(helper, !hunger.stomach().things().isEmpty(), "Nothing swallowed yet");
			GreatHunger loaded = Scene.saveAndLoad(helper, hunger);
			check(helper, loaded.stomach().things().getFirst().getCount() == STARS, "Forgotten");
			hunger.setRemoved(RemovalReason.UNLOADED_TO_CHUNK);
			check(helper, lying(helper, Items.NETHER_STAR) == 0, "It drops them as well: now there are twice as many");
			helper.getLevel().addFreshEntity(loaded);
			loaded.discard();
			check(helper, lying(helper, Items.NETHER_STAR) == STARS, "The loaded one does not give them back");
		});
	}

	@GameTest(padding = 32, maxTicks = 320)
	public void itSwallowsNobodyWhoMattersToSomeone(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, 0.5, 1, 0.5);
		GreatHunger hunger = inTheGrass(helper);
		Mob named = wild(helper, EntityTypes.SPIDER);
		named.setCustomName(Component.literal("Webster"));
		Mob kept = wild(helper, EntityTypes.SPIDER);
		kept.setPersistenceRequired();
		Mob tied = wild(helper, EntityTypes.SPIDER);
		tied.setLeashedTo(player, true);
		Wolf pet = (Wolf) wild(helper, EntityTypes.WOLF);
		pet.tame(player);
		List<Mob> all = List.of(named, kept, tied, pet, wild(helper, EntityTypes.VILLAGER), wild(helper, EntityTypes.COW), wild(helper, EntityTypes.RABBIT),
				wild(helper, EntityTypes.ZOMBIE_VILLAGER), wild(helper, EntityTypes.IRON_GOLEM), wild(helper, EncoreContent.RASCAL));
		all.forEach(mob -> mob.setPermanentlyInvulnerable(true));
		for (var type : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(GreatHunger.MENU)) {
			check(helper, type.unwrapKey().orElseThrow().identifier().getNamespace().equals("minecraft"), type + " of another mod is on the menu");
		}
		helper.onEachTick(() -> check(helper, hunger.stage() == Stage.LURKS, "It opens its mouth for one of them"));
		helper.runAfterDelay(300, () -> {
			check(helper, all.stream().noneMatch(Mob::isRemoved) && hunger.stomach().creatures() == 0, "Someone is missing");
			all.forEach(Mob::discard);
			hunger.discard();
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 320, environment = "vailor_encore_test:no_griefing")
	public void withoutGriefingItTakesNothing(GameTestHelper helper) {
		takesNothing(helper);
	}

	@GameTest(padding = 32, maxTicks = 320)
	public void onProtectedGroundItTakesNothing(GameTestHelper helper) {
		Scene.protect(helper);
		takesNothing(helper);
	}

	private static void takesNothing(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		TestPlayer onlooker = onlooker(helper);
		drop(helper, Items.NETHER_STAR, STARS);
		Mob spider = wild(helper, EntityTypes.SPIDER);
		helper.runAfterDelay(300, () -> {
			check(helper, lying(helper, Items.NETHER_STAR) == STARS && !spider.isRemoved(), "Swallowed");
			spider.discard();
			hunger.discard();
			onlooker.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 300)
	public void itBitesWhoStaysOnItAndNotWhoStepsOff(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		TestPlayer player = TestPlayer.join(helper, SPOT.x, SPOT.y + 0.5, SPOT.z);
		int[] bites = {0};
		int[] gapes = {0};
		int[] peeks = {0};
		helper.onEachTick(() -> {
			peeks[0] += bites[0] == 0 && hunger.stage() == Stage.PEEKS ? 1 : 0;
			if (hunger.stage() == Stage.GAPES) {
				gapes[0]++;
				if (bites[0] == 1) {
					Vec3 away = helper.absoluteVec(new Vec3(6.8, 1, 6.8));
					player.teleportTo(away.x, away.y, away.z);
				}
			}
			if (bites[0] == 1 && hunger.stage() == Stage.LURKS) {
				// The bite threw it off.
				Vec3 back = helper.absoluteVec(SPOT);
				player.teleportTo(back.x, back.y + 0.5, back.z);
			}
			if (bites[0] == 0 && player.getHealth() < player.getMaxHealth()) {
				check(helper, gapes[0] >= HungerLife.TICKS_TO_GAPE - 2, "Bitten after only " + gapes[0] + " ticks");
				check(helper, peeks[0] >= HungerLife.TICKS_TO_PEEK - 1, "Its eyes were open for only " + peeks[0] + " ticks before");
				bites[0] = 1;
				gapes[0] = 0;
				player.setHealth(player.getMaxHealth());
			}
		});
		helper.succeedWhen(() -> {
			check(helper, bites[0] == 1 && gapes[0] >= HungerLife.TICKS_TO_GAPE - 2 && hunger.stage() == Stage.CHEWS, "Not over yet");
			check(helper, player.getHealth() == player.getMaxHealth(), "Bitten although off it");
			hunger.discard();
			player.leave();
		});
	}

	private static ItemStack enchantedSword(GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
		var enchantments = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		sword.enchant(enchantments.getOrThrow(Enchantments.SHARPNESS), 4);
		sword.enchant(enchantments.getOrThrow(Enchantments.LOOTING), 2);
		return sword;
	}

	@GameTest(padding = 32, maxTicks = 200)
	public void fedOnPurposeItTurnsAnItemIntoItsBook(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		TestPlayer player = TestPlayer.join(helper, 5.8, 1, 3.5);
		ItemStack sword = enchantedSword(helper);
		var wanted = EnchantmentHelper.getEnchantmentsForCrafting(sword);
		Scene.hold(player, sword);
		Scene.use(player, hunger);
		check(helper, player.getMainHandItem().is(Items.DIAMOND_SWORD), "Eaten without sneaking");
		player.sneak(true);
		Scene.use(player, hunger);
		check(helper, player.getMainHandItem().isEmpty() && hunger.stage() == Stage.CHEWS, "Not eaten");
		helper.succeedWhen(() -> {
			ItemStack book = Stream.concat(helper.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem), player.getInventory().getNonEquipmentItems().stream())
					.filter(stack -> stack.is(Items.ENCHANTED_BOOK)).findFirst().orElse(ItemStack.EMPTY);
			check(helper, !book.isEmpty(), "No book yet");
			check(helper, EnchantmentHelper.getEnchantmentsForCrafting(book).equals(wanted), "The wrong book");
			check(helper, Scene.has(player, "feed_great_hunger"), "No advancement");
			hunger.discard();
			check(helper, lying(helper, Items.DIAMOND_SWORD) == 0, "The sword came back as well");
			player.leave();
		});
	}

	@GameTest(padding = 32, maxTicks = 100)
	public void killedWhileChewingItGivesTheMealBack(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		TestPlayer player = TestPlayer.join(helper, 6.8, 1, 6.8);
		Scene.hold(player, enchantedSword(helper));
		player.sneak(true);
		Scene.use(player, hunger);
		helper.runAfterDelay(20, () -> {
			check(helper, player.getMainHandItem().isEmpty(), "Not eaten");
			GreatHunger loaded = Scene.saveAndLoad(helper, hunger);
			check(helper, loaded.stage() == Stage.CHEWS, "Loaded again it forgets to chew");
			hunger.kill(helper.getLevel());
			check(helper, lying(helper, Items.DIAMOND_SWORD) == 1 && lying(helper, Items.ENCHANTED_BOOK) == 0, "The sword is lost");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest(padding = 32, maxTicks = 400)
	public void hurtItGetsUpAndLaterLiesDownAgain(GameTestHelper helper) {
		GreatHunger hunger = inTheGrass(helper);
		float low = hunger.getBbHeight();
		hunger.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1);
		check(helper, hunger.stage() == Stage.WALKS && hunger.getBbHeight() > 2 * low, "It stays down");
		helper.succeedWhen(() -> {
			check(helper, hunger.stage() == Stage.LURKS && hunger.getBbHeight() == low, "Still up");
			hunger.discard();
		});
	}

	@GameTest(padding = 110, environment = "vailor_encore_test:night")
	public void itHidesInSwampsAloneAndNeverOnStone(GameTestHelper helper) {
		for (var swamp : List.of(Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.OLD_GROWTH_PINE_TAIGA)) {
			check(helper, Scene.spawnsIn(helper, EncoreContent.GREAT_HUNGER, MobCategory.CREATURE, swamp), "Not in " + swamp);
		}
		check(helper, !Scene.spawnsIn(helper, EncoreContent.GREAT_HUNGER, MobCategory.CREATURE, Biomes.PLAINS), "In plains too");
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		helper.setBlock(1, 0, 1, Blocks.STONE);
		check(helper, mayAppear(helper, new BlockPos(5, 1, 5)) && !mayAppear(helper, new BlockPos(1, 1, 1)), "The wrong ground");
		GreatHunger hunger = inTheGrass(helper);
		check(helper, !mayAppear(helper, new BlockPos(5, 1, 5)), "Two in one place");
		check(helper, !hunger.removeWhenFarAway(1e6), "It vanishes, and what it swallowed with it");
		hunger.discard();
		helper.succeed();
	}

	private static boolean mayAppear(GameTestHelper helper, BlockPos spot) {
		return GreatHunger.canSpawn(EncoreContent.GREAT_HUNGER, helper.getLevel(), EntitySpawnReason.NATURAL, helper.absolutePos(spot), helper.getLevel().getRandom());
	}
}
