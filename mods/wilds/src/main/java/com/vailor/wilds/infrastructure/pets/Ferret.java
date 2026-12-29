package com.vailor.wilds.infrastructure.pets;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Mischief;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Goes down holes one block high and brings out what lies in them. Now and then it borrows something
 * small and shiny from its owner and dances about with it. Reach for it with an empty hand to play, and
 * it gives the thing back; if nobody does, it brings it back by itself.
 */
public class Ferret extends HandyPet {
	public static final int COATS = 4;
	private static final EntityDataAccessor<Boolean> DANCING =
			SynchedEntityData.defineId(Ferret.class, EntityDataSerializers.BOOLEAN);
	private static final Habits HABITS = Habits.active(DailyRhythm.DAWN_AND_DUSK).livingWithin(32).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("ferret_food");
	private static final TagKey<Item> SHINY = AnimalType.itemTag("ferrets_borrow");
	static final SoundEvent CHUCKLE = AnimalType.sound("entity.ferret.chuckle");
	private static final SoundEvent HURT = AnimalType.sound("entity.ferret.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.ferret.death");
	private static final int PLAYS_FOR = 60;
	/** A new friend behaves for a while. */
	private static final int BEHAVES_FOR = 3000;

	/** When it took what it holds, or 0 if that was not a theft. */
	private long tookAt;
	/** What it holds came out of its owner's pocket. It keeps that until it can give it back. */
	private boolean owners;
	private long stealsAgainAt;
	private int danceTicks;

	public Ferret(EntityType<? extends Ferret> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.3)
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

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 6, 1.1, 1.5, player -> !isTame() && !player.isCrouching()
				&& !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(5, new FetchForOwner(this, 1.3, this::isDownAHole));
		goalSelector.addGoal(5, new BorrowShinyThing(this));
		goalSelector.addGoal(7, new RestGoal(this, 1, 10, (level, ground) -> level.isEmptyBlock(ground.above())
				&& level.getBlockState(ground).isFaceSturdy(level, ground, Direction.UP)));
		goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- Holes ----

	/** Under a ceiling one block up, where a person does not fit. */
	private boolean isDownAHole(ItemEntity lying) {
		BlockPos above = lying.blockPosition().above();
		return !level().getBlockState(above).getCollisionShape(level(), above).isEmpty();
	}

	// ---- Borrowing ----

	static boolean wants(ItemStack stack) {
		return !stack.isEmpty() && Mischief.wants(new Mischief.Thing(stack.is(SHINY), stack.has(DataComponents.CUSTOM_NAME)
				|| stack.isEnchanted() || stack.isDamageableItem()));
	}

	boolean isInTheMood() {
		return isTame() && !isBaby() && !isOrderedToSit() && !isLeashed() && !isCarrying() && !isResting()
				&& level().getGameTime() >= stealsAgainAt;
	}

	/** For tests, and for a ferret that has just thought of it. */
	public void feelLikeMischief() {
		stealsAgainAt = 0;
	}

	void borrow(ItemStack one) {
		carry(one);
		owners = true;
		tookAt = level().getGameTime();
		stealsAgainAt = Mischief.nextTime(tookAt, random.nextFloat());
		makeSound(CHUCKLE);
	}

	/** Has something that is not on its way back yet. */
	public boolean hasBorrowed() {
		return tookAt != 0 && isCarrying();
	}

	@Override
	protected boolean bringsWhatItCarries() {
		return !hasBorrowed();
	}

	@Override
	public ItemStack handOver() {
		tookAt = 0;
		owners = false;
		return super.handOver();
	}

	@Override
	protected boolean holdsOwnersThing() {
		return owners && isCarrying();
	}

	/** Its owner gets the thing back wherever they are, for a drop could burn or fall into the void. */
	@Override
	public void die(DamageSource source) {
		ServerPlayer owner = !holdsOwnersThing() || getOwnerReference() == null || level().getServer() == null ? null
				: level().getServer().getPlayerList().getPlayer(getOwnerReference().getUUID());
		if (owner != null && owner.isAlive() && owner.getInventory().add(carried())) {
			handOver();
		}
		super.die(source);
	}

	@Override
	public void tame(Player player) {
		super.tame(player);
		stealsAgainAt = level().getGameTime() + BEHAVES_FOR;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (hasBorrowed() && Mischief.isBored(tookAt, level.getGameTime())) {
			tookAt = 0;
		}
		danceTicks = Math.max(0, danceTicks - 1);
		// It cannot keep still with a thing like that in its mouth.
		entityData.set(DANCING, danceTicks > 0 || hasBorrowed() && tickCount % 80 < 30 && !isOrderedToSit());
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isTame() || !isOwnedBy(player) || !isCarrying() || !player.getItemInHand(hand).isEmpty()) {
			return super.mobInteract(player, hand);
		}
		if (player instanceof ServerPlayer owner) {
			play(owner);
		}
		return InteractionResult.SUCCESS;
	}

	private void play(ServerPlayer owner) {
		ItemStack thing = handOver();
		owner.getInventory().add(thing);
		if (!thing.isEmpty()) {
			spawnAtLocation(owner.level(), thing);
		}
		playSound(SoundEvents.ITEM_PICKUP, 0.3F, 1.6F);
		makeSound(CHUCKLE);
		danceTicks = PLAYS_FOR;
		patted(owner);
		owner.level().sendParticles(ParticleTypes.HEART, getX(), getY(1) + 0.2, getZ(), 2, 0.3, 0.1, 0.3, 0);
	}

	// ---- Body and voice ----

	/** Its special posture is the war dance: stiff-legged hops with an arched back. */
	@Override
	public boolean isPosing() {
		return entityData.get(DANCING);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return isResting() ? null : CHUCKLE;
	}

	@Override
	public int getAmbientSoundInterval() {
		return 400;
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
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.WOLF_STEP, 0.05F, 1.6F);
	}

	// ---- Saving ----

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DANCING, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("BorrowedAt", tookAt);
		output.putBoolean("OwnersThing", owners);
		output.putLong("StealsAgainAt", stealsAgainAt);
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		tookAt = input.getLongOr("BorrowedAt", 0);
		owners = input.getBooleanOr("OwnersThing", tookAt != 0);
		stealsAgainAt = input.getLongOr("StealsAgainAt", 0);
	}
}
