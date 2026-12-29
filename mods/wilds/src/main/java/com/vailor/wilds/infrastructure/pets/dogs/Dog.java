package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * What the breeds share. A dog has a trade: crouch and show it an item, and it goes to work, in the way
 * of its breed. Breeds can have puppies together, and each puppy is of the breed and coat of one parent.
 */
public abstract class Dog extends WildAnimal {
	/** What its body shows while it works. */
	public enum Act {
		NONE,
		/** Nose to the ground, tail up. */
		SNIFF,
		DIG,
		/** Stock still, one paw up, nose towards what it found. */
		POINT,
		/** Low and slow, eyes on the flock. */
		CREEP
	}

	public static final int COATS = 3;
	private static final EntityDataAccessor<Byte> DATA_ACT = SynchedEntityData.defineId(Dog.class, EntityDataSerializers.BYTE);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(32).wonBy(new Trust.Rules(3, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("dog_food");
	static final SoundEvent WHINE = AnimalType.sound("entity.dog.whine");
	private static final SoundEvent PANT = AnimalType.sound("entity.dog.pant");

	/** What it was shown, until the job is done. Not saved: a dog that slept has forgotten. */
	private @Nullable ItemStack job;

	protected Dog(EntityType<? extends Dog> type, Level level) {
		super(type, level);
	}

	static AttributeSupplier.Builder build(double health, double speed, double bite) {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
				.add(Attributes.ATTACK_DAMAGE, bite).add(Attributes.STEP_HEIGHT, 1);
	}

	/** Its bark. */
	abstract SoundEvent voice();

	/** Whether showing it things means anything to it. */
	protected boolean hasTrade() {
		return true;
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
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(4, new BreedGoal(this, 1, Dog.class));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Its trade ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!hasTrade() || !isTame() || isBaby() || !isOwnedBy(player) || !player.isSecondaryUseActive() || stack.isEmpty()
				|| stack.has(DataComponents.DYE)) {
			return super.mobInteract(player, hand);
		}
		if (!level().isClientSide()) {
			sendToWork(stack);
		}
		return InteractionResult.SUCCESS;
	}

	public void sendToWork(ItemStack shown) {
		keeping().order(Order.FOLLOW);
		job = shown.copyWithCount(1);
	}

	/** Null when it has nothing to do. */
	@Nullable ItemStack job() {
		return isTame() && !isBaby() && !isOrderedToSit() && !isLeashed() && !isPassenger() ? job : null;
	}

	public boolean isAtWork() {
		return job != null;
	}

	/** A bark if it went well, a whine if not. */
	void finishJob(boolean well) {
		if (job != null) {
			makeSound(well ? voice() : WHINE);
			if (well) {
				keeping().pleased(1200);
			} else {
				level().broadcastEntityEvent(this, (byte) 6);
			}
		}
		job = null;
		act(Act.NONE);
	}

	@Nullable ServerPlayer owner() {
		return getOwner() instanceof ServerPlayer owner && owner.level() == level() && owner.isAlive() && !owner.isSpectator()
				? owner : null;
	}

	/** Known on both sides. */
	public Act act() {
		return Act.values()[entityData.get(DATA_ACT)];
	}

	void act(Act act) {
		entityData.set(DATA_ACT, (byte) act.ordinal());
	}

	// ---- Puppies ----

	@Override
	public boolean canMate(Animal partner) {
		return partner != this && partner instanceof Dog && isInLove() && partner.isInLove();
	}

	/** Takes after one parent in everything. */
	@Override
	public @Nullable AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return partner != this && partner instanceof Dog other && random.nextBoolean() ? other.getBreedOffspring(level, other)
				: super.getBreedOffspring(level, this);
	}

	// ---- Voice ----

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : random.nextInt(3) == 0 ? voice() : PANT;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WOLF_STEP, 0.15F, 1);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_ACT, (byte) 0);
	}
}
