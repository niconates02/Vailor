package com.vailor.core.gametest.mixin;

import com.vailor.core.gametest.LandRightsTest;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only a dedicated server protects its spawn, and tests run on another kind. This gives it a spawn where a test says. */
@Mixin(MinecraftServer.class)
public abstract class SpawnMixin {
	@Inject(method = "isUnderSpawnProtection", at = @At("HEAD"), cancellable = true)
	private void vailor$protects(ServerLevel level, BlockPos pos, Player player, CallbackInfoReturnable<Boolean> callback) {
		if (LandRightsTest.SPAWN.contains(pos)) {
			callback.setReturnValue(true);
		}
	}
}
