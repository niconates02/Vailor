package com.vailor.stonewake.infrastructure.mixin;

import com.vailor.stonewake.infrastructure.making.GolemBuilding;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game knows its own golems only. Dispensers ask first whether a head would finish one. */
@Mixin(CarvedPumpkinBlock.class)
abstract class CarvedPumpkinBlockMixin {
	@Inject(method = "trySpawnGolem", at = @At("HEAD"))
	private void vailor_stonewake$build(Level level, BlockPos head, CallbackInfo info) {
		GolemBuilding.headAppeared(level, head);
	}

	@Inject(method = "canSpawnGolem", at = @At("RETURN"), cancellable = true)
	private void vailor_stonewake$wouldFinish(LevelReader level, BlockPos head, CallbackInfoReturnable<Boolean> info) {
		if (!info.getReturnValueZ() && GolemBuilding.finishedBy(level, head) != null) {
			info.setReturnValue(true);
		}
	}
}
