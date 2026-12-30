package com.vailor.stonewake.domain.swamp;

/** How a heap of mud passes its time: it lies in wait, gets up for prey, and goes back into the ground. */
public final class Mire {
	public enum Stage { LURKS, RISES, STANDS, SINKS }

	/** As long as the picture of it takes, both ways. */
	public static final int RISES_FOR = 40;
	public static final int SINKS_FOR = 40;
	/** So long it stands about when there is nobody left to hit. */
	public static final int WAITS_FOR = 200;

	private Stage stage;
	private int ticks;
	private boolean gone;

	public Mire(Stage stage) {
		this.stage = stage;
	}

	public Stage stage() {
		return stage;
	}

	/** Its time is over and nobody sees it: the ground has it back. */
	public boolean isGone() {
		return gone;
	}

	/**
	 * One tick.
	 *
	 * @param prey   whether there is somebody to go for
	 * @param itsTime night, or rain
	 * @param near   whether a player is near
	 */
	public void pass(boolean prey, boolean itsTime, boolean near) {
		boolean leaves = !itsTime && !near;
		ticks++;
		switch (stage) {
			case LURKS -> {
				if (leaves) {
					gone = true;
				} else if (prey) {
					enter(Stage.RISES);
				}
			}
			case RISES -> {
				if (ticks >= RISES_FOR) {
					enter(Stage.STANDS);
				}
			}
			case STANDS -> {
				if (prey) {
					ticks = 0;
				}
				if (leaves || ticks >= WAITS_FOR) {
					enter(Stage.SINKS);
				}
			}
			case SINKS -> {
				if (ticks >= SINKS_FOR) {
					enter(Stage.LURKS);
					gone = leaves;
				}
			}
		}
	}

	/** Nobody lies still under blows. */
	public void isHit() {
		if (stage == Stage.LURKS || stage == Stage.SINKS) {
			enter(Stage.RISES);
		}
	}

	private void enter(Stage next) {
		stage = next;
		ticks = 0;
	}
}
