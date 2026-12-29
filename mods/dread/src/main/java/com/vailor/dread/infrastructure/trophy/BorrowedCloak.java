package com.vailor.dread.infrastructure.trophy;

import com.vailor.dread.infrastructure.DreadItems;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A Semblant's hide, worn by a player. Animals take the wearer for one of their own and monsters have to
 * come closer to notice. An animal does not strike, so striking spoils it for a while: the game's own
 * item cooldown keeps the time, and shows it.
 */
public final class BorrowedCloak {
	static final int TICKS_SPOILED = 60 * 20;
	/** Of the distance at which a monster would notice a player, this much is left. */
	private static final double NOTICED_WITHIN = 0.5;

	private BorrowedCloak() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((hurt, source, dealt, taken, blocked) -> struck(source.getEntity(), hurt));
		ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((level, killer, killed, source) -> struck(killer, killed));
	}

	private static void struck(Entity by, LivingEntity target) {
		if (by instanceof Player player && by != target) {
			ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
			if (worn.is(DreadItems.BORROWED_CLOAK)) {
				player.getCooldowns().addCooldown(worn, TICKS_SPOILED);
			}
		}
	}

	public static boolean disguises(Entity wearer) {
		if (!(wearer instanceof Player player)) {
			return false;
		}
		ItemStack worn = player.getItemBySlot(EquipmentSlot.CHEST);
		return worn.is(DreadItems.BORROWED_CLOAK) && !player.getCooldowns().isOnCooldown(worn);
	}

	/** Whether the cloak hides its wearer from a creature that would otherwise notice a player within {@code range}. */
	public static boolean hidesFrom(LivingEntity creature, Entity wearer, double range) {
		return disguises(wearer) && (creature instanceof Animal || !creature.closerThan(wearer, range * NOTICED_WITHIN));
	}
}
