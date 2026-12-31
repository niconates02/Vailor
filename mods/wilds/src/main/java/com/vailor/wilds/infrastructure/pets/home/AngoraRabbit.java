package com.vailor.wilds.infrastructure.pets.home;

import com.vailor.wilds.domain.pets.OnceADay;
import com.vailor.wilds.infrastructure.kit.AnimalType;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;

/** All wool. Its owner can brush a little of it out, once a day. */
public final class AngoraRabbit extends PetRabbit {
	/** One for each coat, for the colour of the wool. */
	private static final List<ResourceKey<LootTable>> WOOL = Stream.of("white", "gray", "fawn")
			.map(coat -> ResourceKey.create(Registries.LOOT_TABLE, AnimalType.id("gameplay/angora_rabbit_brushing/" + coat))).toList();
	private static final EntityDataAccessor<Boolean> BRUSHED = SynchedEntityData.defineId(AngoraRabbit.class, EntityDataSerializers.BOOLEAN);
	private static final int WEARS_BRUSH = 4;
	private OnceADay wool = OnceADay.READY;

	public AngoraRabbit(EntityType<? extends AngoraRabbit> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return build();
	}

	/** Its wool has yet to grow back. Known on both sides. */
	public boolean isBrushed() {
		return entityData.get(BRUSHED);
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (!stack.is(Items.BRUSH) || !isTame() || isBaby() || !isOwnedBy(player)) {
			return super.mobInteract(player, hand);
		}
		if (isBrushed()) {
			return InteractionResult.CONSUME;
		}
		if (level() instanceof ServerLevel level) {
			dropFromGiftLootTable(level, WOOL.get(Math.clamp(variant(), 0, WOOL.size() - 1)), this::spawnAtLocation);
			stack.hurtAndBreak(WEARS_BRUSH, player, hand);
			wool = wool.done(level.getGameTime());
			entityData.set(BRUSHED, true);
			playSound(SoundEvents.ARMADILLO_BRUSH, 0.7F, 1.2F);
			keeping().pleased(1200);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected void customServerAiStep(ServerLevel level) {
		super.customServerAiStep(level);
		if (isBrushed() && wool.isReady(level.getGameTime())) {
			entityData.set(BRUSHED, false);
		}
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(BRUSHED, false);
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putLong("WoolAt", wool.nextAt());
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
		super.readAdditionalSaveData(input);
		wool = new OnceADay(input.getLongOr("WoolAt", 0));
		entityData.set(BRUSHED, !wool.isReady(level().getGameTime()));
	}
}
