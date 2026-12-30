package com.vailor.machina.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
	@Accessor("activeLayerCount")
	int vailor_machina$count();

	@Accessor("layers")
	ItemStackRenderState.LayerRenderState[] vailor_machina$layers();
}
