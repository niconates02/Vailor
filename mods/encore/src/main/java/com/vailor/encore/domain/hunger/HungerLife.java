package com.vailor.encore.domain.hunger;

/** Lies in the ground with only its flat top showing, opens its eyes and then its mouth, snaps at what comes near, chews, and now and then moves house. */
public final class HungerLife {
	public enum Stage { LURKS, PEEKS, GAPES, CHEWS, WALKS }

	/** What happens in this very tick. */
	public enum Beat { NOTHING, GAPE, SNAP, SWALLOWED }

	/** Its eyes are open, its mouth is not yet. */
	public static final int TICKS_TO_PEEK = 15;
	/** Time to step off it. */
	public static final int TICKS_TO_GAPE = 20;
	public static final int TICKS_TO_CHEW = 60;
	static final int TICKS_TO_LURK = 3600;
	public static final int TICKS_TO_WALK = 200;
	/** How many different piles and creatures fit in. Full, it lets everything pass. */
	public static final int PILES = 12;
	public static final int CREATURES = 3;

	private Stage stage;
	private int ticks;

	public HungerLife(Stage stage, int ticks) {
		// The bite itself is not worth saving: it starts over.
		this.stage = stage == Stage.GAPES || stage == Stage.PEEKS ? Stage.LURKS : stage;
		this.ticks = Math.max(0, ticks);
	}

	/** @param prey whether something it may eat or bite is right above it */
	public Beat tick(boolean prey) {
		ticks++;
		switch (stage) {
			case LURKS -> {
				if (prey) {
					enter(Stage.PEEKS);
				} else if (ticks >= TICKS_TO_LURK) {
					enter(Stage.WALKS);
				}
			}
			case PEEKS -> {
				if (ticks >= TICKS_TO_PEEK) {
					// Whoever only walked across it is gone by now.
					enter(prey ? Stage.GAPES : Stage.LURKS);
					return prey ? Beat.GAPE : Beat.NOTHING;
				}
			}
			case GAPES -> {
				if (ticks >= TICKS_TO_GAPE) {
					enter(Stage.CHEWS);
					return Beat.SNAP;
				}
			}
			case CHEWS -> {
				if (ticks >= TICKS_TO_CHEW) {
					enter(Stage.LURKS);
					return Beat.SWALLOWED;
				}
			}
			case WALKS -> {
				if (ticks >= TICKS_TO_WALK) {
					enter(Stage.LURKS);
				}
			}
		}
		return Beat.NOTHING;
	}

	private void enter(Stage next) {
		stage = next;
		ticks = 0;
	}

	/** Whether the next tick decides if its mouth follows its eyes. Before that, what lies above it does not matter. */
	public boolean isAboutToOpen() {
		return stage == Stage.PEEKS && ticks + 1 >= TICKS_TO_PEEK;
	}

	/** Fed by hand. Only when its mouth is empty. */
	public boolean feed() {
		if (stage == Stage.CHEWS || stage == Stage.GAPES) {
			return false;
		}
		enter(Stage.CHEWS);
		return true;
	}

	/** Hurt: it gets out of the ground and leaves. What it is chewing stays in its mouth. */
	public void flee() {
		if (stage != Stage.CHEWS) {
			enter(Stage.WALKS);
		}
	}

	public Stage stage() {
		return stage;
	}

	public int ticks() {
		return ticks;
	}
}
