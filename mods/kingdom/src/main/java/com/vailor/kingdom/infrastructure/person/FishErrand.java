package com.vailor.kingdom.infrastructure.person;

import com.vailor.kingdom.domain.building.Box;
import com.vailor.kingdom.domain.mind.Reason;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.domain.work.Work;
import com.vailor.kingdom.infrastructure.realm.Places;
import com.vailor.kingdom.infrastructure.realm.Town;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Stands by the water with a rod, and catches what anyone would there. */
final class FishErrand extends LabourErrand {
	private static final int PER_CATCH = 500;
	private static final int BRINGS_IN = 8;

	private record Bank(BlockPos stand, BlockPos water) {
	}

	private @Nullable Bank bank;
	private boolean waiting;

	FishErrand(Settler who, Town town, Subject subject, Work work) {
		super(who, town, subject, work);
	}

	@Override
	@Nullable Task next() {
		waiting = false;
		if (carriesMuch() || who.carried().stream().mapToInt(stack -> stack.getCount()).sum() >= BRINGS_IN) {
			return deliver();
		}
		if (bank == null || avoid.contains(bank.stand) || !isWater(bank.water)) {
			bank = findBank();
		}
		if (bank == null) {
			return snag(Reason.CANNOT_REACH);
		}
		waiting = true;
		Bank here = bank;
		return new Task(here.stand, 0.8, time(PER_CATCH) + who.random().nextInt(80), null, false, here.water, () -> haulIn(here));
	}

	private boolean isWater(BlockPos pos) {
		return level().getBlockState(pos).is(Blocks.WATER) && level().getBlockState(pos.above()).isAir();
	}

	/** Dry ground next to open water, inside the stakes. */
	private @Nullable Bank findBank() {
		Box plot = place.survey().bounds();
		var banks = new ArrayList<Bank>();
		BlockPos.betweenClosed(Settler.pos(plot.min()), Settler.pos(plot.max())).forEach(water -> {
			if (!isWater(water)) {
				return;
			}
			for (Direction side : Direction.Plane.HORIZONTAL) {
				BlockPos stand = water.relative(side).above();
				if (!avoid.contains(stand) && !town.isTaken(stand, who) && Places.canStand(level(), stand)) {
					banks.add(new Bank(stand, water.relative(side.getOpposite()).immutable()));
				}
			}
		});
		return banks.isEmpty() ? null : banks.get(who.random().nextInt(banks.size()));
	}

	private void haulIn(Bank here) {
		var params = new LootParams.Builder(level()).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(here.water))
				.withParameter(LootContextParams.TOOL, who.tool()).withOptionalParameter(LootContextParams.THIS_ENTITY, who)
				.create(LootContextParamSets.FISHING);
		level().getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING).getRandomItems(params).forEach(this::made);
		level().playSound(null, here.water, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.4F, 1);
		level().sendParticles(ParticleTypes.SPLASH, here.water.getX() + 0.5, here.water.getY() + 1, here.water.getZ() + 0.5, 12, 0.2, 0, 0.2, 0.1);
		wearTool(1);
		if (who.random().nextInt(6) == 0) {
			bank = null;
		}
	}

	@Override
	void always(int ticks) {
		if (waiting && ticks == 1) {
			swing();
			level().playSound(null, who.blockPosition(), SoundEvents.FISHING_BOBBER_THROW, SoundSource.NEUTRAL, 0.4F, 0.6F);
		}
		if (waiting && ticks % 30 == 0) {
			level().sendParticles(ParticleTypes.BUBBLE, bank.water.getX() + 0.5, bank.water.getY() + 1, bank.water.getZ() + 0.5, 2, 0.1, 0, 0.1, 0);
		}
	}
}
