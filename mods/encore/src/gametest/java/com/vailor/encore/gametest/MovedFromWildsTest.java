package com.vailor.encore.gametest;

import static com.vailor.encore.gametest.Scene.check;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.vailor.encore.EncoreMod;
import com.vailor.encore.domain.crab.BigClaw;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.animal.EggBlock;
import com.vailor.encore.infrastructure.crab.Crab;
import com.vailor.encore.infrastructure.ostrich.Ostrich;
import com.vailor.encore.infrastructure.penguin.Penguin;
import com.vailor.encore.infrastructure.vulture.Vulture;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityProcessor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Worlds saved while these animals still belonged to Wilds. The data below is written the way such a world holds it. */
public final class MovedFromWildsTest {
	static CompoundTag data(String text) {
		try {
			return TagParser.parseCompoundFully(text);
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException(text, e);
		}
	}

	static <T> T read(GameTestHelper helper, Codec<T> codec, String text) {
		Tag tag = data(text);
		return codec.parse(helper.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), tag).getOrThrow();
	}

	@SuppressWarnings("unchecked")
	static <T extends Entity> T load(GameTestHelper helper, EntityType<T> as, String text) {
		Entity entity = EntityType.loadEntityRecursive(data(text), helper.getLevel(), new EntitySpawnRequest(EntitySpawnReason.LOAD, false), EntityProcessor.NOP);
		check(helper, entity != null && entity.getType() == as, "became " + entity);
		return (T) entity;
	}

	static void isStill(GameTestHelper helper, Item item, String old) {
		ItemStack stack = read(helper, ItemStack.CODEC, "{id:\"vailor_wilds:" + old + "\",count:3}");
		check(helper, stack.is(item) && stack.getCount() == 3, old + " became " + stack);
	}

	static Item item(String name) {
		return BuiltInRegistries.ITEM.getValue(EncoreMod.id(name));
	}

	@GameTest
	public void penguins(GameTestHelper helper) {
		Penguin chick = load(helper, AnimalContent.PENGUIN, "{id:\"vailor_wilds:penguin\",CustomName:\"Pip\",Age:-5000,Health:5f,PersistenceRequired:1b}");
		check(helper, chick.getCustomName().getString().equals("Pip"), "forgot its name");
		check(helper, chick.isBaby() && chick.getAge() == -5000, "is now " + chick.getAge() + " old");
		check(helper, chick.getHealth() == 5 && chick.isPersistenceRequired(), "lost something");
		BlockPos nest = helper.absolutePos(new BlockPos(1, 1, 1));
		BlockState eggs = read(helper, BlockState.CODEC, "{id:\"vailor_wilds:penguin_nest\",properties:{eggs:\"3\",cracks:\"1\"}}");
		check(helper, eggs.is(AnimalContent.PENGUIN_NEST) && eggs.getValue(EggBlock.EGGS) == 3 && eggs.getValue(EggBlock.CRACKS) == 1, "nest became " + eggs);
		helper.getLevel().setBlockAndUpdate(nest.below(), Blocks.GRAVEL.defaultBlockState());
		helper.getLevel().setBlockAndUpdate(nest, eggs);
		Penguin mother = load(helper, AnimalContent.PENGUIN, "{id:\"vailor_wilds:penguin\",CarriesEggs:1b,Nest:[I;" + nest.getX() + "," + nest.getY() + "," + nest.getZ() + "]}");
		check(helper, mother.brood().isCarried() && nest.equals(mother.brood().nest()), "forgot her eggs");
		isStill(helper, item("penguin_nest"), "penguin_nest");
		isStill(helper, item("penguin_spawn_egg"), "penguin_spawn_egg");
		helper.succeed();
	}

	@GameTest
	public void ostriches(GameTestHelper helper) {
		TestPlayer owner = TestPlayer.join(helper, 1.5, 1, 1.5);
		int[] id = UUIDUtil.uuidToIntArray(owner.getUUID());
		String owned = "Owner:[I;" + id[0] + "," + id[1] + "," + id[2] + "," + id[3] + "]";
		Ostrich mount = load(helper, AnimalContent.OSTRICH, "{id:\"vailor_wilds:ostrich\"," + owned
				+ ",CustomName:\"Dash\",Age:120,WaitsAt:[I;1,2,3],equipment:{saddle:{id:\"minecraft:saddle\",count:1}}}");
		check(helper, mount.isTame() && mount.isOwnedBy(owner), "forgot its owner");
		check(helper, mount.getCustomName().getString().equals("Dash") && mount.getAge() == 120, "forgot its name or age");
		check(helper, mount.isSaddled() && mount.isWaiting(), "lost its saddle");
		Ostrich half = load(helper, AnimalContent.OSTRICH, "{id:\"vailor_wilds:ostrich\",Trust:{\"" + owner.getUUID() + "\":{meals:3,day:0L,today:1}}}");
		check(helper, Math.abs(half.trustIn(owner) - 0.6) < 1e-9, "forgot who fed it: " + half.trustIn(owner));
		BlockState eggs = read(helper, BlockState.CODEC, "{id:\"vailor_wilds:ostrich_egg\",properties:{eggs:\"2\",cracks:\"2\"}}");
		check(helper, eggs.is(AnimalContent.OSTRICH_EGG) && eggs.getValue(EggBlock.EGGS) == 2 && eggs.getValue(EggBlock.CRACKS) == 2, "eggs became " + eggs);
		isStill(helper, item("ostrich_egg"), "ostrich_egg");
		isStill(helper, item("ostrich_spawn_egg"), "ostrich_spawn_egg");
		owner.leave();
		helper.succeed();
	}

	@GameTest
	public void vultures(GameTestHelper helper) {
		Vulture vulture = load(helper, AnimalContent.VULTURE, "{id:\"vailor_wilds:vulture\",CustomName:\"Morrow\",Health:7f,Variant:0}");
		check(helper, vulture.getCustomName().getString().equals("Morrow") && vulture.getHealth() == 7, "forgot its name or wounds");
		isStill(helper, item("vulture_spawn_egg"), "vulture_spawn_egg");
		helper.succeed();
	}

	/** Red and sandy ones turn blue like the rest. */
	@GameTest
	public void crabs(GameTestHelper helper) {
		Crab whole = load(helper, AnimalContent.CRAB, "{id:\"vailor_wilds:crab\",Variant:2,CustomName:\"Nip\",Age:-900,ClawWholeAt:0L}");
		check(helper, whole.getCustomName().getString().equals("Nip") && whole.getAge() == -900 && whole.hasBigClaw(), "lost its name, age or claw");
		Crab clawless = load(helper, AnimalContent.CRAB, "{id:\"vailor_wilds:crab\",ClawWholeAt:" + (helper.getLevel().getGameTime() + BigClaw.GROWS_FOR) + "L}");
		check(helper, clawless.clawSize() == BigClaw.Size.NONE, "got its claw back");
		for (String name : new String[] {"crab_meat", "cooked_crab_meat", "crab_claw", "crab_spawn_egg"}) {
			isStill(helper, item(name), name);
		}
		helper.succeed();
	}
}
