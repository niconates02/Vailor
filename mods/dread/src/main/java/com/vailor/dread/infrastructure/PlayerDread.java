package com.vailor.dread.infrastructure;

import com.mojang.serialization.Codec;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.ComfortingMealEaten;
import com.vailor.dread.DreadMod;
import com.vailor.dread.application.DreadKeeper;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.Presence;
import com.vailor.dread.infrastructure.guard.SteadfastCandleBlock;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;

/** Keeps dread on the player, saved with them. Dying clears it. */
public final class PlayerDread implements DreadKeeper.Senses<ServerPlayer>, DreadKeeper.Ledger<ServerPlayer> {
	private static final int TICKS_BETWEEN_UPDATES = 20;
	private static final int LIT_FROM = 8;

	/** Its owner's own game is told as well, for what they see and hear of it. Nobody else is. */
	private static final AttachmentType<Dread> DREAD = AttachmentRegistry.create(DreadMod.id("dread"), builder -> builder
			.persistent(Codec.DOUBLE.xmap(Dread::new, Dread::value))
			.syncWith(ByteBufCodecs.DOUBLE.map(Dread::new, Dread::value), AttachmentSyncPredicate.targetOnly()));

	private final DreadKeeper<ServerPlayer> keeper = new DreadKeeper<>(this, this);

	public static void register() {
		PlayerDread dread = new PlayerDread();
		ServerTickEvents.END_SERVER_TICK.register(dread::tick);
		CoreMod.bus().subscribe(ComfortingMealEaten.class, meal -> CoreMod.server()
				.map(server -> server.getPlayerList().getPlayer(meal.player()))
				.ifPresent(player -> dread.keeper.comfort(player, meal.benefitPercent())));
	}

	public static Dread of(Player player) {
		return player.getAttachedOrElse(DREAD, Dread.CALM);
	}

	public static void set(ServerPlayer player, Dread dread) {
		player.setAttached(DREAD, dread);
	}

	/** Each player is updated once a second, on their own tick so the work is spread out. */
	private void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.isAlive() && (server.getTickCount() + player.getId()) % TICKS_BETWEEN_UPDATES == 0) {
				keeper.settle(player, TICKS_BETWEEN_UPDATES / 20.0);
			}
		}
	}

	@Override
	public boolean canBeFrightened(ServerPlayer player) {
		return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player);
	}

	@Override
	public List<Presence> presencesAround(ServerPlayer player) {
		return player.level()
				.getEntities((Entity) player, player.getBoundingBox().inflate(DreadSource.MAX_REACH),
						e -> e instanceof DreadSource && e.isAlive())
				.stream()
				.map(e -> ((DreadSource) e).presenceTo(player))
				.toList();
	}

	@Override
	public boolean isLit(ServerPlayer player) {
		return player.level().getMaxLocalRawBrightness(player.blockPosition()) >= LIT_FROM;
	}

	@Override
	public boolean isSheltered(ServerPlayer player) {
		return CoreMod.sanctuaries().protects(Positions.of(player));
	}

	@Override
	public boolean isSteadied(ServerPlayer player) {
		return SteadfastCandleBlock.isNear(player.level(), player.blockPosition());
	}

	@Override
	public Dread read(ServerPlayer player) {
		return of(player);
	}

	@Override
	public void write(ServerPlayer player, Dread dread) {
		set(player, dread);
	}
}
