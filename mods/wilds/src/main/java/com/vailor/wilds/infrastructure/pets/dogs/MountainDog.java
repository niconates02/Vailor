package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Baggage;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Big, slow and warm. Carries a small pack, made of a chest, and nobody beside it freezes, however deep
 * the snow. Everything in the pack is saved with the dog and falls to the ground if it dies.
 */
public final class MountainDog extends Dog {
	public static final int WARMS_WITHIN = 4;
	private static final int WARMS_EVERY = 10;
	/** Three times what the cold takes in the meantime. */
	private static final int THAWS = 3 * WARMS_EVERY;
	private static final EntityDataAccessor<Boolean> DATA_PACK =
			SynchedEntityData.defineId(MountainDog.class, EntityDataSerializers.BOOLEAN);
	private static final SoundEvent VOICE = AnimalType.sound("entity.mountain_dog.bark");
	private static final SoundEvent HURT = AnimalType.sound("entity.mountain_dog.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.mountain_dog.death");
	private final Baggage pack = new Baggage(this, 1, 2, this::hasPack);

	public MountainDog(EntityType<? extends MountainDog> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(30, 0.26, 3).add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
	}

	@Override
	protected boolean hasTrade() {
		return false;
	}

	// ---- The pack ----

	/** Known on both sides. */
	public boolean hasPack() {
		return entityData.get(DATA_PACK);
	}

	/** Server only. Empty without a pack. */
	public SimpleContainer pack() {
		return pack.items();
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!isTame() || isBaby() || !isOwnedBy(player)) {
			return super.mobInteract(player, hand);
		}
		ItemStack stack = player.getItemInHand(hand);
		if (stack.is(Items.CHEST) && !hasPack()) {
			if (!level().isClientSide()) {
				entityData.set(DATA_PACK, true);
				stack.consume(1, player);
				playSound(SoundEvents.DONKEY_CHEST, 1, 1.1F);
			}
			return InteractionResult.SUCCESS;
		}
		if (hasPack() && player.isSecondaryUseActive()) {
			if (!level().isClientSide()) {
				pack.open(player);
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** Its owner's shears take the pack off before the collar. */
	@Override
	protected boolean attemptToShearEquipment(Player player, InteractionHand hand, ItemStack shears) {
		if (!hasPack() || !isOwnedBy(player)) {
			return super.attemptToShearEquipment(player, hand, shears);
		}
		if (level() instanceof ServerLevel level) {
			dropPack(level);
			shears.hurtAndBreak(1, player, hand);
			playSound(SoundEvents.SHEARS_SNIP.value(), 1, 1);
		}
		return true;
	}

	private void dropPack(ServerLevel level) {
		pack.spill(level);
		spawnAtLocation(level, Items.CHEST);
		entityData.set(DATA_PACK, false);
	}

	@Override
	protected void dropEquipment(ServerLevel level) {
		super.dropEquipment(level);
		if (hasPack()) {
			dropPack(level);
		}
	}

	// ---- Its warmth ----

	@Override
	public boolean canFreeze() {
		return false;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isTame() && tickCount % WARMS_EVERY == 0) {
			level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WARMS_WITHIN), other -> other.getTicksFrozen() > 0
					&& (other instanceof Player || other.isAlliedTo(this) || isOwnedBy(other)))
					.forEach(other -> other.setTicksFrozen(Math.max(0, other.getTicksFrozen() - THAWS)));
		}
	}

	@Override
	SoundEvent voice() {
		return VOICE;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return DEATH;
	}

	// ---- Saving ----

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_PACK, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("Pack", hasPack());
		if (hasPack()) {
			pack.save(output, "PackItems");
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		entityData.set(DATA_PACK, input.getBooleanOr("Pack", false));
		pack.load(input, "PackItems");
	}
}
