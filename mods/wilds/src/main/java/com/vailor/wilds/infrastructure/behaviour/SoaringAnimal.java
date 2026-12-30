package com.vailor.wilds.infrastructure.behaviour;

import com.vailor.wilds.infrastructure.kit.Flight;
import com.vailor.wilds.infrastructure.kit.SoarGoal;
import com.vailor.wilds.infrastructure.kit.WildAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A bird that stays wild. Give it a FLYING_SPEED and a goal that flies, such as {@link SoarGoal}. */
public abstract class SoaringAnimal extends WildAnimal implements Gestures.Owner {
	private final Gestures gestures = new Gestures(this);

	protected SoaringAnimal(EntityType<? extends SoaringAnimal> type, Level level) {
		super(type, level);
		moveControl = Flight.controls(this);
	}

	@Override
	public Gestures gestures() {
		return gestures;
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		return Flight.navigation(this, level);
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (!isNoGravity()) {
			Flight.glide(this);
		}
	}

	@Override
	protected boolean omnidirectionalAirMover() {
		return true;
	}

	@Override
	protected void checkFallDamage(boolean onGround, BlockState onState, BlockPos pos) {
		resetFallDistance();
	}

	@Override
	public void aiStep() {
		super.aiStep();
		gestures.tick();
	}
}
