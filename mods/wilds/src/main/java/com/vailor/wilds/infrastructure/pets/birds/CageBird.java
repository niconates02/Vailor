package com.vailor.wilds.infrastructure.pets.birds;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Order;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.FlyAbout;
import com.vailor.wilds.infrastructure.kit.StayInside;
import com.vailor.wilds.infrastructure.kit.StayWithKin;
import com.vailor.wilds.infrastructure.pets.FlyingPet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/** Lives in small flocks, is won with seeds, chatters on the shoulder and sleeps in a cage. */
public abstract class CageBird extends FlyingPet {
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(32).wonBy(new Trust.Rules(3, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("cage_bird_food");
	private static final TagKey<Block> CAGES = AnimalType.blockTag("bird_cages");
	private static final int CHATTERS_EVERY = 300;

	record Voice(SoundEvent chirp, SoundEvent hurt, SoundEvent death) {
		static Voice of(String bird) {
			return new Voice(AnimalType.sound("entity." + bird + ".chirp"), AnimalType.sound("entity." + bird + ".hurt"),
					AnimalType.sound("entity." + bird + ".death"));
		}
	}

	protected CageBird(EntityType<? extends CageBird> type, Level level) {
		super(type, level);
	}

	static AttributeSupplier.Builder build() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.FLYING_SPEED, 0.45)
				.add(Attributes.MOVEMENT_SPEED, 0.2);
	}

	/** Answer with a constant. */
	abstract Voice voice();

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected TagKey<Item> food() {
		return FOOD;
	}

	@Override
	protected TagKey<Block> beds() {
		return CAGES;
	}

	/** Too small for one. */
	@Override
	protected boolean wearsCollar() {
		return false;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new StayInside(this, false));
		goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 5, 1, 1.2, player -> !isTame()
				&& !player.isCrouching() && !player.isHolding(this::isFood) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)));
		goalSelector.addGoal(8, new StayWithKin(this, 5, 24));
		goalSelector.addGoal(9, new FlyAbout(this, 1, 140, 9));
		goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8));
		goalSelector.addGoal(11, new RandomLookAroundGoal(this));
	}

	// ---- The cage ----

	@Override
	protected boolean followsOwner() {
		return level().isClientSide() || !keeping().isShutIn();
	}

	/** Nothing reaches it through the bars. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return super.isInvulnerableTo(level, source) || keeping().isShutIn() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& !source.isCreativePlayer();
	}

	/** Its owner takes it out of its cage. It stays if there is no room on the shoulder. */
	public void rideOutWith(ServerPlayer owner, BlockPos cage) {
		keeping().order(Order.FOLLOW);
		setResting(false);
		setRidesShoulder(true);
		if (!climbOnto(owner)) {
			setRidesShoulder(false);
			keeping().settleIn(cage);
			owner.sendOverlayMessage(Component.translatable("vailor_wilds.pet.no_room", getDisplayName()));
		}
	}

	// ---- Voice ----

	static boolean isTimeToChatter(RandomSource random) {
		return random.nextInt(CHATTERS_EVERY) == 0;
	}

	static void say(Entity from, SoundEvent what, float volume, float pitch) {
		from.level().playSound(null, from.getX(), from.getEyeY(), from.getZ(), what, SoundSource.NEUTRAL, volume, pitch);
	}

	@Override
	protected @Nullable SoundEvent getAmbientSound() {
		return isResting() ? null : voice().chirp();
	}

	@Override
	public int getAmbientSoundInterval() {
		return 260;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice().hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice().death();
	}

	@Override
	protected float getSoundVolume() {
		return 0.5F;
	}
}
