package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Tint;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.pets.ShoulderPet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jspecify.annotations.Nullable;

/** Takes the colour of what it sits on, little by little. That goes for its owner's clothes too, when it rides on a shoulder. */
public final class Chameleon extends ShoulderPet {
	private static final int CHANGES_EVERY = 5;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(16).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("chameleon_food");
	private static final HomePet.Voice VOICE = HomePet.Voice.of("chameleon", "hiss", 700);

	public Chameleon(EntityType<? extends Chameleon> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.14)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	/** It would spoil the effect. */
	@Override
	protected boolean wearsCollar() {
		return false;
	}

	/** Its look is its colour, 0xRRGGBB. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return Tint.AT_EASE;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(7, new RestGoal(this, 1, 8, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Colour ----

	/** The colour a map would show, of what lies at its feet or else of the ground. */
	private static int around(Level level, BlockPos feet) {
		BlockState cover = level.getBlockState(feet);
		BlockPos at = cover.getMapColor(level, feet) == MapColor.NONE || !cover.getFluidState().isEmpty() ? feet.below() : feet;
		MapColor colour = level.getBlockState(at).getMapColor(level, at);
		return colour == MapColor.NONE ? Tint.AT_EASE : Tint.within(colour.col);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (tickCount % CHANGES_EVERY == 0) {
			setVariant(Tint.towards(variant(), around(level, BlockPos.containing(getX(), getY() + 0.1, getZ()))));
		}
	}

	/** While it rides, it is only data in its owner. */
	public static void changeOnShoulder(ServerPlayer owner) {
		if (owner.tickCount % CHANGES_EVERY != 0) {
			return;
		}
		ItemStack shirt = owner.getItemBySlot(EquipmentSlot.CHEST);
		int wanted = shirt.has(DataComponents.DYED_COLOR) ? Tint.within(DyedItemColor.getOrDefault(shirt, Tint.AT_EASE) & 0xFFFFFF)
				: around(owner.level(), owner.blockPosition());
		for (CompoundTag rider : new CompoundTag[] {owner.getShoulderEntityLeft(), owner.getShoulderEntityRight()}) {
			if (rider.read("id", EntityType.CODEC).orElse(null) == HomePets.CHAMELEON) {
				rider.putInt("Variant", Tint.towards(rider.getIntOr("Variant", Tint.AT_EASE), wanted));
			}
		}
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : VOICE.call();
	}

	@Override
	public int getAmbientSoundInterval() {
		return VOICE.every();
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return VOICE.hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return VOICE.death();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
	}
}
