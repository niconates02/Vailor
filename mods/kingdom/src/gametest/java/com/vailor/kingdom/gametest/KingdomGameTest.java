package com.vailor.kingdom.gametest;

import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.realm.Alarm;
import com.vailor.kingdom.infrastructure.ui.Texts;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import static com.vailor.kingdom.gametest.TestTown.APART;
import static com.vailor.kingdom.gametest.TestTown.DAY;
import static com.vailor.kingdom.gametest.TestTown.FIELD;
import static com.vailor.kingdom.gametest.TestTown.HEARTH;

import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.block.HearthstoneBlock;
import com.vailor.kingdom.infrastructure.building.Charters;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.save.RealmStore;
import com.vailor.kingdom.infrastructure.ui.RealmBook;
import com.vailor.kingdom.infrastructure.ui.Screens;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundShowDialogPacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Founding a realm, losing its hearthstone and keeping it across a save. */
public final class KingdomGameTest {
	@GameTest
	public void loads(GameTestHelper helper) {
		helper.assertTrue(FabricLoader.getInstance().isModLoaded(KingdomMod.MOD_ID), "kingdom should be loaded");
		helper.succeed();
	}

	@GameTest
	public void everythingPeopleAreMadeOfLoads(GameTestHelper helper) {
		KingdomData data = KingdomData.current();
		helper.assertTrue(data.traits().size() >= 16, "traits: " + data.traits().size());
		helper.assertTrue(data.kinds().keySet().containsAll(List.of("home", "farm", "guard_post")), "kinds: " + data.kinds().keySet());
		helper.assertTrue(data.settlers().isPresent(), "no names to give");
		helper.succeed();
	}

