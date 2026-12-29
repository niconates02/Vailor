package com.vailor.encore.gametest;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.encore.EncoreMod;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What tests of these creatures keep needing. */
final class Scene {
	/** With clear weather, as the test world starts with any, and rain keeps bees from flowers. */
	static final String DAY = "vailor_encore_test:day";
	private static final List<AABB> PROTECTED = new CopyOnWriteArrayList<>();

	static {
		CoreMod.sanctuaries().add(place -> PROTECTED.stream().anyMatch(area -> area.contains(Positions.point(place))));
	}

	private Scene() {
	}

	static void protect(GameTestHelper helper) {
		PROTECTED.add(new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(12));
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

	/** Uses what is in the player's hand on the top of a block. */
	static void place(GameTestHelper helper, ServerPlayer player, BlockPos on) {
		BlockPos at = helper.absolutePos(on);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
	}

	static void use(ServerPlayer player, Mob on) {
		player.interactOn(on, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	static void hold(ServerPlayer player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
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

	static boolean spawnsIn(GameTestHelper helper, EntityType<?> type, MobCategory category, ResourceKey<Biome> key) {
		Biome biome = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
		MobSpawnSettings settings = biome.getAttributes().applyModifier(EnvironmentAttributes.NATURAL_MOB_SPAWNS, MobSpawnSettings.EMPTY);
		return settings.getMobsToSpawn(category).unwrap().stream().anyMatch(entry -> entry.value().type() == type);
	}

	static boolean has(ServerPlayer player, String advancement) {
		var holder = player.level().getServer().getAdvancements().get(EncoreMod.id(advancement));
		return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
	}
}
