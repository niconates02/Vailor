package com.vailor.machina.domain.metal;

import java.util.List;

/**
 * The numbers of the tools, weapons and armor of one metal, each counted as the game does.
 *
 * @param level the vanilla tool that mines the same blocks
 * @param axe damage and speed of the axe before the metal's own damage is added; {@code hoe} likewise
 * @param spear the nine numbers of a spear: length of a stab, damage of a charge, delay, then time and speed for each of three effects
 * @param armor points for boots, leggings, chestplate, helmet and the armor of an animal
 */
public record Gear(String id, Trait trait, String level, Tool tool, List<Float> axe, List<Float> hoe, List<Float> spear, Armor worn,
		List<Integer> armor, String equipSound, boolean piglinsCalm) {
	public record Tool(int durability, float speed, float damage, int enchant) {
	}

	public record Armor(int durability, int enchant, float toughness, float knockback) {
	}

	public Gear {
		axe = List.copyOf(axe);
		hoe = List.copyOf(hoe);
		spear = List.copyOf(spear);
		armor = List.copyOf(armor);
		if (axe.size() != 2 || hoe.size() != 2 || spear.size() != 9 || armor.size() != 5) {
			throw new IllegalArgumentException("wrong count of numbers for " + id);
		}
	}
}