	/** The way a player does it: put the stone down, type a name. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true)
	public void placingAHearthstoneAndNamingItFoundsARealm(GameTestHelper helper) {
		TestTown.field(helper);
		ServerPlayer player = TestTown.player(helper, new Vec3(22.5, 1, 24.5));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KingdomContent.HEARTHSTONE));
		TestTown.useOnTop(helper, player, HEARTH.below());
		helper.assertBlockProperty(HEARTH, HearthstoneBlock.LIT, false);
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(player.createCommandSourceStack(),
				"realm found " + TestTown.at(helper.absolutePos(HEARTH)) + " Alder's Rest");
		Realm realm = RealmStore.of(server).ruledBy(player.getUUID()).orElseThrow();
		helper.assertValueEqual(realm.name(), "Alder's Rest", "name");
		helper.assertBlockProperty(HEARTH, HearthstoneBlock.LIT, true);
		helper.assertTrue(player.getInventory().contains(stack -> stack.is(KingdomContent.REALM_BOOK)), "no realm book was given");
		RealmStore.of(server).disband(realm);
		server.getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1160)
	public void losingTheHearthstoneLosesNothingElse(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 2);
		t.ready(() -> {
			var body = t.settle(new BlockPos(20, 1, 20), "brave");
			helper.destroyBlock(HEARTH);
			t.after(25, () -> {
				helper.assertFalse(t.town.realm().isLit(), "the realm does not know its hearthstone is gone");
				helper.assertValueEqual(t.town.realm().population(), 1, "people");
				helper.assertValueEqual(t.town.realm().buildings().size(), 1, "buildings");
				t.ruler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KingdomContent.HEARTHSTONE));
				TestTown.useOnTop(helper, t.ruler, new BlockPos(28, 0, 30));
			});
			t.after(50, () -> {
				helper.assertTrue(t.town.realm().isLit(), "a new hearthstone on the land did not light the realm");
				helper.assertValueEqual(t.town.hearth(), helper.absolutePos(new BlockPos(28, 1, 30)), "hearth");
				helper.assertFalse(body.isRemoved(), "someone is missing");
				t.finish();
			});
		});
	}

	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true)
	public void twoRealmsCannotShareLand(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		ServerPlayer other = TestTown.player(helper, new Vec3(40.5, 1, 40.5));
		other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KingdomContent.HEARTHSTONE));
		TestTown.useOnTop(helper, other, new BlockPos(42, 0, 42));
		helper.assertBlockNotPresent(KingdomContent.HEARTHSTONE, new BlockPos(42, 1, 42));
		helper.assertTrue(Realms.ruledBy(helper.getLevel().getServer(), other.getUUID()).isEmpty(), "a second realm was founded on the same land");
		other.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(KingdomContent.CHARTER));
		helper.setBlock(new BlockPos(42, 1, 42), Blocks.OAK_PLANKS);
		t.home(4, 4, 1);
		helper.assertFalse(Charters.fillIn(helper.getLevel(), helper.absolutePos(new BlockPos(5, 2, 8)), other, "farm"),
				"someone else filled in a charter here");
		helper.getLevel().getServer().getPlayerList().remove(other);
		t.finish();
	}

	/** The whole store goes through the format it is saved in, and comes back the same. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1100)
	public void aTownSurvivesSavingAndLoading(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		t.home(4, 4, 2);
		t.farm(30, 4);
		t.ready(() -> {
			t.settle(new BlockPos(20, 1, 20), "brave", "hates_rain");
			t.settle(new BlockPos(20, 1, 22), "shy_not_a_trait");
			t.command("realm keep minecraft:wheat 32");
			t.town.togglePrivate(helper.getLevel(), helper.absolutePos(TestTown.barrel(30, 4)));
			t.town.realm().ledger().made("minecraft:bread", 3, t.town.now());
			Subject armed = t.town.realm().subjects().iterator().next();
			armed.served(armed.service().beat().rescued());
			armed.walkRoute(2);
			t.town.realm().defence().put(new Spot(1, 2, 3), 2);
			t.town.realm().defence().put(new Spot(4, 5, 6), 2);
			t.town.realm().defence().raise(Alarm.rung(t.town.now(), "Someone", new Spot(7, 8, 9), new Spot(1, 1, 1), "a husk").oneBeaten());
			t.after(30, () -> {
				var ops = helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
				Tag saved = RealmStore.codec().encodeStart(ops, RealmStore.of(helper.getLevel().getServer())).getOrThrow();
				RealmStore loaded = RealmStore.codec().parse(ops, saved).getOrThrow();
				helper.assertValueEqual(RealmStore.codec().encodeStart(ops, loaded).getOrThrow(), saved, "the saved town");
				Realm realm = loaded.realm(t.town.realm().id()).orElseThrow();
				helper.assertValueEqual(realm.population(), 2, "people");
				helper.assertValueEqual(realm.buildings().size(), 2, "buildings");
				for (Subject who : realm.subjects()) {
				helper.assertTrue(who.bed() != null, "a bed was lost");
				helper.assertTrue(who.memories().strongest(Memory.Kind.ARRIVED).isPresent(), "memories were lost: " + who.memories().all());
			}
				Building home = realm.buildings().stream().filter(building -> building.kind().equals("home")).findFirst().orElseThrow();
				helper.assertTrue(home.survey().style() != null, "how the home is built was lost");
				helper.assertTrue(realm.buildings().stream().filter(building -> building.kind().equals("farm")).allMatch(building -> building.survey().style() == null), "a field was judged");
				helper.assertFalse(new RealmBook(t.town).pages().isEmpty(), "the book is empty");
				helper.assertValueEqual(realm.keeps(), Map.of("minecraft:wheat", 32), "goods to keep");
				helper.assertValueEqual(realm.privateChests(), t.town.realm().privateChests(), "private chests");
				helper.assertValueEqual(realm.ledger().today().made(), Map.of("minecraft:bread", 3), "made today");
				helper.assertTrue(realm.buildings().stream().allMatch(building -> building.blueprint() != null || building.kind().equals("farm")), "a blueprint was lost");

				helper.assertValueEqual(realm.defence().route(2), List.of(new Spot(1, 2, 3), new Spot(4, 5, 6)), "the patrol route");
				helper.assertValueEqual(realm.defence().alarm(), t.town.realm().defence().alarm(), "the alarm");
				Subject back = realm.subject(armed.id()).orElseThrow();
				helper.assertValueEqual(back.service(), armed.service(), "deeds on watch");
				helper.assertValueEqual(back.route(), 2, "their route");

				// As the second version wrote it, before there was anything to defend with, and then the first.
				CompoundTag second = ((CompoundTag) saved).copy();
				helper.assertTrue(strip(second, Set.of("defence", "service", "route", "built")) >= 3, "nothing to take out: " + second);
				Realm unarmed = RealmStore.codec().parse(ops, second).getOrThrow().realm(realm.id()).orElseThrow();
				helper.assertValueEqual(unarmed.population(), 2, "people in a world of the second version");
				helper.assertValueEqual(unarmed.keeps(), Map.of("minecraft:wheat", 32), "goods to keep in a world of the second version");
				helper.assertTrue(unarmed.defence().stops().isEmpty() && !unarmed.defence().isAlarmed(), "an older world has a defence");

				// The same town as the first version of the mod wrote it: without anything that came later.
				CompoundTag old = ((CompoundTag) saved).copy();
				helper.assertTrue(strip(old, Set.of("defence", "service", "route", "built", "goods", "blueprint", "repairs", "herd", "workstations")) >= 5, "nothing to take out: " + old);
				Realm older = RealmStore.codec().parse(ops, old).getOrThrow().realm(realm.id()).orElseThrow();
				helper.assertValueEqual(older.population(), 2, "people in an older world");
				helper.assertValueEqual(older.buildings().size(), 2, "buildings in an older world");
				helper.assertTrue(older.keeps().isEmpty() && older.privateChests().isEmpty(), "an older world has goods set");
				t.finish();
			});
		});
	}

	/** Takes fields out wherever they are. @return how many */
	private static int strip(Tag tag, Set<String> names) {
		int count = 0;
		if (tag instanceof CompoundTag compound) {
			for (String key : List.copyOf(compound.keySet())) {
				if (names.contains(key)) {
					compound.remove(key);
					count++;
				} else {
					count += strip(compound.get(key), names);
				}
			}
		} else if (tag instanceof ListTag list) {
			for (Tag entry : list) {
				count += strip(entry, names);
			}
		}
		return count;
	}

