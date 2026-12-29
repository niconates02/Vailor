package com.vailor.kingdom.infrastructure.ui;

import com.vailor.kingdom.domain.realm.Decree;
import com.vailor.kingdom.domain.realm.Decrees;
import com.vailor.kingdom.infrastructure.person.ShopFront;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.Post;
import com.vailor.kingdom.domain.person.Deed;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Rank;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.person.Temper;
import com.vailor.kingdom.domain.realm.Defence;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.block.PatrolPostBlock;
import com.vailor.kingdom.infrastructure.building.Charters;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.person.Bells;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.realm.Feasting;
import com.vailor.kingdom.infrastructure.realm.Founding;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Named;
import com.vailor.kingdom.infrastructure.work.Repairs;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.phys.Vec3;

/**
 * {@code /realm}: what the buttons of {@link Screens} do. Anyone may run it, so every part of it
 * checks that the player rules the place and stands near enough to touch it.
 */
public final class RealmCommand {
	private static final double REACH = 10;
	private static final double CALLING_DISTANCE = 16;
	/** Trading ends when the customer is further off than this. */
	private static final double COUNTER = 8;
	private static final SimpleCommandExceptionType NO_REALM = error("command.no_realm");
	private static final SimpleCommandExceptionType NOT_HERE = error("command.not_here");
	private static final SimpleCommandExceptionType NO_SHOP = error("command.no_shop");
	private static final SimpleCommandExceptionType NOBODY = error("command.nobody");

	private static final double HEARTHSIDE = 16;

	private RealmCommand() {
	}

