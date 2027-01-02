package com.vailor.encore.infrastructure.moobloom;

import com.vailor.core.game.LandRights;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.moobloom.FlowerTrail;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SuspiciousEffectHolder;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The flower cow. Bees take it for a flower, and here and there it leaves one where it walked. */
public final class Moobloom extends AbstractCow implements Shearable {
	static final TagKey<Block> PLANTS_ON = TagKey.create(Registries.BLOCK, EncoreMod.id("moobloom_plants_on"));
	private static final ResourceKey<LootTable> SHEARING = ResourceKey.create(Registries.LOOT_TABLE, EncoreMod.id("shearing/moobloom"));
	private static final int TICKS_BETWEEN_THOUGHTS = 20;
	private static final int COUNTS_FLOWERS_WITHIN = 5;
	/** On guarded ground it keeps its flower, and asks again only after so long. */
	private static final int RESTS_WHEN_REFUSED = 600;
	private static final double AREA = 48;
	private static final int MOST_IN_AREA = 4;

	private static final EntityDataAccessor<Boolean> DATA_POLLINATED = SynchedEntityData.defineId(Moobloom.class, EntityDataSerializers.BOOLEAN);
	/** Glowstone's dust is of the palest gold, and sinks slowly. */
	private static final BlockParticleOption POLLEN = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GLOWSTONE.defaultBlockState());
	private static final int POLLEN_EVERY = 2;

	private FlowerTrail trail = new FlowerTrail();
	private Vec3 lastSeenAt = Vec3.ZERO;
	private long restsUntil;

	public Moobloom(EntityType<? extends Moobloom> type, Level level) {
		super(type, level);
	}

	public static boolean canSpawn(EntityType<Moobloom> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return checkAnimalSpawnRules(type, level, reason, pos, random)
				&& (reason != EntitySpawnReason.NATURAL
				|| level.getEntitiesOfClass(Moobloom.class, new AABB(pos).inflate(AREA)).size() < MOST_IN_AREA);
	}

	/** The young have only buds, which a bee ignores. */
	public boolean isInBloom() {
		return isAlive() && !isBaby();
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_POLLINATED, false);
	}

	/** A bee has been here: the next bucket is golden, or the next bowl is full. */
	public boolean isPollinated() {
		return entityData.get(DATA_POLLINATED);
	}

	void pollinate() {
		if (isInBloom()) {
			entityData.set(DATA_POLLINATED, true);
		}
	}

	/** Pollen drifts down past its sides for as long as the golden milk or the stew waits. */
	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide() && isPollinated() && random.nextInt(POLLEN_EVERY) == 0) {
			level().addParticle(POLLEN, getRandomX(0.9), getY() + getBbHeight() * (0.8 + random.nextDouble() * 0.6), getRandomZ(0.9), 0, 0, 0);
		}
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % TICKS_BETWEEN_THOUGHTS != 0 || isBaby()) {
			return;
		}
		double walked = lastSeenAt == Vec3.ZERO ? 0 : position().subtract(lastSeenAt).horizontalDistance();
		lastSeenAt = position();
		trail.pass(TICKS_BETWEEN_THOUGHTS, walked);
		if (trail.isReady() && canPlantAt(level, blockPosition()) && trail.leaveFlower(flowersNear(level))) {
			level.setBlockAndUpdate(blockPosition(), Blocks.DANDELION.defaultBlockState());
			level.gameEvent(GameEvent.BLOCK_PLACE, blockPosition(), GameEvent.Context.of(this));
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 6, 0.4, 0.3, 0.4, 0);
			playSound(EncoreSounds.MOOBLOOM_BLOOM, 0.6F, 1);
		}
	}

	private boolean canPlantAt(ServerLevel level, BlockPos pos) {
		if (level.getGameTime() < restsUntil || !onGround() || !level.getGameRules().get(GameRules.MOB_GRIEFING) || !level.getBlockState(pos).isAir()
				|| !level.getBlockState(pos.below()).is(PLANTS_ON)) {
			return false;
		}
		if (LandRights.isOpen(level, pos, this)) {
			return true;
		}
		restsUntil = level.getGameTime() + RESTS_WHEN_REFUSED;
		return false;
	}

	private int flowersNear(ServerLevel level) {
		int flowers = 0;
		BlockPos here = blockPosition();
		for (BlockPos pos : BlockPos.betweenClosed(here.offset(-COUNTS_FLOWERS_WITHIN, -1, -COUNTS_FLOWERS_WITHIN),
				here.offset(COUNTS_FLOWERS_WITHIN, 1, COUNTS_FLOWERS_WITHIN))) {
			if (level.getBlockState(pos).is(BlockTags.FLOWERS)) {
				flowers++;
			}
		}
		return flowers;
	}

	public FlowerTrail trail() {
		return trail;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		// A brown mooshroom wants a flower for each bowl. Here a bee brings it.
		if (held.is(Items.BOWL) && !isBaby() && isPollinated()) {
			ItemStack stew = new ItemStack(Items.SUSPICIOUS_STEW);
			SuspiciousEffectHolder flower = SuspiciousEffectHolder.tryGet(Items.DANDELION);
			if (flower != null) {
				stew.set(DataComponents.SUSPICIOUS_STEW_EFFECTS, flower.getSuspiciousEffects());
			}
			player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, stew, false));
			playSound(SoundEvents.MOOSHROOM_MILK_SUSPICIOUSLY, 1, 1.2F);
			if (!level().isClientSide()) {
				entityData.set(DATA_POLLINATED, false);
			}
			return InteractionResult.SUCCESS;
		}
		if (held.is(Items.BUCKET) && !isBaby() && isPollinated()) {
			player.playSound(SoundEvents.COW_MILK, 1, 1.2F);
			player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, GoldenMilk.BUCKET.getDefaultInstance()));
			if (!level().isClientSide()) {
				entityData.set(DATA_POLLINATED, false);
			}
			return InteractionResult.SUCCESS;
		}
		if (held.is(Items.SHEARS) && readyForShearing()) {
			if (level() instanceof ServerLevel level) {
				shear(level, SoundSource.PLAYERS, held);
				gameEvent(GameEvent.SHEAR, player);
				held.hurtAndBreak(1, player, hand.asEquipmentSlot());
			}
			return InteractionResult.SUCCESS;
		}
		return super.mobInteract(player, hand);
	}

	/** As with a mooshroom, what is left is a cow. */
	@Override
	public void shear(ServerLevel level, SoundSource source, ItemStack tool) {
		level.playSound(null, this, EncoreSounds.MOOBLOOM_SHEAR, source, 1, 1);
		convertTo(EntityTypes.COW, ConversionParams.single(this, false, false), cow -> {
			level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 12, 0.4, 0.4, 0.4, 0.02);
			dropFromShearingLootTable(level, SHEARING, tool, (in, drop) -> spawnAtLocation(in, drop, 1));
		});
	}

	@Override
	public boolean readyForShearing() {
		return isAlive() && !isBaby();
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return EncoreContent.MOOBLOOM.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	public boolean canMate(Animal partner) {
		return partner instanceof Moobloom && super.canMate(partner);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.MOOBLOOM_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.MOOBLOOM_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.MOOBLOOM_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putInt("trail_ticks", trail.ticks());
		output.putDouble("trail_walked", trail.walked());
		output.putBoolean("pollinated", isPollinated());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		trail = FlowerTrail.resume(input.getIntOr("trail_ticks", 0), input.getDoubleOr("trail_walked", 0));
		entityData.set(DATA_POLLINATED, input.getBooleanOr("pollinated", false));
	}
}
