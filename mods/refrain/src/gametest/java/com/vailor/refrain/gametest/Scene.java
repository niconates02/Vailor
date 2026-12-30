package com.vailor.refrain.gametest;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the tests keep needing. */
final class Scene {
	private Scene() {
	}

	static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) {
			throw helper.assertionException(Component.literal(message));
		}
	}

	/** The game's own comparison breaks off the whole run where there is no color at all. */
	static void color(GameTestHelper helper, Entity allay, @Nullable Color expected, String what) {
		check(helper, Colors.of(allay) == expected, what + ": " + Colors.of(allay) + " instead of " + expected);
	}

	/** One of the flat lands beside the test world, each of one biome. */
	static ServerLevel land(GameTestHelper helper, String name) {
		return helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("vailor_refrain_test", name)));
	}

	static Allay allay(ServerLevel level, Vec3 at, @Nullable Color color) {
		Allay allay = EntityTypes.ALLAY.create(level, EntitySpawnReason.COMMAND);
		allay.snapTo(at);
		Colors.paint(allay, color);
		level.addFreshEntity(allay);
		return allay;
	}

	static List<Allay> allays(ServerLevel level, Vec3 around, double far) {
		return level.getEntitiesOfClass(Allay.class, AABB.ofSize(around, 2 * far, 2 * far, 2 * far), Allay::isAlive);
	}

	static CompoundTag save(Allay allay) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, allay.registryAccess());
		allay.saveWithoutId(output);
		return output.buildResult();
	}

	static Allay load(ServerLevel level, CompoundTag tag) {
		Allay allay = EntityTypes.ALLAY.create(level, EntitySpawnReason.LOAD);
		allay.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
		return allay;
	}

	static void use(ServerPlayer player, Allay on, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		player.interactOn(on, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	static boolean has(ServerPlayer player, String advancement) {
		var holder = player.level().getServer().getAdvancements().get(RefrainMod.id(advancement));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}

}
