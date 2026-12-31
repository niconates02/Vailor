package com.vailor.wilds.infrastructure.pets.dogs;

import com.vailor.wilds.infrastructure.kit.AnimalType;
import com.vailor.wilds.infrastructure.kit.Nearby;
import com.vailor.wilds.infrastructure.pets.HuntVermin;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Made for burrows. It goes for what lives in holes, and points at silverfish that are still inside the stone. */
public final class Dachshund extends Purebred {
	private static final Voice VOICE = Voice.of("dachshund");
	private static final TagKey<EntityType<?>> BURROWERS = AnimalType.animalTag("dachshunds_hunt");
	private static final TagKey<Block> NESTS = AnimalType.blockTag("dachshunds_smell");
	private static final int SMELLS = 6;
	private static final int SMELLS_HIGH = 3;
	private static final double SAME_NEST = 5;

	public Dachshund(EntityType<? extends Dachshund> type, Level level) {
		super(type, level, VOICE, 4);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build(14, 0.28, 4);
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true));
		goalSelector.addGoal(7, new PointOut(this, this::nestNearby));
		targetSelector.addGoal(2, new HuntVermin(this, BURROWERS));
	}

	private PointOut.@Nullable Find nestNearby(Set<Object> known) {
		BlockPos nest = Nearby.closest(blockPosition(), SMELLS, SMELLS_HIGH, pos -> level().getBlockState(pos).is(NESTS)
				&& known.stream().noneMatch(other -> other instanceof BlockPos old && old.closerThan(pos, SAME_NEST)));
		return nest == null ? null : new PointOut.Find(nest, () -> Vec3.atCenterOf(nest), () -> level().getBlockState(nest).is(NESTS),
				EntityTypes.SILVERFISH.getDescription());
	}
}
