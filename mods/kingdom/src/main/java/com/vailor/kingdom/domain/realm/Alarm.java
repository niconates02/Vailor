package com.vailor.kingdom.domain.realm;

import com.vailor.kingdom.domain.Spot;
import org.jspecify.annotations.Nullable;

/**
 * The bell was rung. It stays so until somebody has looked and says it is over.
 *
 * @param by the name of whoever rang it
 * @param bell where, and {@code where} the danger was seen last
 * @param what the danger is called, or nothing if nobody has seen any
 * @param lastSeen when anyone last saw danger
 * @param over when it ended, or -1
 * @param overBy the name of whoever ended it
 */
public record Alarm(long since, String by, Spot bell, Spot where, String what, long lastSeen, int beaten, int downed, int died, long over, String overBy) {
	public static Alarm rung(long now, String by, Spot bell, @Nullable Spot danger, String what) {
		return new Alarm(now, by, bell, danger == null ? bell : danger, what, danger == null ? now - 1 : now, 0, 0, 0, -1, "");
	}

	public Alarm sighted(long now, Spot danger, String called) {
		return new Alarm(since, by, bell, danger, what.isEmpty() ? called : what, now, beaten, downed, died, over, overBy);
	}

	public Alarm oneBeaten() {
		return new Alarm(since, by, bell, where, what, lastSeen, beaten + 1, downed, died, over, overBy);
	}

	public Alarm oneDown() {
		return new Alarm(since, by, bell, where, what, lastSeen, beaten, downed + 1, died, over, overBy);
	}

	public Alarm oneDied() {
		return new Alarm(since, by, bell, where, what, lastSeen, beaten, downed, died + 1, over, overBy);
	}

	public Alarm ended(long now, String endedBy) {
		return new Alarm(since, by, bell, where, what, lastSeen, beaten, downed, died, now, endedBy);
	}

	public boolean isOn() {
		return over < 0;
	}

	public boolean wasHarmless() {
		return downed == 0 && died == 0;
	}
}
