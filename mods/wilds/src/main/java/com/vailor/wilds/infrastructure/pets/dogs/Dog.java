package com.vailor.wilds.infrastructure.pets.dogs;

import com.mojang.serialization.Codec;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Fetching;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.domain.pets.Training;
import com.vailor.wilds.domain.pets.Trick;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import com.vailor.wilds.infrastructure.pets.FetchForOwner;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * What the breeds share. A dog has a trade: crouch and show it an item, and it goes to work, in the way
 * of its breed. Click it with a stick and it tries a trick; a treat right after teaches it. It brings back a stick
 * that was thrown for it. Breeds can have puppies together, and each puppy is of the breed and coat of one parent.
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
		CREEP,
		SITS(Trick.SIT),
		GIVES_PAW(Trick.GIVE_PAW),
		LIES_DOWN(Trick.LIE_DOWN),
		ROLLS_OVER(Trick.ROLL_OVER),
		SPEAKS(Trick.SPEAK);

		private final @Nullable Trick trick;

		Act() {
			this(null);
		}

		Act(@Nullable Trick trick) {
			this.trick = trick;
		}

		/** Null for what belongs to its work. */
		public @Nullable Trick trick() {
			return trick;
		}

		public static Act of(Trick trick) {
			return values()[SITS.ordinal() + trick.ordinal()];
		}
	}

	public static final int COATS = 3;
	private static final EntityDataAccessor<Byte> DATA_ACT = SynchedEntityData.defineId(Dog.class, EntityDataSerializers.BYTE);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(32).wonBy(new Trust.Rules(3, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("dog_food");
	static final SoundEvent WHINE = AnimalType.sound("entity.dog.whine");
	private static final SoundEvent PANT = AnimalType.sound("entity.dog.pant");

	private static final TagKey<Item> TOYS = AnimalType.itemTag("dogs_fetch");
	private static final Codec<List<Integer>> TRICKS = Codec.INT.listOf();

	private Training training = new Training();
	/** Made while the goals are, before the fields of this class. Server only. */
	private Perform stage;
	/** Only {@link #mouth()} knows whether it is there yet. */
	private @Nullable Mouth mouth;
	/** What it was shown, until the job is done. Not saved: a dog that slept has forgotten. */
	private @Nullable ItemStack job;
	/** Client only: when it began to show its present act. */
	private int actSince;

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
		stage = new Perform(this);
		goalSelector.addGoal(0, stage);
		goalSelector.addGoal(5, new FetchForOwner(this, mouth(), 1.3, this::wasThrownForIt, Fetching.Manners.PLAYFUL));
		goalSelector.addGoal(4, new BreedGoal(this, 1, Dog.class));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Tricks and play ----

	/** One stick is a game, a heap of them is rubbish. */
	private boolean wasThrownForIt(ItemEntity lying) {
		return lying.getItem().is(TOYS) && lying.getItem().getCount() == 1 && lying.getOwner() != null && lying.getOwner() == getOwner();
	}

	/** The goals ask for it before the fields of this class are set, and a client has no goals. */
	Mouth mouth() {
		if (mouth == null) {
			mouth = new Mouth(this);
		}
		return mouth;
	}

	/** What it can do. Server only. */
	public Training training() {
		return training;
	}

	/** Does this at the next moment it can, facing somebody, whether it learned it or not. */
	public void perform(Trick trick, Entity before) {
		stage.ask(trick, before);
	}

	/** Its owner points a stick at it. */
	private void askForTrick(ServerPlayer owner) {
		if (stage.isPerforming()) {
			return;
		}
		Trick trick = training.ask();
		Component name = Component.translatable("vailor_wilds.trick." + trick.name().toLowerCase(Locale.ROOT));
		boolean known = training.knows(trick);
		if (training.obeys(trick, random.nextFloat())) {
			perform(trick, owner);
			training.performed(trick, level().getGameTime());
			tell(owner, known ? "does" : "tries", name);
		} else {
			makeSound(WHINE);
			level().broadcastEntityEvent(this, (byte) 6);
			tell(owner, "puzzled", name);
		}
	}

	private void tell(ServerPlayer owner, String what, Component trick) {
		owner.sendOverlayMessage(Component.translatable("vailor_wilds.trick." + what, getDisplayName(), trick));
	}

	private void takeTreat(ServerPlayer owner, InteractionHand hand, ItemStack treat) {
		usePlayerItem(owner, hand, treat);
		playSound(SoundEvents.GENERIC_EAT.value(), 0.5F, 1.2F);
		heal(1);
		Trick trick = training.reward();
		keeping().pleased(600);
		Component name = Component.translatable("vailor_wilds.trick." + trick.name().toLowerCase(Locale.ROOT));
		if (training.knows(trick)) {
			level().broadcastEntityEvent(this, (byte) 7);
			tell(owner, "learned", name);
		} else {
			((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1), getZ(), 5, 0.3, 0.2, 0.3, 0);
			owner.sendOverlayMessage(Component.translatable("vailor_wilds.trick.learning", getDisplayName(), name, training.rewards(trick), Training.LESSONS));
		}
	}

	// ---- Its trade ----

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (isTame() && isOwnedBy(player)) {
			if (player instanceof ServerPlayer owner && isFood(stack) && training.deservesTreat(level().getGameTime())) {
				takeTreat(owner, hand, stack);
				return InteractionResult.SUCCESS_SERVER;
			}
			if (stack.is(Items.STICK) && !player.isSecondaryUseActive()) {
				if (player instanceof ServerPlayer owner) {
					askForTrick(owner);
				}
				return InteractionResult.SUCCESS;
			}
		}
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

	/** How long it has shown its present act. Client only. */
	public float actTicks(float partialTick) {
		return tickCount - actSince + partialTick;
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> changed) {
		super.onSyncedDataUpdated(changed);
		if (DATA_ACT.equals(changed)) {
			actSince = tickCount;
		}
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
	public void die(DamageSource source) {
		mouth().putDown();
		super.die(source);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.store("Tricks", TRICKS, training.rewards());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		training = Training.of(input.read("Tricks", TRICKS).orElse(List.of()));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_ACT, (byte) 0);
	}
}
