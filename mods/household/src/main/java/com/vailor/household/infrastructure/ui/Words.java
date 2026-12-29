package com.vailor.household.infrastructure.ui;

import com.vailor.household.domain.Spot;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.domain.chore.Snag;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdTags;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.elf.Duty;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.goods.Goods;
import com.vailor.household.infrastructure.goods.Items;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** Everything elves and slips say. */
public final class Words {
	private static final int BY = 3;

	private Words() {
	}

	public static MutableComponent text(String key, Object... with) {
		return Component.translatable("vailor_household." + key, with);
	}

	private static String key(Enum<?> one) {
		return one.name().toLowerCase(Locale.ROOT);
	}

	// ---- Places

	/** "the Chest by the Furnace". A named one is called by its name. */
	static Component place(Level level, @Nullable Spot spot) {
		if (spot == null) {
			return text("place.nowhere");
		}
		BlockPos pos = Spots.pos(spot);
		if (!level.isLoaded(pos)) {
			return text("place.far", spot.x(), spot.y(), spot.z());
		}
		if (level.getBlockEntity(pos) instanceof Nameable named && named.getCustomName() != null) {
			return Component.literal("\"").append(named.getCustomName()).append("\"");
		}
		BlockState state = level.getBlockState(pos);
		Component what = state.isAir() ? text("place.gap") : state.getBlock().getName();
		BlockState mark = landmark(level, pos, state);
		return mark == null ? text("place.plain", what) : text("place.by", what, mark.getBlock().getName());
	}

	private static @Nullable BlockState landmark(Level level, BlockPos pos, BlockState self) {
		for (BlockPos near : BlockPos.withinBoxByManhattanDistance(pos, BY, 1, BY)) {
			if (near.equals(pos) || !level.isLoaded(near)) {
				continue;
			}
			BlockState state = level.getBlockState(near);
			if (state.is(HouseholdTags.LANDMARKS) && state.getBlock() != self.getBlock()) {
				return state;
			}
		}
		return null;
	}

	private static Component thing(String item) {
		return item.isEmpty() ? text("thing.goods") : Items.stack(item).getHoverName();
	}

	/** Of a world the mod does not know, its id. */
	public static Component world(Level level) {
		String id = Spots.world(level);
		return Component.translatableWithFallback("vailor_household.world." + id.replace(':', '.'), id);
	}

	// ---- Elves

	/** Why something is not being done. */
	public static Component snag(Level level, Snag snag) {
		return text("snag." + key(snag.why()), place(level, snag.at()), thing(snag.item()));
	}

	/** Why it is so slow, if it is. */
	public static Optional<Component> trouble(Elf elf) {
		Spirits.Trouble trouble = elf.spirits().trouble(elf.isHoused(), elf.comfort());
		if (trouble == Spirits.Trouble.RAIN && !elf.nook().map(nook -> elf.level().isRainingAt(nook.getBlockPos().above()) || elf.level().isRainingAt(nook.front())).orElse(false)) {
			return Optional.of(text("trouble.no_roof"));
		}
		return trouble == Spirits.Trouble.NONE ? Optional.empty() : Optional.of(text("trouble." + key(trouble)));
	}

	/** How it is, what it does, and how each chore goes, a line each. */
	public static Component report(ServerLevel level, Elf elf) {
		var lines = new ArrayList<Component>();
		lines.add(trouble(elf).orElseGet(() -> text(elf.spirits().mood() > 0.6 ? "mood.glad" : "mood.well")));
		Snag stuck = elf.snag();
		if (!elf.bag().isEmpty() && stuck != null) {
			lines.add(snag(level, stuck).copy().withStyle(ChatFormatting.DARK_RED));
		}
		if (elf.wish() != Wish.WORK) {
			lines.add(text("report." + key(elf.wish())));
			if (elf.isHoused() && elf.isAbroad()) {
				lines.add(text("report.nook_far_off"));
			}
			return joined(lines);
		}
		if (elf.duties().isEmpty()) {
			lines.add(text("report.no_slips"));
		}
		for (Duty duty : elf.duties()) {
			Snag snag = duty.snag();
			Component how = snag == null ? text(duty.chore().kind() == Chore.Kind.LARDER ? "report.larder" : "report.fine") : snag(level, snag);
			lines.add(text("report.line", text("kind." + key(duty.chore().kind())), how)
					.withStyle(snag != null && snag.why().isTrouble() ? ChatFormatting.DARK_RED : ChatFormatting.DARK_GRAY));
		}
		return joined(lines);
	}

