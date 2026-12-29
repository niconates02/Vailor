package com.vailor.kingdom.domain.mind;

/** Whether someone on their way is getting anywhere, or ought to give up. It ends in one or the other, whatever the ways are like. */
public final class Headway {
	public static final int GIVES_UP_AFTER = 200;
	private static final double WORTH_COUNTING = 0.5;
	private static final int DETOURS = 4;

	private double nearest = Double.MAX_VALUE;
	/** How far from the target the best way so far has ended that did not lead all the way. */
	private double endsAt = Double.MAX_VALUE;
	private int detours;
	private int sinceNearer;

	/**
	 * A tick has passed.
	 *
	 * @param walking standing still, the distance is measured otherwise, and the difference is no progress
	 * @param left how far they still have to go
	 * @return false if it is no use
	 */
	public boolean goesOn(boolean walking, double left) {
		if (walking && left < nearest - WORTH_COUNTING) {
			nearest = left;
			sinceNearer = 0;
			return true;
		}
		return ++sinceNearer <= GIVES_UP_AFTER;
	}

	/**
	 * They have looked for another way and found one. Along it there may be further to go than before, and that is no fault of theirs. But it
	 * cannot be so again and again, or they would walk up and down along a wall for good. So only a way that ends nearer than any before it
	 * always counts, and others a few times: somebody may just have stood in the door.
	 *
	 * @param ends how far from the target it ends, if it does not lead there
	 */
	public void hasFound(boolean leadsThere, double ends, double left, int ticks) {
		boolean nearer = !leadsThere && ends < endsAt - WORTH_COUNTING;
		if (nearer) {
			endsAt = ends;
		}
		nearest = nearer || ++detours <= DETOURS ? left : Math.min(nearest, left);
		sinceNearer += ticks;
	}

	/** There is no way at all. */
	public void hasFoundNothing(int ticks) {
		sinceNearer += ticks;
	}
}
