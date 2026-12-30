package com.vailor.stonewake.gametest;

import static com.vailor.stonewake.gametest.Scene.check;
import static com.vailor.stonewake.gametest.Scene.fill;
import static com.vailor.stonewake.gametest.Scene.finish;
import static com.vailor.stonewake.gametest.Scene.golems;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;

/** A head on a body comes to life, and costs exactly that: one block of hay or clay, two of the others. */
public final class BuildingTest {
	private static final Map<Block, EntityType<? extends Golem>> BODIES = Map.of(Blocks.HAY_BLOCK, StonewakeContent.HAY_GOLEM, Blocks.CLAY, StonewakeContent.CLAY_GOLEM,
			Blocks.MOSSY_COBBLESTONE, StonewakeContent.MOSSY_GOLEM, Blocks.AMETHYST_BLOCK, StonewakeContent.AMETHYST_GOLEM, Blocks.OBSIDIAN, StonewakeContent.OBSIDIAN_GOLEM);

	private static void body(GameTestHelper helper, Block block, int x, int z) {
		helper.setBlock(new BlockPos(x, 1, z), block);
		helper.setBlock(new BlockPos(x, 2, z), block);
	}

	@GameTest(padding = 8)
	public void setDownByHandItBelongsToWhoeverDidIt(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		for (Block head : List.of(Blocks.CARVED_PUMPKIN, Blocks.JACK_O_LANTERN)) {
			BODIES.forEach((block, type) -> {
				int high = block == Blocks.HAY_BLOCK || block == Blocks.CLAY ? 1 : 2;
				for (int y = 1; y <= high; y++) {
					helper.setBlock(new BlockPos(2, y, 2), block);
				}
				// One more of the same beside it, which must stay.
				helper.setBlock(new BlockPos(3, 1, 2), block);
				Scene.hold(player, new ItemStack(head, 2));
				Scene.place(helper, player, new BlockPos(2, high, 2));
				List<Golem> made = golems(helper);
				check(helper, made.size() == 1 && made.getFirst().getType() == type, block + " made " + made);
				Golem golem = made.getFirst();
				check(helper, player.getMainHandItem().getCount() == 1, "it takes one head");
				check(helper, Scene.count(helper, block, 0, 1, 0, 7, 4, 7) == 1 && Scene.count(helper, head, 0, 1, 0, 7, 4, 7) == 0, "wrong blocks were used up for " + type);
				check(helper, Scene.lying(helper, block.asItem()) == 0 && Scene.lying(helper, head.asItem()) == 0, "something fell down");
				check(helper, golem.isOwnedBy(player) && golem.order() == (type == StonewakeContent.OBSIDIAN_GOLEM ? Order.FOLLOW : Order.HOME), "it does not know its owner or its work");
				check(helper, golem.blockPosition().equals(helper.absolutePos(new BlockPos(2, 1, 2))), "it stands elsewhere");
				golem.discard();
			});
		}
		finish(helper, player);
	}

	@GameTest(padding = 8, maxTicks = 60)
	public void aDispenserMakesOneThatBelongsToWhoeverClicksItFirst(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.CLAY);
		BlockPos at = new BlockPos(2, 2, 3);
		helper.setBlock(at, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		DispenserBlockEntity dispenser = helper.getBlockEntity(at, DispenserBlockEntity.class);
		dispenser.setItem(0, new ItemStack(Items.CARVED_PUMPKIN, 3));
		helper.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
		TestPlayer first = TestPlayer.join(helper, 5.5, 1, 3.5), second = TestPlayer.join(helper, 5.5, 1, 4.5);
		helper.runAfterDelay(10, () -> {
			List<Golem> made = golems(helper);
			check(helper, made.size() == 1 && made.getFirst().getType() == StonewakeContent.CLAY_GOLEM, "the dispenser made " + made);
			check(helper, dispenser.getItem(0).getCount() == 2 && Scene.count(helper, Blocks.CLAY, 0, 0, 0, 7, 7, 7) == 0, "it cost something else");
			Golem golem = made.getFirst();
			check(helper, golem.getOwnerReference() == null, "nobody clicked it yet");
			Scene.use(first, golem);
			check(helper, golem.isOwnedBy(first) && golem.order() == Order.HOME && first.lastShown().equals("clay_golem.yours"), "the first click makes it theirs: " + first.lastShown());
			Scene.use(second, golem);
			check(helper, golem.isOwnedBy(first) && golem.order() == Order.HOME && second.lastShown().equals("not_yours"), "it obeyed a stranger");
			finish(helper, first, second);
		});
	}

