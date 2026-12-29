package com.vailor.arcana.infrastructure.ritual;

import com.vailor.arcana.application.PerformRitual;
import com.vailor.arcana.domain.ritual.Attunement;
import com.vailor.arcana.domain.ritual.Offset;
import com.vailor.arcana.domain.ritual.Requirement;
import com.vailor.arcana.domain.ritual.Ritual;
import com.vailor.arcana.infrastructure.PlayerAttunement;
import com.vailor.arcana.infrastructure.block.OfferingPedestalBlockEntity;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Connects a player touching a real altar to the {@link PerformRitual} use case. */
public final class AltarUse {
	private AltarUse() {
	}

	public static void touch(ServerLevel level, BlockPos altar, Player player) {
		Map<String, RitualDefinition> known = RitualLibrary.rituals();
		List<Ritual> rituals = known.values().stream().map(RitualDefinition::ritual).toList();
		var outcome = PerformRitual.at(new WorldAltar(level, altar), new WorldPerformer(player), rituals,
				new PerformRitual.Effects<Component>() {
					@Override
					public Optional<Component> obstacle(Ritual ritual) {
						return known.get(ritual.id()).effect().obstacle(level, altar);
					}

					@Override
					public void apply(Ritual ritual) {
						known.get(ritual.id()).effect().apply(level, altar);
					}
				});
		boolean completed = outcome instanceof PerformRitual.Outcome.Completed;
		level.playSound(null, altar, completed ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.DECORATED_POT_INSERT_FAIL,
				SoundSource.BLOCKS, 1.0F, completed ? 0.7F : 1.0F);
		RitualMessages.describe(outcome).forEach(player::sendSystemMessage);
	}

	private record WorldPerformer(Player player) implements PerformRitual.Performer {
		@Override
		public Attunement attunement() {
			return PlayerAttunement.of(player);
		}

		@Override
		public void attune(Attunement grown) {
			PlayerAttunement.set(player, grown);
		}
	}

	private record WorldAltar(ServerLevel level, BlockPos origin) implements PerformRitual.Altar {
		@Override
		public boolean isPedestal(Offset at) {
			return pedestal(at) != null;
		}

		@Override
		public boolean hasBlock(Offset at, Requirement wanted) {
			BlockState state = level.getBlockState(place(at));
			Identifier id = Identifier.parse(wanted.id());
			return wanted.isGroup() ? state.is(TagKey.create(Registries.BLOCK, id))
					: BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id);
		}

		@Override
		public boolean hasOffering(Offset at, Requirement wanted) {
			OfferingPedestalBlockEntity pedestal = pedestal(at);
			if (pedestal == null || pedestal.offering().isEmpty()) {
				return false;
			}
			ItemStack offering = pedestal.offering();
			Identifier id = Identifier.parse(wanted.id());
			return wanted.isGroup() ? offering.is(TagKey.create(Registries.ITEM, id))
					: BuiltInRegistries.ITEM.getKey(offering.getItem()).equals(id);
		}

		@Override
		public void consumeOfferings(Set<Offset> pedestals) {
			for (Offset at : pedestals) {
				pedestal(at).take();
				BlockPos pos = place(at);
				level.sendParticles(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5,
						12, 0.15, 0.1, 0.15, 0.02);
			}
		}

		private OfferingPedestalBlockEntity pedestal(Offset at) {
			return level.getBlockEntity(place(at)) instanceof OfferingPedestalBlockEntity pedestal ? pedestal : null;
		}

		private BlockPos place(Offset at) {
			return origin.offset(at.x(), at.y(), at.z());
		}
	}
}
