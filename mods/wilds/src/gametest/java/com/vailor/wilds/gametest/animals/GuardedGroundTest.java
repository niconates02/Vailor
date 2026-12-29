package com.vailor.wilds.gametest.animals;

import static com.vailor.wilds.gametest.animals.Animals.DAY;
import static com.vailor.wilds.gametest.animals.Animals.FAR_APART;
import static com.vailor.wilds.gametest.animals.Animals.FIELD;
import static com.vailor.wilds.gametest.animals.Animals.NIGHT;
import static com.vailor.wilds.gametest.animals.Animals.check;
import static com.vailor.wilds.gametest.animals.Animals.fill;
import static com.vailor.wilds.gametest.animals.Animals.spawn;

import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.forest.Raccoon;
import com.vailor.wilds.infrastructure.jungle.JungleAnimals;
import com.vailor.wilds.infrastructure.jungle.Monkey;
import com.vailor.wilds.infrastructure.jungle.Toucan;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;

/** What a mod that protects land forbids a player, it forbids that player's animals, and everybody's to the wild ones. */
public final class GuardedGroundTest {
	/** Who alone may break, and who alone may use what stands there. */
	private static final Map<GlobalPos, Set<UUID>> BREAKING = new HashMap<>();
	private static final Map<GlobalPos, Set<UUID>> USING = new HashMap<>();

	/** How often anybody asked whether they may break it. */
	private static final Map<GlobalPos, Integer> ASKED = new HashMap<>();

