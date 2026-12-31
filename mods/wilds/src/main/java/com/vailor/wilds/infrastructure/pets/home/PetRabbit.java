package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.StayInside;
import com.vailor.wilds.infrastructure.pets.Sentinel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A rabbit bred for company. It lives in a hutch, and thumps on the ground when it senses a monster. */
public abstract class PetRabbit extends Cavy {
	public static final int COATS = 3;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_DAY).livingWithin(24).wonBy(new Trust.Rules(3, 3));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("pet_rabbit_food");
	private static final TagKey<Block> HUTCHES = AnimalType.blockTag("rabbit_beds");
	private static final Voice VOICE = Voice.of("pet_rabbit", "squeak", 500);
	private static final SoundEvent THUMP = AnimalType.sound("entity.pet_rabbit.thump");
	private static final int THUMPS_FOR = 60;
	private static final int A_THUMP = 12;
	private final Sentinel sentinel = new Sentinel();
	private int thumps;

	protected PetRabbit(EntityType<? extends PetRabbit> type, Level level) {
		super(type, level);
	}

	static AttributeSupplier.Builder build() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.26)
				.add(Attributes.STEP_HEIGHT, 1);
	}

	@Override
	Voice voice() {
		return VOICE;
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
	protected TagKey<Block> beds() {
		return HUTCHES;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(0, new StayInside(this, true));
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isTame()) {
			sentinel.watch(this, (kind, voice) -> thumps = THUMPS_FOR);
		}
		if (thumps > 0) {
			getNavigation().stop();
			pose(--thumps > 0);
			if (thumps % A_THUMP == 0) {
				playSound(THUMP, 0.8F, 0.9F + random.nextFloat() * 0.1F);
			}
		}
	}

	/** Whether it warns of something now. Server only. */
	public boolean isThumping() {
		return thumps > 0;
	}

	// ---- The hutch ----

	@Override
	protected boolean followsOwner() {
		return level().isClientSide() || !keeping().isShutIn();
	}

	/** Nothing reaches it through the wire. */
	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return super.isInvulnerableTo(level, source) || keeping().isShutIn() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& !source.isCreativePlayer();
	}

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		playSound(SoundEvents.RABBIT_JUMP, 0.12F, 1);
	}
}
