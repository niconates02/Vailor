package com.vailor.pack.gametest;

import com.vailor.encore.infrastructure.AnimalContent;
import com.vailor.encore.infrastructure.EncoreContent;
import com.vailor.harvest.domain.crop.CropKind;
import com.vailor.harvest.infrastructure.crop.CropContent;
import com.vailor.harvest.infrastructure.crop.FieldCropBlock;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.nook.NookBlock;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.machina.infrastructure.AxleBlock;
import com.vailor.machina.infrastructure.CornerBlock;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MillHubBlock;
import com.vailor.machina.infrastructure.SailBlock;
import com.vailor.pack.gametest.RealWorld.Walker;
import com.vailor.wilds.infrastructure.pets.PetAnimals;
import com.vailor.wilds.infrastructure.pets.home.HomePets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Half an hour of a small server: five players far apart in a real world, one of them at home with a farm, a windmill, six elves and
 * a zoo. Prints what a tick costs and whose work it is, who lives there and how much memory is held. Then everybody leaves, the land
 * is saved and unloaded, and the home has to be the same when its owner comes back. {@code -Ptests='load_game_test*'}.
 */
public final class LoadGameTest {
	static {
		RealWorld.beginsAnew();
	}

	private static final Logger LOG = LoggerFactory.getLogger("Load");
	private static final int HALF_AN_HOUR = 36_000;
	private static final int TEN_MINUTES = 12_000;
	private static final int SETTLING = 600;
	private static final int A_MINUTE = 1200;
	private static final int AWAY = 1200;
	private static final int YARD = 40;

