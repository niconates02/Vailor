package com.vailor.stonewake.gametest;

import static com.vailor.stonewake.gametest.Scene.APART;
import static com.vailor.stonewake.gametest.Scene.DAY;
import static com.vailor.stonewake.gametest.Scene.FIELD;
import static com.vailor.stonewake.gametest.Scene.check;
import static com.vailor.stonewake.gametest.Scene.fill;
import static com.vailor.stonewake.gametest.Scene.finish;
import static com.vailor.stonewake.gametest.Scene.golem;
import static com.vailor.stonewake.gametest.Scene.golems;
import static com.vailor.stonewake.gametest.Scene.meadow;
import static com.vailor.stonewake.gametest.Scene.spawn;

import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.domain.obsidian.Look;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import com.vailor.stonewake.infrastructure.obsidian.ObsidianGolem;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** One, two or four blocks of obsidian: three sizes, three looks each. */
public final class ObsidianSizesTest {
	private static final List<EntityType<ObsidianGolem>> SIZES = List.of(StonewakeContent.SMALL_OBSIDIAN_GOLEM, StonewakeContent.OBSIDIAN_GOLEM, StonewakeContent.GREAT_OBSIDIAN_GOLEM);

	/** The T of an iron golem, its lowest block at x, 1, z. */
	private static void cross(GameTestHelper helper, int x, int z, boolean alongX, Block middle) {
		helper.setBlock(new BlockPos(x, 1, z), Blocks.OBSIDIAN);
		helper.setBlock(new BlockPos(x, 2, z), middle);
		for (int side : new int[] {-1, 1}) {
			helper.setBlock(new BlockPos(x + (alongX ? side : 0), 2, z + (alongX ? 0 : side)), Blocks.OBSIDIAN);
		}
	}

	private static Golem only(GameTestHelper helper, EntityType<?> type) {
		List<Golem> made = golems(helper);
		check(helper, made.size() == 1 && made.getFirst().getType() == type, "instead of " + type + " there is " + made);
		return made.getFirst();
	}

	private static void nothingLeft(GameTestHelper helper) {
		for (Block block : List.of(Blocks.OBSIDIAN, Blocks.CRYING_OBSIDIAN, Blocks.CARVED_PUMPKIN)) {
			check(helper, Scene.count(helper, block, 0, 1, 0, 7, 5, 7) == 0, block + " is left");
			check(helper, Scene.lying(helper, block.asItem()) == 0, block + " fell down");
		}
	}

