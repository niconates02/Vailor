package com.vailor.kingdom.infrastructure.realm;

import com.vailor.kingdom.domain.realm.Realm;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.save.RealmStore;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Finds the running side of each realm, and keeps them running. */
public final class Realms {
	private static final Map<UUID, Town> TOWNS = new HashMap<>();

	private Realms() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> RealmStore.of(server).all().forEach(realm -> town(server, realm).tick()));
		ServerLifecycleEvents.SERVER_STARTING.register(server -> TOWNS.clear());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> TOWNS.clear());
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> disturbed(level, pos));
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player.getItemInHand(hand).getItem() instanceof BlockItem) {
				disturbed(level, hit.getBlockPos());
				disturbed(level, hit.getBlockPos().relative(hit.getDirection()));
			} else if (level instanceof ServerLevel serverLevel && opensAWay(level.getBlockState(hit.getBlockPos()))) {
				at(serverLevel, hit.getBlockPos()).ifPresent(Town::doorMoved);
			}
			return InteractionResult.PASS;
		});
	}

	public static Town town(MinecraftServer server, Realm realm) {
		Town town = TOWNS.get(realm.id());
		if (town == null || town.realm() != realm) {
			town = new Town(server, realm);
			TOWNS.put(realm.id(), town);
		}
		return town;
	}

	public static Optional<Town> at(ServerLevel level, BlockPos pos) {
		return RealmStore.of(level.getServer()).at(Spots.dimension(level), Spots.of(pos)).map(realm -> town(level.getServer(), realm));
	}

	public static Optional<Town> byId(MinecraftServer server, UUID realm) {
		return RealmStore.of(server).realm(realm).map(found -> town(server, found));
	}

	public static Optional<Town> ruledBy(MinecraftServer server, UUID player) {
		return RealmStore.of(server).ruledBy(player).map(realm -> town(server, realm));
	}

	private static boolean opensAWay(BlockState state) {
		return state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES) || state.is(BlockTags.BUTTONS) || state.is(Blocks.LEVER);
	}

	/** Something was built or broken here, so the building it belongs to is looked at again soon. */
	private static void disturbed(Level level, BlockPos pos) {
		if (level instanceof ServerLevel serverLevel) {
			at(serverLevel, pos).ifPresent(town -> town.changedByPlayer(Spots.of(pos)));
		}
	}
}
