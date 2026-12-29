package com.vailor.encore.infrastructure.mixin;

import com.vailor.encore.infrastructure.golem.GolemBuilding;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chiseled tuff is a plain block with no class of its own to ask when it is placed. */
@Mixin(Block.class)
abstract class BlockMixin {
	@Inject(method = "setPlacedBy", at = @At("HEAD"))
	private void vailor_encore$buildGolem(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack, CallbackInfo info) {
		GolemBuilding.placed(level, pos, state, by);
	}
}
