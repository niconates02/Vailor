package com.vailor.wilds.infrastructure.opensea;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Locomotion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jspecify.annotations.Nullable;

/** Glides on wide wings under the surface, loops, leaps, and goes along with swimmers. It has no sting and harms nobody. */
public class MantaRay extends OpenSeaAnimal {
	public static final int ORDINARY = 0;
	public static final int BLACK = 1;
	private static final int BLACK_ONE_IN = 4;
	private static final Habits HABITS = Habits.active(DailyRhythm.ALWAYS);
	private static final SoundEvent SPLASH = AnimalType.sound("entity.manta_ray.splash");
	private static final SoundEvent HURT = AnimalType.sound("entity.manta_ray.hurt");
	private static final SoundEvent DEATH = AnimalType.sound("entity.manta_ray.death");

	private @Nullable DiveAwayGoal dive;
	private @Nullable BreachGoal leap;
	private @Nullable SomersaultGoal loop;
	private @Nullable KeepCompanyGoal company;

	public MantaRay(EntityType<? extends MantaRay> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 1)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
	}

	@Override
	protected Habits habits() {
		return HABITS;
	}

	@Override
	protected Locomotion locomotion() {
		return Locomotion.SWIMMER;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(BLACK_ONE_IN) == 0 ? BLACK : ORDINARY;
	}

	/** It dives instead. */
	@Override
	protected boolean panicsFrom(DamageSource cause) {
		return false;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		Helm helm = new Helm(this, 0.12, 3, 4);
		dive = new DiveAwayGoal(this, helm, 2.6);
		leap = new BreachGoal(this, 6000, SPLASH);
		loop = new SomersaultGoal(this, 1800);
		company = new KeepCompanyGoal(this, helm, 3.5);
		goalSelector.addGoal(1, dive);
		goalSelector.addGoal(2, leap);
		goalSelector.addGoal(2, loop);
		goalSelector.addGoal(4, company);
		goalSelector.addGoal(5, new GlideGoal(this, helm, 2.5, 7));
	}

	/** Leaps at its next chance. */
	public void leap() {
		if (leap != null) {
			leap.ask();
		}
	}

	/** Turns a somersault at its next chance. */
	public void loop() {
		if (loop != null) {
			loop.ask();
		}
	}

	/** Whether it goes along with this player. Server only. */
	public boolean isWith(Player player) {
		return company != null && company.isWith(player);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		boolean hurt = super.hurtServer(level, source, damage);
		if (hurt && isAlive() && dive != null && company != null) {
			dive.struckBy(source);
			company.loseTrust();
		}
		return hurt;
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