	@GameTest(padding = 8)
	public void theGamesOwnGolemsStillWork(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Scene.hold(player, new ItemStack(Items.CARVED_PUMPKIN, 8));
		body(helper, Blocks.SNOW_BLOCK, 1, 1);
		Scene.place(helper, player, new BlockPos(1, 2, 1));
		body(helper, Blocks.IRON_BLOCK, 3, 4);
		helper.setBlock(new BlockPos(2, 2, 4), Blocks.IRON_BLOCK);
		helper.setBlock(new BlockPos(4, 2, 4), Blocks.IRON_BLOCK);
		Scene.place(helper, player, new BlockPos(3, 2, 4));
		helper.setBlock(new BlockPos(6, 1, 1), Blocks.COPPER_BLOCK.weathering().unaffected());
		Scene.place(helper, player, new BlockPos(6, 1, 1));
		check(helper, helper.getEntities(EntityTypes.SNOW_GOLEM).size() == 1, "no snow golem");
		check(helper, helper.getEntities(EntityTypes.IRON_GOLEM).size() == 1, "no iron golem");
		check(helper, helper.getEntities(EntityTypes.COPPER_GOLEM).size() == 1, "no copper golem");
		check(helper, golems(helper).isEmpty(), "one of ours as well");
		// Two kinds of block, and one block alone, are no body.
		helper.setBlock(new BlockPos(1, 1, 6), Blocks.AMETHYST_BLOCK);
		helper.setBlock(new BlockPos(1, 2, 6), Blocks.MOSSY_COBBLESTONE);
		Scene.place(helper, player, new BlockPos(1, 2, 6));
		helper.setBlock(new BlockPos(3, 1, 7), Blocks.MOSSY_COBBLESTONE);
		Scene.place(helper, player, new BlockPos(3, 1, 7));
		check(helper, golems(helper).isEmpty() && Scene.count(helper, Blocks.CARVED_PUMPKIN, 0, 1, 0, 7, 4, 7) == 2, "a pile of blocks came to life");
		finish(helper, player);
	}

	@GameTest(padding = 8)
	public void twoHeadsInOneTickMakeTwoOnlyIfThereAreTwoBodies(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer one = TestPlayer.join(helper, 6.5, 1, 6.5), other = TestPlayer.join(helper, 6.5, 1, 5.5);
		// A tall pillar: the head takes the two below it.
		for (int y = 1; y <= 4; y++) {
			helper.setBlock(new BlockPos(2, y, 2), Blocks.MOSSY_COBBLESTONE);
		}
		body(helper, Blocks.MOSSY_COBBLESTONE, 3, 2);
		Scene.hold(one, new ItemStack(Items.CARVED_PUMPKIN));
		Scene.hold(other, new ItemStack(Items.CARVED_PUMPKIN));
		Scene.place(helper, one, new BlockPos(2, 4, 2));
		Scene.place(helper, other, new BlockPos(3, 2, 2));
		check(helper, golems(helper).size() == 2, "made " + golems(helper).size());
		check(helper, Scene.count(helper, Blocks.MOSSY_COBBLESTONE, 0, 0, 0, 7, 7, 7) == 2, "four blocks make two golems");
		check(helper, golems(helper).stream().filter(golem -> golem.isOwnedBy(one)).count() == 1 && golems(helper).stream().filter(golem -> golem.isOwnedBy(other)).count() == 1,
				"each has one");
		golems(helper).forEach(Golem::discard);
		// Of a pile of hay it takes one bale and stands on the rest.
		body(helper, Blocks.HAY_BLOCK, 5, 2);
		Scene.hold(one, new ItemStack(Items.CARVED_PUMPKIN));
		Scene.place(helper, one, new BlockPos(5, 2, 2));
		check(helper, golems(helper).size() == 1 && Scene.count(helper, Blocks.HAY_BLOCK, 0, 0, 0, 7, 7, 7) == 1 && golems(helper).getFirst().getType() == StonewakeContent.HAY_GOLEM,
				"one bale, one golem");
		golems(helper).forEach(Golem::discard);
		// And two heads for one body.
		Scene.hold(one, new ItemStack(Items.CARVED_PUMPKIN));
		Scene.place(helper, one, new BlockPos(2, 2, 2));
		helper.setBlock(new BlockPos(2, 3, 2), Blocks.CARVED_PUMPKIN);
		check(helper, golems(helper).size() == 1 && Scene.count(helper, Blocks.MOSSY_COBBLESTONE, 0, 0, 0, 7, 7, 7) == 0 && Scene.count(helper, Blocks.CARVED_PUMPKIN, 0, 0, 0, 7, 7, 7) == 1,
				"one body, one golem");
		finish(helper, one, other);
	}
}
