package com.vailor.wilds.infrastructure.river;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.HangAtSurfaceGoal;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import com.vailor.wilds.infrastructure.kit.ReturnToWaterGoal;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Spends the day in the river with only its eyes and ears out, and the night mowing the banks. The
 * water is its own: whoever comes too close is shown a very large mouth, and then what it is for.
 */
public class Hippo extends WildAnimal implements Gestures.Owner {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT)
			.livingWithin(24)
			.chasing(new Chase.Limits(400, 24, 200));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("hippo_food");
	private static final SoundEvent GRUNT = AnimalType.sound("entity.hippo.grunt");
	static final SoundEvent BELLOW = AnimalType.sound("entity.hippo.bellow");
	private static final SoundEvent BITE = AnimalType.sound("entity.hippo.bite");
	private static final SoundEvent HURT = AnimalType.sound("entity.hippo.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.hippo.death");

	private final Gestures gestures = new Gestures(this);

	public Hippo(EntityType<? extends Hippo> type, Level level) {
		super(type, level);
		xpReward = 8;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.ARMOR, 4)
				.add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.ATTACK_DAMAGE, 8)
				.add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.AMPHIBIOUS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	public float babyScale() {
		return 0.4F;
	}

	/** It walks on the river bed and floats level. */
	@Override
	public boolean swimsWithWholeBody() {
		return false;
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.removeAllGoals(goal -> goal instanceof PanicGoal);
		goalSelector.addGoal(1, new PanicGoal(this, 1.5, mob -> isBaby() ? DamageTypeTags.PANIC_CAUSES : DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
		goalSelector.addGoal(3, new GuardWaterGoal(this));
		goalSelector.addGoal(7, new GrazeAshoreGoal(this));
		goalSelector.addGoal(8, new StayWithKin(this, 6, 24));
		goalSelector.addGoal(9, new ReturnToWaterGoal(this, 1));
		goalSelector.addGoal(9, new RandomSwimmingGoal(this, 0.5, 240));
		goalSelector.addGoal(10, new HangAtSurfaceGoal(this, 0.3));
		targetSelector.addGoal(1, new HurtByTargetGoal(this));
	}

	/** Mows the plant off the ground it stands on. The turf itself stays. */
	void mow(ServerLevel level, BlockPos plant) {
		BlockState state = level.getBlockState(plant);
		if (state.is(AnimalType.blockTag("hippos_mow"))) {
			level.destroyBlock(plant, false, this);
		}
		SoundEvents.GRASS.breakSound().ifPresent(sound -> playSound(sound, 0.7F, 0.7F));
		heal(1);
	}

	/** A whole melon goes in, is crushed, and buys a while of goodwill. */
	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack offered = player.getItemInHand(hand).copyWithCount(1);
		InteractionResult result = super.mobInteract(player, hand);
		if (result.consumesAction() && isFood(offered) && level() instanceof ServerLevel level) {
			giveUp();
			swingForAttack(InteractionHand.MAIN_HAND);
			SoundEvents.WOOD.breakSound().ifPresent(sound -> playSound(sound, 1, 0.7F));
			level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, offered.getItem()),
					getX() + getForward().x * 1.6, getY(0.6), getZ() + getForward().z * 1.6, 24, 0.3, 0.2, 0.3, 0.1);
			if (offered.is(Items.MELON) && random.nextInt(3) == 0) {
				spawnAtLocation(level, Items.MELON_SEEDS);
			}
		}
		return result;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}

	@Override
	public void playAttackSound() {
		playSound(BITE);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return getTarget() == null ? GRUNT : null;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 360;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}
}
