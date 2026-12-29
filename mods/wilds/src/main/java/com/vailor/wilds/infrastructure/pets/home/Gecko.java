package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.animal.DailyRhythm;
import com.vailor.wilds.domain.animal.Habits;
import com.vailor.wilds.domain.animal.Trust;
import com.vailor.wilds.domain.pets.Walls.Side;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.pets.HuntVermin;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** Runs up walls and hangs from ceilings, and snaps up the insects that get into a house. */
public final class Gecko extends HomePet {
	public static final int COATS = 4;
	/** The side it clings to, plus six times the direction it faces. */
	private static final EntityDataAccessor<Byte> CLINGS =
			SynchedEntityData.defineId(Gecko.class, EntityDataSerializers.BYTE);
	private static final Habits HABITS = Habits.active(DailyRhythm.BY_NIGHT).livingWithin(24).wonBy(new Trust.Rules(4, 2));
	private static final TagKey<Item> FOOD = AnimalType.itemTag("gecko_food");
	private static final TagKey<EntityType<?>> INSECTS = AnimalType.animalTag("geckos_eat");
	private static final Voice VOICE = Voice.of("gecko", "chirp", 500);
	private static final double CRAWLS = 0.07;
	private static final double RUNS = 0.17;
	private static final double OWNER_WITHIN = 10;

	private final Crawl crawl = new Crawl(this);

