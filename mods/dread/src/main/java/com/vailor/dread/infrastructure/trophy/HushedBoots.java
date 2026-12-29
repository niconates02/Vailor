package com.vailor.dread.infrastructure.trophy;

import com.vailor.dread.infrastructure.DreadItems;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/** What feet do in these makes no sound: neither one that people hear nor one the game passes on to listeners. */
public final class HushedBoots {
	private static final Set<Holder<GameEvent>> MADE_BY_FEET =
			Set.of(GameEvent.STEP, GameEvent.SWIM, GameEvent.SPLASH, GameEvent.HIT_GROUND);

	private HushedBoots() {
	}

	public static boolean wornBy(@Nullable Entity entity) {
		return entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.FEET).is(DreadItems.HUSHED_BOOTS);
	}

	public static boolean hush(Holder<GameEvent> event, @Nullable Entity source) {
		return MADE_BY_FEET.contains(event) && wornBy(source);
	}
}
