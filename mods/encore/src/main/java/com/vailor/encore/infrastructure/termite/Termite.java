package com.vailor.encore.infrastructure.termite;

import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.termite.Deadwood;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/** As long as a cat. Fetches dead wood for the mushroom garden in its mound, and climbs whatever is in its way. */
public final class Termite extends Animal {
	static final TagKey<Item> FOOD = TagKey.create(Registries.ITEM, EncoreMod.id("termite_food"));
	static final TagKey<Block> EATS = TagKey.create(Registries.BLOCK, EncoreMod.id("termite_eats"));
	static final int STAYS_WITHIN = 16;
	private static final double AREA = 48;
	private static final int MOST_IN_AREA = 5;
	private static final int LOOKS_FOR_MOUND_EVERY = 200;
	private static final int MOUND_WITHIN = 10;

	private static final EntityDataAccessor<Boolean> DATA_CLIMBS = SynchedEntityData.defineId(Termite.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_CARRIES = SynchedEntityData.defineId(Termite.class, EntityDataSerializers.BOOLEAN);

	public Termite(EntityType<? extends Termite> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.22)
				.add(Attributes.SAFE_FALL_DISTANCE, 6);
	}

	public static boolean canSpawn(EntityType<Termite> type, ServerLevelAccessor level, EntitySpawnReason reason, BlockPos pos, RandomSource random) {
		return EntitySpawnReason.isSpawner(reason) || checkAnimalSpawnRules(type, level, reason, pos, random) && level.getBrightness(LightLayer.SKY, pos) > 8
				&& (reason != EntitySpawnReason.NATURAL || level.getEntitiesOfClass(Termite.class, new AABB(pos).inflate(AREA)).size() < MOST_IN_AREA);
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(0, new FloatGoal(this));
		goalSelector.addGoal(1, new PanicGoal(this, 1.6));
		goalSelector.addGoal(2, new BreedGoal(this, 1));
		// With its jaws full, more wood does not tempt it.
		goalSelector.addGoal(3, new CarryHomeGoal(this));
		goalSelector.addGoal(4, new TemptGoal(this, 1.2, stack -> stack.is(FOOD), false));
		goalSelector.addGoal(5, new GnawGoal(this));
		goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
		goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1));
		goalSelector.addGoal(8, new RandomLookAroundGoal(this));
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DATA_CLIMBS, false);
		data.define(DATA_CARRIES, false);
	}

	// ---- Wood

	/** Whether there is a chip of wood between its jaws. */
	public boolean carries() {
		return entityData.get(DATA_CARRIES);
	}

	void carry(boolean chip) {
		entityData.set(DATA_CARRIES, chip);
	}

	/** Everything in the tag, except what someone put there themselves. Whose land it is on is another question. */
	static boolean isFood(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.is(EATS) && new Deadwood(true, !state.hasProperty(DeadLogBlock.WILD) || state.getValue(DeadLogBlock.WILD),
				level.getGameRules().get(GameRules.MOB_GRIEFING)).isFood();
	}

	/** A stick from a hand is as good as wood it found itself. */
	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack offered = player.getItemInHand(hand);
		if (!offered.is(FOOD) || carries() || isBaby() || mound() == null || canFallInLove() && getAge() == 0) {
			return super.mobInteract(player, hand);
		}
		if (level() instanceof ServerLevel) {
			usePlayerItem(player, hand, offered);
			carry(true);
			playSound(EncoreSounds.TERMITE_GNAW, 1, getVoicePitch());
			return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.SUCCESS;
	}

	void bringHome(ServerLevel level, BlockPos mound) {
		carry(false);
		MoundBlock.feed(level, mound);
		playSound(EncoreSounds.TERMITE_STORE, 1, getVoicePitch());
		for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(8), player -> !player.isSpectator())) {
			Honours.grant(player, "watch_termites");
		}
	}

	// ---- The mound

	/** The top of its mound, if that is still there. */
	@Nullable BlockPos mound() {
		if (!hasHome() || !isMound(getHomePosition())) {
			return null;
		}
		BlockPos top = topOf(getHomePosition());
		if (!top.equals(getHomePosition())) {
			settleAt(top);
		}
		return top;
	}

	private boolean isMound(BlockPos pos) {
		return level().isLoaded(pos) && level().getBlockState(pos).is(EncoreContent.TERMITE_MOUND);
	}

	private BlockPos topOf(BlockPos mound) {
		BlockPos top = mound;
		while (isMound(top.above())) {
			top = top.above();
		}
		return top;
	}

	public void settleAt(BlockPos mound) {
		setHomeTo(mound, STAYS_WITHIN);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if ((tickCount + getId()) % LOOKS_FOR_MOUND_EVERY == 0 && mound() == null) {
			clearHome();
			for (BlockPos pos : BlockPos.withinBoxByManhattanDistance(blockPosition(), MOUND_WITHIN, 4, MOUND_WITHIN)) {
				if (isMound(pos)) {
					settleAt(topOf(pos.immutable()));
					break;
				}
			}
		}
	}

	// ---- Climbing

	@Override
	protected PathNavigation createNavigation(Level level) {
		return new WallClimberNavigation(this, level);
	}

	@Override
	public void tick() {
		super.tick();
		if (!level().isClientSide()) {
			entityData.set(DATA_CLIMBS, horizontalCollision);
		}
	}

	@Override
	public boolean onClimbable() {
		return entityData.get(DATA_CLIMBS);
	}

	// ---- Everything else

	@Override
	public boolean isFood(ItemStack stack) {
		return stack.is(FOOD);
	}

	@Override
	public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
		return EncoreContent.TERMITE.create(level, EntitySpawnReason.BREEDING);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return EncoreSounds.TERMITE_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return EncoreSounds.TERMITE_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return EncoreSounds.TERMITE_DEATH;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("carries_chip", carries());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		carry(input.getBooleanOr("carries_chip", false));
	}
}
