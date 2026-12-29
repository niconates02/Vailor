package com.vailor.dread.gametest;

import static com.vailor.dread.gametest.DreadGameTest.faceAwayFrom;
import static com.vailor.dread.gametest.DreadGameTest.finish;
import static com.vailor.dread.gametest.DreadGameTest.floor;
import static com.vailor.dread.gametest.DreadGameTest.input;
import static com.vailor.dread.gametest.DreadGameTest.survivalPlayer;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.vailor.dread.domain.Horror;
import com.vailor.dread.domain.NightNotes;
import com.vailor.dread.domain.Page;
import com.vailor.dread.domain.StalkPhase;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.DreadItems;
import com.vailor.dread.infrastructure.Tarrier;
import com.vailor.dread.infrastructure.book.NightBooks;
import com.vailor.dread.infrastructure.book.Survivors;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/** Torn pages, the book they go into, and the lines of those who lived. */
public final class NightBookGameTest {
	private static final String NIGHT = "vailor_dread_test:night";
	private static final String DAY = "vailor_dread_test:day";
	private static final int APART = 64;

	private static ItemStack torn(int count, Horror about) {
		ItemStack pages = new ItemStack(DreadItems.TORN_PAGE, count);
		pages.set(NightBooks.ABOUT, about.id());
		return pages;
	}

	private static void use(ServerPlayer player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		stack.use(player.level(), player, InteractionHand.MAIN_HAND);
	}

	private static ItemStack book(GameTestHelper helper, ServerPlayer player) {
		ItemStack found = ItemStack.EMPTY;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(DreadItems.NIGHT_BOOK)) {
				helper.assertTrue(found.isEmpty(), "a second book");
				found = stack;
			}
		}
		return found;
	}

	@GameTest(environment = DAY, padding = APART)
	public void theFirstPageMakesABookAndTheRestGoIntoIt(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper, 0);
		ItemStack pages = torn(16, Horror.UNDERMIRE);
		for (int i = 1; i <= 3; i++) {
			use(player, pages);
			helper.assertValueEqual(NightBooks.notes(book(helper, player)).pages().size(), i, "pages in the book");
			helper.assertValueEqual(pages.getCount(), 16 - i, "pages left");
		}
		helper.assertTrue(NightBooks.notes(book(helper, player)).pages().stream().allMatch(page -> page.about() == Horror.UNDERMIRE),
				"a page told of something else");
		for (int i = 0; i < 13; i++) {
			use(player, pages);
		}
		ItemStack more = torn(3, Horror.TARRIER);
		use(player, more);
		use(player, more);
		helper.assertValueEqual(NightBooks.notes(book(helper, player)).pages(), Set.copyOf(Page.ALL), "pages");
		use(player, more);
		helper.assertValueEqual(more.getCount(), 1, "pages left when all is known");
		finish(helper, player);
	}

	@GameTest(environment = DAY, padding = APART)
	public void theBookOpensAtItsPages(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper, 0);
		ItemStack book = new ItemStack(DreadItems.NIGHT_BOOK);
		use(player, book);
		helper.assertValueEqual(book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size(), 1, "leaves of an empty book");
		book.set(NightBooks.NOTES, new NightNotes(Set.copyOf(Page.ALL), Map.of(Horror.TARRIER, 7L)));
		use(player, book);
		helper.assertValueEqual(book.get(DataComponents.WRITTEN_BOOK_CONTENT).pages().size(), 1 + 18 + 1, "leaves of a full book");
		finish(helper, player);
	}

	@GameTest(environment = DAY, padding = APART)
	public void aBookIsSavedAndReadsWhatItKnows(GameTestHelper helper) {
		RegistryOps<JsonElement> ops = helper.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
		ItemStack book = new ItemStack(DreadItems.NIGHT_BOOK);
		NightNotes notes = new NightNotes(Set.of(new Page(Horror.CORTEGE, 2)), Map.of(Horror.SEMBLANT, 12L));
		book.set(NightBooks.NOTES, notes);
		JsonElement saved = ItemStack.CODEC.encodeStart(ops, book).getOrThrow();
		helper.assertValueEqual(NightBooks.notes(ItemStack.CODEC.parse(ops, saved).getOrThrow()), notes, "notes after loading");
		JsonElement newer = JsonParser.parseString(saved.toString().replace("\"cortege_2\"", "\"cortege_2\",\"cortege_9\",\"other_1\"")
				.replace("\"semblant\":", "\"other\":3,\"semblant\":"));
		helper.assertValueEqual(NightBooks.notes(ItemStack.CODEC.parse(ops, newer).getOrThrow()), notes, "notes of a newer version");
		helper.succeed();
	}

	/** The book comes only afterwards, so this shows as well that the line waits for one. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void facingATarrierAndLivingWritesALine(GameTestHelper helper) {
		floor(helper);
		ServerPlayer player = survivalPlayer(helper, 100);
		player.setPos(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		Tarrier tarrier = helper.spawn(DreadContent.TARRIER, new Vec3(6.5, 1, 6.5));
		faceAwayFrom(player, tarrier.position());
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		tarrier.saveWithoutId(saved);
		CompoundTag tag = saved.buildResult();
		tag.putString("stalk_phase", StalkPhase.HUNTING.name());
		tarrier.load(input(helper, tag));
		boolean[] met = new boolean[1];
		helper.onEachTick(() -> {
			player.setHealth(player.getMaxHealth());
			if (met[0] || !tarrier.haunts(player)) {
				return;
			}
			met[0] = true;
			Survivors.look(player);
			ItemStack book = new ItemStack(DreadItems.NIGHT_BOOK);
			player.getInventory().setItem(5, book);
			for (int i = 0; i < 30; i++) {
				Survivors.look(player);
			}
			helper.assertTrue(NightBooks.notes(book).outlived().isEmpty(), "a line while it is still there");
			player.getInventory().setItem(5, ItemStack.EMPTY);
			tarrier.discard();
			for (int i = 0; i < 16; i++) {
				Survivors.look(player);
			}
			player.getInventory().setItem(5, book);
			Survivors.look(player);
			helper.assertValueEqual(NightBooks.notes(book).outlived().keySet(), Set.of(Horror.TARRIER), "lines");
			finish(helper, player);
		});
	}
}
