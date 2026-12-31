package com.vailor.stonewake.gametest;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What tests of golems keep needing. */
final class Scene {
	/** 32 wide, 8 high and 24 deep, with walls. */
	static final String FIELD = "vailor_stonewake_test:field";
	static final String DAY = "vailor_stonewake_test:day";
	static final String NIGHT = "vailor_stonewake_test:night";
	static final String NO_DROPS = "vailor_stonewake_test:no_drops";
	static final String NO_GRIEFING = "vailor_stonewake_test:no_griefing";
	/** So far from the next that nobody sees into it. */
	static final int APART = 48;

	private Scene() {
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	static void fill(GameTestHelper helper, int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
			helper.setBlock(pos, block);
		}
	}

	/** Grass over the whole field. Feet stand at height 1. */
	static void meadow(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	/** Uses what is in the player's hand on the top of a block. */
	static InteractionResult place(GameTestHelper helper, ServerPlayer player, BlockPos on) {
		BlockPos at = helper.absolutePos(on);
		return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
	}

	static InteractionResult use(ServerPlayer player, Entity on) {
		return player.interactOn(on, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	static void hold(ServerPlayer player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, double x, double y, double z) {
		T one = helper.spawn(type, new Vec3(x, y, z));
		one.setPersistenceRequired();
		return one;
	}

	/** One that belongs to somebody and has its home where it stands. */
	static <T extends Golem> T golem(GameTestHelper helper, EntityType<T> type, ServerPlayer owner, double x, double y, double z) {
		T golem = spawn(helper, type, x, y, z);
		golem.setOwner(owner);
		return golem;
	}

	/** Through the same data a chunk would store. */
	@SuppressWarnings("unchecked")
	static <T extends Mob> T saveAndLoad(GameTestHelper helper, T mob) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		mob.saveWithoutId(output);
		T loaded = (T) mob.getType().create(helper.getLevel(), EntitySpawnReason.LOAD);
		loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
		return loaded;
	}

	/** How many of an item lie about. */
	static int lying(GameTestHelper helper, Item item) {
		return helper.getEntities(EntityTypes.ITEM).stream().map(one -> one.getItem()).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	static int count(GameTestHelper helper, Block block, int x0, int y0, int z0, int x1, int y1, int z1) {
		int found = 0;
		for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
			found += helper.getBlockState(pos).is(block) ? 1 : 0;
		}
		return found;
	}

	static void finish(GameTestHelper helper, TestPlayer... players) {
		for (TestPlayer player : players) {
			player.leave();
		}
		helper.succeed();
	}

	static List<Golem> golems(GameTestHelper helper) {
		return helper.getLevel().getEntitiesOfClass(Golem.class, helper.getBounds().inflate(2));
	}

	/** A minute on guard: it gets about, never leaves its ground, and one told to rest does not move. */
	static void goesItsRounds(GameTestHelper helper, EntityType<? extends Golem> type) {
		meadow(helper);
		Golem golem = spawn(helper, type, 16.5, 1, 12.5), rests = spawn(helper, type, 2.5, 1, 2.5);
		golem.setOrder(Order.HOME);
		rests.setOrder(Order.REST);
		Vec3 home = golem.position(), bed = rests.position();
		Vec3[] was = {home};
		double[] walked = {0}, farthest = {0};
		helper.onEachTick(() -> {
			walked[0] += golem.position().subtract(was[0]).horizontalDistance();
			was[0] = golem.position();
			farthest[0] = Math.max(farthest[0], was[0].subtract(home).horizontalDistance());
			check(helper, farthest[0] < golem.staysWithin() + 1, "it leaves its ground: " + farthest[0]);
		});
		helper.runAfterDelay(1200, () -> {
			check(helper, walked[0] > 12 && farthest[0] > 4, "it walked " + walked[0] + " blocks and no farther than " + farthest[0] + ", " + golem.doing());
			check(helper, rests.position().closerThan(bed, 0.5), "one at rest walks about");
			helper.succeed();
		});
	}

	/** Its owner stands still and looks at it as it comes. Five seconds after it has come it has found its place, and there it stays. */
	static void standsOutOfView(GameTestHelper helper, TestPlayer owner, Golem golem, boolean hasRoom) {
		Vec3[] place = {null};
		Runnable stands = () -> {
			Vec3 way = golem.position().subtract(owner.position()), look = Vec3.directionFromRotation(0, owner.getYHeadRot());
			double away = way.horizontalDistance(), angle = Math.toDegrees(Math.acos(Math.clamp((way.x * look.x + way.z * look.z) / away, -1, 1)));
			check(helper, away >= 2.9 && away < (hasRoom ? 4.5 : 5.1) && (!hasRoom || angle > 35), "it stands " + away + " away, " + angle + " degrees from where its owner looks, " + golem.doing());
		};
		owner.setYRot(-90);
		owner.setYHeadRot(-90);
		helper.startSequence()
				.thenWaitUntil(() -> check(helper, golem.distanceTo(owner) < 5, "it does not come"))
				.thenIdle(100)
				.thenExecute(() -> {
					place[0] = golem.position();
					stands.run();
				})
				.thenExecuteFor(200, () -> check(helper, golem.position().closerThan(place[0], 0.1), "it does not stay: " + golem.position().distanceTo(place[0]) + ", " + golem.doing()))
				// Now its owner turns to it, to tell it something.
				.thenExecute(() -> owner.setYRot((float) Math.toDegrees(Math.atan2(-(golem.getX() - owner.getX()), golem.getZ() - owner.getZ()))))
				.thenExecuteFor(60, () -> check(helper, golem.position().closerThan(place[0], 0.1), "it walks away as its owner turns to it"))
				.thenExecute(() -> finish(helper, owner));
	}
}
