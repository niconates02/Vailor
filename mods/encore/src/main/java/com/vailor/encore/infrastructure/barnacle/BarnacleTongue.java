package com.vailor.encore.infrastructure.barnacle;

import com.vailor.encore.domain.barnacle.TonguePull;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.EncoreSounds;
import com.vailor.encore.infrastructure.Honours;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The stretch of tongue right in front of whoever it holds: the part they can hit. The barnacle draws the whole of it. */
public final class BarnacleTongue extends Entity {
	public static final float SIZE = 0.8F;
	/** From the middle of its victim: outside their body, well within reach of their arm. */
	private static final double IN_FRONT = 1.3;

	private @Nullable Barnacle barnacle;
	private float cut;

	public BarnacleTongue(EntityType<? extends BarnacleTongue> type, Level level) {
		super(type, level);
		setNoGravity(true);
		noPhysics = true;
	}

	static BarnacleTongue grow(ServerLevel level, Barnacle barnacle) {
		BarnacleTongue tongue = new BarnacleTongue(EncoreContent.BARNACLE_TONGUE, level);
		tongue.barnacle = barnacle;
		tongue.setPos(barnacle.mouth());
		level.addFreshEntity(tongue);
		return tongue;
	}

	void stretch(Vec3 mouth, Vec3 victim) {
		Vec3 back = mouth.subtract(victim);
		Vec3 middle = victim.add(back.normalize().scale(Math.min(IN_FRONT, back.length())));
		setPos(middle.x, middle.y - SIZE / 2, middle.z);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel && (barnacle == null || barnacle.isRemoved() || barnacle.caught() == null)) {
			discard();
		}
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (barnacle == null || isRemoved() || source.getEntity() == null || source.getEntity() == barnacle) {
			return false;
		}
		cut += damage;
		level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, getX(), getY(0.5), getZ(), 4, 0.2, 0.2, 0.2, 0.05);
		if (cut < TonguePull.TOUGHNESS) {
			playSound(EncoreSounds.BARNACLE_HURT, 1, 1.4F);
			return true;
		}
		if (source.getEntity() instanceof ServerPlayer player) {
			Honours.grant(player, "cut_barnacle_tongue");
		}
		barnacle.cutLoose();
		return true;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
	}

	/** Never written to disk: a barnacle that is loaded again has its mouth shut. */
	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
