package com.vailor.pack.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.moobloom.GoldenMilk;
import com.vailor.encore.infrastructure.moobloom.Moobloom;
import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.harvest.infrastructure.cooking.HearthpotBlockEntity;
import com.vailor.harvest.infrastructure.cooking.PossibleDishes;
import com.vailor.harvest.infrastructure.cooking.PotRecipe;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.commands.Commands;
import net.minecraft.commands.ParseContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Bee, moobloom, golden milk, golden cheese, young elf: three mods that know nothing of each other but their tags. */
public final class GoldenMilkChainGameTest {
	private static final String YARD = "vailor_pack_test:yard";
	private static final String NIGHT = "vailor_pack_test:night";
	private static final int APART = 80;
	private static final BlockPos FIRE = new BlockPos(16, 1, 16);
	private static final BlockPos POT = FIRE.above();
	private static final BlockPos ONE_NOOK = new BlockPos(13, 1, 3);
	private static final BlockPos OTHER_NOOK = new BlockPos(19, 1, 3);
	/** From here an elf courts, as Household has it. */
	private static final double CONTENT = 0.6;

	/** Each handover by itself, so that a broken one is named. */
	@GameTest
	public void everyLinkFitsTheNext(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ItemStack milk = new ItemStack(GoldenMilk.BUCKET), cheese = new ItemStack(harvest("golden_cheese"));
		helper.assertTrue(milk.is(tag("vailor_harvest", "golden_milk")), "Harvest does not know Encore's golden milk");
		helper.assertFalse(milk.is(ConventionalItemTags.MILK_BUCKETS), "any recipe for milk would swallow it");
		var pot = new PotRecipe.Contents(List.of(milk, new ItemStack(harvest("salt")), milk.copy()));
		ItemStack made = level.recipeAccess().getRecipeFor(CookingContent.HEARTHPOT_COOKING, pot, level).map(recipe -> recipe.value().assemble(pot)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(cheese.getItem()), "the pot makes " + made + " of it");
		helper.assertTrue(PossibleDishes.from(level.getServer().getRecipeManager().getRecipes()).stream().anyMatch(dish -> dish.id().equals("golden_cheese")), "the cookbook hides it");
		helper.assertTrue(cheese.is(tag("vailor_household", "elf_courting_food")), "Household does not know Harvest's golden cheese");
		helper.assertTrue(cheese.is(tag("c", "foods/cheese")), "it is no cheese");
		helper.succeed();
	}