	/** Every screen and the book open, and can be sent: a page with something wrong in it cannot be written down. */
	@GameTest(structure = FIELD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 1100)
	public void everyScreenAndTheBookOpen(GameTestHelper helper) {
		TestTown t = TestTown.found(helper);
		var home = t.home(4, 4, 2);
		t.guardPost(4, 30);
		t.walls(16, 4, 1, false);
		var dark = t.charter(new BlockPos(17, 2, 8), Direction.EAST, "home");
		t.after(200, () -> {
			var who = t.settle(new BlockPos(27, 1, 27), "brave", "stargazer");
			var subject = who.subject().orElseThrow();
			t.sentToRuler();
			Screens.nameRealm(t.ruler, t.town.hearth());
			t.command("realm");
			t.command("realm rename");
			t.command("realm colour");
			Screens.chooseKind(t.ruler, helper.absolutePos(new BlockPos(5, 2, 8)));
			Screens.building(t.ruler, t.town, home);
			Screens.building(t.ruler, t.town, dark);
			Screens.person(t.ruler, t.town, who, subject);
			int screens = 0;
			for (Packet<?> packet : t.sentToRuler()) {
				if (packet instanceof ClientboundShowDialogPacket shown) {
					var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
					ClientboundShowDialogPacket.STREAM_CODEC.encode(buffer, shown);
					ClientboundShowDialogPacket.STREAM_CODEC.decode(buffer);
					screens++;
				}
			}
			helper.assertValueEqual(screens, 8, "screens opened");
			for (String fact : List.of(Lore.NAME, Lore.LIKES, Lore.TRAIT + "brave")) {
				t.town.realm().lore().learn(subject.id(), fact);
			}
			// Those met by name first, and the others counted.
			List<Subject> three = List.of(t.settle(new BlockPos(29, 1, 27)).subject().orElseThrow(), subject, t.settle(new BlockPos(31, 1, 27)).subject().orElseThrow());
			String listed = Texts.people(t.town, three).getString();
			helper.assertTrue(listed.startsWith(subject.name().given() + ", ") && (listed.endsWith("newcomers.2") || listed.endsWith("two newcomers")), "listed as " + listed);
			var book = new ItemStack(KingdomContent.REALM_BOOK);
			t.ruler.setItemInHand(InteractionHand.MAIN_HAND, book);
			book.use(helper.getLevel(), t.ruler, InteractionHand.MAIN_HAND);
			helper.assertTrue(t.sentToRuler().stream().anyMatch(ClientboundOpenBookPacket.class::isInstance), "the book did not open");
			String pages = book.get(DataComponents.WRITTEN_BOOK_CONTENT).getPages(false).stream().map(Component::getString)
					.collect(Collectors.joining("\n"));
			helper.assertTrue(pages.contains(subject.name().given()), "the book does not have their name:\n" + pages);
			helper.assertTrue(pages.contains("trait.brave") || pages.contains("- brave"), "the book does not say what was learned:\n" + pages);
			helper.assertFalse(pages.contains("stargazer") || pages.contains("the stars"), "the book gives away what was not learned:\n" + pages);
			t.finish();
		});
	}
}
