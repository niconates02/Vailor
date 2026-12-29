package com.vailor.wilds.client.kit;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.item.DyeColor;
import org.jspecify.annotations.Nullable;

/** What most models want to know about a {@code WildAnimal}. Extend it, with {@link AnimalRenderer}, to say more. */
public class AnimalRenderState extends LivingEntityRenderState {
	public int variant;
	/** Between 0 and a full circle, different for each animal: add it to slow habits, so that a group does not move as one. */
	public float phase;
	/** 0 up and about, 1 lying down. */
	public float rest;
	/** 0 mouth shut, 1 the middle of a bite. */
	public float bite;
	/** Has someone in its jaws. */
	public boolean holding;
	/** Turn of a death roll, in radians. The renderer applies it. */
	public float roll;
	public boolean saddled;
	/** Swims with its whole body, so it points where it looks. */
	public boolean swimming;
	/** Its own pet's mood: 0 ordinary, 1 a good one. The base model wags the tail for it. */
	public float cheer;
	/** A pet that is badly hurt. The base model hangs its head and tail. */
	public boolean down;
	/** Null for a wild one and for a pet without. */
	public @Nullable DyeColor collar;
}