	/** Everything a player would do, by a player's hand. Nobody's state is set: the bees come by themselves and the elves are caught, housed and fed. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 6000)
	public void fromABeeToAYoungElf(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 23, 0, 23)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		// Rain keeps bees at home, and the test world starts with any weather.
		helper.onEachTick(() -> {
			if (level.isRaining()) {
				level.getServer().getCommands().performPrefixedCommand(level.getServer().createCommandSourceStack().withSuppressedOutput(), "weather clear 1d");
			}
		});
		ServerPlayer player = player(helper);

		Elf one = houseElf(helper, player, ONE_NOOK), other = houseElf(helper, player, OTHER_NOOK);
		helper.assertTrue(one.nook().isPresent() && other.nook().isPresent(), "they have no nooks");
		helper.assertTrue(one.spirits().mood() < CONTENT, "one is content as soon as it is caught");
		player.getInventory().add(new ItemStack(Items.BUCKET, 2));

		glassHouse(helper);
		Moobloom moobloom = helper.spawn(EncoreContent.MOOBLOOM, new Vec3(4.5, 1, 4.5));
		bee(helper);
		helper.setBlock(FIRE, Blocks.CAMPFIRE);
		helper.setBlock(POT, CookingContent.HEARTHPOT);

		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(moobloom.isPollinated(), "no bee has been at the moobloom"))
				.thenExecute(() -> {
					milk(helper, player, moobloom);
					helper.assertFalse(moobloom.isPollinated(), "one visit is worth more than one bucket");
					// The first has its nectar and no hive to bring it to.
					bee(helper);
				})
				.thenWaitUntil(() -> helper.assertTrue(moobloom.isPollinated(), "no second bee has been at the moobloom"))
				.thenExecute(() -> {
					milk(helper, player, moobloom);
					helper.assertValueEqual(count(player, GoldenMilk.BUCKET), 2, "golden milk");
					helper.assertValueEqual(count(player, Items.BUCKET), 0, "empty buckets");
					player.getInventory().add(new ItemStack(harvest("salt")));
					for (Item item : List.of(GoldenMilk.BUCKET, harvest("salt"), GoldenMilk.BUCKET)) {
						take(player, item);
						click(helper, player, POT);
						helper.assertTrue(player.getMainHandItem().isEmpty(), item + " did not go into the pot");
					}
				})
				.thenWaitUntil(() -> helper.assertValueEqual(helper.getBlockEntity(POT, HearthpotBlockEntity.class).portions(), 2, "cheeses in the pot"))
				.thenExecute(() -> {
					// Two buckets, then two cheeses.
					for (int i = 0; i < 4; i++) {
						click(helper, player, POT);
						putAway(player);
					}
					helper.assertValueEqual(count(player, Items.BUCKET), 2, "buckets back");
					helper.assertValueEqual(count(player, harvest("golden_cheese")), 2, "golden cheese");
				})
				.thenWaitUntil(() -> helper.assertTrue(one.spirits().mood() >= CONTENT && other.spirits().mood() >= CONTENT, "not content: " + one.spirits() + ", " + other.spirits()))
				.thenExecute(() -> {
					helper.assertValueEqual(elves(helper).size(), 2, "elves before");
					for (Elf elf : List.of(one, other)) {
						take(player, harvest("golden_cheese"));
						use(player, elf);
						helper.assertTrue(player.getMainHandItem().isEmpty(), elf.getPlainTextName() + " does not take the cheese");
					}
				})
				.thenWaitUntil(() -> helper.assertValueEqual(elves(helper).size(), 3, "elves"))
				.thenExecute(() -> {
					Elf young = elves(helper).stream().filter(elf -> elf != one && elf != other).findFirst().orElseThrow();
					helper.assertTrue(young.isYoung() && young.isOwnedBy(player) && !young.wearsShackles(), "it is no young one of this house");
					helper.assertValueEqual(count(player, harvest("golden_cheese")), 0, "cheese left");
					helper.assertValueEqual(count(player, Items.BUCKET), 2, "buckets left");
				})
				.thenIdle(100)
				.thenExecute(() -> {
					helper.assertValueEqual(elves(helper).size(), 3, "elves a while later");
					level.getServer().getPlayerList().remove(player);
				})
				.thenSucceed();
	}

	/** The words of the commands, that is. What the pictures show, only a picture can tell. */
	@GameTest
	public void theGoldenPhotoCommandsAreUnderstood(GameTestHelper helper) {
		Path file = Path.of("../../../../harvest/art/photo-commands-golden.txt");
		Commands commands = helper.getLevel().getServer().getCommands();
		var source = helper.getLevel().getServer().createCommandSourceStack();
		List<String> lines;
		try {
			lines = Files.readAllLines(file).stream().filter(line -> !line.isBlank() && !line.startsWith("#")).toList();
		} catch (IOException e) {
			throw helper.assertionException("cannot read " + file.toAbsolutePath());
		}
		helper.assertTrue(lines.size() > 15, "only " + lines.size() + " commands");
		for (String line : lines) {
			try {
				commands.parseBox().parse(line, ParseContext.of(source)).unpack();
			} catch (CommandSyntaxException e) {
				throw helper.assertionException(line + ": " + e.getMessage());
			}
		}
		helper.succeed();
	}

	// ---- What the player does

