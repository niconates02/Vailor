package com.vailor.pack.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.harvest.HarvestMod;
import com.vailor.harvest.infrastructure.cooking.CookingContent;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.nook.NookBlock;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.machina.infrastructure.MachinaContent;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Household knows neither Machina nor Harvest. Its elves serve their machines all the same, told only by slips. */
public final class ElvesAtMachinesGameTest {
	private static final String YARD = "vailor_pack_test:yard";
	private static final String NIGHT = "vailor_pack_test:night";
	/** So far that no elf's base reaches into another test. */
	private static final int APART = 80;
	private static final BlockPos NOOK = new BlockPos(12, 1, 3);
	private static final BlockPos CHEST = new BlockPos(6, 1, 10);
	private static final BlockPos STORE = new BlockPos(18, 1, 10);
	private static final BlockPos FIRE = new BlockPos(12, 1, 14);

	/** Ore and coal lie in one chest. One slip feeds and empties the Gristjaw, another keeps the Cinderwheel that turns it alight. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 3000)
	public void anElfRunsAGristjawAndItsCinderwheel(GameTestHelper helper) {
		BlockPos wheel = FIRE, jaw = FIRE.east();
		helper.setBlock(wheel, MachinaContent.CINDERWHEEL);
		helper.setBlock(jaw, MachinaContent.GRISTJAW);
		serve(helper, MachinaContent.IRON_SCREE, 12, new BlockPos[][] {{CHEST, jaw, STORE}, {CHEST, wheel}}, new ItemStack(Items.RAW_IRON, 6), new ItemStack(Items.COAL, 4));
	}

	/** Two batches, so it has to be emptied before it can be filled again. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2000)
	public void anElfBakesBreadInTheClayOven(GameTestHelper helper) {
		BlockPos oven = FIRE.above();
		helper.setBlock(FIRE, Blocks.CAMPFIRE);
		helper.setBlock(oven, CookingContent.CLAY_OVEN);
		serve(helper, Items.BREAD, 10, new BlockPos[][] {{CHEST, oven, STORE}}, new ItemStack(harvest("dough"), 10));
	}

	/** It brings the bowls too, once there is something to put in them. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 3000)
	public void anElfCooksStewInTheHearthpot(GameTestHelper helper) {
		BlockPos pot = FIRE.above();
		helper.setBlock(FIRE, Blocks.CAMPFIRE);
		helper.setBlock(pot, CookingContent.HEARTHPOT);
		serve(helper, harvest("plain_stew"), 6, new BlockPos[][] {{CHEST, pot, STORE}}, new ItemStack(Items.POTATO, 12), new ItemStack(Items.BOWL, 6));
	}

	/** One elf, one slip for each row of places, each slip written by clicking them in turn. */
	private static void serve(GameTestHelper helper, Item product, int wanted, BlockPos[][] slips, ItemStack... goods) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 23, 0, 23)) {
			helper.setBlock(pos, Blocks.STONE);
		}
		helper.setBlock(NOOK, HouseholdContent.NOOK.defaultBlockState().setValue(NookBlock.FACING, Direction.SOUTH));
		helper.setBlock(CHEST, Blocks.BARREL);
		helper.setBlock(STORE, Blocks.BARREL);
		Container chest = helper.getBlockEntity(CHEST, BarrelBlockEntity.class);
		Container store = helper.getBlockEntity(STORE, BarrelBlockEntity.class);
		for (int i = 0; i < goods.length; i++) {
			chest.setItem(i, goods[i]);
		}
		ServerPlayer player = player(helper);
		NookBlockEntity nook = helper.getBlockEntity(NOOK, NookBlockEntity.class);
		nook.belongTo(player);
		Elf elf = HouseholdContent.ELF.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		elf.snapTo(nook.inside().x, nook.inside().y, nook.inside().z, 0, 0);
		helper.getLevel().addFreshEntity(elf);
		elf.putShacklesOn(player, new ItemStack(HouseholdContent.SHACKLES));
		helper.assertTrue(nook.takeIn(elf), "it was not let in");
		elf.spirits(new Spirits(1, 1, 1));
		for (BlockPos[] places : slips) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
			for (BlockPos place : places) {
				BlockPos pos = helper.absolutePos(place);
				var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false);
				player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
			}
			Chore chore = SlipItem.read(player.getMainHandItem());
			helper.assertTrue(chore.isComplete(), "the slip is not finished: " + chore);
			helper.assertValueEqual(chore.kind(), places.length == 3 ? Chore.Kind.TEND : Chore.Kind.CARRY, "what the slip says");
			elf.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "the elf did not take the slip");
		}
		helper.succeedWhen(() -> {
			helper.assertTrue(store.countItem(product) == wanted, store.countItem(product) + " of " + wanted + " " + product + " in the store, the elf is " + elf.doing() + ", " + elf.snag()
					+ ", holds " + elf.bag().loads());
			helper.getLevel().getServer().getPlayerList().remove(player);
		});
	}

	private static Item harvest(String name) {
		return BuiltInRegistries.ITEM.getOptional(HarvestMod.id(name)).orElseThrow(() -> new IllegalArgumentException(name));
	}

	private static ServerPlayer player(GameTestHelper helper) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "householder"), false);
		var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = helper.absoluteVec(new Vec3(12.5, 1, 6.5));
		player.teleportTo(spot.x, spot.y, spot.z);
		return player;
	}
}