	private static Component joined(List<Component> lines) {
		MutableComponent all = Component.empty();
		for (int i = 0; i < lines.size(); i++) {
			all.append(i == 0 ? Component.empty() : Component.literal("\n")).append(lines.get(i));
		}
		return all;
	}

	// ---- Slips

	/** What a slip says to a click. */
	public static Component answer(Level level, Chore.Shown shown, BlockPos pos) {
		MutableComponent said = text("answer." + key(shown.answer()), place(level, Spots.of(pos)));
		if (shown.answer().isRefusal()) {
			return said.withStyle(ChatFormatting.RED);
		}
		Component more = shown.chore().isComplete() ? text("complete." + key(shown.chore().kind())) : missing(shown.chore());
		return said.append(" ").append(more);
	}

	/** What to do next with a slip. */
	public static Component missing(Chore chore) {
		Chore.Missing missing = chore.missing();
		return missing == null ? Component.empty() : text("missing." + key(missing));
	}

	/** What a slip's screen says over its first row of keys: how many stay where things are taken from. */
	public static Component leaving(Level level, Chore chore) {
		return text(chore.leave() == 0 ? "slip.take_all" : "slip.leave_in", named(level, chore, chore.from().isEmpty() ? null : chore.from().getFirst()), chore.leave());
	}

	/** And over the second: how many are wanted where they go. */
	public static Component bringing(Level level, Chore chore) {
		if (chore.kind() == Chore.Kind.STOCK) {
			return text("slip.keep_in", chore.to() == null ? text("slip.the_larder") : named(level, chore, chore.to()), chore.most());
		}
		Place to = chore.kind() == null ? null : chore.target();
		return text(chore.most() == 0 ? "slip.bring_all" : "slip.bring_up_to", named(level, chore, to), chore.most());
	}

	/** Short, as there is little room: "the Barrel", or what it was called at an anvil. */
	private static Component named(Level level, Chore chore, @Nullable Place place) {
		if (place == null) {
			return text("slip.not_shown");
		}
		BlockPos pos = Spots.pos(place);
		if (!chore.world().equals(Spots.world(level)) || !level.isLoaded(pos)) {
			return text("place.nowhere");
		}
		if (level.getBlockEntity(pos) instanceof Nameable named && named.getCustomName() != null) {
			return named.getCustomName();
		}
		return text("place.plain", level.getBlockState(pos).getBlock().getName());
	}

	/** The first line of its screen: what it is for, or what it still lacks. */
	public static Component heading(Chore chore) {
		return chore.isComplete() ? text("kind." + key(chore.kind())) : missing(chore);
	}

	/** What is written on a slip, for its tooltip and its screen. */
	public static List<Component> describe(Chore chore) {
		var lines = new ArrayList<Component>();
		if (chore.kind() == null) {
			lines.add(missing(chore).copy().withStyle(ChatFormatting.GRAY));
			return lines;
		}
		lines.add(text("kind." + key(chore.kind())).withStyle(ChatFormatting.GOLD));
		if (chore.kind() == Chore.Kind.LARDER) {
			lines.add(text("slip.chests", chore.from().size()).withStyle(ChatFormatting.GRAY));
		}
		if (chore.kind() == Chore.Kind.TEND) {
			lines.add(text("slip.machines", chore.by().size()).withStyle(ChatFormatting.GRAY));
		}
		if (chore.kind() != Chore.Kind.STOCK && !chore.filter().items().isEmpty()) {
			String names = chore.filter().items().stream().map(item -> thing(item).getString()).collect(Collectors.joining(", "));
			lines.add(text(chore.filter().allBut() ? "slip.all_but" : "slip.only", names).withStyle(ChatFormatting.GRAY));
		}
		if (chore.leave() > 0) {
			lines.add(text("slip.leave", chore.leave()).withStyle(ChatFormatting.GRAY));
		}
		if (chore.most() > 0) {
			lines.add(text(chore.kind() == Chore.Kind.STOCK ? "slip.keep" : "slip.most", chore.most()).withStyle(ChatFormatting.GRAY));
		}
		if (!chore.isComplete()) {
			lines.add(missing(chore).copy().withStyle(ChatFormatting.RED));
		}
		return lines;
	}
}
