package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.BuildingKind.Goods;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.work.Stores.Chest;
import java.util.Comparator;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** Goes round the workplaces and brings what they made to the storehouse, the chest with the most to fetch first. What the work there needs does not count. */
final class HaulErrand extends LabourErrand {
	HaulErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	@Nullable Task next() {
		if (!who.carried().isEmpty()) {
			return deliver();
		}
		List<Chest> chests = stores().chests().stream()
				.filter(chest -> chest.goods() == Goods.SENT && isReachable(chest) && !town.isTaken(chest.pos(), who))
				.sorted(Comparator.comparingInt((Chest chest) -> stores().amount(chest, surplusOf(chest))).reversed()).toList();
		for (Chest chest : chests) {
			var task = pickUp(chest);
			if (task.isPresent()) {
				return new Task(chest.pos(), task.get().reach(), time(task.get().ticks()), ItemStack.EMPTY, true, task.get().deed());
			}
		}
		return snag(Reason.NOTHING_TO_CARRY);
	}
}
