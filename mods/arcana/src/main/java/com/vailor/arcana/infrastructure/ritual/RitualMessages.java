package com.vailor.arcana.infrastructure.ritual;

import com.vailor.arcana.application.PerformRitual.Outcome;
import com.vailor.arcana.domain.ritual.Attunement;
import com.vailor.arcana.domain.ritual.Offset;
import com.vailor.arcana.domain.ritual.Requirement;
import com.vailor.arcana.domain.ritual.Ritual;
import com.vailor.arcana.domain.ritual.RitualReading;
import com.vailor.arcana.domain.ritual.Tier;
import com.vailor.arcana.infrastructure.ArcanaContent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

/** Turns what happened at an altar into lines the player can act on. */
public final class RitualMessages {
	private RitualMessages() {
	}

	public static List<Component> describe(Outcome<Component> outcome) {
		return switch (outcome) {
			case Outcome.NothingKnown<Component> _ -> List.of(text("no_rituals").withStyle(ChatFormatting.GRAY));
			case Outcome.Obstructed<Component> o -> List.of(
					text("obstructed", name(o.ritual()), o.reason()).withStyle(ChatFormatting.GRAY));
			case Outcome.Completed<Component> c -> completed(c.ritual(), c.before(), c.after());
			case Outcome.Incomplete<Component> i -> missing(i.reading());
		};
	}

	private static List<Component> completed(Ritual ritual, Attunement before, Attunement after) {
		List<Component> lines = new ArrayList<>();
		lines.add(text("completed", name(ritual)).withStyle(ChatFormatting.GOLD));
		Optional<Tier> next = after.tier().next();
		lines.add((next.isPresent()
				? text("attunement", after.points(), next.get().requiredAttunement(), next.get().level())
				: text("attunement_full", after.points())).withStyle(ChatFormatting.GRAY));
		if (after.tier() != before.tier()) {
			lines.add(text("tier_reached", after.tier().level()).withStyle(ChatFormatting.LIGHT_PURPLE));
		}
		return lines;
	}

	private static List<Component> missing(RitualReading reading) {
		List<Component> lines = new ArrayList<>();
		lines.add(text("incomplete", name(reading.ritual())).withStyle(ChatFormatting.GOLD));
		if (!reading.attuned()) {
			Tier tier = reading.ritual().tier();
			lines.add(line(text("missing.attunement", tier.requiredAttunement(), tier.level())));
		}
		if (!reading.missingPedestals().isEmpty()) {
			lines.add(line(text("missing.at", ArcanaContent.OFFERING_PEDESTAL.getName(), places(reading.missingPedestals()))));
		}
		Map<Requirement, List<Offset>> byBlock = new LinkedHashMap<>();
		reading.missingBlocks().forEach((at, block) -> byBlock.computeIfAbsent(block, b -> new ArrayList<>()).add(at));
		byBlock.forEach((block, at) -> lines.add(line(text("missing.at", blockName(block), places(at)))));
		if (!reading.missingOfferings().isEmpty()) {
			List<Component> names = reading.missingOfferings().stream().map(RitualMessages::itemName).toList();
			lines.add(line(text("missing.offerings", ComponentUtils.formatList(names, Component.literal(", ")))));
		}
		return lines;
	}

	private static Component line(Component content) {
		return Component.literal("- ").append(content).withStyle(ChatFormatting.GRAY);
	}

	private static Component name(Ritual ritual) {
		Identifier id = Identifier.parse(ritual.id());
		return Component.translatableWithFallback(id.toLanguageKey("ritual"), ritual.id());
	}

	private static Component blockName(Requirement wanted) {
		Identifier id = Identifier.parse(wanted.id());
		return wanted.isGroup() ? groupName("block", wanted, id) : BuiltInRegistries.BLOCK.getValue(id).getName();
	}

	private static Component itemName(Requirement wanted) {
		Identifier id = Identifier.parse(wanted.id());
		return wanted.isGroup() ? groupName("item", wanted, id)
				: BuiltInRegistries.ITEM.getValue(id).getDefaultInstance().getHoverName();
	}

	private static Component groupName(String kind, Requirement wanted, Identifier id) {
		return Component.translatableWithFallback(
				"tag." + kind + "." + id.getNamespace() + "." + id.getPath().replace('/', '.'), wanted.key());
	}

	private static Component places(List<Offset> places) {
		return ComponentUtils.formatList(places.stream().map(RitualMessages::place).toList(), Component.literal("; "));
	}

	private static Component place(Offset at) {
		List<Component> steps = new ArrayList<>();
		addStep(steps, at.z(), "south", "north");
		addStep(steps, at.x(), "east", "west");
		addStep(steps, at.y(), "up", "down");
		return ComponentUtils.formatList(steps, Component.literal(" "));
	}

	private static void addStep(List<Component> steps, int distance, String ahead, String behind) {
		if (distance != 0) {
			steps.add(text("step." + (distance > 0 ? ahead : behind), Math.abs(distance)));
		}
	}

	private static MutableComponent text(String key, Object... args) {
		return Component.translatable("message.vailor_arcana." + key, args);
	}
}
