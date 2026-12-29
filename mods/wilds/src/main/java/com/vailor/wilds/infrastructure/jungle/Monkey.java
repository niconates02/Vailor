package com.vailor.wilds.infrastructure.jungle;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.jungle.Theft;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.pets.FetchForOwner;
import com.vailor.wilds.infrastructure.pets.HandyPet;
import com.vailor.wilds.infrastructure.pets.PickFruit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/**
 * Lives in troops, climbs trees, and snatches food from careless hands. It only plays with what it
 * takes: the food always comes back down. Won over with fruit, it rides a shoulder and makes itself
 * useful.
 */
public class Monkey extends HandyPet {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(32).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("monkey_food");

	private static final SoundEvent CHATTER = AnimalType.sound("entity.monkey.chatter");
	private static final SoundEvent SNATCH = AnimalType.sound("entity.monkey.snatch");
	private static final SoundEvent HURT = AnimalType.sound("entity.monkey.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.monkey.death");

	public Monkey(EntityType<? extends Monkey> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.28)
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

	/** Brown, golden or dark. */
	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(3);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Tiger.class, 10, 1.2, 1.5) {
			@Override
			public boolean canUse() {
				return !isTame() && !isClimbing() && super.canUse();
			}
		});
		goalSelector.addGoal(2, new PlayWithLoot(this));
		goalSelector.addGoal(3, new SnatchFood(this));
		goalSelector.addGoal(5, new FetchForOwner(this, 1.3));
		goalSelector.addGoal(5, new PickFruit(this, 1.2));
		goalSelector.addGoal(8, new HangInTrees(this));
		goalSelector.addGoal(9, new StayWithKin(this, 7, 24));
		goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Snatching ----

	/** Whether this is a plain piece of food, nothing a player would mourn. */
	public boolean wouldTake(ItemStack stack) {
		return !stack.isEmpty() && Theft.canTake(new Theft.Held(stack.has(DataComponents.FOOD),
				stack.has(DataComponents.TOOL) || stack.has(DataComponents.WEAPON) || stack.isDamageableItem(),
				stack.has(DataComponents.EQUIPPABLE), stack.has(DataComponents.CUSTOM_NAME),
				stack.getRarity() != Rarity.COMMON || stack.isEnchanted() || stack.has(DataComponents.CONTAINER)
						|| stack.has(DataComponents.BUNDLE_CONTENTS), isFood(stack)));
	}

	/** Takes one piece, if it is still there to take. */
	public boolean snatch(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (isTame() || isCarrying() || !isAlive() || !wouldTake(held)) {
			return false;
		}
		carry(held.split(1));
		makeSound(SNATCH);
		return true;
	}

	void nibble(ServerLevel level) {
		swingForAttack(InteractionHand.MAIN_HAND);
		playSound(SoundEvents.FOX_EAT, 0.6F, 1.3F);
		level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, carried().getItem()),
				getX(), getEyeY() - 0.1, getZ(), 3, 0.1, 0.1, 0.1, 0.03);
	}

	/** A better offer, or a slap, makes a thief let go. */
	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isTame() && isFood(player.getItemInHand(hand))) {
			putDown();
		}
		return super.mobInteract(player, hand);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && !isTame()) {
			putDown();
		}
		return hurt;
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : CHATTER;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 320;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	@Override
	protected float getSoundVolume() {
		return 0.6F;
	}
}
