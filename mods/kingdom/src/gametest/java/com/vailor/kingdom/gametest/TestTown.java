package com.vailor.kingdom.gametest;

import net.minecraft.world.entity.LivingEntity;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import com.mojang.authlib.GameProfile;
import com.vailor.kingdom.domain.building.Building;
import com.vailor.kingdom.domain.mind.Activity;
import com.vailor.kingdom.domain.person.Needs;
import com.vailor.kingdom.domain.person.Personality;
import com.vailor.kingdom.domain.person.Subject;
import com.vailor.kingdom.infrastructure.KingdomContent;
import com.vailor.kingdom.infrastructure.KingdomTags;
import com.vailor.kingdom.infrastructure.Spots;
import com.vailor.kingdom.infrastructure.block.CharterBlock;
import com.vailor.kingdom.infrastructure.building.Charters;
import com.vailor.kingdom.infrastructure.data.KingdomData;
import com.vailor.kingdom.infrastructure.person.Settler;
import com.vailor.kingdom.infrastructure.realm.Founding;
import com.vailor.kingdom.infrastructure.realm.Realms;
import com.vailor.kingdom.infrastructure.realm.Town;
import com.vailor.kingdom.infrastructure.save.RealmStore;
import com.vailor.kingdom.infrastructure.work.Named;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A small town on a flat field, built the way a player would, with the hearth in the middle. Places are relative to the test. */
final class TestTown {
	/** Set on every test, so that no two realms are neighbours. */
	static final int APART = 128;
	static final String FIELD = "vailor_kingdom_test:town";
	static final String MORNING = "vailor_kingdom_test:morning";
	static final String DAY = "vailor_kingdom_test:day";
	static final String NIGHT = "vailor_kingdom_test:night";
	static final int SIZE = 48;
	private static final int LIGHT_SPREADS_WITHIN = 1000;
	private static final long LIGHT_NEEDS_NANOS = 50_000_000;
	static final BlockPos HEARTH = new BlockPos(24, 1, 24);

	private static final Map<UUID, List<Packet<?>>> SENT = new HashMap<>();

	final GameTestHelper helper;
	final ServerPlayer ruler;
	final Town town;
	private final Random random = new Random(5);

	private TestTown(GameTestHelper helper, ServerPlayer ruler, Town town) {
		this.helper = helper;
		this.ruler = ruler;
		this.town = town;
		helper.onEachTick(this::tick);
	}

	// ---- Time. The helper's own way loses track when a delayed step plans another.

	private final List<Runnable> always = new ArrayList<>();
	private final Map<Runnable, Long> planned = new LinkedHashMap<>();
	private boolean over;
	private @Nullable ServerPlayer visitor;

	private void tick() {
		if (over) {
			return;
		}
		List<Runnable> due = planned.entrySet().stream().filter(entry -> entry.getValue() <= helper.getTick()).map(Map.Entry::getKey).toList();
		due.forEach(planned::remove);
		for (Runnable step : due) {
			if (!over) {
				step.run();
			}
		}
		for (Runnable step : List.copyOf(always)) {
			if (!over) {
				step.run();
			}
		}
	}

	void after(int ticks, Runnable step) {
		planned.put(step, helper.getTick() + ticks);
	}

	void each(Runnable step) {
		always.add(step);
	}

	/** Tries again every tick until nothing is wrong once, and says what was wrong last if it takes too long. */
	void until(int ticks, Runnable check) {
		var trying = new Runnable() {
			private final long deadline = helper.getTick() + ticks;

			@Override
			public void run() {
				try {
					check.run();
					always.remove(this);
				} catch (GameTestAssertException e) {
					if (helper.getTick() >= deadline) {
						throw e;
					}
				}
			}
		};
		always.add(trying);
	}

	static TestTown found(GameTestHelper helper) {
		field(helper);
		ServerPlayer ruler = player(helper, new Vec3(26.5, 1, 26.5));
		helper.setBlock(HEARTH, KingdomContent.HEARTHSTONE);
		helper.assertTrue(Founding.found(helper.getLevel(), helper.absolutePos(HEARTH), ruler, "Testing"), "the realm could not be founded");
		return new TestTown(helper, ruler, Realms.ruledBy(helper.getLevel().getServer(), ruler.getUUID()).orElseThrow());
	}

