package com.vailor.guide.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.vailor.guide.domain.Book;
import com.vailor.guide.domain.Chapter;
import com.vailor.guide.domain.Page;
import com.vailor.guide.domain.Plan;
import com.vailor.guide.infrastructure.Gift;
import com.vailor.guide.infrastructure.GuideItem;
import com.vailor.guide.infrastructure.Library;
import com.vailor.guide.infrastructure.OpenBook;
import com.vailor.guide.infrastructure.ShownCreature;
import com.vailor.guide.infrastructure.ShownRecipe;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.IntStream;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The guide in a game with every mod it writes about. */
public final class GuideGameTest {
	private static ServerPlayer join(MinecraftServer server, GameTestHelper helper, UUID id) {
		var cookie = CommonListenerCookie.createInitial(new GameProfile(id, "reader"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		server.getPlayerList().loadPlayerData(new NameAndId(cookie.gameProfile()))
				.ifPresent(tag -> player.load(TagValueInput.create(ProblemReporter.DISCARDING, server.registryAccess(), tag)));
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	private static int guides(ServerPlayer player) {
		return player.getInventory().countItem(GuideItem.GUIDE);
	}

	private static List<ItemEntity> laidAt(ServerPlayer player) {
		return player.level().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(2), item -> item.getItem().is(GuideItem.GUIDE));
	}

	/** Runs in one tick, because the game rule is the same for every test. */
	@GameTest
	public void everybodyGetsItOnce(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		GameRules rules = helper.getLevel().getGameRules();
		UUID id = UUID.randomUUID();
		ServerPlayer player = join(server, helper, id);
		helper.assertValueEqual(guides(player), 1, "guides after the first visit");
		player.getInventory().clearContent();
		player = server.getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
		helper.assertValueEqual(guides(player), 0, "guides after a death");
		server.getPlayerList().remove(player);
		player = join(server, helper, id);
		helper.assertValueEqual(guides(player), 0, "guides after coming back");
		server.getPlayerList().remove(player);

		UUID other = UUID.randomUUID();
		try {
			rules.set(Gift.GIVES_GUIDE, false, server);
			player = join(server, helper, other);
			helper.assertValueEqual(guides(player), 0, "guides when the rule is off");
			for (int slot = 0; slot < 36; slot++) {
				player.getInventory().setItem(slot, new ItemStack(Items.STONE, 64));
			}
			// They come back to where they left, which is in this test and not at the edge of what is loaded.
			player.setPos(Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 1, 1))));
			server.getPlayerList().remove(player);
		} finally {
			rules.set(Gift.GIVES_GUIDE, true, server);
		}
		player = join(server, helper, other);
		helper.assertValueEqual(guides(player), 0, "guides in a full inventory");
		helper.assertValueEqual(player.getInventory().countItem(Items.STONE), 36 * 64, "stones");
		helper.assertValueEqual(laidAt(player).size(), 1, "guides at the feet");
		laidAt(player).forEach(Entity::discard);
		server.getPlayerList().remove(player);
		helper.succeed();
	}

	private static int run(ServerPlayer player, String command) throws CommandSyntaxException {
		CommandSourceStack source = player.createCommandSourceStack();
		return player.level().getServer().getCommands().parseBox().parse(command, ParseContext.of(source)).unpack().executeAll(source, (context, success, result) -> { });
	}

	@GameTest
	public void theCommandIsForEverybodyAndKnowsItsChapters(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		ServerPlayer player = join(server, helper, UUID.randomUUID());
		try {
			for (Chapter chapter : Library.book().chapters()) {
				helper.assertValueEqual(run(player, "guide " + chapter.id()), 1, "answer to /guide " + chapter.id());
			}
		} catch (CommandSyntaxException e) {
			helper.fail("the command says " + e.getMessage());
		}
		boolean refused = false;
		try {
			run(player, "guide nonsense");
		} catch (CommandSyntaxException e) {
			refused = true;
		}
		helper.assertTrue(refused, "a chapter that is not there was opened");
		server.getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest
	public void twoCanReadAtOnceAndKeepTheirBooks(GameTestHelper helper) {
		MinecraftServer server = helper.getLevel().getServer();
		List<ServerPlayer> readers = List.of(join(server, helper, UUID.randomUUID()), join(server, helper, UUID.randomUUID()));
		for (ServerPlayer reader : readers) {
			reader.setItemInHand(InteractionHand.MAIN_HAND, GuideItem.GUIDE.getDefaultInstance());
			reader.getMainHandItem().use(reader.level(), reader, InteractionHand.MAIN_HAND);
			helper.assertTrue(reader.getMainHandItem().is(GuideItem.GUIDE), "the book was used up");
		}
		helper.assertTrue(OpenBook.on(readers.get(0), "wilds").at().equals("wilds") && OpenBook.on(readers.get(1), "").at().isEmpty(), "they read the same page");
		readers.forEach(server.getPlayerList()::remove);
		helper.succeed();
	}

	@GameTest
	public void everythingInTheBookIsInTheGame(GameTestHelper helper) {
		List<String> wrong = new ArrayList<>();
		Book book = Library.book();
		helper.assertValueEqual(book.chapters().size(), Library.written().size(), "chapters");
		for (Chapter chapter : Library.written()) {
			mods(chapter.needs(), chapter.id(), wrong);
			items(List.of(chapter.icon()), chapter.id(), wrong);
			for (Page page : chapter.pages()) {
				String where = chapter.id() + "/" + page.id();
				mods(page.needs(), where, wrong);
				items(page.items(), where, wrong);
				if (page.kind() == Page.Kind.PLAN) {
					blocks(helper, page.plan(), where, wrong);
				}
				if (!page.station().isEmpty()) {
					items(List.of(page.station()), where, wrong);
				}
				if (page.kind() == Page.Kind.CREATURE) {
					creature(helper, page.creature(), where, wrong);
				}
				if (page.kind() == Page.Kind.RECIPE && helper.getLevel().getServer().getRecipeManager()
						.byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(page.recipe()))).isEmpty()) {
					wrong.add(where + ": no recipe " + page.recipe());
				}
			}
		}
		helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		helper.succeed();
	}

	/** It is there, and what the page says of its looks makes it another one than it would be without. */
	private static void creature(GameTestHelper helper, String written, String where, List<String> wrong) {
		ShownCreature shown = ShownCreature.read(written);
		if (!shown.isKnown()) {
			wrong.add(where + ": no creature " + written);
		} else if (!shown.data().isEmpty()) {
			ShownCreature plain = new ShownCreature(shown.type(), new CompoundTag());
			CompoundTag one = saved(helper, shown);
			// Some are born with looks chosen by chance, so one birth of each proves nothing.
			boolean always = IntStream.range(0, 20).allMatch(i -> one.equals(saved(helper, shown)));
			boolean anyway = IntStream.range(0, 20).allMatch(i -> one.equals(saved(helper, plain)));
			if (!always || anyway) {
				wrong.add(where + ": nothing comes of " + written);
			}
		}
	}

	/** The same creature on two pages: on its feet, and as a mound from the first moment. */
	@GameTest
	public void theMoundInTheBookIsLow(GameTestHelper helper) {
		helper.assertTrue(height(helper, "stonewake/swamp_golem") > 2, "the swamp golem does not stand");
		helper.assertTrue(height(helper, "stonewake/mound") < 1, "the mound stands");
		helper.succeed();
	}

	private static float height(GameTestHelper helper, String address) {
		Book book = Library.book();
		Page page = book.leaf(book.find(address).orElseThrow()).page();
		return ShownCreature.read(page.creature()).born(helper.getLevel()).orElseThrow().getBbHeight();
	}

	private static CompoundTag saved(GameTestHelper helper, ShownCreature shown) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		shown.born(helper.getLevel()).orElseThrow().saveWithoutId(output);
		CompoundTag all = output.buildResult();
		// Each one is born with a number and a turn of its own.
		all.remove("UUID");
		all.remove("Rotation");
		return all;
	}

	private static BlockState state(GameTestHelper helper, String written) {
		try {
			return BlockStateParser.parseForBlock(helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK), written, false).blockState();
		} catch (CommandSyntaxException e) {
			throw helper.assertionException("the book names " + written + ": " + e.getMessage());
		}
	}

	private static void blocks(GameTestHelper helper, Plan plan, String where, List<String> wrong) {
		for (String written : plan.key().values()) {
			try {
				state(helper, written);
			} catch (RuntimeException e) {
				wrong.add(where + ": " + e.getMessage());
			}
		}
	}

	private static void items(Collection<String> items, String where, List<String> wrong) {
		items.stream().filter(item -> !BuiltInRegistries.ITEM.containsKey(Identifier.parse(item))).forEach(item -> wrong.add(where + ": no item " + item));
	}

	private static void mods(Collection<String> mods, String where, List<String> wrong) {
		mods.stream().filter(mod -> !FabricLoader.getInstance().isModLoaded(mod)).forEach(mod -> wrong.add(where + ": no mod " + mod));
	}

	/** What a client is sent arrives whole, and every recipe has things in it, a result and a place. */
	@GameTest
	public void recipesReachTheReader(GameTestHelper helper) {
		ServerPlayer player = join(helper.getLevel().getServer(), helper, UUID.randomUUID());
		OpenBook sent = OpenBook.on(player, "wilds");
		RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
		OpenBook.CODEC.encode(wire, sent);
		OpenBook come = OpenBook.CODEC.decode(wire);
		var context = SlotDisplayContext.fromLevel(helper.getLevel());
		Set<String> drawn = sent.recipes().keySet();
		helper.assertTrue(!drawn.isEmpty() && come.recipes().keySet().equals(drawn) && come.mods().equals(sent.mods()) && come.at().equals("wilds"), "something was lost on the way");
		List<String> wrong = new ArrayList<>();
		for (Book.Leaf leaf : Library.book().leaves()) {
			if (leaf.page() == null || leaf.page().kind() != Page.Kind.RECIPE) {
				continue;
			}
			ShownRecipe recipe = come.recipes().get(leaf.page().recipe());
			if (recipe == null) {
				wrong.add(leaf.address() + " was not sent");
			} else {
				int rows = (recipe.slots().size() + recipe.width() - 1) / recipe.width();
				boolean things = recipe.slots().stream().anyMatch(slot -> !slot.resolveForStacks(context).isEmpty());
				boolean known = recipe.slots().stream().allMatch(slot -> slot instanceof SlotDisplay.Empty || !slot.resolveForStacks(context).isEmpty());
				boolean place = !leaf.page().station().isEmpty() || !recipe.station().resolveForStacks(context).isEmpty();
				if (!things || !known || !place || recipe.width() > 3 || rows > 3 || recipe.result().resolveForStacks(context).isEmpty()) {
					wrong.add(leaf.address() + " cannot be drawn: " + recipe);
				}
			}
		}
		helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}
}
