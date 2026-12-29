package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.Spot;
import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Hearing;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.Comparator;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * All ears. It hears what moves under the ground near it, turns to it and points its nose down at it.
 * It hears animals and monsters, not players and never ore, for ore does not move.
 */
public final class Fennec extends HomePet {
	public static final int COATS = 3;
	private static final int DIGS_AT = 20;
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).livingWithin(32).wonBy(new Trust.Rules(5, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("fennec_food");
	private static final Voice VOICE = Voice.of("fennec", "yip", 400);

	private @Nullable LivingEntity heard;

	public Fennec(EntityType<? extends Fennec> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.32)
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
	protected float shyWithin() {
		return 8;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(8) == 0 ? 2 : random.nextInt(2);
	}

	/** It points steeply down. */
	@Override
	public int getMaxHeadXRot() {
		return 80;
	}

	/** What it points at now. Server only. */
	public @Nullable LivingEntity heard() {
		return heard;
	}

	private boolean hears(LivingEntity creature) {
		if (creature instanceof Player || !creature.isAlive() || creature.isSilent()) {
			return false;
		}
		double speed = new Vec3(creature.getX() - creature.xo, creature.getY() - creature.yo, creature.getZ() - creature.zo).length();
		boolean covered = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, creature.getBlockX(), creature.getBlockZ())
				> creature.getY(1) + 0.5;
		return Hearing.hears(new Spot(getX(), getY(), getZ()), new Spot(creature.getX(), creature.getY(), creature.getZ()), speed, covered);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new Attention(this, 30, 100, 160) {
			@Override
			@Nullable LivingEntity search() {
				heard = isBaby() || isResting() ? null : level().getEntitiesOfClass(LivingEntity.class,
						getBoundingBox().inflate(Hearing.ASIDE, 0, Hearing.ASIDE).expandTowards(0, -Hearing.DOWN, 0), Fennec.this::hears)
						.stream().min(Comparator.comparingDouble(Fennec.this::distanceToSqr)).orElse(null);
				return heard;
			}

			/** It may stop for a moment. */
			@Override
			boolean stillMatters(LivingEntity noticed) {
				return noticed.isAlive() && distanceTo(noticed) < Hearing.ASIDE + Hearing.DOWN;
			}

			@Override
			void eachTick(LivingEntity noticed, int ticks) {
				if (ticks % DIGS_AT == DIGS_AT - 1 && level() instanceof ServerLevel level && onGround()) {
					Vec3 nose = position().add(getForward().multiply(1, 0, 1).normalize().scale(0.5));
					level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), nose.x, nose.y + 0.05, nose.z,
							4, 0.1, 0, 0.1, 0.02);
				}
			}

			@Override
			public void stop() {
				super.stop();
				heard = null;
			}
		});
	}
}
