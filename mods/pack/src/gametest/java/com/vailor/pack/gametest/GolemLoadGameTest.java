package com.vailor.pack.gametest;

import com.vailor.harvest.domain.crop.CropKind;
import com.vailor.harvest.infrastructure.crop.CropContent;
import com.vailor.harvest.infrastructure.crop.FieldCropBlock;
import com.vailor.pack.gametest.RealWorld.Walker;
import com.vailor.refrain.domain.Color;
import com.vailor.stonewake.domain.Order;
import com.vailor.stonewake.infrastructure.Golem;
import com.vailor.stonewake.infrastructure.StonewakeContent;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What many golems and allays cost: 20 hay golems on fields that never end, 10 each of the other three, 60 allays of six colors,
 * hurt animals, strays. First the land without them, then the same with them.
 * {@code -Ptests='golem_load_game_test*'}.
 */
public final class GolemLoadGameTest {
	static {
		RealWorld.beginsAnew();
	}

	private static final Logger LOG = LoggerFactory.getLogger("Load");
	private static final int SETTLING = 600;
	private static final int MEASURED = 3000;
	private static final int HALF = 32;

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = 2 * (SETTLING + MEASURED) + 200)
	public void manyGolemsAndAllays(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("golem_load_game_test")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		BlockPos place = RealWorld.stretches(level, biome -> biome.is(Biomes.PLAINS), 96, 1).getFirst();
		Walker owner = Walker.join(level, place, "golemer");
		BlockPos floor = owner.blockPosition().below();
		for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-HALF, -1, -HALF), floor.offset(HALF, 12, HALF))) {
			level.setBlock(pos, (pos.getY() > floor.getY() ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 2);
		}
		List<BlockPos> plants = new ArrayList<>();
		for (int x = -HALF + 2; x < HALF - 2; x++) {
			for (int z = -HALF + 2; z < 0; z++) {
				if (x % 4 != 0) {
					BlockPos soil = floor.offset(x, 0, z);
					level.setBlock(soil, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), 2);
					plants.add(soil.above());
				}
			}
		}
		List<Mob> all = new ArrayList<>();
		helper.onEachTick(() -> {
			// One of them ripens each tick, as in fields of thousands.
			BlockPos next = plants.get((int) (helper.getTick() * 7919 % plants.size()));
			level.setBlock(next, CropContent.CABBAGE_CROP.defaultBlockState().setValue(FieldCropBlock.AGE, CropKind.RIPE_AGE), 2);
			// The healers never run out of work.
			if (helper.getTick() % 100 == 0) {
				all.stream().filter(one -> one.getType() == EntityTypes.SHEEP).forEach(one -> one.setHealth(3));
			}
		});
		helper.runAfterDelay(SETTLING, Meter::start);
		helper.runAfterDelay(SETTLING + MEASURED, () -> {
			LOG.info("LOAD GOLEMS: the land without them");
			Meter.stop();
			for (int i = 0; i < 20; i++) {
				level.setBlockAndUpdate(floor.offset(-28 + 3 * i, 1, 2), Blocks.BARREL.defaultBlockState());
				add(level, all, StonewakeContent.HAY_GOLEM, owner, floor.offset(-28 + 3 * i, 1, i % 2 == 0 ? 1 : -16));
			}
			for (int i = 0; i < 10; i++) {
				add(level, all, StonewakeContent.CLAY_GOLEM, owner, floor.offset(-27 + 6 * i, 1, 8));
				add(level, all, StonewakeContent.MOSSY_GOLEM, owner, floor.offset(-27 + 6 * i, 1, 14));
				add(level, all, StonewakeContent.AMETHYST_GOLEM, owner, floor.offset(-27 + 6 * i, 1, 20));
				for (int n = 0; n < 6; n++) {
					Color color = AllaysTogetherGameTest.colors().get(n);
					all.add(AllaysTogetherGameTest.allay(level, Vec3.atCenterOf(floor.offset(-28 + 6 * i + n / 2, 3, 22 + n % 2)), color));
				}
				add(level, all, EntityTypes.SHEEP, owner, floor.offset(-25 + 6 * i, 1, 14));
				add(level, all, EntityTypes.COW, owner, floor.offset(-25 + 6 * i, 1, 26));
				if (i % 3 == 0) {
					level.setBlockAndUpdate(floor.offset(-26 + 6 * i, 1, 8), Blocks.CHEST.defaultBlockState());
					((net.minecraft.world.Container) level.getBlockEntity(floor.offset(-26 + 6 * i, 1, 8))).setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LEAD, 8));
				}
			}
		});
		helper.runAfterDelay(2 * SETTLING + MEASURED, Meter::start);
		helper.runAfterDelay(2 * (SETTLING + MEASURED), () -> {
			LOG.info("LOAD GOLEMS: with 50 golems and 60 allays, {}", Meter.creatures(level));
			Meter.stop();
			long golems = all.stream().filter(one -> one instanceof Golem && one.isAlive()).count(), allays = all.stream().filter(one -> one.getType() == EntityTypes.ALLAY && one.isAlive()).count();
			all.forEach(Entity::discard);
			owner.leave();
			helper.assertTrue(golems == 50 && allays == 60, golems + " golems and " + allays + " allays are left");
			helper.succeed();
		});
	}

	private static void add(ServerLevel level, List<Mob> all, EntityType<? extends Mob> type, Walker owner, BlockPos at) {
		Mob one = type.create(level, EntitySpawnReason.COMMAND);
		one.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
		one.setPersistenceRequired();
		level.addFreshEntity(one);
		if (one instanceof Golem golem) {
			golem.setOwner(owner);
			golem.setOrder(Order.HOME);
		}
		all.add(one);
	}
}