	static {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
			GlobalPos at = GlobalPos.of(level.dimension(), pos.immutable());
			if (BREAKING.containsKey(at)) {
				ASKED.merge(at, 1, Integer::sum);
			}
			return allows(BREAKING, at, player.getUUID());
		});
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> allows(USING, GlobalPos.of(level.dimension(), hit.getBlockPos()), player.getUUID())
				? InteractionResult.PASS : InteractionResult.FAIL);
	}

	private static boolean allows(Map<GlobalPos, Set<UUID>> guarded, GlobalPos at, UUID who) {
		Set<UUID> allowed = guarded.get(at);
		return allowed == null || allowed.contains(who);
	}

	private static GlobalPos at(GameTestHelper helper, BlockPos pos) {
		return GlobalPos.of(helper.getLevel().dimension(), helper.absolutePos(pos));
	}

	private static void lawn(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.GRASS_BLOCK);
	}

	private static RandomizableContainerBlockEntity pantry(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.BARREL);
		RandomizableContainerBlockEntity store = helper.getBlockEntity(pos, RandomizableContainerBlockEntity.class);
		store.setItem(3, new ItemStack(Items.BREAD, 10));
		return store;
	}

	private static void pod(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 2).setValue(CocoaBlock.FACING, Direction.EAST));
	}

	private static boolean isRipe(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockState(pos).is(Blocks.COCOA) && helper.getBlockState(pos).getValue(CocoaBlock.AGE) == 2;
	}

	@GameTest(structure = FIELD, padding = FAR_APART, environment = NIGHT, maxTicks = 3500)
	public void aRaccoonRobsAFreeChestAndNoGuardedOne(GameTestHelper helper) {
		lawn(helper);
		RandomizableContainerBlockEntity unbreakable = pantry(helper, new BlockPos(11, 1, 9));
		BREAKING.put(at(helper, new BlockPos(11, 1, 9)), Set.of());
		RandomizableContainerBlockEntity shut = pantry(helper, new BlockPos(11, 1, 13));
		USING.put(at(helper, new BlockPos(11, 1, 13)), Set.of());
		// The guarded ones are both nearer than the free one, which comes only later.
		BlockPos free = new BlockPos(17, 1, 11);
		Raccoon raccoon = spawn(helper, ForestAnimals.RACCOON, 9.5, 1, 11.5);
		helper.onEachTick(() -> check(helper, unbreakable.getItem(3).getCount() == 10 && shut.getItem(3).getCount() == 10,
				"robbed a guarded chest"));
		helper.startSequence()
				.thenExecuteFor(800, () -> check(helper, !raccoon.isCarrying(), "stole"))
				.thenExecute(() -> {
					int asked = ASKED.getOrDefault(at(helper, new BlockPos(11, 1, 9)), 0);
					check(helper, asked <= 1, "asked about the same chest " + asked + " times");
					pantry(helper, free);
				})
				.thenWaitUntil(() -> check(helper, helper.getBlockEntity(free, RandomizableContainerBlockEntity.class).getItem(3).getCount() == 9,
						"does not rob the free one"))
				.thenSucceed();
	}

	/** The nearer tree is a stranger's. When its keeper lets the monkey's owner in, the monkey may come too. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 5000)
	public void aMonkeyPicksWhereItsOwnerMay(GameTestHelper helper) {
		lawn(helper);
		helper.setBlock(new BlockPos(14, 1, 11), Blocks.JUNGLE_LOG);
		BlockPos guarded = new BlockPos(13, 1, 11);
		pod(helper, guarded);
		BREAKING.put(at(helper, guarded), Set.of());
		TestPlayer owner = TestPlayer.join(helper, 11.5, 1, 14.5);
		// Else the beans it brings would lie in the empty hand, and it would beg for them ever after.
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		Monkey monkey = spawn(helper, JungleAnimals.MONKEY, 12.5, 1, 11.5);
		monkey.tame(owner);
		BlockPos free = new BlockPos(13, 1, 16);
		helper.startSequence()
				.thenExecuteFor(500, () -> check(helper, isRipe(helper, guarded) && !monkey.isCarrying(), "picked from a guarded tree"))
				.thenExecute(() -> {
					helper.setBlock(new BlockPos(14, 1, 16), Blocks.JUNGLE_LOG);
					pod(helper, free);
				})
				.thenWaitUntil(() -> {
					check(helper, isRipe(helper, guarded), "picked from the guarded tree");
					check(helper, !isRipe(helper, free), "does not pick from the free one");
				})
				.thenExecute(() -> BREAKING.put(at(helper, guarded), Set.of(owner.getUUID())))
				.thenWaitUntil(() -> check(helper, !isRipe(helper, guarded), "does not pick where its owner may"))
				.thenExecute(owner::leave)
				.thenSucceed();
	}

	/** Two trees with a ripe pod each. All about the first one is guarded. */
	@GameTest(structure = FIELD, padding = FAR_APART, environment = DAY, maxTicks = 6000)
	public void aWildToucanEatsAndPlantsOnFreeTreesOnly(GameTestHelper helper) {
		lawn(helper);
		for (int x : new int[] {10, 16}) {
			fill(helper, x, 1, 11, x, 5, 11, Blocks.JUNGLE_LOG);
			for (BlockPos pos : BlockPos.betweenClosed(x - 1, 6, 10, x + 1, 6, 12)) {
				helper.setBlock(pos, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
			}
			pod(helper, new BlockPos(x - 1, 3, 11));
		}
		BlockPos guarded = new BlockPos(9, 3, 11);
		for (BlockPos pos : BlockPos.betweenClosed(8, 1, 9, 12, 7, 13)) {
			BREAKING.put(at(helper, pos.immutable()), Set.of());
		}
		Toucan toucan = spawn(helper, JungleAnimals.TOUCAN, 13.5, 1, 11.5);
		boolean[] ate = {false};
		helper.onEachTick(() -> {
			ate[0] |= toucan.carriesSeed();
			check(helper, isRipe(helper, guarded), "ate from the guarded tree");
			for (BlockPos pos : BlockPos.betweenClosed(8, 1, 9, 12, 5, 13)) {
				check(helper, pos.equals(guarded) || !helper.getBlockState(pos).is(Blocks.COCOA), "planted on the guarded tree");
			}
		});
		helper.succeedWhen(() -> {
			int pods = 0;
			for (BlockPos pos : BlockPos.betweenClosed(14, 1, 9, 18, 5, 13)) {
				pods += helper.getBlockState(pos).is(Blocks.COCOA) ? 1 : 0;
			}
			check(helper, ate[0] && pods >= 2, "ate " + ate[0] + ", pods on the free tree " + pods);
		});
	}
}
