package com.vailor.encore.infrastructure.barnacle;

import com.vailor.encore.domain.barnacle.Prowl;
import com.vailor.encore.domain.barnacle.TongueLash;
import com.vailor.encore.domain.barnacle.TongueLash.Stage;
import com.vailor.encore.domain.barnacle.TonguePull;
import com.vailor.encore.infrastructure.EncoreSounds;
import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Swims after its target, gapes, shoots its tongue in a straight line, and pulls in whom it hits. */
final class LashGoal extends Goal {
	/** The tongue is as thick as this around its middle. */
	private static final double THICKNESS = 0.25;
	private static final double SPITS_OUT = 0.5;
	private static final int LOOKS_FOR_A_WAY_EVERY = 10;
	/** Slower than someone who sprints through the water, faster than someone who dawdles. Its pace grows with the square of this. */
	private static final double PROWLS = 0.69;

	private final Barnacle barnacle;
	private final TongueLash lash = new TongueLash();
	private @Nullable LivingEntity caught;
	private @Nullable BarnacleTongue flesh;
	private Vec3 way = Vec3.ZERO;
	private double length;

	LashGoal(Barnacle barnacle) {
		this.barnacle = barnacle;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	@Override
	public boolean canUse() {
		return lash.stage() != Stage.RESTS || barnacle.getTarget() != null && barnacle.isInWater();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		barnacle.getNavigation().stop();
	}

	@Override
	public void stop() {
		letGo();
		barnacle.show(Stage.RESTS, Vec3.ZERO);
	}

	@Nullable LivingEntity caught() {
		return caught;
	}

	@Override
	public void tick() {
		if (!(barnacle.level() instanceof ServerLevel level)) {
			return;
		}
		LivingEntity foe = barnacle.getTarget();
		if (foe != null) {
			barnacle.getLookControl().setLookAt(foe, 30, 60);
			barnacle.setYBodyRot(barnacle.getYHeadRot());
		}
		boolean sees = foe != null && Barnacle.isCatchable(foe) && barnacle.closerThan(foe, TongueLash.REACH) && isClear(foe.getBoundingBox().getCenter());
		switch (lash.tick(sees)) {
			case GAPE -> barnacle.playSound(EncoreSounds.BARNACLE_GAPE, 2, 1);
			case AIM -> aim(foe);
			case SHOOT -> {
				length = 0;
				barnacle.playSound(EncoreSounds.BARNACLE_LASH, 2, 1);
			}
			case LET_GO -> drop();
			case NOTHING -> { }
		}
		if (lash.stage() != Stage.RESTS) {
			// A block that changes nearby makes the game look for the way once more, even after the stop at the first gape.
			barnacle.getNavigation().stop();
		} else if (foe != null) {
			prowl(foe);
		}
		if (lash.stage() == Stage.SHOOTS) {
			fly(level);
		} else if (lash.stage() == Stage.HOLDS) {
			pull(level);
		}
		barnacle.show(lash.stage(), lash.stage() == Stage.SHOOTS || lash.stage() == Stage.HOLDS || lash.stage() == Stage.REELS
				? way.scale(length * lash.reeled()) : Vec3.ZERO);
	}

	private void prowl(LivingEntity foe) {
		if (!Prowl.follows(barnacle.distanceTo(foe))) {
			barnacle.getNavigation().stop();
		} else if (barnacle.tickCount % LOOKS_FOR_A_WAY_EVERY == 0) {
			barnacle.getNavigation().moveTo(foe.getX(), Prowl.height(barnacle.getY(), foe.getY(), barnacle.level().getSeaLevel()), foe.getZ(), PROWLS);
		}
	}

	private void aim(@Nullable LivingEntity foe) {
		if (foe == null) {
			lash.letGo();
			return;
		}
		way = foe.getBoundingBox().getCenter().subtract(barnacle.mouth()).normalize();
	}

	private boolean isClear(Vec3 to) {
		return barnacle.level().clip(new ClipContext(barnacle.mouth(), to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, barnacle)).getType() == HitResult.Type.MISS;
	}

	private void fly(ServerLevel level) {
		Vec3 from = barnacle.mouth().add(way.scale(length));
		Vec3 to = from.add(way.scale(TongueLash.SPEED));
		if (!isClear(to)) {
			lash.letGo();
			return;
		}
		length += TongueLash.SPEED;
		level.sendParticles(ParticleTypes.BUBBLE, to.x, to.y, to.z, 3, 0.1, 0.1, 0.1, 0.02);
		for (LivingEntity swimmer : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
				other -> other == barnacle.getTarget() && Barnacle.isCatchable(other))) {
			var body = swimmer.getBoundingBox().inflate(THICKNESS);
			if (body.contains(from) || body.clip(from, to).isPresent()) {
				seize(level, swimmer);
				return;
			}
		}
	}

	private void seize(ServerLevel level, LivingEntity swimmer) {
		lash.caught();
		caught = swimmer;
		flesh = BarnacleTongue.grow(level, barnacle);
		barnacle.playSound(EncoreSounds.BARNACLE_CATCH, 2, 1);
	}

	private void pull(ServerLevel level) {
		if (caught == null || !caught.isAlive() || caught.level() != level || !Barnacle.isCatchable(caught) || caught.isSpectator()) {
			letGo();
			return;
		}
		Vec3 mouth = barnacle.mouth();
		Vec3 body = caught.getBoundingBox().getCenter();
		Vec3 out = body.subtract(mouth);
		length = out.length();
		way = out.normalize();
		switch (TonguePull.of(length, isClear(body))) {
			case PULLS -> {
				tug(caught, way.scale(-TonguePull.STRENGTH));
				if (flesh != null) {
					flesh.stretch(mouth, body);
				}
			}
			case BITES -> {
				LivingEntity bitten = caught;
				letGo();
				barnacle.playSound(EncoreSounds.BARNACLE_BITE, 2, 1);
				barnacle.doHurtTarget(level, bitten);
				tug(bitten, way.scale(SPITS_OUT));
			}
			case TEARS -> {
				barnacle.playSound(EncoreSounds.BARNACLE_SNAP, 2, 1);
				letGo();
			}
		}
	}

	/** Adds to how someone moves, on top of what they swim themselves. The game of a player works out their moves on its own. */
	private static void tug(LivingEntity swimmer, Vec3 by) {
		if (swimmer instanceof ServerPlayer player && player.isClientAuthoritative()) {
			player.connection.send(new ClientboundAddEntityMotionPacket(player.getId(), by));
		} else {
			swimmer.setDeltaMovement(swimmer.getDeltaMovement().add(by));
		}
	}

	/** Someone cut the tongue. */
	void cut() {
		barnacle.playSound(EncoreSounds.BARNACLE_SNAP, 2, 1);
		letGo();
	}

	void letGo() {
		lash.letGo();
		drop();
	}

	private void drop() {
		caught = null;
		if (flesh != null) {
			flesh.discard();
			flesh = null;
		}
	}
}