	/** Caught with shackles, given a nook under a roof with a light, and a loaf of bread. */
	private static Elf houseElf(GameTestHelper helper, ServerPlayer player, BlockPos at) {
		ServerLevel level = helper.getLevel();
		for (int dx = -1; dx <= 1; dx++) {
			helper.setBlock(at.offset(dx, 3, 0), Blocks.OAK_PLANKS);
			helper.setBlock(at.offset(dx, 3, 1), Blocks.OAK_PLANKS);
		}
		helper.setBlock(at.east(), Blocks.TORCH);
		Vec3 spot = helper.absoluteVec(Vec3.atBottomCenterOf(at.south(3)));
		player.teleportTo(spot.x, spot.y, spot.z + 1.5);
		// It looks north, so the nook opens to the south, towards it.
		player.setYRot(180);
		Elf elf = HouseholdContent.ELF.create(level, EntitySpawnReason.COMMAND);
		elf.snapTo(spot.x, spot.y, spot.z, 0, 0);
		elf.finalizeSpawn(level, level.getCurrentDifficultyAt(elf.blockPosition()), EntitySpawnReason.COMMAND, null);
		helper.assertTrue(level.addFreshEntity(elf), "there is no elf");
		hold(player, new ItemStack(HouseholdContent.SHACKLES));
		use(player, elf);
		helper.assertTrue(elf.wearsShackles() && elf.isOwnedBy(player), "it is not caught");
		hold(player, new ItemStack(HouseholdContent.NOOK));
		click(helper, player, at.below());
		helper.assertTrue(elf.isHoused(), "it does not move into the nook");
		hold(player, new ItemStack(Items.BREAD));
		use(player, elf);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "it does not eat");
		return elf;
	}

	private static void milk(GameTestHelper helper, ServerPlayer player, Moobloom moobloom) {
		player.teleportTo(moobloom.getX() + 1, moobloom.getY(), moobloom.getZ());
		take(player, Items.BUCKET);
		use(player, moobloom);
		helper.assertTrue(player.getMainHandItem().is(GoldenMilk.BUCKET), "the moobloom gave " + player.getMainHandItem());
		putAway(player);
	}

	private static void use(ServerPlayer player, Entity on) {
		player.interactOn(on, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	private static void click(GameTestHelper helper, ServerPlayer player, BlockPos on) {
		BlockPos pos = helper.absolutePos(on);
		player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
	}

	private static void hold(ServerPlayer player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	/** One of these, out of the bag into the empty hand. */
	private static void take(ServerPlayer player, Item item) {
		putAway(player);
		int slot = player.getInventory().findSlotMatchingItem(new ItemStack(item));
		hold(player, slot < 0 ? ItemStack.EMPTY : player.getInventory().removeItem(slot, 1));
	}

	/** Out of the hand into the back of the bag, or the next thing taken would push it out. */
	private static void putAway(ServerPlayer player) {
		var bag = player.getInventory();
		ItemStack held = player.getMainHandItem().copyAndClear();
		for (int slot = 9; slot < 36 && !held.isEmpty(); slot++) {
			if (bag.getItem(slot).isEmpty()) {
				bag.setItem(slot, held);
				return;
			}
		}
	}

	private static int count(ServerPlayer player, Item item) {
		return player.getInventory().countItem(item);
	}

	// ---- Where it happens

	/** So that neither bee nor moobloom strays. On stone the moobloom leaves no dandelion for a bee to prefer. */
	private static void glassHouse(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 8, 6, 8)) {
			if (pos.getX() % 8 == 0 || pos.getZ() % 8 == 0 || pos.getY() == 6) {
				helper.setBlock(pos, Blocks.GLASS);
			}
		}
	}

	private static void bee(GameTestHelper helper) {
		Bee bee = helper.spawn(EntityTypes.BEE, new Vec3(2.5, 3, 2.5));
		bee.setPersistenceRequired();
	}

	private static List<Elf> elves(GameTestHelper helper) {
		return new ArrayList<>(helper.getLevel().getEntitiesOfClass(Elf.class, helper.getBounds().inflate(16), Elf::isAlive));
	}

	private static TagKey<Item> tag(String mod, String name) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(mod, name));
	}

	private static Item harvest(String name) {
		return BuiltInRegistries.ITEM.getOptional(HarvestMod.id(name)).orElseThrow(() -> new IllegalArgumentException(name));
	}

	private static ServerPlayer player(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "cheesemaker"), false);
		var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}
}
