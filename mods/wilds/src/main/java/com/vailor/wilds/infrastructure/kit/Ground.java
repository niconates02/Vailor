package com.vailor.wilds.infrastructure.kit;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Where an animal may take or change things. A tame one may do what its owner may, a wild one what a
 * complete stranger may. Everybody who guards ground is asked: the spawn, the world's border, and other mods.
 */
public final class Ground {
	private static final GameProfile NOBODY = new GameProfile(new UUID(0, 0x77696C64), "wild animal");

	private Ground() {
	}

	/** Whether the world lets animals change it at all, and this place is open to this one. */
	public static boolean mayChange(Entity animal, BlockPos pos) {
		return animal.level() instanceof ServerLevel level && level.getGameRules().get(GameRules.MOB_GRIEFING) && isOpenTo(animal, pos);
	}

	/** The same for something that is opened rather than broken. Some guard only the one, some only the other. */
	public static boolean mayOpen(Entity animal, BlockPos pos) {
		return mayChange(animal, pos) && UseBlockCallback.EVENT.invoker().interact(standIn((ServerLevel) animal.level(), animal), animal.level(),
				InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)) == InteractionResult.PASS;
	}

	/** Whether nobody's protection is in the way. For what is no damage, and so never asked the game rule. */
	public static boolean isOpenTo(Entity animal, BlockPos pos) {
		if (!(animal.level() instanceof ServerLevel level) || !level.isLoaded(pos)) {
			return false;
		}
		ServerPlayer owner = owner(level, animal);
		if (owner != null && !owner.mayBuild()) {
			return false;
		}
		FakePlayer standIn = standIn(level, animal);
		return level.mayInteract(standIn, pos) && PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, standIn, pos, level.getBlockState(pos), level.getBlockEntity(pos));
	}

	/** Its owner, if they are on the server just now. */
	private static @Nullable ServerPlayer owner(ServerLevel level, Entity animal) {
		return animal instanceof OwnableEntity owned && owned.getOwnerReference() != null
				? level.getServer().getPlayerList().getPlayer(owned.getOwnerReference().getUUID()) : null;
	}

	/** Never the owner in person: whoever guards the ground would tell them off for what their pet thinks of. */
	private static FakePlayer standIn(ServerLevel level, Entity animal) {
		if (!(animal instanceof OwnableEntity owned) || owned.getOwnerReference() == null) {
			return FakePlayer.get(level, NOBODY);
		}
		ServerPlayer owner = owner(level, animal);
		return FakePlayer.get(level, owner != null ? owner.getGameProfile() : new GameProfile(owned.getOwnerReference().getUUID(), "owner"));
	}
}
