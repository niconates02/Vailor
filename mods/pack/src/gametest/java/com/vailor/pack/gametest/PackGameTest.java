package com.vailor.pack.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Tarrier;
import com.vailor.harvest.infrastructure.HarvestContent;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.wilds.domain.HerdMood;
import com.vailor.wilds.infrastructure.Thrumhorn;
import com.vailor.wilds.infrastructure.WildsEntities;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Every mod in one server: only what no single context can prove alone. */
public final class PackGameTest {
	static final String NIGHT = "vailor_pack_test:night";
	static final int APART = 80;

	@GameTest(environment = NIGHT, padding = APART, maxTicks = 200)
	public void aRunningCinderwheelDrawsATarrier(GameTestHelper helper) {
		floor(helper);
		BlockPos wheel = new BlockPos(0, 1, 0);
		helper.setBlock(wheel, MachinaContent.CINDERWHEEL);
		Tarrier tarrier = helper.spawn(DreadContent.TARRIER, new Vec3(6.5, 1, 6.5));
		((Container) helper.getLevel().getBlockEntity(helper.absolutePos(wheel))).setItem(0, new ItemStack(Items.COAL));
		Vec3 source = Vec3.atCenterOf(helper.absolutePos(wheel));
		helper.runAfterDelay(150, () -> {
			double distance = tarrier.position().distanceTo(source);
			helper.assertTrue(distance < 5, "still " + distance + " blocks from the noise");
			helper.succeed();
		});
	}

	/** The early warning: a humming herd goes quiet because a Tarrier is there, and for no other reason. */
	@GameTest(environment = NIGHT, padding = APART, maxTicks = 160)
	public void aHerdFallsSilentWhenATarrierIsNear(GameTestHelper helper) {
		floor(helper);
		Thrumhorn animal = helper.spawn(WildsEntities.THRUMHORN, new Vec3(1.5, 1, 1.5));
		helper.runAfterDelay(50, () -> {
			helper.assertValueEqual(animal.mood(), HerdMood.GRAZING, "mood before the Tarrier");
			helper.spawn(DreadContent.TARRIER, new Vec3(6.5, 1, 6.5));
		});
		helper.runAfterDelay(110, () -> {
			helper.assertTrue(animal.mood().isSilent(), "still humming beside a Tarrier");
			helper.succeed();
		});
	}

	@GameTest(environment = NIGHT, padding = APART)
	public void pottageCalmsAFrightenedPlayer(GameTestHelper helper) {
		ServerPlayer player = survivalPlayer(helper);
		PlayerDread.set(player, new Dread(60));
		new ItemStack(HarvestContent.WICKROOT_POTTAGE).finishUsingItem(helper.getLevel(), player);
		helper.assertValueEqual(PlayerDread.of(player), new Dread(35), "dread after a first bowl");
		new ItemStack(HarvestContent.WICKROOT_POTTAGE).finishUsingItem(helper.getLevel(), player);
		helper.assertValueEqual(PlayerDread.of(player), new Dread(12.5), "dread after a second, less welcome bowl");
		finish(helper, player);
	}

	/** Machina steps back when Harvest brings its own flour: one kind to grind, and one way to bake it. */
	@GameTest
	public void thereIsOnlyOneFlour(GameTestHelper helper) {
		Set<String> recipes = helper.getLevel().getServer().getRecipeManager().getRecipes().stream()
				.map(recipe -> recipe.id().identifier().toString()).collect(Collectors.toSet());
		helper.assertTrue(recipes.contains("vailor_machina:milling/harvest_flour"), "a mill cannot grind Harvest's flour");
		helper.assertTrue(recipes.contains("vailor_machina:milling/harvest_cornmeal"), "a mill cannot grind corn");
		helper.assertFalse(recipes.contains("vailor_machina:milling/flour"), "a mill still grinds a second flour");
		helper.assertFalse(recipes.contains("vailor_machina:bread_from_flour"), "Machina still bakes bread its own way");
		helper.succeed();
	}

	static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 7, 0, 7)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	/** The helper's own mock player is always in creative mode, which stalkers ignore. */
	static ServerPlayer survivalPlayer(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "pack-test"), false);
		ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation()) {
			@Override
			public GameType gameMode() {
				return GameType.SURVIVAL;
			}

			@Override
			public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
				return false;
			}
		};
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
		Vec3 spot = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
		player.teleportTo(spot.x, spot.y, spot.z);
		return player;
	}

	static void finish(GameTestHelper helper, ServerPlayer player) {
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}
}