	/** For a town founded by commands. */
	static TestTown found(GameTestHelper helper, Vec3 at, List<String> commands) {
		ServerPlayer ruler = player(helper, at);
		commands.forEach(command -> asOperator(helper, ruler, command));
		return new TestTown(helper, ruler, Realms.ruledBy(helper.getLevel().getServer(), ruler.getUUID()).orElseThrow());
	}

	private static void asOperator(GameTestHelper helper, ServerPlayer ruler, String command) {
		helper.getLevel().getServer().getCommands().performPrefixedCommand(ruler.createCommandSourceStack().withMaximumPermission(PermissionSet.ALL_PERMISSIONS), command);
	}

	void commandAsOperator(String command) {
		asOperator(helper, ruler, command);
	}

	static void field(GameTestHelper helper) {
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, SIZE - 1, 0, SIZE - 1)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK, Block.UPDATE_CLIENTS);
		}
	}

	/** The helper's own mock players are creative and are not really in the game. */
	static ServerPlayer player(GameTestHelper helper, Vec3 at) {
		var server = helper.getLevel().getServer();
		UUID id = UUID.randomUUID();
		var cookie = CommonListenerCookie.createInitial(new GameProfile(id, "t" + id.toString().substring(0, 8)), false);
		var player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
		var sent = new ArrayList<Packet<?>>();
		SENT.put(id, sent);
		var connection = new Connection(PacketFlow.SERVERBOUND) {
			@Override
			public void send(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush) {
				sent.add(packet);
			}
		};
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = helper.absoluteVec(at);
		player.teleportTo(spot.x, spot.y, spot.z);
		player.setOnGround(true);
		return player;
	}

	/** What the ruler's game has been told since the last time this was asked. */
	List<Packet<?>> sentToRuler() {
		List<Packet<?>> sent = SENT.get(ruler.getUUID());
		List<Packet<?>> copy = List.copyOf(sent);
		sent.clear();
		return copy;
	}

	void command(String command) {
		helper.getLevel().getServer().getCommands().performPrefixedCommand(ruler.createCommandSourceStack(), command);
	}

	static String at(BlockPos pos) {
		return pos.getX() + " " + pos.getY() + " " + pos.getZ();
	}

	ServerLevel level() {
		return helper.getLevel();
	}

	// ---- Building

	/** A closed cottage, five by four inside, with its door to the south. Beds stand along the north wall. */
	void walls(int x, int z, int beds, boolean lit) {
		for (BlockPos pos : BlockPos.betweenClosed(x, 1, z, x + 6, 4, z + 5)) {
			boolean inside = pos.getX() > x && pos.getX() < x + 6 && pos.getZ() > z && pos.getZ() < z + 5 && pos.getY() < 4;
			helper.setBlock(pos, inside ? Blocks.AIR : Blocks.OAK_PLANKS);
		}
		door(new BlockPos(x + 3, 1, z + 5));
		for (int i = 0; i < beds; i++) {
			bed(new BlockPos(x + 1 + i, 1, z + 1));
		}
		if (lit) {
			helper.setBlock(new BlockPos(x + 5, 1, z + 4), Blocks.TORCH);
		}
	}

	void door(BlockPos pos) {
		BlockState door = Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.NORTH);
		helper.setBlock(pos, door, Block.UPDATE_CLIENTS);
		helper.setBlock(pos.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Block.UPDATE_CLIENTS);
	}

	void bed(BlockPos head) {
		BlockState bed = Blocks.BED.pick(DyeColor.RED).defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
		helper.setBlock(head.south(), bed.setValue(BedBlock.PART, BedPart.FOOT), Block.UPDATE_CLIENTS);
		helper.setBlock(head, bed.setValue(BedBlock.PART, BedPart.HEAD), Block.UPDATE_CLIENTS);
	}

	Building home(int x, int z, int beds) {
		walls(x, z, beds, true);
		return charter(new BlockPos(x + 1, 2, z + 4), Direction.EAST, "home");
	}

	Building guardPost(int x, int z) {
		walls(x, z, 0, true);
		helper.setBlock(new BlockPos(x + 1, 1, z + 1), Blocks.BARREL);
		return charter(new BlockPos(x + 1, 2, z + 4), Direction.EAST, "guard_post");
	}

	/** Nine by nine, staked at the corners, with three wet furrows of ripe wheat and a barrel. */
	Building farm(int x, int z) {
		for (int dx : new int[] {0, 8}) {
			for (int dz : new int[] {0, 8}) {
				helper.setBlock(new BlockPos(x + dx, 1, z + dz), KingdomContent.BOUNDARY_STAKE);
			}
		}
		for (BlockPos pos : BlockPos.betweenClosed(x + 2, 0, z + 2, x + 6, 0, z + 5)) {
			helper.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7), Block.UPDATE_CLIENTS);
			helper.setBlock(pos.above(), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), Block.UPDATE_CLIENTS);
		}
		helper.setBlock(barrel(x, z), Blocks.BARREL);
		return charter(new BlockPos(x, 1, z + 1), Direction.SOUTH, "farm");
	}

	static BlockPos barrel(int farmX, int farmZ) {
		return new BlockPos(farmX + 4, 1, farmZ + 7);
	}

	/** A lit room with a door, chartered as something, with these along its north wall. The first is at {@code x + 1}. */
	Building workplace(String kind, int x, int z, Block... furniture) {
		walls(x, z, 0, true);
		for (int i = 0; i < furniture.length; i++) {
			helper.setBlock(new BlockPos(x + 1 + i, 1, z + 1), furniture[i]);
		}
		return charter(new BlockPos(x + 1, 2, z + 4), Direction.EAST, kind);
	}

	/** A lit room with a throne against its north wall, a banner beside it and a barrel in the corner {@link #treasury} says. */
	Building throneHall(int x, int z) {
		walls(x, z, 0, true);
		helper.setBlock(new BlockPos(x + 2, 1, z + 1), Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
		helper.setBlock(new BlockPos(x + 3, 3, z + 1), Blocks.WALL_BANNER.pick(DyeColor.LIME).defaultBlockState().setValue(WallBannerBlock.FACING, Direction.SOUTH));
		helper.setBlock(treasury(x, z), Blocks.BARREL);
		return charter(new BlockPos(x + 1, 2, z + 4), Direction.EAST, "throne_hall");
	}

	static BlockPos treasury(int hallX, int hallZ) {
		return new BlockPos(hallX + 5, 1, hallZ + 1);
	}

	/** A staked plot, nine by nine, with a barrel where {@link #barrel} says. */
	Building plot(String kind, int x, int z) {
		for (int dx : new int[] {0, 8}) {
			for (int dz : new int[] {0, 8}) {
				helper.setBlock(new BlockPos(x + dx, 1, z + dz), KingdomContent.BOUNDARY_STAKE);
			}
		}
		helper.setBlock(barrel(x, z), Blocks.BARREL);
		return charter(new BlockPos(x, 1, z + 1), Direction.SOUTH, kind);
	}

	/** A pillar with a ladder up its south side and a parapet around the top, nine blocks up. */
	Building tower(int x, int z) {
		for (BlockPos pos : BlockPos.betweenClosed(x, 1, z, x + 3, 9, z + 3)) {
			boolean edge = pos.getX() == x || pos.getX() == x + 3 || pos.getZ() == z || pos.getZ() == z + 3;
			helper.setBlock(pos, pos.getY() == 9 && !edge ? Blocks.AIR : Blocks.COBBLESTONE);
		}
		helper.setBlock(new BlockPos(x + 1, 9, z + 3), Blocks.AIR);
		for (int y = 1; y <= 8; y++) {
			helper.setBlock(new BlockPos(x + 1, y, z + 3), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
		}
		return charter(new BlockPos(x + 1, 9, z + 1), Direction.SOUTH, "watchtower");
	}

	/** Beds along the north wall, a barrel for arms and light in both corners. */
	Building barracks(int x, int z, int beds) {
		walls(x, z, beds, true);
		helper.setBlock(new BlockPos(x + 5, 1, z + 1), Blocks.BARREL);
		return charter(new BlockPos(x + 1, 2, z + 4), Direction.EAST, "barracks");
	}

	/** The first of these in a barrel, or nothing. */
	ItemStack find(BlockPos container, Item item) {
		var barrel = helper.getBlockEntity(container, BarrelBlockEntity.class);
		for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
			if (barrel.getItem(slot).is(item)) {
				return barrel.getItem(slot);
			}
		}
		return ItemStack.EMPTY;
	}

	int count(BlockPos container, Item item) {
		return helper.getBlockEntity(container, BarrelBlockEntity.class).countItem(item);
	}

	/** Everything there is on the field in chests and in people's keeping. */
	Map<String, Integer> goods() {
		var goods = new TreeMap<String, Integer>();
		Consumer<ItemStack> add = stack -> {
			if (!stack.isEmpty()) {
				goods.merge(Named.id(stack.getItem()), stack.getCount(), Integer::sum);
			}
		};
		var field = helper.getBounds().inflate(1);
		for (int x = (int) field.minX >> 4; x <= (int) field.maxX >> 4; x++) {
			for (int z = (int) field.minZ >> 4; z <= (int) field.maxZ >> 4; z++) {
				level().getChunk(x, z).getBlockEntities().forEach((pos, found) -> {
					if (found instanceof Container container && field.contains(Vec3.atCenterOf(pos))) {
						container.forEach(add);
					}
				});
			}
		}
		for (Settler who : town.bodies()) {
			who.carried().forEach(add);
			add.accept(who.tool());
			who.arms().forEach(add);
		}
		return goods;
	}

	/** Compares what there is with what there was and what the ledger says was made and used. */
	void mustAddUp(Map<String, Integer> before) {
		var expected = new TreeMap<>(before);
		town.realm().ledger().balance().forEach((item, change) -> expected.merge(item, change, Integer::sum));
		expected.values().removeIf(count -> count == 0);
		helper.assertValueEqual(goods(), expected, "goods in the world");
		// Trees and animals drop things of their own accord, and so does a crop that someone jumped on in a fight. People do not.
		level().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(4), item -> !item.getItem().is(KingdomTags.YARD_LITTER)
				&& !item.getItem().is(KingdomTags.PASTURE_LITTER) && !isTrampledCrop(item) && !isFromAnAccident(item)).forEach(item -> helper.fail(item.getItem() + " lies on the ground at " + item.blockPosition() + ", deaths: " + deaths()));
	}

	/** A sheep that fell to its death leaves mutton, and nobody was to blame. */
	private static boolean isFromAnAccident(ItemEntity item) {
		return DEAD.stream().anyMatch(dead -> dead instanceof Animal && dead.position().distanceTo(item.position()) < 4
				&& (dead.getLastDamageSource() == null || dead.getLastDamageSource().getEntity() == null));
	}

	/** Had someone dropped it, it would be missing from the count above. */
	private boolean isTrampledCrop(ItemEntity item) {
		return (item.getItem().is(Items.WHEAT_SEEDS) || item.getItem().is(Items.WHEAT)) && town.realm().buildings().stream()
				.anyMatch(place -> place.kind().equals("farm") && place.survey().bounds() != null && place.survey().bounds().grow(2).contains(Spots.of(item.blockPosition())));
	}

	private static final List<LivingEntity> DEAD = new ArrayList<>();
	static {
		ServerLivingEntityEvents.AFTER_DEATH.register((dead, source) -> DEAD.add(dead));
	}

	/** What died here, and of what, for telling where something came from. */
	private String deaths() {
		return DEAD.stream().filter(dead -> helper.getBounds().inflate(4).contains(dead.position()))
				.map(dead -> dead.getType().getDescription().getString() + ": " + (dead.getLastDamageSource() == null ? "?" : dead.getLastDamageSource() + " " + dead.getLastDamageSource().getEntity()) + " at " + dead.blockPosition()).toList().toString();
	}

	Building charter(BlockPos pos, Direction facing, String kind) {
		helper.setBlock(pos, KingdomContent.CHARTER.defaultBlockState().setValue(CharterBlock.FACING, facing));
		BlockPos at = helper.absolutePos(pos);
		helper.assertTrue(Charters.fillIn(level(), at, ruler, kind), "the charter could not be filled in as a " + kind);
		return town.realm().buildingAt(Spots.of(at)).orElseThrow();
	}

	/** Waits for light to spread from the torches, which takes its own time however fast the test runs. Then the test goes on. */
	void ready(Runnable then) {
		ready(town.now() + LIGHT_SPREADS_WITHIN, then);
	}

	private void ready(long until, Runnable then) {
		List<Building> buildings = List.copyOf(town.realm().buildings());
		buildings.forEach(building -> town.survey(level(), building));
		if (buildings.stream().allMatch(Building::isSound)) {
			then.run();
		} else if (town.now() > until) {
			buildings.forEach(this::mustBeSound);
		} else {
			// Light has a thread of its own, and test ticks can race far ahead of it.
			LockSupport.parkNanos(LIGHT_NEEDS_NANOS);
			after(5, () -> ready(until, then));
		}
	}

	/** Uses what is in someone's hand on top of a block. */
	static void useOnTop(GameTestHelper helper, ServerPlayer player, BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		helper.useBlock(pos, player, new BlockHitResult(Vec3.upFromBottomCenterOf(at, 1), Direction.UP, at, false));
	}

	/** As a player would, sneaking or not. */
	void rulerUses(BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		ruler.gameMode.useItemOn(ruler, level(), ruler.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.upFromBottomCenterOf(at, 1), Direction.UP, at, false));
	}

	void mustBeSound(Building building) {
		helper.assertTrue(building.isSound(), building.kind() + " lacks " + building.survey());
	}

	void put(BlockPos container, ItemStack... goods) {
		Container into = helper.getBlockEntity(container, BarrelBlockEntity.class);
		for (ItemStack stack : goods) {
			for (int i = 0; i < into.getContainerSize(); i++) {
				if (into.getItem(i).isEmpty()) {
					into.setItem(i, stack);
					break;
				}
			}
		}
	}

	/** A grown one with empty hands, which leaves nothing behind that would have to be counted. */
	Mob monster(EntityType<? extends Mob> type, BlockPos at) {
		// It is to go for the people, and not for the ruler, who can do nothing about it here.
		ruler.setGameMode(GameType.CREATIVE);
		Mob monster = helper.spawn(type, at);
		CompoundTag tag = save(helper, monster);
		tag.putString("DeathLootTable", "minecraft:empty");
		monster.load(TagValueInput.create(ProblemReporter.DISCARDING, level().registryAccess(), tag));
		monster.setBaby(false);
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			monster.setItemSlot(slot, ItemStack.EMPTY);
		}
		return monster;
	}

	// ---- People

	Subject someone(String... traits) {
		Subject made = KingdomData.current().settlers().orElseThrow().create(random, town.realm().subjects(), town.now());
		var who = new Personality(List.of(traits), made.personality().voice(), "bread", "fish", made.personality().seed());
		return new Subject(made.id(), made.name(), made.looks(), who, town.now());
	}

	Settler settle(Subject subject, BlockPos at) {
		Settler body = town.welcome(level(), subject, helper.absolutePos(at));
		subject.setNeeds(new Needs(0.9, 0.9, 0.9, 1, 0.9));
		return body;
	}

	Settler settle(BlockPos at, String... traits) {
		return settle(someone(traits), at);
	}

	static String about(Settler who) {
		return who.decision() + " at " + who.blockPosition() + (who.isDown() ? " hurt" : "") + (who.isRemoved() ? " gone" : "") + ", way "
				+ (who.getNavigation().getPath() == null ? "none" : who.getNavigation().getPath().getTarget());
	}

	static boolean is(Settler who, Activity activity) {
		return who.decision().activity() == activity;
	}

	boolean inside(Settler who, int x, int z) {
		Vec3 at = helper.relativeVec(who.position());
		return at.x > x && at.x < x + 7 && at.z > z && at.z < z + 6;
	}

	static CompoundTag save(GameTestHelper helper, Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	static Settler load(GameTestHelper helper, CompoundTag tag) {
		var body = new Settler(KingdomContent.SETTLER, helper.getLevel());
		body.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
		return body;
	}

	/** Moves the ruler and the part of the world kept going around them, which a real player's game would ask for. */
	void rulerGoes(Vec3 to) {
		ruler.teleportTo(to.x, to.y, to.z);
		level().getChunkSource().move(ruler);
	}

	/** The ruler logs off. Someone else stays, so that the town goes on being simulated. */
	void rulerLeaves() {
		visitor = player(helper, new Vec3(22.5, 1, 26.5));
		logOff(ruler);
	}

	private static void logOff(ServerPlayer player) {
		SENT.remove(player.getUUID());
		player.level().getServer().getPlayerList().remove(player);
	}

	void finish() {
		tearDown();
		helper.succeed();
	}

	private void tearDown() {
		over = true;
		town.bodies().forEach(Entity::discard);
		RealmStore.of(level().getServer()).disband(town.realm());
		logOff(visitor == null ? ruler : visitor);
	}
}
