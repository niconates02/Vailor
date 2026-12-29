package com.vailor.dread.application;

import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.Exposure;
import com.vailor.dread.domain.Presence;
import java.util.List;

/** Use case: bring one player's dread up to date with what is around them. */
public final class DreadKeeper<P> {
	/** What the game can tell us about a player's surroundings. */
	public interface Senses<P> {
		/** False for players nothing can harm, such as in creative mode. */
		boolean canBeFrightened(P player);

		List<Presence> presencesAround(P player);

		boolean isLit(P player);

		/** True on protected ground, where nothing outside can frighten them. */
		boolean isSheltered(P player);

		/** True beside a light that nothing puts out. Asked only of frightened players. */
		boolean isSteadied(P player);
	}

	/** Where each player's dread is kept. */
	public interface Ledger<P> {
		Dread read(P player);

		void write(P player, Dread dread);
	}

	private final Senses<P> senses;
	private final Ledger<P> ledger;

	public DreadKeeper(Senses<P> senses, Ledger<P> ledger) {
		this.senses = senses;
		this.ledger = ledger;
	}

	public void comfort(P player, int benefitPercent) {
		ledger.write(player, ledger.read(player).comforted(benefitPercent));
	}

	public void settle(P player, double seconds) {
		Dread before = ledger.read(player);
		boolean sheltered = senses.isSheltered(player);
		List<Presence> presences = senses.canBeFrightened(player) && !sheltered ? senses.presencesAround(player) : List.of();
		Dread after = before.after(Exposure.to(presences, sheltered || senses.isLit(player), before.value() > 0 && senses.isSteadied(player)), seconds);
		if (!after.equals(before)) {
			ledger.write(player, after);
		}
	}
}
