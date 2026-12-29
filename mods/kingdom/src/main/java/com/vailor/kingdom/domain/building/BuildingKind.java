package com.vailor.kingdom.domain.building;

import java.util.List;
import java.util.Optional;

/**
 * A kind of building a player can charter, read from data.
 *
 * @param housing whether people may live in its beds
 * @param quarters whether only those who work there live in them
 * @param goods whose the things in its chests are
 * @param priority posts in kinds with lower numbers are filled first
 */
public record BuildingKind(String id, Setting setting, boolean housing, boolean quarters, int priority, Goods goods, List<Requirement> requirements, List<Post> posts) {
	public enum Setting {
		/** Walls, a roof and a door. */
		ENCLOSED,
		/** Open ground between boundary stakes. */
		STAKED,
		/** A platform high up, with a way to climb there. */
		TOWER
	}

	/** Whose the things in its chests are. */
	public enum Goods {
		/** Whoever lives or works there. People eat from them, and that is all. */
		OWN,
		/** Made there for the town, and carried to a storehouse. */
		SENT,
		/** The town's store. */
		SHARED,
		/** The ruler's own. Nobody eats or takes from them. */
		RULERS
	}

	public BuildingKind {
		requirements = List.copyOf(requirements);
		posts = List.copyOf(posts);
	}

	public Optional<Post> post(String postId) {
		return posts.stream().filter(post -> post.id().equals(postId)).findFirst();
	}
}