	/** The home alone, for a minute: whoever moves in is still there. What the long test measures would mean nothing otherwise. */
	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = 1400 + 2 * AWAY + 600)
	public void everybodyWhoMovesInStays(GameTestHelper helper) {
		ServerLevel level = RealWorld.of(helper);
		BlockPos place = RealWorld.stretches(level, biome -> biome.is(Biomes.PLAINS), 96, 2).get(1);
		Walker owner = Walker.join(level, place, "settler");
		Home home = new Home(helper, level, owner, place);
		for (int second : new int[] {0, 1, 5, 20, 60}) {
			helper.runAfterDelay(1 + second * 20L, () -> LOG.info("LOAD second {}: {}", second, home.fates()));
		}
		helper.runAfterDelay(1300, () -> {
			LOG.info("LOAD before leaving: {}", home.fates());
			helper.assertTrue(home.elves() == 6 && home.pets() == 30, "only " + home.elves() + " elves and " + home.pets() + " pets are left: " + home.fates());
			home.remember();
			owner.go(level, place.offset(20_000, 0, 20_000));
			level.getServer().saveEverything(true, true, true);
		});
		helper.runAfterDelay(1300 + AWAY, () -> {
			helper.assertTrue(home.entities().isEmpty(), "somebody is still at home");
			owner.go(level, home.floor);
		});
		helper.runAfterDelay(1400 + AWAY, () -> helper.succeedWhen(() -> {
			home.compare();
			owner.leave();
		}));
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = SETTLING + HALF_AN_HOUR + 3 * AWAY + 600)
	public void halfAnHourOfASmallServer(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("load_game_test")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		List<BlockPos> places = new ArrayList<>(RealWorld.stretches(level, biome -> biome.is(Biomes.PLAINS), 96, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(BiomeTags.IS_FOREST), 96, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(BiomeTags.IS_SAVANNA), 96, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(Biomes.SWAMP), 64, 1));
		places.addAll(RealWorld.stretches(level, biome -> biome.is(Biomes.PALE_GARDEN), 32, 1));
		helper.assertValueEqual(places.size(), 5, "places to live");
		live(helper, level, places, 64, HALF_AN_HOUR);
	}

	/** As the server is set up: a simulation distance of 6. The owner is at home, and somebody else goes 200 blocks away and comes back, over and over. */
	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = SETTLING + TEN_MINUTES + 3 * AWAY + 600)
	public void aBaseAsTheServerIsSetUp(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("load_game_test")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		level.getServer().getPlayerList().setSimulationDistance(6);
		BlockPos place = RealWorld.stretches(level, biome -> biome.is(Biomes.PLAINS), 96, 1).getFirst();
		live(helper, level, List.of(place, place), 200, TEN_MINUTES);
	}

	private static void live(GameTestHelper helper, ServerLevel level, List<BlockPos> places, int half, int time) {
		List<Walker> players = new ArrayList<>();
		for (int i = 0; i < places.size(); i++) {
			players.add(Walker.join(level, places.get(i), "player" + i));
		}
		Home home = new Home(helper, level, players.getFirst(), places.getFirst());
		home.wallIn();
		boolean[] walking = {true};
		helper.onEachTick(() -> {
			for (int i = 1; i < players.size() && walking[0]; i++) {
				players.get(i).walk(places.get(i), half, helper.getTick());
			}
		});
		helper.runAfterDelay(SETTLING, () -> {
			helper.assertTrue(home.elves() == 6 && home.pets() == 30, "only " + home.elves() + " elves and " + home.pets() + " pets are left: " + home.fates());
			LOG.info("LOAD memory at the start: {} MB", Meter.memory());
			home.fillStores();
			Meter.start();
		});
		for (int minute = 0; minute <= time / A_MINUTE; minute += 5) {
			int now = minute;
			helper.runAfterDelay(SETTLING + 1L + (long) minute * A_MINUTE, () -> LOG.info("LOAD minute {} (dark {}): {}", now, level.isDarkOutside(), Meter.creatures(level)));
		}
		helper.runAfterDelay(SETTLING + time, () -> {
			Meter.stop();
			LOG.info("LOAD memory at the end: {} MB", Meter.memory());
			LOG.info("LOAD the store at home holds {}, elves {}, pets {}: {}", home.count(home.store), home.elves(), home.pets(), home.fates());
			helper.assertTrue(home.elves() == 6 && home.pets() == 30, "at the end: " + home.fates());
			walking[0] = false;
			home.remember();
			for (int i = 0; i < players.size(); i++) {
				players.get(i).go(level, places.get(i).offset(20_000, 0, 20_000));
			}
			level.getServer().saveEverything(true, true, true);
		});
		helper.runAfterDelay(SETTLING + time + AWAY, () -> {
			helper.assertFalse(level.isPositionEntityTicking(home.floor), "the home is still loaded");
			helper.assertTrue(home.entities().isEmpty(), "somebody is still at home");
			players.getFirst().go(level, home.floor);
		});
		helper.runAfterDelay(SETTLING + time + AWAY + 100, () -> helper.succeedWhen(() -> {
			home.compare();
			players.forEach(Walker::leave);
		}));
	}

	/** A yard of stone on the plain, with everything that works by itself. */
	static final class Home {
		/** How each one that is no longer there went: killed by whom, or taken out of the world by which code. */
		private static final Map<UUID, String> ENDS = new ConcurrentHashMap<>();

		static {
			ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> ENDS.put(dead.getUUID(), "killed by " + source.type().msgId() + " of " + source.getEntity() + " at " + dead.blockPosition()));
			ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
				if (entity.getRemovalReason() != null && !(entity instanceof net.minecraft.world.entity.player.Player)) {
					ENDS.computeIfAbsent(entity.getUUID(), id -> entity.getRemovalReason() + (entity.getRemovalReason().shouldSave() ? " and saved" : " by " + Arrays.stream(new Throwable().getStackTrace())
							.filter(line -> !line.getClassName().contains("fabricmc")).skip(1).limit(12).map(StackTraceElement::toString).toList()));
				}
			});
		}

		private final GameTestHelper helper;
		private final ServerLevel level;
		private final Walker owner;
		final BlockPos floor;
		private final BlockPos store;
		private final List<BlockPos> chests = new ArrayList<>();
		private Set<UUID> living = Set.of();
		final List<Entity> movedIn = new ArrayList<>();
		private final Map<BlockPos, String> standing = new HashMap<>();

		Home(GameTestHelper helper, ServerLevel level, Walker owner, BlockPos middle) {
			this.helper = helper;
			this.level = level;
			this.owner = owner;
			floor = middle.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, middle.getX(), middle.getZ()));
			store = at(20, 1, 20);
			for (BlockPos pos : BlockPos.betweenClosed(at(0, -2, 0), at(YARD, 14, YARD))) {
				level.setBlock(pos, (pos.getY() > floor.getY() ? Blocks.AIR : Blocks.STONE).defaultBlockState(), 2);
			}
			owner.go(level, at(20, 1, 17));
			level.setBlockAndUpdate(store, Blocks.BARREL.defaultBlockState());
			field(4, CropContent.CABBAGE_CROP.defaultBlockState().setValue(FieldCropBlock.AGE, CropKind.RIPE_AGE));
			field(14, CropContent.CORN_CROP.defaultBlockState().setValue(FieldCropBlock.AGE, CropKind.RIPE_AGE));
			mill(at(34, 5, 6));
			for (int i = 0; i < 6; i++) {
				elf(i);
			}
			zoo();
		}

		/** A wall all round and light everywhere, as whoever keeps animals would build it. */
		void wallIn() {
			for (BlockPos pos : BlockPos.betweenClosed(at(-1, 1, -1), at(YARD + 1, 4, YARD + 1))) {
				boolean edge = pos.getX() == at(-1, 0, 0).getX() || pos.getX() == at(YARD + 1, 0, 0).getX() || pos.getZ() == at(0, 0, -1).getZ() || pos.getZ() == at(0, 0, YARD + 1).getZ();
				if (edge) {
					level.setBlock(pos, Blocks.STONE_BRICKS.defaultBlockState(), 2);
				}
			}
			for (int x = 1; x < YARD; x += 5) {
				for (int z = 1; z < YARD; z += 5) {
					if (level.getBlockState(at(x, 0, z)).is(Blocks.STONE)) {
						level.setBlock(at(x, 0, z), Blocks.GLOWSTONE.defaultBlockState(), 2);
					}
				}
			}
		}

		private BlockPos at(int x, int y, int z) {
			return floor.offset(x - YARD / 2, y, z - YARD / 2);
		}

		private void field(int x, BlockState crop) {
			for (BlockPos pos : BlockPos.betweenClosed(at(x, 0, 26), at(x + 8, 0, 34))) {
				boolean wet = pos.getX() == at(x + 4, 0, 30).getX() && pos.getZ() == at(0, 0, 30).getZ();
				level.setBlockAndUpdate(pos, wet ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
				if (!wet) {
					level.setBlockAndUpdate(pos.above(), crop);
				}
			}
		}

		/** Faces north, with a millstone under its shaft. */
		private void mill(BlockPos hub) {
			level.setBlockAndUpdate(hub, MachinaContent.MILL_HUB.defaultBlockState().setValue(MillHubBlock.FACING, Direction.NORTH));
			for (int i = 1; i <= 3; i++) {
				var upright = MachinaContent.SAIL.defaultBlockState().setValue(SailBlock.AXIS, Direction.Axis.Z).setValue(SailBlock.UPRIGHT, true);
				level.setBlockAndUpdate(hub.above(i), upright);
				level.setBlockAndUpdate(hub.below(i), upright);
				level.setBlockAndUpdate(hub.east(i), upright.setValue(SailBlock.UPRIGHT, false));
				level.setBlockAndUpdate(hub.west(i), upright.setValue(SailBlock.UPRIGHT, false));
			}
			level.setBlockAndUpdate(hub.south(), MachinaContent.SHAFT.defaultBlockState().setValue(AxleBlock.AXIS, Direction.Axis.Z));
			level.setBlockAndUpdate(hub.south(2), MachinaContent.CORNER_GEARBOX.defaultBlockState().setValue(CornerBlock.BEND, CornerBlock.Bend.DOWN_NORTH));
			level.setBlockAndUpdate(hub.south(2).below(), MachinaContent.MILLSTONE.defaultBlockState());
		}

		/** Two in the fields, one at the mill, one at the smoker, two who carry stone about. */
		private void elf(int i) {
			BlockPos nookAt = at(4 + 5 * i, 1, 2), chest = at(4 + 5 * i, 1, 8), other = at(4 + 5 * i, 1, 12);
			level.setBlockAndUpdate(nookAt, HouseholdContent.NOOK.defaultBlockState().setValue(NookBlock.FACING, Direction.SOUTH));
			level.setBlockAndUpdate(chest, Blocks.BARREL.defaultBlockState());
			chests.add(chest);
			NookBlockEntity nook = (NookBlockEntity) level.getBlockEntity(nookAt);
			nook.belongTo(owner);
			for (int n = 0; n < 8; n++) {
				nook.put(new ItemStack(Items.BREAD, 64));
			}
			Elf elf = HouseholdContent.ELF.create(level, EntitySpawnReason.COMMAND);
			elf.snapTo(nook.inside().x, nook.inside().y, nook.inside().z, 0, 0);
			level.addFreshEntity(elf);
			movedIn.add(elf);
			elf.putShacklesOn(owner, new ItemStack(HouseholdContent.SHACKLES));
			helper.assertTrue(nook.takeIn(elf), "it was not let in");
			elf.spirits(new Spirits(1, 1, 1));
			switch (i) {
				case 0 -> slip(elf, at(4, 0, 26), at(12, 0, 34), store);
				case 1 -> slip(elf, at(14, 0, 26), at(22, 0, 34), store);
				case 2 -> slip(elf, chest, at(34, 4, 8), store);
				case 3 -> {
					level.setBlockAndUpdate(other, Blocks.SMOKER.defaultBlockState());
					slip(elf, chest, other, store);
				}
				default -> {
					level.setBlockAndUpdate(other, Blocks.BARREL.defaultBlockState());
					slip(elf, chest, other);
					slip(elf, other, chest);
				}
			}
		}

		void fillStores() {
			for (int slot = 0; slot < 9; slot++) {
				container(chests.get(2)).setItem(slot, new ItemStack(Items.WHEAT, 64));
				container(chests.get(3)).setItem(slot, slot < 7 ? new ItemStack(Items.SALMON, 64) : new ItemStack(Items.COAL, 64));
				container(chests.get(4)).setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
				container(chests.get(5)).setItem(slot, new ItemStack(Items.DIRT, 64));
			}
		}

		private void slip(Elf elf, BlockPos... places) {
			owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
			for (BlockPos pos : places) {
				owner.gameMode.useItemOn(owner, level, owner.getMainHandItem(), InteractionHand.MAIN_HAND,
						new BlockHitResult(Vec3.atCenterOf(pos).relative(Direction.UP, 0.5), Direction.UP, pos, false));
			}
			helper.assertTrue(SlipItem.read(owner.getMainHandItem()).isComplete(), "the slip is not finished: " + SlipItem.read(owner.getMainHandItem()));
			elf.interact(owner, InteractionHand.MAIN_HAND, Vec3.ZERO);
			helper.assertTrue(owner.getMainHandItem().isEmpty(), "the elf did not take the slip");
		}

		private void zoo() {
			List<EntityType<? extends TamableAnimal>> kinds = List.of(PetAnimals.SHEEPDOG, PetAnimals.HOUND, PetAnimals.TERRIER, PetAnimals.MOUNTAIN_DOG, PetAnimals.FERRET,
					PetAnimals.HEDGEHOG, HomePets.RED_PANDA, HomePets.FENNEC, HomePets.TORTOISE, HomePets.CHAMELEON, HomePets.GECKO, HomePets.GUINEA_PIG, HomePets.HAMSTER,
					EncoreContent.GLARE, AnimalContent.OSTRICH);
			for (int i = 0; i < 2 * kinds.size(); i++) {
				TamableAnimal pet = kinds.get(i / 2).create(level, EntitySpawnReason.COMMAND);
				BlockPos pos = at(26 + i % 6 * 2, 1, 16 + i / 6 * 2);
				pet.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
				level.addFreshEntity(pet);
				movedIn.add(pet);
				pet.tame(owner);
			}
		}

		// ---- Looking at it

		private Container container(BlockPos pos) {
			return (Container) level.getBlockEntity(pos);
		}

		private Map<String, Integer> count(BlockPos pos) {
			Map<String, Integer> goods = new TreeMap<>();
			container(pos).forEach(stack -> {
				if (!stack.isEmpty()) {
					goods.merge(stack.getItem().toString(), stack.getCount(), Integer::sum);
				}
			});
			return goods;
		}

		List<Entity> entities() {
			List<Entity> here = new ArrayList<>();
			for (Entity entity : level.getAllEntities()) {
				boolean ours = entity instanceof Elf elf && elf.isOwnedBy(owner) || entity instanceof TamableAnimal pet && pet.isOwnedBy(owner);
				if (ours && entity.distanceToSqr(Vec3.atCenterOf(floor)) < 200 * 200) {
					here.add(entity);
				}
			}
			return here;
		}

		/** What became of everybody, for the log. */
		String fates() {
			Map<String, Integer> fates = new TreeMap<>();
			for (Entity entity : movedIn) {
				boolean found = level.getEntity(entity.getUUID()) == entity;
				String fate = entity.isRemoved() ? "removed: " + ENDS.getOrDefault(entity.getUUID(), "nobody knows how")
						: (found ? "here" : "not in the world") + (level.isPositionEntityTicking(entity.blockPosition()) ? "" : ", land asleep");
				fates.merge(EntityType.getKey(entity.getType()).getPath() + " " + fate, 1, Integer::sum);
			}
			return fates.toString();
		}

		long elves() {
			return entities().stream().filter(entity -> entity instanceof Elf).count();
		}

		long pets() {
			return entities().size() - elves();
		}

		/** Nobody comes along: a pet left behind has to be there, not with its owner. */
		private void remember() {
			entities().forEach(entity -> {
				if (entity instanceof TamableAnimal pet) {
					pet.setOrderedToSit(true);
				}
			});
			living = new HashSet<>(entities().stream().map(Entity::getUUID).toList());
			for (BlockPos pos : BlockPos.betweenClosed(at(0, 0, 0), at(YARD, 14, YARD))) {
				standing.put(pos.immutable(), what(pos));
			}
		}

		/** Crops grow and elves work on, so of what stands only the kind of block counts, and of chests that they are there. */
		private String what(BlockPos pos) {
			BlockEntity entity = level.getBlockEntity(pos);
			return level.getBlockState(pos).getBlock() + (entity == null ? "" : " " + entity.getType());
		}

		private void compare() {
			Set<UUID> now = new HashSet<>(entities().stream().map(Entity::getUUID).toList());
			Set<UUID> lost = new HashSet<>(living);
			lost.removeAll(now);
			long changed = standing.entrySet().stream().filter(place -> !what(place.getKey()).equals(place.getValue())).count();
			if (level.getGameTime() % 100 == 0 || lost.isEmpty()) {
				LOG.info("LOAD after coming back: {} of {} elves and pets, {} blocks changed, the store holds {}", living.size() - lost.size(), living.size(), changed, count(store));
			}
			helper.assertTrue(lost.isEmpty(), lost.size() + " elves or pets are gone");
			helper.assertTrue(changed < 5, changed + " blocks of the home changed");
		}
	}
}
