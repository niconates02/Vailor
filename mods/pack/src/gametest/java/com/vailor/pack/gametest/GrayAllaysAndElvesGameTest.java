package com.vailor.pack.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.nook.NookBlock;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Watchers;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.amethyst.AmethystGolem;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.LoggerFactory;

/** Refrain does not know Household. Its gray allays find the elves all the same, by a tag, and see whether they work. */
public final class GrayAllaysAndElvesGameTest {
	private static final String YARD = "vailor_pack_test:yard";
	private static final String NIGHT = "vailor_pack_test:night";
	private static final int APART = 80;
	private static final BlockPos NOOK = new BlockPos(12, 1, 3);
	private static final BlockPos CHEST = new BlockPos(5, 1, 14);
	private static final BlockPos STORE = new BlockPos(19, 1, 14);
	/** More than an elf carries at once. */
	private static final int GOODS = 5 * 64;

	/** Three of them near an elf that carries a chest full of stone across a yard. All of it arrives. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 6000)
	public void anElfAtWorkIsWatchedAndNotHindered(GameTestHelper helper) {
		floor(helper);
		helper.setBlock(NOOK, HouseholdContent.NOOK.defaultBlockState().setValue(NookBlock.FACING, Direction.SOUTH));
		helper.setBlock(CHEST, Blocks.BARREL);
		helper.setBlock(STORE, Blocks.BARREL);
		Container chest = helper.getBlockEntity(CHEST, BarrelBlockEntity.class), store = helper.getBlockEntity(STORE, BarrelBlockEntity.class);
		for (int i = 0; i < GOODS / 64; i++) {
			chest.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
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
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
		for (BlockPos place : List.of(CHEST, STORE)) {
			BlockPos pos = helper.absolutePos(place);
			player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
					new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, .5), Direction.UP, pos, false));
		}
		elf.interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		helper.assertTrue(player.getMainHandItem().isEmpty(), "the elf did not take the slip");
		List<Allay> gray = new ArrayList<>();
		for (int i = 0; i < 3; i++) {
			gray.add(AllaysTogetherGameTest.allay(helper.getLevel(), helper.absoluteVec(new Vec3(10 + 2 * i, 2, 11)), Color.GRAY));
		}
		int[] seen = new int[3];
		helper.onEachTick(() -> {
			int watching = (int) gray.stream().filter(allay -> Watchers.watched(allay) == elf).count();
			seen[0] = Math.max(seen[0], watching);
			seen[1] += watching > 0 ? 1 : 0;
			seen[2] += gray.stream().anyMatch(allay -> allay.hasAttached(Colors.CHEER) && allay.getAttached(Colors.CHEER).isUp()) ? 1 : 0;
		});
		helper.succeedWhen(() -> {
			helper.assertTrue(store.countItem(Items.COBBLESTONE) == GOODS, store.countItem(Items.COBBLESTONE) + " in the store, the elf is " + elf.doing() + ", " + elf.snag());
			LoggerFactory.getLogger("Watch").info("WATCH an elf carried {} in {} ticks: watched for {}, cheered for {}, by {} at most", GOODS, helper.getTick(), seen[1], seen[2], seen[0]);
			helper.assertTrue(seen[0] > 0 && seen[0] <= 2, seen[0] + " watched at once");
			helper.assertTrue(seen[2] > 100, "they cheered up for " + seen[2] + " ticks only");
			helper.assertTrue(gray.stream().allMatch(allay -> allay.getMainHandItem().isEmpty() && allay.getInventory().isEmpty()), "one of them has taken something");
			gray.forEach(Allay::discard);
			helper.getLevel().getServer().getPlayerList().remove(player);
		});
	}

	/** As many as the golem has room for, a gray one among them. It follows like the others, and near an elf it dances with them rather than watch. */
	@GameTest(structure = TogetherGameTest.YARD, environment = TogetherGameTest.DAY, padding = TogetherGameTest.APART, skyAccess = true, maxTicks = 3000)
	public void aGrayOneFollowsTheAmethystGolemToo(GameTestHelper helper) {
		TogetherGameTest.floor(helper);
		RealWorld.Walker owner = RealWorld.join(helper, new Vec3(3.5, 1, 3.5));
		AmethystGolem golem = GolemsTogetherGameTest.golem(helper, StonewakeContent.AMETHYST_GOLEM, owner, 5.5, 5.5);
		golem.setOrder(Order.FOLLOW);
		List<Allay> six = new ArrayList<>();
		for (Color color : new Color[] {Color.GRAY, Color.RED, Color.ORANGE, Color.PINK, Color.YELLOW, null}) {
			six.add(AllaysTogetherGameTest.allay(helper.getLevel(), helper.absoluteVec(new Vec3(3.5 + six.size(), 3, 7.5)), color));
		}
		helper.startSequence().thenIdle(60).thenExecute(() -> {
			Vec3 there = helper.absoluteVec(new Vec3(20.5, 1, 20.5));
			owner.teleportTo(there.x, there.y, there.z);
		}).thenWaitUntil(() -> {
			helper.assertTrue(golem.distanceTo(owner) < 8, "the golem is " + golem.distanceTo(owner) + " from its owner");
			six.forEach(allay -> helper.assertTrue(allay.distanceTo(golem) < 9, "the " + Colors.of(allay) + " one is " + allay.distanceTo(golem) + " from the golem"));
		}).thenExecute(() -> GolemsTogetherGameTest.animal(helper, HouseholdContent.ELF, 14.5, 18.5).setNoAi(true))
				.thenWaitUntil(() -> six.forEach(allay -> helper.assertTrue(allay.isDancing(), "the " + Colors.of(allay) + " one does not dance"))).thenExecute(() -> {
					six.forEach(Allay::discard);
					owner.leave();
				}).thenSucceed();
	}

	/** Told from its size alone. Awake it is watched, though it does nothing, and without any cheer. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 600)
	public void anElfAsleepIsLeftAlone(GameTestHelper helper) {
		floor(helper);
		Elf[] elf = {elf(helper, true)};
		Allay gray = AllaysTogetherGameTest.allay(helper.getLevel(), helper.absoluteVec(new Vec3(9, 2, 12)), Color.GRAY);
		helper.startSequence().thenExecuteFor(100, () -> {
			helper.assertTrue(elf[0].isAsleep(), "it woke up");
			helper.assertTrue(Watchers.watched(gray) == null, "it watches a sleeper");
		}).thenExecute(() -> {
			elf[0].discard();
			gray.snapTo(helper.absoluteVec(new Vec3(9, 2, 12)));
			elf[0] = elf(helper, false);
		}).thenWaitUntil(() -> helper.assertTrue(Watchers.watched(gray) == elf[0], "one that is awake is not watched")).thenIdle(100).thenExecute(() -> {
			helper.assertTrue(!gray.hasAttached(Colors.CHEER), "it cheered up over nothing");
			gray.discard();
			elf[0].discard();
		}).thenSucceed();
	}

	private static Elf elf(GameTestHelper helper, boolean asleep) {
		Elf elf = HouseholdContent.ELF.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, elf.registryAccess());
		elf.saveWithoutId(output);
		var tag = output.buildResult();
		tag.putBoolean("asleep", asleep);
		elf.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		elf.setNoAi(true);
		elf.snapTo(helper.absoluteVec(new Vec3(12.5, 1, 12.5)));
		helper.getLevel().addFreshEntity(elf);
		return elf;
	}

	private static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 23, 0, 23)) {
			helper.setBlock(pos, Blocks.STONE);
		}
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
