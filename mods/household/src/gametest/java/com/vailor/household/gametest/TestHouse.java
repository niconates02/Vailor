package com.vailor.household.gametest;

import com.mojang.authlib.GameProfile;
import com.vailor.household.domain.band.Haunt;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.band.Bands;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.nook.NookBlock;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import com.vailor.household.infrastructure.slip.SlipItem;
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
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A flat yard with a nook under a little roof, and its householder standing by. Places are relative to the test. */
final class TestHouse {
	static final String YARD = "vailor_household_test:house";
	static final String NIGHT = "vailor_household_test:night";
	static final int SIZE = 32;
	/** So far that no elf's base reaches into another test. */
	static final int APART = 80;
	static final BlockPos NOOK = new BlockPos(16, 1, 5);

	final GameTestHelper helper;
	final ServerPlayer owner;
	private final List<Runnable> always = new ArrayList<>();
	private final Map<Runnable, Long> planned = new LinkedHashMap<>();
	private boolean over;

	TestHouse(GameTestHelper helper) {
		this.helper = helper;
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, SIZE - 1, 0, SIZE - 1)) {
			helper.setBlock(pos, Blocks.GRASS_BLOCK, Block.UPDATE_CLIENTS);
		}
		owner = player(helper, new Vec3(16.5, 1, 9.5));
		nook(NOOK);
		helper.onEachTick(this::tick);
	}

	ServerLevel level() {
		return helper.getLevel();
	}

	// ---- Time

	private void tick() {
		List<Runnable> due = planned.entrySet().stream().filter(entry -> entry.getValue() <= helper.getTick()).map(Map.Entry::getKey).toList();
		due.forEach(planned::remove);
		due.forEach(this::run);
		List.copyOf(always).forEach(this::run);
	}

	private void run(Runnable step) {
		if (!over) {
			step.run();
		}
	}

	void after(int ticks, Runnable step) {
		planned.put(step, helper.getTick() + ticks);
	}

	void each(Runnable step) {
		always.add(step);
	}

	/** Tries again every tick until nothing is wrong once, and says what was wrong last if it takes too long. */
	void until(int ticks, Runnable check, Runnable then) {
		var trying = new Runnable() {
			private final long deadline = helper.getTick() + ticks;

			@Override
			public void run() {
				try {
					check.run();
				} catch (GameTestAssertException e) {
					if (helper.getTick() >= deadline) {
						throw e;
					}
					return;
				}
				always.remove(this);
				then.run();
			}
		};
		always.add(trying);
	}

	void finish() {
		over = true;
		level().getServer().getPlayerList().remove(owner);
		helper.succeed();
	}

	// ---- People

	/** The helper's own mock players are creative and are not really in the game. */
	static ServerPlayer player(GameTestHelper helper, Vec3 at) {
		UUID id = UUID.randomUUID();
		ServerPlayer player = joins(helper, new GameProfile(id, "t" + id.toString().substring(0, 8)));
		player.setGameMode(GameType.SURVIVAL);
		Vec3 spot = helper.absoluteVec(at);
		player.teleportTo(spot.x, spot.y, spot.z);
		player.setOnGround(true);
		return player;
	}

	/** What each player was told in the chat, by the key of the text. */
	static final Map<UUID, List<Component>> TOLD = new HashMap<>();

	/** Somebody who was here before is where they were then. */
	static ServerPlayer joins(GameTestHelper helper, GameProfile profile) {
		var server = helper.getLevel().getServer();
		var cookie = CommonListenerCookie.createInitial(profile, false);
		// The game reads all this while somebody is still connecting.
		CompoundTag saved = server.getPlayerList().loadPlayerData(new NameAndId(profile)).orElse(null);
		ServerPlayer.SavedPosition last = saved == null ? null : saved.read(ServerPlayer.SavedPosition.MAP_CODEC).orElse(null);
		ServerLevel level = last == null ? helper.getLevel() : last.dimension().map(server::getLevel).orElse(helper.getLevel());
		var player = new ServerPlayer(server, level, cookie.gameProfile(), cookie.clientInformation());
		if (saved != null) {
			player.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
		}
		var connection = new Connection(PacketFlow.SERVERBOUND) {
			@Override
			public void send(Packet<?> packet, @Nullable ChannelFutureListener listener, boolean flush) {
				if (packet instanceof ClientboundSystemChatPacket said && !said.overlay()) {
					TOLD.computeIfAbsent(profile.id(), who -> new ArrayList<>()).add(said.content());
				}
			}
		};
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, cookie);
		return player;
	}

	/** A nook that opens to the south, with a roof over it and a light. */
	NookBlockEntity nook(BlockPos at) {
		helper.setBlock(at, HouseholdContent.NOOK.defaultBlockState().setValue(NookBlock.FACING, Direction.SOUTH));
		for (int dx = -1; dx <= 1; dx++) {
			helper.setBlock(at.offset(dx, 3, 0), Blocks.OAK_PLANKS);
			helper.setBlock(at.offset(dx, 3, 1), Blocks.OAK_PLANKS);
		}
		helper.setBlock(at.offset(1, 0, 0), Blocks.TORCH);
		NookBlockEntity nook = helper.getBlockEntity(at, NookBlockEntity.class);
		nook.belongTo(owner);
		return nook;
	}

	NookBlockEntity nook() {
		return helper.getBlockEntity(NOOK, NookBlockEntity.class);
	}

	/** Somebody well fed and rested, who has just moved in. */
	Elf elf() {
		return elf(nook());
	}

	Elf elf(NookBlockEntity nook) {
		Elf elf = wild(nook.inside());
		elf.putShacklesOn(owner, new ItemStack(HouseholdContent.SHACKLES));
		helper.assertTrue(nook.takeIn(elf), "it was not let in");
		elf.spirits(new Spirits(1, 1, 1));
		return elf;
	}

	/** @param at in the world, not in the test */
	Elf wild(Vec3 at) {
		Elf elf = HouseholdContent.ELF.create(level(), EntitySpawnReason.COMMAND);
		elf.snapTo(at.x, at.y, at.z, 0, 0);
		elf.finalizeSpawn(level(), level().getCurrentDifficultyAt(elf.blockPosition()), EntitySpawnReason.COMMAND, null);
		helper.assertTrue(level().addFreshEntity(elf), "it did not come");
		return elf;
	}

	/** The first band of a fitting size that the dice bring. */
	List<Elf> comes(BlockPos there, Haunt haunt, int least, int most) {
		// One pair of dice for all: the first throws of dice with neighbouring seeds are nearly the same.
		var dice = new Random(5);
		for (int i = 0; i < 1000; i++) {
			List<Elf> band = Bands.come(level(), helper.absolutePos(there), haunt, dice);
			if (band.isEmpty() || band.size() >= least && band.size() <= most) {
				return band;
			}
			band.forEach(Elf::discard);
		}
		return List.of();
	}

	/** The test world is a desert everywhere. This makes the yard, and the air over it, another land. */
	void isIn(String biome) {
		BlockPos corner = helper.absolutePos(new BlockPos(0, -2, 0)), opposite = helper.absolutePos(new BlockPos(SIZE - 1, 10, SIZE - 1));
		var server = level().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
				"fillbiome %d %d %d %d %d %d minecraft:%s".formatted(corner.getX(), corner.getY(), corner.getZ(), opposite.getX(), opposite.getY(), opposite.getZ(), biome));
	}

	void use(Entity who, ServerPlayer by) {
		who.interact(by, InteractionHand.MAIN_HAND, Vec3.ZERO);
	}

	// ---- Slips, written the way a player writes them

	/** A place that was clicked, and on which side. */
	record Click(BlockPos pos, Direction side) {
	}

	static Click top(BlockPos pos) {
		return new Click(pos, Direction.UP);
	}

	/** Holds a new slip and clicks these with it. */
	ItemStack slip(UnaryOperator<Chore> settings, Click... clicks) {
		owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HouseholdContent.CHORE_SLIP));
		for (Click click : clicks) {
			click(owner, click);
		}
		ItemStack slip = owner.getMainHandItem();
		SlipItem.write(slip, settings.apply(SlipItem.read(slip)));
		owner.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return slip;
	}

	void click(ServerPlayer player, Click click) {
		BlockPos pos = helper.absolutePos(click.pos);
		var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(click.side, 0.5), click.side, pos, false);
		player.gameMode.useItemOn(player, level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
	}

	void give(Elf elf, ItemStack slip) {
		Chore chore = SlipItem.read(slip);
		helper.assertTrue(chore.isComplete(), "the slip is not finished: " + chore);
		owner.setItemInHand(InteractionHand.MAIN_HAND, slip);
		use(elf, owner);
		helper.assertTrue(owner.getMainHandItem().isEmpty(), elf.getPlainTextName() + " did not take the slip " + chore);
	}

	void give(Elf elf, Click... clicks) {
		give(elf, slip(UnaryOperator.identity(), clicks));
	}

	/** A furnace shown after a chest means to tend it. This writes that things are only to be brought to it. */
	static Chore carryTo(Chore chore, BlockPos pos, Direction side) {
		return new Chore(chore.kind(), chore.world(), chore.from(), chore.by(), Spots.place(pos, side), chore.field(), chore.filter(), chore.leave(), chore.most(), chore.recipe());
	}

	// ---- Goods

	/** With a key nobody has. */
	static void lock(ServerLevel level, BlockPos pos) {
		var chest = (BaseContainerBlockEntity) level.getBlockEntity(pos);
		CompoundTag saved = chest.saveWithoutMetadata(level.registryAccess());
		CompoundTag key = new CompoundTag();
		key.putString("items", "minecraft:nether_star");
		saved.put("lock", key);
		chest.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
	}

	Container container(BlockPos pos) {
		return (Container) level().getBlockEntity(helper.absolutePos(pos));
	}

	Container chest(BlockPos pos, ItemStack... goods) {
		helper.setBlock(pos, Blocks.BARREL);
		Container chest = container(pos);
		for (int i = 0; i < goods.length; i++) {
			chest.setItem(i, goods[i]);
		}
		return chest;
	}

	int count(BlockPos pos, Item item) {
		return container(pos).countItem(item);
	}

	void mustHold(BlockPos pos, Item item, int count) {
		helper.assertValueEqual(count(pos, item), count, item + " at " + pos.toShortString());
	}

	private static void add(Map<String, Integer> goods, ItemStack stack) {
		if (!stack.isEmpty()) {
			goods.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath(), stack.getCount(), Integer::sum);
		}
	}

	/** Every item there is: in containers, on elves, on the ground and on the householder. */
	Map<String, Integer> goods() {
		var goods = new TreeMap<String, Integer>();
		for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, SIZE - 1, 12, SIZE - 1)) {
			if (level().getBlockEntity(helper.absolutePos(pos)) instanceof Container container) {
				for (int slot = 0; slot < container.getContainerSize(); slot++) {
					add(goods, container.getItem(slot));
				}
			}
		}
		for (Elf elf : elves()) {
			add(goods, elf.lantern());
			add(goods, elf.wearsShackles() ? new ItemStack(HouseholdContent.SHACKLES) : ItemStack.EMPTY);
			for (int slot = 0; slot < elf.bag().getContainerSize(); slot++) {
				add(goods, elf.bag().getItem(slot));
			}
			for (int slot = 0; slot < Elf.SLIPS; slot++) {
				add(goods, elf.slips().getItem(slot));
			}
		}
		level().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(4)).forEach(item -> add(goods, item.getItem()));
		for (int slot = 0; slot < owner.getInventory().getContainerSize(); slot++) {
			add(goods, owner.getInventory().getItem(slot));
		}
		add(goods, owner.containerMenu.getCarried());
		return goods;
	}

	List<Elf> elves() {
		return level().getEntitiesOfClass(Elf.class, helper.getBounds().inflate(16), Elf::isAlive);
	}

	/** Every tick from now on, not one item more or less. */
	void nothingIsLost() {
		Map<String, Integer> before = goods();
		each(() -> helper.assertValueEqual(goods(), before, "goods"));
	}

	void nothingOnTheGround() {
		level().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(4)).forEach(item -> helper.fail(item.getItem() + " lies on the ground"));
	}

	// ---- Saving

	CompoundTag save(Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level().registryAccess());
		entity.saveWithoutId(output);
		return output.buildResult();
	}

	/** What the game does when land is unloaded and loaded again. */
	Elf reload(Elf elf) {
		return reload(elf, saved -> { });
	}

	/** @param since what is different about the saved one */
	Elf reload(Elf elf, Consumer<CompoundTag> since) {
		CompoundTag saved = save(elf);
		since.accept(saved);
		elf.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
		var again = new Elf(HouseholdContent.ELF, level());
		again.load(TagValueInput.create(ProblemReporter.DISCARDING, level().registryAccess(), saved));
		helper.assertTrue(level().addFreshEntity(again), "it did not come back");
		return again;
	}

	/** Where it stands in the test. The helper's own way back is wrong for a test that is not turned. */
	BlockPos place(Elf elf) {
		return elf.blockPosition().subtract(helper.absolutePos(BlockPos.ZERO));
	}

	String about(Elf elf) {
		return elf.getPlainTextName() + " at " + place(elf).toShortString() + " is " + elf.doing() + ", " + elf.snag() + ", holds " + elf.bag().loads() + (elf.isRemoved() || !elf.isAlive() ? " and is no more: " + elf.getRemovalReason() + " " + elf.getLastDamageSource() : "");
	}

	static ItemStack some(Item item, int count) {
		return new ItemStack(item, count);
	}
}
