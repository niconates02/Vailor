package com.vailor.dread.infrastructure.mixin;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What an animal says when it says something. The game keeps that to itself. */
@Mixin(Mob.class)
public interface MobVoice {
	@Invoker("getAmbientSound")
	@Nullable SoundEvent vailor_dread$voice();
}
