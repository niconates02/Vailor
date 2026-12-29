package com.vailor.encore.domain.hunger;

/**
 * Something alive in front of a great hunger. It eats only what is on its menu, and of that nothing that might matter to
 * someone.
 *
 * @param onTheMenu of a kind it eats at all: people and farm animals are not
 * @param named wears a name
 * @param owned tame, or somebody's in another way
 * @param tied on a lead, riding or ridden
 * @param kept never to vanish, as a creature is that picked up a player's things
 */
public record Morsel(boolean onTheMenu, boolean named, boolean owned, boolean tied, boolean kept) {
	public boolean isEdible() {
		return onTheMenu && !named && !owned && !tied && !kept;
	}
}
