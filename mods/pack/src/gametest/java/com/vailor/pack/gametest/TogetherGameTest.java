package com.vailor.pack.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.harvest.application.TendSoil;
import com.vailor.harvest.domain.crop.CropKind;
import com.vailor.harvest.infrastructure.SoilStorage;
import com.vailor.harvest.infrastructure.crop.CropContent;
import com.vailor.harvest.infrastructure.crop.FieldCropBlock;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.nook.NookBlock;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.wilds.infrastructure.forest.ForestAnimals;
import com.vailor.wilds.infrastructure.kit.Ground;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What one mod gives, used in the others: a crop, an animal's meat, a machine and a dish, and the rules that hold for all of them. */
public final class TogetherGameTest {
	private static final String YARD = "vailor_pack_test:yard";
	private static final String NIGHT = "vailor_pack_test:night";
	private static final String DAY = "vailor_pack_test:day";
	/** So far that no elf's base reaches into another test. */
	private static final int APART = 80;
	private static final BlockPos NOOK = new BlockPos(12, 1, 3);
	private static final BlockPos CHEST = new BlockPos(6, 1, 10);
	private static final BlockPos STORE = new BlockPos(18, 1, 10);
	private static final BlockPos MACHINE = new BlockPos(12, 1, 14);
	private static final BlockPos FIELD = new BlockPos(9, 0, 14);
	private static final BlockPos FIELD_END = new BlockPos(11, 0, 15);
	private static final int FIELD_SIZE = 6;

	/** Ground that somebody has claimed, as a mod that protects land would have it. */
	private static final Set<BlockPos> CLAIMED = new HashSet<>();