	private static SimpleCommandExceptionType error(String key) {
		return new SimpleCommandExceptionType(Texts.text(key));
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> register(dispatcher));
	}

	private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("realm")
				.executes(c -> {
					Screens.realm(player(c), ruled(c));
					return 1;
				})
				.then(Commands.literal("found").then(Commands.argument("at", BlockPosArgument.blockPos())
						.then(Commands.argument("name", StringArgument.greedyString()).executes(RealmCommand::found))))
				.then(Commands.literal("charter").then(Commands.argument("at", BlockPosArgument.blockPos())
						.then(Commands.argument("kind", IdentifierArgument.id()).executes(RealmCommand::charter))))
				.then(Commands.literal("rename")
						.executes(c -> {
							Screens.rename(player(c), ruled(c));
							return 1;
						})
						.then(Commands.argument("name", StringArgument.greedyString()).executes(RealmCommand::rename)))
				.then(Commands.literal("colour")
						.executes(c -> {
							ruled(c);
							Screens.colour(player(c));
							return 1;
						})
						.then(Commands.argument("colour", StringArgument.word()).executes(RealmCommand::recolour)))
				.then(Commands.literal("building").then(Commands.argument("charter", BlockPosArgument.blockPos()).executes(RealmCommand::building)))
				.then(Commands.literal("shop").executes(RealmCommand::shop))
				.then(Commands.literal("bell").executes(RealmCommand::bell))
				.then(Commands.literal("decree")
						.executes(c -> {
							Screens.decrees(player(c), ruled(c));
							return 1;
						})
						.then(Commands.argument("decree", StringArgument.word()).executes(RealmCommand::decree)))
				.then(Commands.literal("feast").executes(RealmCommand::feast))
				.then(Commands.literal("book").executes(RealmCommand::book))
				.then(Commands.literal("stores").executes(c -> {
					Screens.stores(player(c), ruled(c));
					return 1;
				}))
				.then(Commands.literal("keep")
						.executes(c -> {
							Screens.keep(player(c), ruled(c));
							return 1;
						})
						.then(Commands.argument("item", ItemArgument.item())
								.then(Commands.argument("amount", IntegerArgument.integer(0, Screens.MOST_KEPT)).executes(RealmCommand::keep))))
				.then(building("repair", (town, building) -> building.repair(Repairs.missing(level(town), building))))
				.then(building("accept", (town, building) -> {
					building.settled(List.copyOf(building.repairs()));
					Repairs.accept(level(town), building);
				}))
				.then(Commands.literal("herd").then(Commands.argument("building", UuidArgument.uuid())
						.then(Commands.argument("animals", IntegerArgument.integer(2, 64)).executes(c -> {
							Town town = ruled(c);
							building(c, town).keepHerd(IntegerArgument.getInteger(c, "animals"));
							town.changed();
							return 1;
						}))))
				.then(Commands.literal("person").then(person()))
				.then(Commands.literal("invite").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.executes(c -> invite(c, 1))
						.then(Commands.argument("people", IntegerArgument.integer(1, 40))
								.executes(c -> invite(c, IntegerArgument.getInteger(c, "people")))))
				.then(Commands.literal("patrol").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
						.then(Commands.argument("at", BlockPosArgument.blockPos()).then(Commands.argument("route", IntegerArgument.integer(1, Defence.ROUTES))
								.executes(RealmCommand::patrol))))
				.then(Commands.literal("wish").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c -> {
					Town town = ruled(c);
					ServerPlayer player = player(c);
					return town.bodies().stream().filter(body -> body.level() == player.level() && !body.isDown())
							.sorted(Comparator.comparingDouble(player::distanceTo)).anyMatch(Settler::askForSomething) ? 1 : 0;
				}))
				.then(Commands.literal("friends").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c -> pair(c, true)))
				.then(Commands.literal("quarrel").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(c -> pair(c, false)))
				.then(Commands.literal("veterans").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(RealmCommand::veterans)));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, UUID> person() {
		return Commands.argument("who", UuidArgument.uuid())
				.then(order("follow", (player, town, settler, subject) -> settler.askedTo("follow", player, subject::follow)))
				.then(order("wait", (player, town, settler, subject) -> settler.askedTo("wait", player, () ->
						subject.waitAt(Spots.of(settler.blockPosition())))))
				.then(order("home", (player, town, settler, subject) -> settler.askedTo("go_home", player, subject::dismiss)))
				.then(order("disarm", (player, town, settler, subject) -> settler.disarm(player)))
				.then(order("rest", (player, town, settler, subject) -> {
					subject.excuse();
					settler.showWhoTheyAre();
					settler.reconsider();
				}))
				.then(Commands.literal("route").then(Commands.argument("route", IntegerArgument.integer(0, Defence.ROUTES)).executes(c -> {
					Town town = ruled(c);
					Settler settler = called(c, town);
					Subject subject = town.realm().subject(settler.subjectId()).orElseThrow(NOBODY::create);
					subject.walkRoute(IntegerArgument.getInteger(c, "route"));
					town.changed();
					Screens.person(player(c), town, settler, subject);
					return 1;
				})))
				.then(Commands.literal("post").then(Commands.argument("building", UuidArgument.uuid())
						.then(Commands.argument("post", StringArgument.word()).executes(RealmCommand::assign))));
	}

	private static Building building(CommandContext<CommandSourceStack> c, Town town) throws CommandSyntaxException {
		return town.realm().building(UuidArgument.getUuid(c, "building")).orElseThrow(NOT_HERE::create);
	}

	private static ServerLevel level(Town town) throws CommandSyntaxException {
		ServerLevel level = town.level();
		if (level == null) {
			throw NOT_HERE.create();
		}
		return level;
	}

	@FunctionalInterface
	private interface Change {
		void make(Town town, Building building) throws CommandSyntaxException;
	}

	/** Something done to a building from its charter's screen. */
	private static LiteralArgumentBuilder<CommandSourceStack> building(String name, Change change) {
		return Commands.literal(name).then(Commands.argument("building", UuidArgument.uuid()).executes(c -> {
			Town town = ruled(c);
			change.make(town, building(c, town));
			town.changed();
			town.bodies().forEach(Settler::reconsider);
			player(c).sendSystemMessage(Texts.text("building." + name));
			return 1;
		}));
	}

	@FunctionalInterface
	private interface Order {
		void give(ServerPlayer player, Town town, Settler settler, Subject subject);
	}

	private static LiteralArgumentBuilder<CommandSourceStack> order(String name, Order order) {
		return Commands.literal(name).executes(c -> {
			Town town = ruled(c);
			Settler settler = called(c, town);
			order.give(player(c), town, settler, town.realm().subject(settler.subjectId()).orElseThrow(NOBODY::create));
			town.changed();
			return 1;
		});
	}

	// ----

	private static ServerPlayer player(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		return c.getSource().getPlayerOrException();
	}

	private static Town ruled(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		return Realms.ruledBy(c.getSource().getServer(), player(c).getUUID()).orElseThrow(NO_REALM::create);
	}

	/** Someone of the realm who is close enough to hear, and able to answer. */
	private static Settler called(CommandContext<CommandSourceStack> c, Town town) throws CommandSyntaxException {
		ServerPlayer player = player(c);
		return town.body(UuidArgument.getUuid(c, "who")).filter(body -> body.level() == player.level()
				&& body.distanceTo(player) <= CALLING_DISTANCE && !body.isDown()).orElseThrow(NOBODY::create);
	}

	private static BlockPos within(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		BlockPos pos = BlockPosArgument.getBlockPos(c, "at");
		if (player(c).position().distanceTo(Vec3.atCenterOf(pos)) > REACH) {
			throw NOT_HERE.create();
		}
		return pos;
	}

	private static int found(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		return Founding.found(player(c).level(), within(c), player(c), StringArgument.getString(c, "name")) ? 1 : 0;
	}

	private static int charter(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		var kind = IdentifierArgument.getId(c, "kind");
		// Our own kinds go by their short names, which the game reads as its own.
		String id = kind.getNamespace().equals("minecraft") ? kind.getPath() : kind.toString();
		return Charters.fillIn(player(c).level(), within(c), player(c), id) ? 1 : 0;
	}

	/** What using the charter does, for when it is hard to click. */
	private static int building(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		BlockPos pos = BlockPosArgument.getBlockPos(c, "charter");
		Town town = ruled(c);
		if (player(c).position().distanceTo(Vec3.atCenterOf(pos)) > REACH || player(c).level() != level(town)
				|| town.realm().buildingAt(Spots.of(pos)).isEmpty()) {
			throw NOT_HERE.create();
		}
		Charters.used(player(c).level(), pos, player(c));
		return 1;
	}

	/** Rings the nearest bell, as using it would. */
	private static int bell(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = player(c);
		Town town = ruled(c);
		BlockPos bell = Bells.near(player.level(), town, player.blockPosition(), (int) COUNTER).orElseThrow(NOT_HERE::create);
		((BellBlock) player.level().getBlockState(bell).getBlock()).attemptToRing(player, player.level(), bell, null);
		Bells.rungByRuler(town, player, bell);
		return 1;
	}

	/** Proclaims a decree, or takes it back. Only from the hall with the throne in it. */
	private static int decree(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = player(c);
		Town town = ruled(c);
		Decree decree = Decree.of(StringArgument.getString(c, "decree")).orElseThrow(NOT_HERE::create);
		Building hall = town.realm().throne().orElse(null);
		if (hall == null) {
			player.sendSystemMessage(Texts.text("decree.no_throne"));
			return 0;
		}
		if (player.level() != town.level() || !hall.survey().bounds().grow(1).contains(Spots.of(player.blockPosition()))) {
			player.sendSystemMessage(Texts.text("decree.in_the_hall"));
			return 0;
		}
		Decrees decrees = town.realm().decrees();
		boolean stood = decrees.standing().contains(decree);
		if (stood) {
			decrees.repeal(decree);
		} else if (!decrees.proclaim(decree)) {
			player.sendSystemMessage(Texts.text("decree.enough", Decrees.MOST));
			return 0;
		}
		town.changed();
		player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1, stood ? 0.8F : 1.2F);
		player.sendSystemMessage(Texts.text(stood ? "decree.repealed" : "decree.proclaimed", Texts.decree(decree), Texts.aboutDecree(decree)));
		town.bodies().forEach(Settler::reconsider);
		return 1;
	}

	/** Calls everyone to the hearth, where the ruler has to be too. */
	private static int feast(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = player(c);
		Town town = ruled(c);
		if (player.level() != town.level() || !town.hearth().closerToCenterThan(player.position(), HEARTHSIDE)) {
			player.sendSystemMessage(Texts.text("feast.at_the_hearth"));
			return 0;
		}
		Optional<Component> refused = Feasting.call(player.level(), town);
		refused.ifPresent(player::sendSystemMessage);
		return refused.isPresent() ? 0 : 1;
	}

	/** Asks the nearest shopkeeper to trade, if one is there and open. */
	private static int shop(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = player(c);
		Town town = ruled(c);
		if (town.bodies().stream().filter(body -> body.level() == player.level() && body.distanceTo(player) < COUNTER)
				.sorted(Comparator.comparingDouble(player::distanceTo)).anyMatch(body -> body.sellTo(player))) {
			return 1;
		}
		Building shop = town.realm().buildings().stream().filter(place -> place.kind().equals("shop") && place.isSound())
				.filter(place -> Spots.pos(place.charter()).closerToCenterThan(player.position(), 2 * COUNTER)).findFirst().orElseThrow(NO_SHOP::create);
		player.sendSystemMessage(ShopFront.whyNobodyServes(town, shop).orElseGet(() -> Texts.text("shop.busy")));
		return 0;
	}

	private static int rename(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Town town = ruled(c);
		String name = Founding.tidy(StringArgument.getString(c, "name"));
		if (name.isEmpty()) {
			return 0;
		}
		town.realm().rename(name);
		town.changed();
		player(c).sendSystemMessage(Texts.text("hearth.renamed", name));
		return 1;
	}

	private static int recolour(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Town town = ruled(c);
		String colour = StringArgument.getString(c, "colour");
		if (!Screens.COLOURS.contains(colour)) {
			return 0;
		}
		town.realm().recolour(colour);
		town.changed();
		town.bodies().forEach(Settler::showWhoTheyAre);
		return 1;
	}

	private static int book(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = player(c);
		ruled(c);
		if (player.getInventory().contains(stack -> stack.is(KingdomContent.REALM_BOOK))) {
			player.sendSystemMessage(Texts.text("book.you_have_one"), true);
			return 0;
		}
		player.handleExtraItemsCreatedOnUse(new ItemStack(KingdomContent.REALM_BOOK));
		return 1;
	}

	private static int assign(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Town town = ruled(c);
		Settler settler = called(c, town);
		Subject subject = town.realm().subject(settler.subjectId()).orElseThrow(NOBODY::create);
		Building building = town.realm().building(UuidArgument.getUuid(c, "building")).orElseThrow(NOT_HERE::create);
		String id = StringArgument.getString(c, "post");
		Post post = KingdomData.current().kinds().get(building.kind()).post(id).orElseThrow(NOT_HERE::create);
		if (!town.realm().givePost(subject, new Subject.Job(building.id(), post.id(), true), post.places())) {
			return 0;
		}
		town.settle(level(town));
		settler.showWhoTheyAre();
		settler.reconsider();
		player(c).sendSystemMessage(Texts.text("took_post", town.nameOf(subject), Texts.aPost(post.id())));
		return 1;
	}

	private static int keep(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Town town = ruled(c);
		ItemStack item = ItemArgument.getItem(c, "item").createItemStack(1);
		int amount = IntegerArgument.getInteger(c, "amount");
		town.realm().keep(Named.id(item.getItem()), amount);
		town.goodsMoved();
		town.changed();
		town.bodies().forEach(Settler::reconsider);
		player(c).sendSystemMessage(amount == 0 ? Texts.text("keep.nothing", item.getHoverName()) : Texts.text("keep.set", amount, item.getHoverName()));
		return 1;
	}

	/** Puts up a patrol post, and sends every guard without a route along it. For trying things out. */
	private static int patrol(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Town town = ruled(c);
		BlockPos at = BlockPosArgument.getLoadedBlockPos(c, "at");
		int route = IntegerArgument.getInteger(c, "route");
		if (Realms.at(c.getSource().getLevel(), at).filter(here -> here == town).isEmpty()) {
			return 0;
		}
		c.getSource().getLevel().setBlockAndUpdate(at, KingdomContent.PATROL_POST.defaultBlockState().setValue(PatrolPostBlock.ROUTE, route));
		town.realm().defence().put(Spots.of(at), route);
		town.realm().subjects().stream().filter(who -> who.route() == 0 && town.postOf(who).filter(post -> post.work().way().equals("patrol")).isPresent())
				.forEach(who -> who.walkRoute(route));
		town.changed();
		return 1;
	}

	/** Gives the watch the service of a recruit, a guard, a sergeant and a captain in turn. For trying things out. */
	private static int veterans(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		Town town = ruled(c);
		int next = 0;
		for (Settler body : town.bodies()) {
			Subject who = body.subject().orElseThrow(NOBODY::create);
			if (town.postOf(who).filter(Post::fights).isPresent()) {
				who.served(Rank.values()[next++ % Rank.values().length].earnedBy());
				body.showWhoTheyAre();
			}
		}
		town.changed();
		return next;
	}

	/** Makes the two nearest people the best of friends, or gives them something to fall out over. For trying things out. */
	private static int pair(CommandContext<CommandSourceStack> c, boolean friends) throws CommandSyntaxException {
		Town town = ruled(c);
		ServerPlayer player = player(c);
		// Those on guard have no time for it.
		List<Settler> near = town.bodies().stream().filter(body -> body.level() == player.level() && !body.isDown() && !body.isFighter())
				.sorted(Comparator.comparingDouble(player::distanceTo)).limit(2).toList();
		if (near.size() < 2) {
			throw NOBODY.create();
		}
		Subject one = near.getFirst().subject().orElseThrow(NOBODY::create), other = near.getLast().subject().orElseThrow(NOBODY::create);
		if (friends) {
			for (int i = 0; i < 12; i++) {
				one.bonds().happened(other.id(), Deed.SHARED_MEAL, 2, Temper.ORDINARY);
				other.bonds().happened(one.id(), Deed.SHARED_MEAL, 2, Temper.ORDINARY);
			}
		} else {
			return near.getFirst().fallOutWith(near.getLast()) ? 1 : 0;
		}
		// Lonely people talk.
		for (Subject who : List.of(one, other)) {
			who.setNeeds(new Needs(0.9, 0.9, 0, 1, 0.9));
		}
		near.forEach(Settler::reconsider);
		town.changed();
		return 1;
	}

	/** For testing and showing: people come at once, whether or not there is room for them. */
	private static int invite(CommandContext<CommandSourceStack> c, int people) throws CommandSyntaxException {
		Town town = ruled(c);
		ServerLevel level = town.level();
		int came = 0;
		for (int i = 0; level != null && i < people; i++) {
			came += town.newcomer(level).isPresent() ? 1 : 0;
		}
		return came;
	}
}
