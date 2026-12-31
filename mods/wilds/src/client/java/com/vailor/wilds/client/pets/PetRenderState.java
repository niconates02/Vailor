package com.vailor.wilds.client.pets;

import com.vailor.wilds.client.kit.AnimalRenderState;
import com.vailor.wilds.infrastructure.pets.dogs.Dog;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/** What the models of pets and jungle animals want to know beyond the kit's state. */
public class PetRenderState extends AnimalRenderState {
	/** Wings: 0 folded, 1 in full flight. */
	public float spread;
	/** In its own special posture: climbing, creeping, beating its chest. */
	public boolean posing;
	public boolean onShoulder;
	/** Rests lying down, where {@code rest} alone may also mean sitting. */
	public boolean lying;
	/** Dogs only. */
	public Dog.Act act = Dog.Act.NONE;
	/** For how long it has shown that, in ticks. */
	public float actTicks;
	/** Mountain dogs only. */
	public boolean pack;
	/** Tortoises only: asleep in the ground. */
	public boolean dugIn;
	/** Hamsters only: cheeks full, and running in a wheel. */
	public boolean stuffed;
	public boolean inWheel;
	/** Birds with a crest: 0 lies flat, 1 stands up. */
	public float crest;
	/** Woolly rabbits: their wool has yet to grow back. */
	public boolean brushed;
	/** What the texture is multiplied with. */
	public int tint = -1;
	/** Geckos only: how it lies against what it clings to, and where that touches it, seen from its position. */
	public @Nullable Quaternionf attitude;
	public Vec3 contact = Vec3.ZERO;
	/** What it carries in its hand. Empty for most. */
	public final ItemStackRenderState carried = new ItemStackRenderState();
}
