package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.fill;

import com.vailor.encore.infrastructure.animal.Brood;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Room for animals to run, swim and fly: 32 wide, 8 high and 24 deep, with walls. */
final class Field {
	static final String FIELD = "vailor_encore_test:field";
	static final String NIGHT = "vailor_encore_test:night";
	/** So far from the next that no animal sees into it. */
	static final int APART = 64;

	private Field() {
	}

	/** Grass to stand on at height 4, with a pool three deep over x 14 to 29. */
	static void riverbank(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 3, 23, Blocks.GRASS_BLOCK);
		fill(helper, 14, 1, 3, 29, 3, 20, Blocks.WATER);
	}

	/** Water six deep from wall to wall. */
	static void sea(GameTestHelper helper) {
		fill(helper, 0, 0, 0, 31, 0, 23, Blocks.SAND);
		fill(helper, 0, 1, 0, 31, 6, 23, Blocks.WATER);
	}

	static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, double x, double y, double z) {
		T animal = helper.spawn(type, new Vec3(x, y, z));
		animal.setPersistenceRequired();
		if (animal instanceof Brood.Parent parent) {
			parent.brood().carry(false);
		}
		return animal;
	}
}
