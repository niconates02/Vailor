package com.vailor.household.client;

import com.vailor.household.domain.elf.Looks;
import java.util.List;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.network.chat.Component;

final class ElfRenderState extends LivingEntityRenderState {
	Looks looks = Looks.PLAIN;
	/** 1 when it is glad, 0 when it is sad. */
	float mood = 1;
	boolean asleep;
	/** On the bare ground, without a nook around it or anything to lean on. */
	boolean outdoors;
	boolean sitting;
	boolean pack;
	/** On its ankles. */
	boolean shackles;
	/** About to step through the air. */
	boolean gathering;
	final ItemStackRenderState load = new ItemStackRenderState();
	boolean loadIsBlock;
	/** As it hangs from its hand, or stands beside it. */
	final BlockModelRenderState lantern = new BlockModelRenderState();
	List<Component> speech = List.of();
}