	static {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !CLAIMED.contains(pos));
	}

	/** Harvest's soil tires by what is taken from it, whoever takes it. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2600)
	public void anElfsFieldTiresLikeAPlayers(GameTestHelper helper) {
		Home home = new Home(helper);
		sowCabbage(helper);
		int before = points(helper, FIELD);
		home.elf.told(FIELD, FIELD_END, STORE);
		helper.succeedWhen(() -> {
			helper.assertTrue(home.store.countItem(CropContent.CABBAGE_CROP.produce().asItem()) >= FIELD_SIZE, "too few cabbages, " + home.elf.about());
			for (BlockPos pos : BlockPos.betweenClosed(FIELD, FIELD_END)) {
				helper.assertValueEqual(points(helper, pos), before - CropKind.CABBAGE.soilCost(), "fertility at " + pos.toShortString());
				helper.assertBlockPresent(CropContent.CABBAGE_CROP, pos.above());
			}
			home.leave();
		});
	}

	/** Wilds' wood in Machina's saw, by Household's hands. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2600)
	public void anElfSawsWillow(GameTestHelper helper) {
		Home home = new Home(helper, new ItemStack(item("vailor_wilds:willow_log"), 3));
		helper.setBlock(MACHINE, MachinaContent.CINDERWHEEL);
		helper.setBlock(MACHINE.east(), MachinaContent.SAWMILL);
		helper.getBlockEntity(MACHINE, BaseContainerBlockEntity.class).setItem(0, new ItemStack(Items.COAL, 8));
		home.elf.told(CHEST, MACHINE.east(), STORE);
		helper.succeedWhen(() -> {
			helper.assertValueEqual(home.store.countItem(item("vailor_wilds:willow_planks")), 18, "willow planks, " + home.elf.about());
			home.leave();
		});
	}

	/** A catfish of Wilds and a crab of Encore out of one smoker, and both into Harvest's skewers. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2600)
	public void anElfCooksCatfishAndCrab(GameTestHelper helper) {
		Home home = new Home(helper, new ItemStack(item("vailor_wilds:catfish")), new ItemStack(item("vailor_encore:crab_meat")), new ItemStack(Items.COAL, 2));
		helper.setBlock(MACHINE, Blocks.SMOKER);
		home.elf.told(CHEST, MACHINE, STORE);
		var skewers = CraftingInput.of(2, 2, List.of(new ItemStack(item("vailor_wilds:catfish")), new ItemStack(item("vailor_encore:crab_meat")),
				new ItemStack(Items.BEETROOT), new ItemStack(Items.STICK)));
		var level = helper.getLevel();
		var recipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, skewers, level);
		helper.assertTrue(recipe.isPresent() && recipe.get().value().assemble(skewers).is(item("vailor_harvest:raw_fish_skewers")), "no skewers from catfish and crab");
		helper.succeedWhen(() -> {
			helper.assertValueEqual(home.store.countItem(item("vailor_wilds:cooked_catfish")), 1, "cooked catfish, " + home.elf.about());
			helper.assertValueEqual(home.store.countItem(item("vailor_encore:cooked_crab_meat")), 1, "cooked crab, " + home.elf.about());
			home.leave();
		});
	}

	/** Supper is one of Harvest's dishes, or Encore's crab. What elves are courted with stays on the shelf. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true)
	public void elvesEatTheOthersDishesButNotTheGoldenCheese(GameTestHelper helper) {
		Home home = new Home(helper);
		home.nook.put(new ItemStack(item("vailor_harvest:golden_cheese")));
		helper.assertFalse(home.nook.hasMeal(), "golden cheese for supper");
		for (String dish : List.of("vailor_harvest:wickroot_pottage", "vailor_encore:cooked_crab_meat", "vailor_wilds:cooked_catfish", "vailor_wilds:prickly_pear_fruit")) {
			helper.assertValueEqual(home.nook.put(new ItemStack(item(dish))), 1, dish + " on the shelf");
			helper.assertTrue(home.nook.takeMeal().is(item(dish)), dish + " was not taken");
		}
		home.leave();
		helper.succeed();
	}

	/** One claim holds for an elf and for an animal. The field beside it shows that the elf was at work. */
	@GameTest(structure = YARD, environment = NIGHT, padding = APART, skyAccess = true, maxTicks = 2600)
	public void nobodyTakesFromClaimedGround(GameTestHelper helper) {
		Home home = new Home(helper);
		sowCabbage(helper);
		BlockPos claimed = helper.absolutePos(FIELD.above());
		CLAIMED.add(claimed);
		var raccoon = ForestAnimals.RACCOON.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		raccoon.setPos(Vec3.atCenterOf(claimed));
		helper.assertFalse(Ground.mayChange(raccoon, claimed), "a raccoon may change claimed ground");
		helper.assertTrue(Ground.mayChange(raccoon, claimed.east()), "a raccoon may change nothing at all");
		home.elf.told(FIELD, FIELD_END, STORE);
		helper.onEachTick(() -> helper.assertBlockProperty(FIELD.above(), FieldCropBlock.AGE, CropKind.RIPE_AGE));
		helper.succeedWhen(() -> {
			helper.assertTrue(home.store.countItem(CropContent.CABBAGE_CROP.produce().asItem()) >= FIELD_SIZE - 1, "the rest is not in, " + home.elf.about());
			CLAIMED.remove(claimed);
			home.leave();
		});
	}

	/** One jump, and a dog of Wilds, a ferret, a glare and an ostrich of Encore are all there. */
	@GameTest(structure = YARD, environment = DAY, padding = APART, skyAccess = true, maxTicks = 400)
	public void petsOfAllModsComeAlong(GameTestHelper helper) {
		floor(helper);
		ServerPlayer owner = player(helper, new Vec3(12.5, 1, 12.5));
		List<TamableAnimal> pets = List.of(pet(helper, PetAnimals.SHEEPDOG, owner, 10), pet(helper, PetAnimals.FERRET, owner, 11),
				pet(helper, EncoreContent.GLARE, owner, 13), pet(helper, AnimalContent.OSTRICH, owner, 14));
		List<UUID> ids = pets.stream().map(TamableAnimal::getUUID).toList();
		BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(-3000, 40, 0);
		helper.runAfterDelay(40, () -> {
			for (BlockPos pos : BlockPos.betweenClosed(far.offset(-6, 0, -6), far.offset(6, 0, 6))) {
				helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
			}
			owner.teleportTo(far.getX() + 0.5, far.getY() + 1, far.getZ() + 0.5);
		});
		helper.runAfterDelay(120, () -> helper.succeedWhen(() -> {
			for (UUID id : ids) {
				helper.assertTrue(helper.getLevel().getEntity(id) instanceof TamableAnimal pet && pet.isAlive() && pet.distanceTo(owner) < 16,
						pets.get(ids.indexOf(id)) + " stayed behind");
			}
			ids.forEach(id -> helper.getLevel().getEntity(id).discard());
			helper.getLevel().getServer().getPlayerList().remove(owner);
		}));
	}

	// ---- The yard

	private static <T extends TamableAnimal> T pet(GameTestHelper helper, EntityType<T> type, ServerPlayer owner, double x) {
		T pet = helper.spawn(type, new Vec3(x + 0.5, 1, 10.5));
		pet.tame(owner);
		return pet;
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow(() -> new IllegalArgumentException(id));
	}

	private static int points(GameTestHelper helper, BlockPos soil) {
		return TendSoil.inspect(SoilStorage.plot(helper.getLevel(), helper.absolutePos(soil))).points();
	}

	private static void sowCabbage(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(FIELD, FIELD_END)) {
			helper.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
			helper.setBlock(pos.above(), CropContent.CABBAGE_CROP.defaultBlockState().setValue(FieldCropBlock.AGE, CropKind.RIPE_AGE));
		}
	}

	private static void floor(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 23, 0, 23)) {
			helper.setBlock(pos, Blocks.STONE);
		}
	}

	private static ServerPlayer player(GameTestHelper helper, Vec3 at) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "t" + UUID.randomUUID().toString().substring(0, 8)), false);
		var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = helper.absoluteVec(at);
		player.teleportTo(spot.x, spot.y, spot.z);
		return player;
	}

	/** An elf in shackles with its nook, a chest with goods and an empty store. */
	private static final class Home {
		private final GameTestHelper helper;
		private final ServerPlayer owner;
		private final NookBlockEntity nook;
		private final Container store;
		private final Worker elf;

		private Home(GameTestHelper helper, ItemStack... goods) {
			this.helper = helper;
			floor(helper);
			helper.setBlock(NOOK, HouseholdContent.NOOK.defaultBlockState().setValue(NookBlock.FACING, Direction.SOUTH));
			helper.setBlock(CHEST, Blocks.BARREL);
			helper.setBlock(STORE, Blocks.BARREL);
			store = helper.getBlockEntity(STORE, BarrelBlockEntity.class);
			Container chest = helper.getBlockEntity(CHEST, BarrelBlockEntity.class);
			for (int i = 0; i < goods.length; i++) {
				chest.setItem(i, goods[i]);
			}
			owner = player(helper, new Vec3(12.5, 1, 6.5));
			nook = helper.getBlockEntity(NOOK, NookBlockEntity.class);
			nook.belongTo(owner);
			Elf one = HouseholdContent.ELF.create(helper.getLevel(), EntitySpawnReason.COMMAND);
			one.snapTo(nook.inside().x, nook.inside().y, nook.inside().z, 0, 0);
			helper.getLevel().addFreshEntity(one);
			one.putShacklesOn(owner, new ItemStack(HouseholdContent.SHACKLES));
			helper.assertTrue(nook.takeIn(one), "it was not let in");
			one.spirits(new Spirits(1, 1, 1));
			elf = new Worker(helper, owner, one);
		}

		private void leave() {
			helper.getLevel().getServer().getPlayerList().remove(owner);
		}
	}

	private record Worker(GameTestHelper helper, ServerPlayer owner, Elf elf) {
		/** Writes a slip by clicking these places in turn, and hands it over. */
		private void told(BlockPos... places) {
			owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
			for (BlockPos place : places) {
				BlockPos pos = helper.absolutePos(place);
				var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false);
				owner.gameMode.useItemOn(owner, helper.getLevel(), owner.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
			}
			helper.assertTrue(SlipItem.read(owner.getMainHandItem()).isComplete(), "the slip is not finished: " + SlipItem.read(owner.getMainHandItem()));
			elf.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(owner.getMainHandItem().isEmpty(), "the elf did not take the slip");
		}

		private String about() {
			return "the elf is " + elf.doing() + ", " + elf.snag() + ", holds " + elf.bag().loads();
		}
	}
}
