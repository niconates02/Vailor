package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.encore.infrastructure.moobloom.GoldenMilk;
import com.vailor.encore.infrastructure.moobloom.Moobloom;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class GoldenMilkTest {
	private static Moobloom moobloom(GameTestHelper helper, boolean pollinated) {
		Scene.fill(helper, 0, 0, 0, 7, 0, 7, Blocks.GRASS_BLOCK);
		Moobloom moobloom = helper.spawn(EncoreContent.MOOBLOOM, new Vec3(3.5, 1, 3.5));
		moobloom.setPersistenceRequired();
		if (pollinated) {
			pollinate(helper, moobloom);
		}
		return moobloom;
	}

	/** As a saved one would come back: only a bee can do it otherwise. */
	private static void pollinate(GameTestHelper helper, Moobloom moobloom) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		moobloom.saveWithoutId(output);
		CompoundTag saved = output.buildResult();
		saved.putBoolean("pollinated", true);
		moobloom.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
		check(helper, moobloom.isPollinated(), "The saved pollen is not read");
	}

	private static int count(TestPlayer player, Item item) {
		return player.getInventory().countItem(item);
	}

	@GameTest(padding = 24, environment = Scene.DAY, maxTicks = 1500)
	public void aBeeLeavesItPollinated(GameTestHelper helper) {
		Moobloom moobloom = moobloom(helper, false);
		Bee bee = helper.spawn(EntityTypes.BEE, new Vec3(1.5, 3, 1.5));
		bee.setPersistenceRequired();
		helper.onEachTick(() -> check(helper, bee.hasNectar() || !moobloom.isPollinated(), "Pollinated before the visit is over"));
		helper.succeedWhen(() -> check(helper, bee.hasNectar() && moobloom.isPollinated(), "The visit leaves no pollen"));
	}

	@GameTest(maxTicks = 100)
	public void oneBucketIsGoldenAndTheNextIsNot(GameTestHelper helper) {
		Moobloom moobloom = moobloom(helper, true);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		Scene.hold(player, new ItemStack(Items.BUCKET, 3));
		Scene.use(player, moobloom);
		check(helper, count(player, GoldenMilk.BUCKET) == 1 && count(player, Items.BUCKET) == 2, "Not one bucket of golden milk for one bucket");
		check(helper, !moobloom.isPollinated(), "It is still pollinated");
		Scene.use(player, moobloom);
		check(helper, count(player, GoldenMilk.BUCKET) == 1 && count(player, Items.MILK_BUCKET) == 1 && count(player, Items.BUCKET) == 1, "The second bucket is not ordinary milk");
		helper.runAfterDelay(5, () -> {
			check(helper, Scene.has(player, "golden_milk"), "No advancement");
			player.leave();
			helper.succeed();
		});
	}

	@GameTest
	public void aBowlTakesThePollenAndTheYoungHaveNone(GameTestHelper helper) {
		Moobloom moobloom = moobloom(helper, true);
		TestPlayer player = TestPlayer.join(helper, 5, 1, 3.5);
		Scene.hold(player, new ItemStack(Items.BOWL));
		Scene.use(player, moobloom);
		ItemStack stew = player.getMainHandItem();
		check(helper, stew.is(Items.SUSPICIOUS_STEW) && stew.has(DataComponents.SUSPICIOUS_STEW_EFFECTS) && !moobloom.isPollinated(), "No flower stew, or a free one");
		Scene.hold(player, new ItemStack(Items.BOWL));
		Scene.use(player, moobloom);
		check(helper, player.getMainHandItem().is(Items.BOWL), "A second stew without a bee");
		pollinate(helper, moobloom);
		moobloom.setBaby(true);
		Scene.hold(player, new ItemStack(Items.BUCKET));
		Scene.use(player, moobloom);
		check(helper, player.getMainHandItem().is(Items.BUCKET), "Milk from a calf");
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void itIsDrunkLikeMilk(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper, 3.5, 1, 3.5);
		player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
		ItemStack milk = new ItemStack(GoldenMilk.BUCKET);
		check(helper, !milk.is(ConventionalItemTags.MILK_BUCKETS), "Recipes for milk would swallow it");
		check(helper, milk.getUseDuration(player) == new ItemStack(Items.MILK_BUCKET).getUseDuration(player), "It cannot be drunk like milk");
		Scene.hold(player, milk);
		Scene.hold(player, milk.finishUsingItem(helper.getLevel(), player));
		check(helper, player.getMainHandItem().is(Items.BUCKET), "The bucket is gone");
		check(helper, player.getActiveEffects().isEmpty(), "It heals nothing");
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void thePollenIsSaved(GameTestHelper helper) {
		check(helper, Scene.saveAndLoad(helper, moobloom(helper, true)).isPollinated(), "Forgotten");
		check(helper, !Scene.saveAndLoad(helper, moobloom(helper, false)).isPollinated(), "Made up");
		helper.succeed();
	}
}
