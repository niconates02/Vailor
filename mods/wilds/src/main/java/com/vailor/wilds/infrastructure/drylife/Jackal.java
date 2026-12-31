package com.vailor.wilds.infrastructure.drylife;

import com.vailor.wilds.domain.animal.Chase;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Diet;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.drylife.Chorus;
import com.vailor.wilds.domain.drylife.Leftovers;
import com.vailor.wilds.domain.drylife.PairBond;
import com.vailor.wilds.infrastructure.kit.AnimalGroup;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.RestGoal;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Two jackals are one: they walk, hunt, eat, sleep and snarl together. They come after whoever hunts and clean up behind them. */
public class Jackal extends WildDog {
	public static final int GOLDEN = 0;
	public static final int BLACK_BACKED = 1;
	/** Hunters other than people that are worth following. */
	static final TagKey<EntityType<?>> HUNTERS = AnimalType.animalTag("jackals_follow");
	private static final Habits HABITS = Habits.active(new DailyRhythm(List.of(new DailyRhythm.Hours(11000, 23000))))
			.eating(Diet.hunter(24000, 1200, 2)).livingWithin(48).chasing(new Chase.Limits(500, 32, 60));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("jackal_food");
	private static final TagKey<EntityType<?>> PREY = AnimalType.animalTag("jackal_prey");
	private static final Chorus CHORUS = new Chorus(1800, 22, 20, 8);
	private static final Leftovers LEFTOVERS = new Leftovers(600, 8);
	private static final double FINDS_MATE_WITHIN = 16;
	/** Ticks it goes after somebody it saw kill. */
	private static final int FOLLOWS_FOR = 2400;
	private static final SoundEvent YIP = AnimalType.sound("entity.jackal.yip");
	private static final SoundEvent SNARL = AnimalType.sound("entity.jackal.snarl");
	private static final SoundEvent HURT = AnimalType.sound("entity.jackal.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.jackal.death");
	private @Nullable PairBond bond;
	private @Nullable LivingEntity hunter;
	private long followsUntil;

	public Jackal(EntityType<? extends Jackal> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.29)
				.add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1);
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
	protected TagKey<EntityType<?>> prey() {
		return PREY;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random, AnimalGroup group) {
		return group.firstVariant() >= 0 ? group.firstVariant() : random.nextInt(4) == 0 ? BLACK_BACKED : GOLDEN;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(7, new FollowHunterGoal(this));
		goalSelector.addGoal(7, new RestGoal(this, 0.8, 12, this::isPlaceBesideMate));
		goalSelector.addGoal(8, new StayByMateGoal(this));
	}

	/** Where the other lies already, it lies down too. */
	private boolean isPlaceBesideMate(LevelReader level, BlockPos ground) {
		Jackal mate = mate();
		return isPlaceToLie(level, ground) && (mate == null || !mate.isResting() || mate.distanceToSqr(Vec3.atCenterOf(ground)) < 16);
	}

	// ---- For life ----

	/** The other one, while it is anywhere near enough to be loaded. Server only. */
	public @Nullable Jackal mate() {
		return bond != null && level() instanceof ServerLevel level && level.getEntity(bond.mate()) instanceof Jackal mate && mate.isAlive() ? mate : null;
	}

	/** Whether it has a partner, near or far. */
	public boolean isPaired() {
		return bond != null;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isBaby() || (tickCount + getId()) % 40 != 0) {
			return;
		}
		long now = level.getGameTime();
		if (bond != null) {
			bond = mate() != null ? bond.seen(now) : bond.isGivenUp(now) ? null : bond;
			return;
		}
		findMate();
	}

	private void findMate() {
		long now = level().getGameTime();
		level().getEntitiesOfClass(Jackal.class, getBoundingBox().inflate(FINDS_MATE_WITHIN, 6, FINDS_MATE_WITHIN),
						other -> other != this && other.isAlive() && !other.isBaby() && other.bond == null)
				.stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(other -> {
					bond = new PairBond(other.getUUID(), now);
					other.bond = new PairBond(getUUID(), now);
				});
	}

	/** Two that have only just met would call past each other: first it looks whether one is there to answer. */
	@Override
	void beginChorus() {
		if (bond == null) {
			findMate();
		}
		super.beginChorus();
	}

	@Override
	public boolean canMate(Animal partner) {
		return super.canMate(partner) && (bond == null || bond.mate().equals(partner.getUUID()))
				&& (((Jackal) partner).bond == null || ((Jackal) partner).bond.mate().equals(getUUID()));
	}

	@Override
	public void die(DamageSource source) {
		Jackal mate = mate();
		if (mate != null) {
			mate.bond = null;
		}
		super.die(source);
	}

	@Override
	List<? extends WildDog> company(double within) {
		Jackal mate = mate();
		return mate != null && distanceTo(mate) <= within ? List.of(mate) : List.of();
	}

	// ---- In the wake of a hunter ----

	/** Somebody near by has killed an animal. */
	void sawKill(LivingEntity hunter) {
		this.hunter = hunter;
		followsUntil = level().getGameTime() + FOLLOWS_FOR;
	}

	@Nullable LivingEntity hunter() {
		if (hunter != null && (!hunter.isAlive() || hunter.isSpectator() || hunter.level() != level() || level().getGameTime() >= followsUntil)) {
			hunter = null;
		}
		return hunter;
	}

	/** Whether a kill of this one leaves something to follow it for. */
	static boolean isHunter(LivingEntity killer) {
		return killer instanceof Player || killer.is(HUNTERS);
	}

	// ---- What it answers the others ----

	@Override
	Chorus chorus() {
		return CHORUS;
	}

	@Override
	int callsEvery() {
		return 1200;
	}

	@Override
	boolean isCallingTime() {
		return true;
	}

	@Override
	SoundEvent call() {
		return YIP;
	}

	@Override
	float callVolume() {
		return 1.5F;
	}

	@Override
	SoundEvent snarl() {
		return SNARL;
	}

	@Override
	Leftovers leftovers() {
		return LEFTOVERS;
	}

	@Override
	boolean disputesGround() {
		return true;
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		if (bond != null) {
			output.store("Mate", UUIDUtil.CODEC, bond.mate());
			output.putLong("MateSeenAt", bond.seenAt());
		}
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		bond = input.read("Mate", UUIDUtil.CODEC).map(mate -> new PairBond(mate, input.getLongOr("MateSeenAt", 0))).orElse(null);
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
