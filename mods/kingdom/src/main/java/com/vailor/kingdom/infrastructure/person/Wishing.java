package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.Spot;
import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.building.BuildingKind;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Memory;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.realm.Lore;
import com.vailor.kingdom.domain.realm.Wish;
import com.vailor.kingdom.domain.realm.Wishes;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.ui.Texts;
import com.vailor.kingdom.infrastructure.work.Named;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalBlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Asking the ruler for something, and seeing whether it is there. */
final class Wishing {
	private static final double ASKS_WITHIN = 8;
	/** One look in this many ends in a request, when there is something to ask for. */
	private static final int SHY = 5;
	private static final int BY_THE_DOOR = 4;
	private static final double CHEERS = 0.3;

	private Wishing() {
	}

	/** Every few seconds: has it been done, or is there something to ask for? */
	static void look(ServerLevel level, Town town, Settler who, Subject subject) {
		Map<String, BuildingKind> kinds = KingdomData.current().kinds();
		var site = new WorldAround(level, town);
		Wish wish = subject.wish();
		if (wish != null) {
			if (wish.kind() == Wish.Kind.MOVE_IN) {
				moveIn(level, town, subject, kinds, wish);
			}
			if (Wishes.isGranted(town.realm(), kinds, subject, wish, site)) {
				thank(town, who, subject, wish, site);
			} else if (Wishes.isMoot(town.realm(), kinds, subject, wish, town.now())) {
				subject.wishIsOver(town.now());
				town.changed();
			}
			return;
		}
		boolean atEase = who.decision().activity() == Activity.WANDER || who.decision().activity() == Activity.SHELTER || who.decision().activity() == Activity.WORK;
		if (atEase && who.situation() != null && who.situation().rulerDistance() < ASKS_WITHIN && town.realm().lore().knows(subject.id(), Lore.NAME)
				&& Wishes.mayAsk(town.realm(), subject, town.now()) && who.random().nextInt(SHY) == 0) {
			Wishes.think(town.realm(), kinds, subject, site, town.now(), who.random()).ifPresent(made -> ask(town, who, subject, made));
		}
	}

	static boolean askNow(ServerLevel level, Town town, Settler who, Subject subject) {
		Optional<Wish> made = Wishes.think(town.realm(), KingdomData.current().kinds(), subject, new WorldAround(level, town), town.now(), who.random());
		made.ifPresent(wish -> ask(town, who, subject, wish));
		return made.isPresent();
	}

	static void ask(Town town, Settler who, Subject subject, Wish wish) {
		subject.ask(wish);
		ServerPlayer ruler = town.ruler();
		if (ruler != null) {
			who.getLookControl().setLookAt(ruler);
		}
		who.fallSilent();
		who.say("wish", null);
		town.tell(Texts.text("wish.asked", town.nameOf(subject), Texts.wish(wish)));
		town.changed();
	}

	/** They carry their things over themselves, once there is a bed for them. */
	private static void moveIn(ServerLevel level, Town town, Subject subject, Map<String, BuildingKind> kinds, Wish wish) {
		town.realm().subject(wish.about()).flatMap(friend -> Wishes.freeBedNear(town.realm(), kinds, friend))
				.filter(bed -> town.realm().giveBed(subject, bed)).ifPresent(bed -> town.settle(level));
	}

	private static void thank(Town town, Settler who, Subject subject, Wish wish, Wishes.Site site) {
		subject.wishIsOver(town.now());
		String called = switch (wish.kind()) {
			case FLOWER -> "the " + word(wish) + " by our door";
			case POST -> "becoming a " + word(wish);
			case MOVE_IN -> "moving in with " + word(wish);
			case NAMED_TOOL -> site.toolName(subject);
			default -> word(wish);
		};
		subject.memories().add(Memory.Kind.GRANTED, town.realm().ruler(), called, town.now(), 1);
		subject.bonds().met(town.realm().ruler(), CHEERS / 2, Together.temper(subject));
		subject.cheer(CHEERS);
		town.tell(Texts.text("wish.granted", town.nameOf(subject), Texts.wish(wish)));
		if (!who.isSleeping()) {
			who.fallSilent();
			who.thank(wish);
			who.sparkle();
		}
		town.changed();
	}

	/** What it is called in what they say. */
	static String word(Wish wish) {
		return switch (wish.kind()) {
			case FLOWER -> Named.word(wish.what()).toLowerCase(Locale.ROOT);
			case POST -> Texts.post(wish.what()).getString().toLowerCase(Locale.ROOT);
			case WINDOW -> "that window";
			case COSIER -> "our cosy home";
			case BED -> "my " + wish.what() + " bed";
			case MOVE_IN -> wish.what();
			case NAMED_TOOL -> "it";
		};
	}

	/** A named tool, handed over by the ruler. They give back the old one. @return false if it is not what they asked for */
	static boolean takeTool(ServerPlayer player, Town town, Settler who, Subject subject, ItemStack held) {
		Wish wish = subject.wish();
		boolean wanted = wish != null && wish.kind() == Wish.Kind.NAMED_TOOL && held.has(DataComponents.CUSTOM_NAME)
				&& town.postOf(subject).filter(post -> Named.is(held, post.work().tool())).isPresent();
		if (!wanted) {
			return false;
		}
		ItemStack old = who.tool();
		who.tool(held.copyWithCount(1));
		held.consume(1, player);
		if (!old.isEmpty()) {
			player.handleExtraItemsCreatedOnUse(old);
		}
		thank(town, who, subject, wish, new WorldAround((ServerLevel) who.level(), town));
		return true;
	}

	private record WorldAround(ServerLevel level, Town town) implements Wishes.Site {
		@Override
		public int windows(Building home) {
			Box bounds = home.survey().bounds();
			return bounds == null ? 0 : (int) count(bounds.grow(1), state -> state.is(ConventionalBlockTags.GLASS_BLOCKS) || state.is(ConventionalBlockTags.GLASS_PANES));
		}

		@Override
		public boolean hasFlower(Building home, String flower) {
			Block wanted = BuiltInRegistries.BLOCK.getValue(Identifier.parse(flower));
			return home.survey().entrances().stream().anyMatch(door -> count(new Box(door.offset(-BY_THE_DOOR, -1, -BY_THE_DOOR), door.offset(BY_THE_DOOR, 2, BY_THE_DOOR)),
					state -> state.is(wanted) || state.getBlock() instanceof FlowerPotBlock pot && pot.getPotted() == wanted) > 0);
		}

		private long count(Box box, Predicate<BlockState> what) {
			long found = 0;
			for (BlockPos pos : BlockPos.betweenClosed(Spots.pos(box.min()), Spots.pos(box.max()))) {
				found += level.isLoaded(pos) && what.test(level.getBlockState(pos)) ? 1 : 0;
			}
			return found;
		}

		@Override
		public String bedColour(Spot bed) {
			BlockPos pos = Spots.pos(bed);
			return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof BedBlock block ? block.getColor().getName() : "";
		}

		@Override
		public String toolName(Subject who) {
			return town.body(who.id()).map(Settler::tool).filter(tool -> tool.has(DataComponents.CUSTOM_NAME))
					.map(tool -> tool.getHoverName().getString()).orElse("");
		}
	}
}
