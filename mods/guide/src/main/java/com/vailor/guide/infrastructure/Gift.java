package com.vailor.guide.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.guide.GuideMod;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;

/** Everybody gets the guide once in a world, the first time they come, unless the game rule says no. */
public final class Gift {
	public static final GameRule<Boolean> GIVES_GUIDE = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.PLAYER)
			.buildAndRegister(GuideMod.id("give_guide"));
	private static final AttachmentType<Boolean> GIVEN = AttachmentRegistry.create(GuideMod.id("given"),
			builder -> builder.persistent(Codec.BOOL).copyOnDeath());

	private Gift() {
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(Gift::welcome);
	}

	private static void welcome(ServerPlayer player) {
		if (player.hasAttached(GIVEN) || !player.level().getGameRules().get(GIVES_GUIDE)) {
			return;
		}
		player.setAttached(GIVEN, true);
		ItemStack guide = GuideItem.GUIDE.getDefaultInstance();
		// Asked beforehand, because a creative player's full inventory would swallow it.
		int free = player.getInventory().getFreeSlot();
		if (free != Inventory.NOT_FOUND_INDEX) {
			player.getInventory().setItem(free, guide);
			return;
		}
		ItemEntity laid = new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(), guide, 0, 0, 0);
		laid.setUnlimitedLifetime();
		player.level().addFreshEntity(laid);
	}
}
