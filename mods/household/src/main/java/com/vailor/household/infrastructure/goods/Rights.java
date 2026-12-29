package com.vailor.household.infrastructure.goods;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRules;

/** An elf may do only what the player it lives with may do. */
public record Rights(UUID player, String name) {
	private FakePlayer inTheirName(ServerLevel level) {
		return FakePlayer.get(level, new GameProfile(player, name.isEmpty() ? "householder" : name));
	}

	public boolean mayUse(ServerLevel level, BlockPos pos) {
		return level.mayInteract(inTheirName(level), pos);
	}

	/** Whether the world's rules let creatures change it at all. */
	public static boolean mayWorkTheLand(ServerLevel level) {
		return level.getGameRules().get(GameRules.MOB_GRIEFING);
	}

	/** Also asks other mods that protect land. */
	public boolean mayChange(ServerLevel level, BlockPos pos) {
		return mayWorkTheLand(level) && wouldBeLetChange(level, pos);
	}

	/** Whether nobody's protection is in the way. */
	public boolean wouldBeLetChange(ServerLevel level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return false;
		}
		FakePlayer inTheirName = inTheirName(level);
		return level.mayInteract(inTheirName, pos) && PlayerBlockBreakEvents.BEFORE.invoker()
				.beforeBlockBreak(level, inTheirName, pos, level.getBlockState(pos), level.getBlockEntity(pos));
	}
}
