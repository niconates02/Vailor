package com.vailor.encore.infrastructure.mixin;

import com.vailor.encore.infrastructure.wildfire.FortressGuests;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Who lives on the bricks of a fortress is a fixed list in the code of the game, out of reach of any data. */
@Mixin(NaturalSpawner.class)
abstract class NaturalSpawnerMixin {
	@Inject(method = "mobsAt", at = @At("RETURN"), cancellable = true)
	private static void vailor_encore$addWildfire(ServerLevel level, StructureManager structures, ChunkGenerator generator, MobCategory category, BlockPos pos,
			CallbackInfoReturnable<WeightedList<MobSpawnSettings.SpawnerData>> info) {
		info.setReturnValue(FortressGuests.withWildfire(info.getReturnValue()));
	}
}