	public Gecko(EntityType<? extends Gecko> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.28)
				.add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.STEP_HEIGHT, 1);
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

	/** No neck to speak of. */
	@Override
	protected boolean wearsCollar() {
		return false;
	}

	@Override
	protected int chooseVariant(ServerLevelAccessor level, RandomSource random) {
		return random.nextInt(COATS);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new CatchInsect());
		goalSelector.addGoal(8, new UpTheWall());
		targetSelector.addGoal(2, new HuntVermin(this, INSECTS));
	}

	// ---- Clinging ----

	/** DOWN on the ground, UP under a ceiling, else the way to its wall. Known on both sides. */
	public Direction clingsTo() {
		return Direction.values()[entityData.get(CLINGS) % 6];
	}

	/** Which way its nose points while it clings. */
	public Direction faces() {
		return Direction.values()[entityData.get(CLINGS) / 6];
	}

	void cling(Side side, @Nullable Direction facing) {
		Direction to = Crawl.direction(side);
		Direction nose = facing != null && facing.getAxis() != to.getAxis() ? facing : faces().getAxis() != to.getAxis() ? faces()
				: to.getAxis() == Direction.Axis.Y ? Direction.NORTH : Direction.UP;
		entityData.set(CLINGS, (byte) (to.ordinal() + 6 * nose.ordinal()));
		if (nose.getAxis() != Direction.Axis.Y) {
			setYRot(nose.toYRot());
			yBodyRot = getYRot();
		}
	}

	private boolean isClinging() {
		return clingsTo() != Direction.DOWN;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		crawl.lapse();
	}

	/** Not the no-gravity flag: that one would be saved. */
	@Override
	protected double getDefaultGravity() {
		return isClinging() ? 0 : super.getDefaultGravity();
	}

	/** Its legs move on a wall too. */
	@Override
	public void calculateEntityAnimation(boolean useY) {
		super.calculateEntityAnimation(useY || isClinging());
	}

	@Override
	public boolean isPushable() {
		return !isClinging() && super.isPushable();
	}

	@Override
	public boolean causeFallDamage(double distance, float modifier, DamageSource source) {
		return false;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(CLINGS, (byte) 0);
	}

	// ---- How it lies, for the screen only ----

	private static final float TURNS = 0.35F;
	private final Quaternionf attitude = new Quaternionf();
	private final Quaternionf attitudeBefore = new Quaternionf();
	private Vec3 contact = Vec3.ZERO;
	private Vec3 contactBefore = Vec3.ZERO;

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			attitudeBefore.set(attitude);
			contactBefore = contact;
			Quaternionf wanted = clingsTo() == Direction.DOWN ? new Quaternionf().rotationY((180 - yBodyRot) * Mth.DEG_TO_RAD)
					: attitude(clingsTo(), faces());
			attitude.slerp(wanted, tickCount < 3 ? 1 : TURNS);
			contact = contact.lerp(contact(clingsTo()), tickCount < 3 ? 1 : TURNS);
		}
	}

	/** Turns a body that looks north and stands on the ground so that it looks one way and stands on another. */
	public static Quaternionf attitude(Direction standsOn, Direction looks) {
		Vector3f up = new Vector3f(-standsOn.getStepX(), -standsOn.getStepY(), -standsOn.getStepZ());
		Vector3f front = new Vector3f(looks.getStepX(), looks.getStepY(), looks.getStepZ());
		Vector3f right = front.cross(up, new Vector3f());
		return new Quaternionf().setFromNormalized(new Matrix3f(right, up, front.negate()));
	}

	/** Where its feet touch, seen from its position. */
	private Vec3 contact(Direction standsOn) {
		return new Vec3(standsOn.getStepX() * getBbWidth() / 2, (1 + standsOn.getStepY()) * getBbHeight() / 2,
				standsOn.getStepZ() * getBbWidth() / 2);
	}

	public Quaternionf attitude(float partialTicks) {
		return attitudeBefore.slerp(attitude, partialTicks, new Quaternionf());
	}

	public Vec3 contact(float partialTicks) {
		return contactBefore.lerp(contact, partialTicks);
	}

	private boolean isFree() {
		return !isOrderedToSit() && !isLeashed() && !isPassenger() && !isInWater() && !isResting() && !isInLove();
	}

	/** Its owner has not walked off. */
	private boolean hasTime() {
		LivingEntity owner = getOwner();
		return !isTame() || !comesAlong() || owner == null || distanceTo(owner) < OWNER_WITHIN;
	}

	/** Picks a place on a wall or ceiling nearby, hangs about there, and moves on. */
	private final class UpTheWall extends Goal {
		private static final int EVERY = 100;
		private static final int LOOKS = 400;
		private int stays;

		UpTheWall() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		private boolean choose() {
			// The way out spreads evenly, so passing over a number of places means a random distance.
			int[] passes = {random.nextInt(100)};
			return crawl.find(at -> at.side() != Side.DOWN && isWithinHome(new BlockPos(at.x(), at.y(), at.z())) && passes[0]-- <= 0, LOOKS);
		}

		@Override
		public boolean canUse() {
			return isFree() && hasTime() && getTarget() == null && onGround() && random.nextInt(reducedTickDelay(EVERY)) == 0 && choose();
		}

		@Override
		public boolean canContinueToUse() {
			return isFree() && hasTime() && getTarget() == null && stays > 0;
		}

		@Override
		public void start() {
			stays = 300 + random.nextInt(600);
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			if (!crawl.tick(CRAWLS)) {
				stays = 0;
			} else if (crawl.hasArrived()) {
				stays--;
				if (random.nextInt(160) == 0) {
					choose();
				}
			}
		}
	}

	/** Over whatever surface leads there. */
	private final class CatchInsect extends Goal {
		private static final int LOOKS = 1500;
		private static final double SNAPS_FROM = 1.3;
		private static final int PATIENCE = 160;
		private int ticks;
		private int snapsAt;

		CatchInsect() {
			setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			return isFree() && getTarget() != null && getTarget().isAlive();
		}

		@Override
		public void start() {
			ticks = 0;
			snapsAt = 0;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void tick() {
			LivingEntity insect = getTarget();
			if (insect == null || !(level() instanceof ServerLevel level)) {
				return;
			}
			getLookControl().setLookAt(insect);
			if (distanceTo(insect) < SNAPS_FROM) {
				crawl.tick(0);
				if (ticks >= snapsAt) {
					snapsAt = ticks + 15;
					swingForAttack(InteractionHand.MAIN_HAND);
					doHurtTarget(level, insect);
				}
			} else {
				if (ticks % 10 == 0) {
					Vec3 middle = insect.getBoundingBox().getCenter();
					crawl.find(at -> new Vec3(at.x() + 0.5, at.y() + 0.5, at.z() + 0.5).closerThan(middle, 1), LOOKS);
				}
				crawl.tick(RUNS);
			}
			if (++ticks > PATIENCE) {
				setTarget(null);
			}
		}
	}
}
