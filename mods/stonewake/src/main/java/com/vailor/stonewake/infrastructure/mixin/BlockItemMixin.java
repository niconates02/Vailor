package com.vailor.stonewake.infrastructure.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.vailor.stonewake.infrastructure.making.GolemBuilding;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A golem belongs to whoever set down its head, and the block itself is not told who that was. */
@Mixin(BlockItem.class)
abstract class BlockItemMixin {
	@WrapOperation(method = "place", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/BlockItem;placeBlock(Lnet/minecraft/world/item/context/BlockPlaceContext;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean vailor_stonewake$inTheirName(BlockItem item, BlockPlaceContext context, BlockState state, Operation<Boolean> place) {
		return GolemBuilding.placing(context.getPlayer(), () -> place.call(item, context, state));
	}
}