	@GameTest(padding = 8)
	public void oneBlockMakesASmallOne(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Scene.hold(player, new ItemStack(Items.CARVED_PUMPKIN, 4));
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.OBSIDIAN);
		Scene.place(helper, player, new BlockPos(3, 1, 3));
		Golem golem = only(helper, StonewakeContent.SMALL_OBSIDIAN_GOLEM);
		check(helper, golem.isOwnedBy(player) && golem.order() == Order.FOLLOW && golem.blockPosition().equals(helper.absolutePos(new BlockPos(3, 1, 3))), "it is not beside its owner's work");
		check(helper, player.getMainHandItem().getCount() == 3, "it takes one head");
		nothingLeft(helper);
		finish(helper, player);
	}

	@GameTest(padding = 8)
	public void fourBlocksMakeAGreatOneWhicheverWayTheyStand(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Scene.hold(player, new ItemStack(Items.CARVED_PUMPKIN, 4));
		for (boolean alongX : new boolean[] {true, false}) {
			cross(helper, 3, 3, alongX, Blocks.CRYING_OBSIDIAN);
			Scene.place(helper, player, new BlockPos(3, 2, 3));
			Golem golem = only(helper, StonewakeContent.GREAT_OBSIDIAN_GOLEM);
			check(helper, golem.isOwnedBy(player) && golem.blockPosition().equals(helper.absolutePos(new BlockPos(3, 1, 3))), "it stands elsewhere");
			nothingLeft(helper);
			golem.discard();
		}
		finish(helper, player);
	}

	/** Without tears no great one: two of the blocks make a middle one, and the arms stay. */
	@GameTest(padding = 8)
	public void theMiddleOfTheGreatOneHasToWeep(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		TestPlayer player = TestPlayer.join(helper, 6.5, 1, 6.5);
		Scene.hold(player, new ItemStack(Items.CARVED_PUMPKIN, 8));
		cross(helper, 3, 3, true, Blocks.OBSIDIAN);
		Scene.place(helper, player, new BlockPos(3, 2, 3));
		only(helper, StonewakeContent.OBSIDIAN_GOLEM).discard();
		check(helper, Scene.count(helper, Blocks.OBSIDIAN, 0, 1, 0, 7, 5, 7) == 2, "the arms belong to nobody");
		fill(helper, 0, 1, 0, 7, 5, 5, Blocks.AIR);
		// An arm short, crying in the wrong place, and crying obsidian alone.
		cross(helper, 3, 3, true, Blocks.CRYING_OBSIDIAN);
		helper.setBlock(new BlockPos(4, 2, 3), Blocks.AIR);
		Scene.place(helper, player, new BlockPos(3, 2, 3));
		fill(helper, 0, 1, 0, 7, 5, 5, Blocks.AIR);
		cross(helper, 3, 3, true, Blocks.CRYING_OBSIDIAN);
		helper.setBlock(new BlockPos(3, 1, 3), Blocks.CRYING_OBSIDIAN);
		Scene.place(helper, player, new BlockPos(3, 2, 3));
		helper.setBlock(new BlockPos(6, 1, 1), Blocks.CRYING_OBSIDIAN);
		Scene.place(helper, player, new BlockPos(6, 1, 1));
		check(helper, golems(helper).isEmpty(), "made " + golems(helper));
		finish(helper, player);
	}

	@GameTest(padding = 8)
	public void everyLookComesUpAndIsSaved(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 7, 0, 7, Blocks.STONE);
		for (EntityType<ObsidianGolem> size : SIZES) {
			Set<Look> seen = EnumSet.noneOf(Look.class);
			for (int i = 0; i < 80; i++) {
				ObsidianGolem golem = spawn(helper, size, 3.5, 1, 3.5);
				seen.add(golem.look());
				check(helper, golem.look().bulk() == golem.bulk(), golem.look() + " on a " + golem.bulk());
				if (i < 12) {
					check(helper, ((ObsidianGolem) Scene.saveAndLoad(helper, golem)).look() == golem.look(), "it has another face after loading");
				}
				golem.discard();
			}
			check(helper, seen.size() == 3, size + " only looks like " + seen);
		}
		helper.succeed();
	}

	/** Each defends its owner. The great one needs a blow or two where the small one needs many. */
	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 500)
	public void theSmallOneFightsAsWell(GameTestHelper helper) {
		fights(helper, StonewakeContent.SMALL_OBSIDIAN_GOLEM);
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 300)
	public void theGreatOneFightsAsWell(GameTestHelper helper) {
		fights(helper, StonewakeContent.GREAT_OBSIDIAN_GOLEM);
	}

	private static void fights(GameTestHelper helper, EntityType<ObsidianGolem> size) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 10.5, 1, 12.5);
		golem(helper, size, owner, 8.5, 1, 12.5);
		Zombie zombie = spawn(helper, EntityTypes.ZOMBIE, 16.5, 1, 12.5);
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
		zombie.setTarget(owner);
		helper.succeedWhen(() -> {
			check(helper, !zombie.isAlive(), "the zombie still stands");
			owner.leave();
		});
	}

	@GameTest(structure = FIELD, padding = APART, environment = DAY, maxTicks = 400)
	public void theGreatOneKeepsUpWithItsOwner(GameTestHelper helper) {
		meadow(helper);
		TestPlayer owner = TestPlayer.join(helper, 28.5, 1, 12.5);
		ObsidianGolem golem = golem(helper, StonewakeContent.GREAT_OBSIDIAN_GOLEM, owner, 3.5, 1, 12.5);
		helper.succeedWhen(() -> {
			check(helper, golem.distanceTo(owner) < 7, "it is still " + golem.distanceTo(owner) + " away");
			owner.leave();
		});
	}
}
