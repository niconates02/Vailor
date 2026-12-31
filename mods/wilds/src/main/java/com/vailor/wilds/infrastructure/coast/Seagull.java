package com.vailor.wilds.infrastructure.coast;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.jungle.Theft;
import com.vailor.wilds.infrastructure.behaviour.Gestures;
import com.vailor.wilds.infrastructure.behaviour.HeadDownGoal;
import com.vailor.wilds.infrastructure.behaviour.ScavengeGoal;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Struts about the beach, circles over it, trails boats and carries off whatever food somebody left lying about. It eats
 * that after half a minute; struck or killed before then, it drops it as it was.
 */
public class Seagull extends CoastBird {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(48);
	private static final TagKey<Item> FOOD = AnimalType.itemTag("seagull_food");
	private static final SoundEvent CALL = AnimalType.sound("entity.seagull.call");
	private static final SoundEvent HURT = AnimalType.sound("entity.seagull.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.seagull.death");
	/** Ticks before it eats what it stole. */
	static final int EATS_AFTER = 600;
	private static final int CALLS_FOR = 24;

	private int loot;
	private int calling;
	private long stealsAgainAt;

	public Seagull(EntityType<? extends Seagull> type, Level level) {
		super(type, level, 0.2F);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2)
				.add(Attributes.FLYING_SPEED, 1).add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(1, new FlyOffGoal(this, true));
		goalSelector.addGoal(3, new StealFoodGoal(this));
		goalSelector.addGoal(7, new TrailBoatGoal(this));
		goalSelector.addGoal(7, new SettleGoal(this, 0));
		goalSelector.addGoal(8, new ComeAshoreGoal(this));
		goalSelector.addGoal(8, new WheelGoal(this, 10, 9, 900, 260, this::position));
		goalSelector.addGoal(9, new WalkTheBeachGoal(this, 0.8, 90));
		goalSelector.addGoal(9, new HeadDownGoal(this, 200, 24, this::stands, () -> { }));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	/** They come in larger groups than the game allows by itself. */
	@Override
	public int getMaxSpawnClusterSize() {
		return 6;
	}

	// ---- What it stole ----

	public ItemStack carried() {
		return getMainHandItem();
	}

	public boolean isCarrying() {
		return !carried().isEmpty();
	}

	/** A plain piece of food. Nothing named, golden, enchanted, or that is more than food. */
	public static boolean wouldTake(ItemStack stack) {
		return !stack.isEmpty() && Theft.canTake(new Theft.Held(stack.has(DataComponents.FOOD),
				stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON) || stack.isDamageableItem(),
				stack.has(DataComponents.EQUIPPABLE), stack.has(DataComponents.CUSTOM_NAME),
				stack.getRarity() != Rarity.COMMON || stack.isEnchanted() || stack.has(DataComponents.CONTAINER)
						|| stack.has(DataComponents.BUNDLE_CONTENTS) || isMoreThanAMeal(stack.get(DataComponents.FOOD)), false));
	}

	/** What is eaten on a full stomach too, as golden apples are, is eaten for something else. */
	private static boolean isMoreThanAMeal(@Nullable FoodProperties food) {
		return food != null && food.canAlwaysEat();
	}

	boolean wantsToSteal() {
		return !isBaby() && !isCarrying() && isAlive() && !isInLove() && isActiveNow() && level().getGameTime() >= stealsAgainAt;
	}

	/** Leaves everything alone for so long. */
	void contentFor(int ticks) {
		stealsAgainAt = Math.max(stealsAgainAt, level().getGameTime() + ticks);
	}

	/** Takes one piece off the ground into its bill. */
	void steal(ItemEntity item) {
		ItemStack rest = item.getItem().copy();
		ItemStack piece = rest.split(1);
		if (isCarrying() || piece.isEmpty() || !item.isAlive()) {
			return;
		}
		if (rest.isEmpty()) {
			item.discard();
		} else {
			item.setItem(rest);
		}
		setItemSlot(EquipmentSlot.MAINHAND, piece);
		setGuaranteedDrop(EquipmentSlot.MAINHAND);
		loot = 0;
		swingForAttack(InteractionHand.MAIN_HAND);
	}

	private void drop() {
		if (level() instanceof ServerLevel level && isCarrying()) {
			ItemStack stolen = carried();
			setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			ItemEntity dropped = spawnAtLocation(level, stolen);
			if (dropped != null) {
				dropped.setExtendedLifetime();
			}
			contentFor(1200);
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt) {
			drop();
		}
		return hurt;
	}

	@Override
	public void die(DamageSource source) {
		drop();
		super.die(source);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isCarrying() && ++loot >= EATS_AFTER && stands()) {
			swingForAttack(InteractionHand.MAIN_HAND);
			ScavengeGoal.eat(this, carried());
			setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
			contentFor(2400);
			heal(2);
		}
		if (calling > 0 && --calling == 0) {
			Gestures.set(this, Gestures.HIGH, false);
		}
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("Loot", loot);
		output.putLong("StealsAgainAt", stealsAgainAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		loot = input.getIntOr("Loot", 0);
		stealsAgainAt = input.getLongOr("StealsAgainAt", 0);
	}

	// ---- Voice ----

	/** On the ground it throws its head up to call. */
	@Override
	public void playAmbientSound() {
		super.playAmbientSound();
		if (!level().isClientSide() && !isResting() && stands() && hasPose(Pose.STANDING)) {
			Gestures.set(this, Gestures.HIGH, true);
			calling = CALLS_FOR;
		}
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() || isCarrying() ? null : CALL;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 320;
	}

	/** Heard from afar in the air. */
	@Override
	protected float getSoundVolume() {
		return onGround() ? 0.6F : 1.1F;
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
