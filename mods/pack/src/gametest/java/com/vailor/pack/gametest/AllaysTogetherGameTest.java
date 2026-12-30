package com.vailor.pack.gametest;

import com.vailor.pack.gametest.RealWorld.Walker;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Refrain's allays with every other mod in: whatever happens to one, it keeps its color, and what it was given to hold. */
public final class AllaysTogetherGameTest {
	private static final Vec3 HERE = new Vec3(4.5, 3, 4.5);

	/** All six colors: the game's own blue has no name here. */
	static List<@Nullable Color> colors() {
		List<@Nullable Color> colors = new ArrayList<>(List.of(Color.values()));
		colors.add(null);
		return colors;
	}

	static Allay allay(ServerLevel level, Vec3 at, @Nullable Color color) {
		Allay allay = EntityTypes.ALLAY.create(level, EntitySpawnReason.COMMAND);
		allay.snapTo(at);
		Colors.paint(allay, color);
		level.addFreshEntity(allay);
		return allay;
	}

	/** A cookie in its hand and two more like it in its pocket, as when it has been out for its player. */
	private static Allay laden(GameTestHelper helper, @Nullable Color color) {
		Allay allay = allay(helper.getLevel(), helper.absoluteVec(HERE), color);
		allay.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKIE));
		allay.getInventory().addItem(new ItemStack(Items.COOKIE, 2));
		return allay;
	}

	private static void check(GameTestHelper helper, @Nullable Allay allay, @Nullable Color color, int hand, int pocket, String when) {
		helper.assertTrue(allay != null && allay.isAlive(), "gone " + when);
		helper.assertTrue(Colors.of(allay) == color, Colors.of(allay) + " instead of " + color + " " + when);
		helper.assertTrue(allay.getMainHandItem().is(hand > 0 ? Items.COOKIE : Items.AIR) && allay.getMainHandItem().getCount() == hand, "holds " + allay.getMainHandItem() + " " + when);
		helper.assertValueEqual(allay.getInventory().countItem(Items.COOKIE), pocket, "cookies in the pocket " + when);
	}

	@GameTest
	public void savedAndLoaded(GameTestHelper helper) {
		for (Color color : colors()) {
			Allay allay = laden(helper, color);
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, allay.registryAccess());
			allay.saveWithoutId(output);
			allay.discard();
			Allay again = EntityTypes.ALLAY.create(helper.getLevel(), EntitySpawnReason.LOAD);
			again.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
			check(helper, again, color, 1, 2, "after loading");
		}
		helper.succeed();
	}

	@GameTest
	public void throughAPortalAndBack(GameTestHelper helper) {
		ServerLevel here = helper.getLevel(), nether = here.getServer().getLevel(Level.NETHER);
		for (Color color : colors()) {
			Allay allay = laden(helper, color);
			UUID id = allay.getUUID();
			Allay there = through(allay, nether, new Vec3(allay.getX(), 100, allay.getZ()));
			check(helper, there, color, 1, 2, "beyond the portal");
			helper.assertTrue(here.getEntity(id) == null && there.level() == nether, "it is still on this side");
			Allay back = through(there, here, helper.absoluteVec(HERE));
			check(helper, back, color, 1, 2, "back again");
			back.discard();
		}
		helper.succeed();
	}

	private static Allay through(Allay allay, ServerLevel to, Vec3 at) {
		return (Allay) allay.teleport(new TeleportTransition(to, at, Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
	}

	/** The young one has the color, and not the cookies. */
	@GameTest(maxTicks = 200)
	public void doubledWithAmethyst(GameTestHelper helper) {
		BlockPos jukebox = new BlockPos(4, 1, 4);
		helper.setBlock(jukebox, Blocks.JUKEBOX);
		Walker player = RealWorld.join(helper, new Vec3(1.5, 1, 1.5));
		for (Color color : colors()) {
			Allay parent = laden(helper, color);
			parent.setJukeboxPlaying(helper.absolutePos(jukebox), true);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AMETHYST_SHARD));
			player.interactOn(parent, InteractionHand.MAIN_HAND, Vec3.ZERO);
			List<Allay> both = helper.getLevel().getEntitiesOfClass(Allay.class, AABB.ofSize(helper.absoluteVec(HERE), 6, 6, 6), Allay::isAlive);
			helper.assertValueEqual(both.size(), 2, "allays after doubling");
			both.forEach(one -> check(helper, one, color, one == parent ? 1 : 0, one == parent ? 2 : 0, one == parent ? "with the parent" : "with the child"));
			both.forEach(Allay::discard);
		}
		player.leave();
		helper.succeed();
	}

	/** Everybody goes away, the land is written to disk, and somebody comes back. */
	@GameTest(maxTicks = 1600)
	public void whileTheLandSleeps(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(6000, 0, 0);
		Walker player = RealWorld.join(helper, new Vec3(1.5, 1, 1.5));
		player.go(level, far);
		List<UUID> ids = new ArrayList<>();
		helper.startSequence()
				.thenWaitUntil(() -> {
					if (helper.getTick() % 100 == 0) {
						player.go(level, far);
					}
					helper.assertTrue(level.isPositionEntityTicking(far) && level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.containing(far).pack()), "the land is not awake");
				})
				.thenExecute(() -> {
					for (Color color : colors()) {
						Allay allay = laden(helper, color);
						allay.setNoAi(true);
						allay.teleportTo(player.getX() + ids.size() - 3, player.getY() + 3, player.getZ());
						ids.add(allay.getUUID());
					}
				}).thenIdle(20)
				.thenExecute(() -> player.go(level, far.offset(2000, 0, 0)))
				.thenWaitUntil(() -> ids.forEach(id -> helper.assertTrue(level.getEntity(id) == null, "still awake"))).thenIdle(20)
				.thenExecute(() -> player.go(level, far))
				.thenWaitUntil(() -> ids.forEach(id -> helper.assertTrue(level.getEntity(id) != null, "not back yet")))
				.thenExecute(() -> {
					for (int i = 0; i < ids.size(); i++) {
						Allay allay = (Allay) level.getEntity(ids.get(i));
						check(helper, allay, colors().get(i), 1, 2, "after the land slept");
						allay.discard();
					}
					player.leave();
				}).thenSucceed();
	}
}
