package com.vailor.dread.client.mixin;

import com.vailor.dread.infrastructure.Undermire;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FireflyBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The insects go dark and quiet while something nearby is listening. */
@Mixin(FireflyBushBlock.class)
abstract class FireflyBushBlockMixin {
	@Inject(method = "animateTick", at = @At("HEAD"), cancellable = true)
	private void vailor_dread$hush(BlockState state, Level level, BlockPos pos, RandomSource random, CallbackInfo info) {
		if (!level.getEntitiesOfClass(Undermire.class, new AABB(pos).inflate(Undermire.HUSH_RANGE), Undermire::isStirring).isEmpty()) {
			info.cancel();
		}
	}
}
