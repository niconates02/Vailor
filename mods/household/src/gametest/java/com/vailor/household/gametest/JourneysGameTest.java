package com.vailor.household.gametest;

import static com.vailor.household.gametest.TestHouse.some;
import static com.vailor.household.gametest.TestHouse.top;

import com.vailor.household.domain.elf.Spirits;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.elf.Duty;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.elf.Listening;
import com.vailor.household.infrastructure.nook.NookBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.StreamSupport;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Elves on journeys with their householder: through portals, over long distances and into a new life. None is lost, nor anything it has. */
public final class JourneysGameTest {
	private static final BlockPos CHEST = new BlockPos(12, 1, 7), STORE = new BlockPos(20, 1, 7);
	/** What may differ in somebody who has only been elsewhere, or is a moment older. */
	private static final Set<String> PASSES = Set.of("Pos", "Motion", "Rotation", "OnGround", "fall_distance", "food", "rest", "PortalCooldown", "Air", "Fire",
			// The size every elf is given on loading is written down from then on.
			"attributes");

	// ---- Places and ways

	private static ServerLevel world(TestHouse t, ResourceKey<Level> which) {
		return t.level().getServer().getLevel(which);
	}

	/** A stone floor with air over it, somewhere far from any test. Returns the middle of its top. */
	private static Vec3 floor(ServerLevel level, BlockPos middle) {
		air(level, middle, 9);
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-9, 0, -9), middle.offset(9, 0, 9))) {
			level.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		return Vec3.atBottomCenterOf(middle.above());
	}

	private static void air(ServerLevel level, BlockPos middle, int round) {
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-round, -5, -round), middle.offset(round, 6, round))) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
		}
	}

	private static void keepLoaded(ServerLevel level, Vec3 about, boolean now) {
		ChunkPos.rangeClosed(ChunkPos.containing(BlockPos.containing(about)), 2).forEach(chunk -> level.setChunkForced(chunk.x(), chunk.z(), now));
	}

	private static void go(ServerPlayer player, ServerLevel level, Vec3 to) {
		player.teleportTo(level, to.x, to.y, to.z, Set.of(), 0, 0, true);
	}

	private static Vec3 yard(TestHouse t) {
		return t.helper.absoluteVec(new Vec3(16.5, 1, 12.5));
	}

	/** Everybody of that name in all worlds, also in land that is still loading, where the game itself does not find them. There must never be two. */
	private static List<Elf> all(TestHouse t, UUID id) {
		var found = new ArrayList<Elf>();
		for (ServerLevel level : t.level().getServer().getAllLevels()) {
			for (Object section : ((Map<?, ?>) read(read(read(level, "entityManager"), "sectionStorage"), "sections")).values()) {
				((EntitySection<?>) section).getEntities().filter(one -> one.getUUID().equals(id)).forEach(one -> found.add((Elf) one));
			}
		}
		return found;
	}

	private static Object read(Object from, String field) {
		try {
			var hidden = from.getClass().getDeclaredField(field);
			hidden.setAccessible(true);
			return hidden.get(from);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Elf only(TestHouse t, UUID id) {
		List<Elf> found = all(t, id);
		t.helper.assertValueEqual(found.size(), 1, "elves of that name");
		return found.getFirst();
	}

	/** The one elf, right beside somebody and on its feet in free air. */
	private static Elf with(TestHouse t, ServerPlayer player, UUID id) {
		Elf elf = only(t, id);
		t.helper.assertTrue(elf.level() == player.level() && elf.distanceTo(player) < 7, "it did not come along, but is in " + Spots.world(elf.level()) + " at " + elf.position());
		t.helper.assertTrue(elf.isAlive() && elf.getHealth() == elf.getMaxHealth(), "it was hurt");
		t.helper.assertTrue(elf.level().noCollision(elf, elf.getBoundingBox().deflate(0.01)), "it is in a wall");
		return elf;
	}

	// ---- What it has

	private static ItemStack called(ItemStack stack, String name) {
		stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		return stack;
	}

	/** Nine different loads, some of them half way through an errand. */
	private static void pack(TestHouse t, Elf elf) {
		var from = Spots.place(t.helper.absolutePos(CHEST), Direction.UP);
		var to = Spots.place(t.helper.absolutePos(STORE), Direction.UP);
		ItemStack pick = called(some(Items.DIAMOND_PICKAXE, 1), "Old Faithful");
		pick.setDamageValue(77);
		for (ItemStack stack : List.of(some(Items.COBBLESTONE, 64), some(Items.EMERALD, 3), pick)) {
			elf.bag().add(stack, null, null);
		}
		elf.bag().add(some(Items.RAW_IRON, 17), from, to);
		elf.bag().add(some(Items.RAW_IRON, 5), from, null);
		elf.bag().add(some(Items.COAL, 9), null, to);
		elf.bag().add(some(Items.WRITABLE_BOOK, 1), null, null);
		elf.bag().add(called(some(Items.TORCH, 12), "bright"), null, null);
		elf.bag().add(some(Items.ENDER_PEARL, 16), null, null);
	}

	/** Slot by slot: what, how many, all that is special about it, where it is from and where it goes. */
	private static List<Object> bag(Elf elf) {
		var all = new ArrayList<Object>();
		for (int i = 0; i < elf.bag().getContainerSize(); i++) {
			ItemStack stack = elf.bag().getItem(i);
			all.add(List.of(stack.getItem(), stack.getCount(), stack.getComponentsPatch()));
		}
		elf.bag().loads().forEach(load -> all.add(load.back() + " to " + load.to()));
		return all;
	}

	private static CompoundTag self(TestHouse t, Elf elf) {
		CompoundTag saved = t.save(elf);
		PASSES.forEach(saved::remove);
		return saved;
	}

	/** What it is like now. What is never written down at all would not be missed in {@link #self}. */
	private static List<Object> like(Elf elf) {
		return List.of(elf.getPlainTextName(), elf.looks(), elf.wish(), elf.picksUp(), elf.duties().stream().map(Duty::chore).toList(), elf.comfort(), elf.isHoused(), elf.rights().orElseThrow(),
				elf.wearsShackles(), elf.hasPack(), elf.isYoung());
	}

	private static void nothingLies(TestHouse t, ServerLevel level, Vec3 about) {
		t.helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(about, 24, 24, 24)).isEmpty(), "something of its lies about");
	}

	/** One with a nook, a slip and a full bag, that follows. */
	private static Elf traveler(TestHouse t) {
		t.chest(CHEST, some(Items.STONE, 1));
		t.chest(STORE);
		Elf elf = t.elf();
		t.give(elf, top(CHEST), top(STORE));
		pack(t, elf);
		elf.picksUp(true);
		elf.wish(Wish.FOLLOW);
		return elf;
	}

	private static Elf follower(TestHouse t, Vec3 at) {
		Elf elf = t.wild(t.helper.absoluteVec(at));
		elf.putShacklesOn(t.owner, new ItemStack(HouseholdContent.SHACKLES));
		elf.spirits(new Spirits(1, 1, 1));
		return elf;
	}

	private static List<String> told(ServerPlayer player, Elf about) {
		return TestHouse.TOLD.getOrDefault(player.getUUID(), List.of()).stream().filter(said -> said.getString().contains(about.getPlainTextName()))
				.map(said -> said.getContents() instanceof TranslatableContents text ? text.getKey() + " " + said.getString() : said.getString()).toList();
	}

	private static void toldOnce(TestHouse t, ServerPlayer player, Elf elf, String key) {
		List<String> told = told(player, elf);
		BlockPos at = elf.blockPosition();
		t.helper.assertTrue(told.size() == 1 && told.getFirst().startsWith("vailor_household." + key + " ") && told.getFirst().contains(at.getX() + ", " + at.getY() + ", " + at.getZ()),
				"told: " + told + " about " + elf.position());
	}

	/** @param player the one who is in the game now, if not the first owner any more */
	private static void finish(TestHouse t, ServerPlayer player, Elf... elves) {
		for (Elf elf : elves) {
			elf.discard();
		}
		if (player != t.owner) {
			t.level().getServer().getPlayerList().remove(player);
		}
		t.finish();
	}

	// ---- The tests

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1200)
	public void toTheNetherAndBackTwiceWithAllItHas(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		Vec3 there = floor(nether, new BlockPos(5000, 80, 5000));
		Elf elf = traveler(t);
		UUID id = elf.getUUID();
		t.after(30, () -> {
			List<Object> bag = bag(elf);
			t.owner.setItemInHand(InteractionHand.MAIN_HAND, some(Items.GOLDEN_CARROT, 1));
			t.use(elf, t.owner);
			CompoundTag self = self(t, elf);
			helper.assertTrue(self.getBooleanOr("ready_to_court", false) && elf.picksUp() && elf.comfort().roofed() && elf.duties().size() == 1, "there is less to lose than there should be: " + self);
			helper.assertValueEqual(elf.bag().loads().size(), 9, "loads");
			trip(t, id, bag, self, like(elf), nether, there, 4, () -> {
				Elf back = with(t, t.owner, id);
				helper.assertTrue(back.nook().filter(nook -> nook == t.nook()).isPresent() && !back.isAbroad(), "it has lost its nook");
				helper.assertTrue(told(t.owner, back).isEmpty(), "said for nothing: " + told(t.owner, back));
				Listening.hear(t.owner, back.getPlainTextName() + ", go home");
				t.until(700, () -> {
					// To where it was going, and back where it came from.
					t.mustHold(STORE, Items.COAL, 9);
					helper.assertValueEqual(t.count(STORE, Items.RAW_IRON) + t.count(CHEST, Items.RAW_IRON), 22, "iron");
				}, () -> finish(t, t.owner));
			});
		});
	}

	/** There, and at once back again: one tick each. */
	private static void trip(TestHouse t, UUID id, List<Object> bag, CompoundTag self, List<Object> like, ServerLevel nether, Vec3 there, int legs, Runnable then) {
		boolean out = legs % 2 == 0;
		go(t.owner, out ? nether : t.level(), out ? there : yard(t));
		Elf elf = with(t, t.owner, id);
		t.helper.assertValueEqual(bag(elf), bag, "its bag, with " + legs + " legs to go");
		t.helper.assertValueEqual(self(t, elf), self, "itself, with " + legs + " legs to go");
		t.helper.assertValueEqual(like(elf), like, "what it is like, with " + legs + " legs to go");
		nothingLies(t, nether, there);
		nothingLies(t, t.level(), yard(t));
		t.after(1, () -> {
			if (legs > 1) {
				trip(t, id, bag, self, like, nether, there, legs - 1, then);
			} else {
				then.run();
			}
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 400)
	public void toTheEndAndBackAndNobodyElse(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel end = world(t, Level.END);
		Vec3 there = floor(end, new BlockPos(3000, 80, 3000));
		Elf comes = follower(t, new Vec3(17.5, 1, 11.5));
		Elf waits = follower(t, new Vec3(15.5, 1, 11.5)), works = t.elf(), wild = t.wild(helper.absoluteVec(new Vec3(14.5, 1, 11.5)));
		Elf others = follower(t, new Vec3(18.5, 1, 11.5)), rides = follower(t, new Vec3(16.5, 1, 14.5)), far = follower(t, new Vec3(16.5, 1, 29.5)), sleeps = follower(t, new Vec3(13.5, 1, 14.5));
		waits.wish(Wish.WAIT);
		ServerPlayer other = TestHouse.player(helper, new Vec3(26.5, 1, 26.5));
		CompoundTag theirs = t.save(others);
		others.discard();
		theirs.store("owner", net.minecraft.core.UUIDUtil.CODEC, other.getUUID());
		Elf foreign = loaded(t, theirs);
		var cart = helper.spawn(EntityTypes.MINECART, new Vec3(16.5, 1, 14.5));
		helper.assertTrue(rides.startRiding(cart, true, false), "it does not ride");
		CompoundTag drowsy = t.save(sleeps);
		sleeps.discard();
		drowsy.putBoolean("asleep", true);
		go(t.owner, t.level(), yard(t));
		t.after(2, () -> {
			Elf asleep = loaded(t, drowsy);
			helper.assertTrue(asleep.isAsleep(), "it is awake");
			List<Elf> stay = List.of(waits, works, wild, foreign, rides, far, asleep);
			go(t.owner, end, there);
			with(t, t.owner, comes.getUUID());
			for (Elf one : stay) {
				helper.assertTrue(only(t, one.getUUID()) == one && one.level() == t.level(), "came along: " + stay.indexOf(one));
			}
			t.after(5, () -> {
				go(t.owner, t.level(), yard(t));
				Elf back = with(t, t.owner, comes.getUUID());
				t.owner.setGameMode(GameType.SPECTATOR);
				go(t.owner, end, there);
				helper.assertTrue(only(t, back.getUUID()) == back, "it follows a spectator");
				stay.forEach(Entity::discard);
				cart.discard();
				t.level().getServer().getPlayerList().remove(other);
				finish(t, t.owner, back);
			});
		});
	}

	private static Elf loaded(TestHouse t, CompoundTag saved) {
		Elf elf = new Elf(HouseholdContent.ELF, t.level());
		elf.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, t.level().registryAccess(), saved));
		t.helper.assertTrue(t.level().addFreshEntity(elf), "it did not come");
		return elf;
	}

	/** A real one, with all that goes with it. The elf stands in it before its householder does, and still waits for them. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 900)
	public void throughARealPortalOnlyWithItsHouseholder(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		BlockPos in = helper.absolutePos(new BlockPos(16, 1, 20));
		for (int x = -1; x <= 2; x++) {
			for (int y = -1; y <= 3; y++) {
				t.level().setBlockAndUpdate(in.offset(x, y, 0), (x == -1 || x == 2 || y == -1 || y == 3 ? Blocks.OBSIDIAN : Blocks.AIR).defaultBlockState());
			}
		}
		PortalShape.findEmptyPortalShape(t.level(), in, Direction.Axis.X).orElseThrow().createPortalBlocks(t.level());
		Elf elf = follower(t, new Vec3(16.5, 1, 17.5));
		UUID id = elf.getUUID();
		elf.snapTo(in.getX() + 0.5, in.getY(), in.getZ() + 0.5, 0, 0);
		go(t.owner, t.level(), helper.absoluteVec(new Vec3(16.5, 1, 18.5)));
		t.after(40, () -> {
			helper.assertTrue(only(t, id) == elf && elf.level() == t.level(), "it went ahead");
			go(t.owner, t.level(), Vec3.atBottomCenterOf(in));
			var ticks = new Runnable() {
				@Override
				public void run() {
					if (t.owner.level() == t.level()) {
						t.owner.doTick();
					}
				}
			};
			t.each(ticks);
			t.until(400, () -> helper.assertTrue(t.owner.level().dimension() == Level.NETHER, "the portal does nothing"), () -> {
				Elf there = with(t, t.owner, id);
				finish(t, t.owner, there);
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 600)
	public void aLongJumpAndOneItCannotWalkButNotAShortWalk(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Vec3 far = floor(t.level(), helper.absolutePos(BlockPos.ZERO).offset(0, 60, -4000));
		Elf elf = traveler(t);
		UUID id = elf.getUUID();
		// Homeless, it has no magic to help itself with.
		Elf homeless = follower(t, new Vec3(17.5, 1, 11.5));
		BlockPos tower = new BlockPos(28, 8, 14);
		for (BlockPos pos : BlockPos.betweenClosed(tower.offset(-2, 0, -2), tower.offset(2, 0, 2))) {
			helper.setBlock(pos, Blocks.STONE);
		}
		go(t.owner, t.level(), yard(t));
		t.after(20, () -> {
			List<Object> bag = bag(elf);
			Vec3 before = homeless.position();
			go(t.owner, t.level(), helper.absoluteVec(new Vec3(16.5, 1, 20.5)));
			helper.assertTrue(homeless.position().equals(before), "it is brought where it could walk");
			t.until(200, () -> helper.assertTrue(homeless.distanceTo(t.owner) < 3.5 && elf.distanceTo(t.owner) < 3.5 && homeless.onGround(), "they do not walk"), () -> {
				go(t.owner, t.level(), helper.absoluteVec(Vec3.atBottomCenterOf(tower.above())));
				with(t, t.owner, homeless.getUUID());
				go(t.owner, t.level(), helper.absoluteVec(new Vec3(16.5, 1, 20.5)));
				go(t.owner, t.level(), far);
				t.after(1, () -> {
					helper.assertValueEqual(bag(with(t, t.owner, id)), bag, "its bag");
					go(t.owner, t.level(), yard(t));
					helper.assertValueEqual(bag(with(t, t.owner, id)), bag, "its bag");
					finish(t, t.owner, homeless);
				});
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1200)
	public void intoANewLifeAndNotBefore(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Vec3 far = floor(t.level(), helper.absolutePos(BlockPos.ZERO).offset(0, 60, -5000));
		Elf elf = traveler(t);
		t.owner.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, BlockPos.containing(yard(t))), 0, 0), true), false);
		go(t.owner, t.level(), yard(t));
		t.after(5, () -> {
			List<Object> bag = bag(elf);
			go(t.owner, t.level(), far);
			t.after(5, () -> {
				Elf there = with(t, t.owner, elf.getUUID());
				t.owner.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
				t.owner.kill(t.level());
				helper.assertTrue(t.owner.isDeadOrDying(), "they live on");
				t.each(() -> {
					if (!t.owner.isRemoved()) {
						t.owner.doTick();
					}
				});
				// Long enough for the land to be unloaded, if nobody held it.
				t.after(400, () -> {
					helper.assertTrue(t.owner.isRemoved(), "still about");
					helper.assertTrue(only(t, elf.getUUID()) == there && there.distanceToSqr(far) < 200, "it goes with the dead");
					ServerPlayer again = t.level().getServer().getPlayerList().respawn(t.owner, false, Entity.RemovalReason.KILLED);
					helper.assertTrue(again.position().distanceTo(yard(t)) < 3, "born elsewhere: " + again.position());
					helper.assertValueEqual(bag(with(t, again, elf.getUUID())), bag, "its bag");
					helper.assertTrue(told(again, there).isEmpty(), "said for nothing: " + told(again, there));
					finish(t, again);
				});
			});
		});
	}


	/** The way home from the End for the first time is no portal like others: the player is nowhere while the credits roll. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1200)
	public void homeFromTheEndAfterTheCredits(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel end = world(t, Level.END);
		Vec3 there = floor(end, new BlockPos(3400, 80, 3000));
		Elf elf = traveler(t);
		t.owner.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(Level.OVERWORLD, BlockPos.containing(yard(t))), 0, 0), true), false);
		go(t.owner, t.level(), yard(t));
		t.after(5, () -> {
			List<Object> bag = bag(elf);
			go(t.owner, end, there);
			t.after(5, () -> {
				t.owner.showEndCredits();
				t.after(400, () -> {
					ServerPlayer again = t.level().getServer().getPlayerList().respawn(t.owner, true, Entity.RemovalReason.CHANGED_DIMENSION);
					Elf back = with(t, again, elf.getUUID());
					helper.assertValueEqual(bag(back), bag, "its bag");
					helper.assertTrue(told(again, back).isEmpty(), "said for nothing: " + told(again, back));
					finish(t, again);
				});
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 600)
	public void whereThereIsNoSafeGroundItStaysAndSaysWhere(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		BlockPos at = new BlockPos(5400, 80, 5000);
		Elf elf = traveler(t);
		go(t.owner, t.level(), yard(t));
		t.after(5, () -> {
			List<Object> bag = bag(elf);
			List<Runnable> traps = List.of(
					// Over a drop.
					() -> air(nether, at, 9),
					// On the one stone in a lake of lava.
					() -> {
						air(nether, at, 9);
						for (BlockPos pos : BlockPos.betweenClosed(at.offset(-9, 0, -9), at.offset(9, 0, 9))) {
							nether.setBlock(pos, (pos.equals(at) ? Blocks.STONE : Blocks.LAVA).defaultBlockState(), Block.UPDATE_CLIENTS);
						}
					},
					// In a pillar of water in the rock, with a cave behind the wall.
					() -> {
						for (BlockPos pos : BlockPos.betweenClosed(at.offset(-9, -5, -9), at.offset(9, 6, 9))) {
							nether.setBlock(pos, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
						}
						nether.setBlock(at.above(), Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						nether.setBlock(at.above(2), Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						nether.setBlock(at, Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
						nether.setBlock(at.offset(2, 1, 0), Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
						nether.setBlock(at.offset(2, 2, 0), Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
					});
			tryTraps(t, elf, bag, nether, Vec3.atBottomCenterOf(at.above()), new ArrayList<>(traps));
		});
	}

	private static void tryTraps(TestHouse t, Elf elf, List<Object> bag, ServerLevel nether, Vec3 there, List<Runnable> traps) {
		if (traps.isEmpty()) {
			finish(t, t.owner);
			return;
		}
		traps.removeFirst().run();
		TestHouse.TOLD.remove(t.owner.getUUID());
		go(t.owner, nether, there);
		String left = "with " + traps.size() + " traps to go";
		t.helper.assertTrue(only(t, elf.getUUID()) == elf && elf.level() == t.level(), "it went into the trap, " + left);
		toldOnce(t, t.owner, elf, "elf.waits_far_off");
		t.helper.assertTrue(told(t.owner, elf).getFirst().contains("vailor_household.world.minecraft.overworld") || told(t.owner, elf).getFirst().contains("the Overworld"), "in which world? " + told(t.owner, elf));
		t.helper.assertValueEqual(bag(elf), bag, "its bag, " + left);
		go(t.owner, t.level(), yard(t));
		// It has seen that they are together again.
		t.after(12, () -> tryTraps(t, elf, bag, nether, there, traps));
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2600)
	public void theSamePlaceInAnotherWorldIsNotItsHome(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		helper.assertTrue(helper.absolutePos(BlockPos.ZERO).getY() > nether.getMinY() + 8, "there is no such place in the Nether");
		NookBlockEntity nook = t.nook();
		t.chest(CHEST);
		t.chest(STORE);
		Elf first = t.elf();
		UUID id = first.getUUID();
		t.give(first, top(TestHouse.NOOK), top(CHEST));
		first.bag().add(some(Items.RAW_IRON, 17), Spots.place(helper.absolutePos(CHEST), Direction.UP), null);
		first.bag().add(some(Items.COAL, 9), null, Spots.place(helper.absolutePos(STORE), Direction.UP));
		first.wish(Wish.FOLLOW);
		Vec3 home = helper.absoluteVec(new Vec3(16.5, 1, 10.5));
		go(t.owner, t.level(), home);
		// There: the same ground, chests in the same places, a wall with no way around it, and the land stays loaded.
		floor(nether, helper.absolutePos(new BlockPos(16, 0, 9)));
		for (BlockPos pos : List.of(CHEST, STORE)) {
			nether.setBlockAndUpdate(helper.absolutePos(pos), Blocks.BARREL.defaultBlockState());
		}
		for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(7, 1, 14)), helper.absolutePos(new BlockPos(25, 6, 14)))) {
			nether.setBlockAndUpdate(pos, Blocks.STONE_BRICKS.defaultBlockState());
		}
		keepLoaded(nether, home, true);
		t.after(5, () -> {
			List<Object> bag = bag(first);
			go(t.owner, nether, home);
			Elf elf = with(t, t.owner, id);
			helper.assertTrue(elf.isAbroad() && elf.isHoused() && elf.nook().isEmpty() && !elf.needsNook(), "what it thinks of its home");
			t.each(() -> helper.assertTrue(elf.isRemoved() || !elf.isGathering(), "it steps through the air where it has no magic"));
			Listening.hear(t.owner, elf.getPlainTextName() + ", go home");
			helper.assertValueEqual(elf.wish(), Wish.FOLLOW, "wish when sent home from another world");
			go(t.owner, nether, helper.absoluteVec(new Vec3(11.5, 1, 2.5)));
			// Somebody without a nook is shown the one it left.
			Elf homeless = follower(t, new Vec3(16.5, 1, 8.5));
			helper.assertTrue(!nook.takeIn(homeless) && id.equals(nook.occupant()), "its nook was given away");
			homeless.discard();
			t.after(100, () -> {
				// Now it is left alone, for longer than it takes to give up.
				elf.snapTo(home.x, home.y, home.z);
				elf.wish(Wish.WAIT);
				go(t.owner, t.level(), helper.absoluteVec(new Vec3(16.5, 1, 26.5)));
				elf.wish(Wish.FOLLOW);
				Vec3 stands = elf.position();
				t.after(1400, () -> {
					helper.assertTrue(only(t, id) == elf && elf.position().distanceTo(stands) < 1.5, "it went off to " + elf.position());
					helper.assertTrue(elf.isHoused() && elf.wish() == Wish.FOLLOW, "it gave up: " + elf.wish());
					helper.assertValueEqual(bag(elf), bag, "its bag");
					for (BlockPos pos : List.of(CHEST, STORE)) {
						helper.assertTrue(((Container) nether.getBlockEntity(helper.absolutePos(pos))).isEmpty(), "it put things away in the wrong world");
					}
					helper.assertTrue(elf.tickCount > 1200, "it was asleep all the time, " + elf.tickCount);
					toldOnce(t, t.owner, elf, "elf.waits_far_off");
					go(t.owner, nether, home);
					t.after(12, () -> {
						go(t.owner, t.level(), home);
						Elf back = with(t, t.owner, id);
						helper.assertTrue(back.nook().filter(one -> one == nook).isPresent(), "it does not know its nook");
						Listening.hear(t.owner, back.getPlainTextName() + ", go home");
						helper.assertValueEqual(back.wish(), Wish.WORK, "wish at home");
						t.until(700, () -> {
							t.mustHold(CHEST, Items.RAW_IRON, 17);
							// The chest is its larder as well, so what goes elsewhere may end there.
							helper.assertValueEqual(t.count(STORE, Items.COAL) + t.count(CHEST, Items.COAL), 9, "coal");
						}, () -> {
							keepLoaded(nether, home, false);
							finish(t, t.owner, back);
						});
					});
				});
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2400)
	public void whoLeavesTheGameBehindThePortalFindsItThere(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		Vec3 there = floor(nether, new BlockPos(5800, 80, 5000));
		Elf elf = traveler(t);
		UUID id = elf.getUUID();
		go(t.owner, t.level(), yard(t));
		t.after(5, () -> {
			List<Object> bag = bag(elf);
			CompoundTag self = self(t, elf);
			go(t.owner, nether, there);
			// In the same tick.
			t.level().getServer().getPlayerList().remove(t.owner);
			t.until(1200, () -> helper.assertTrue(all(t, id).isEmpty() && !nether.isLoaded(BlockPos.containing(there)), "the land stays loaded"), () -> t.after(20, () -> {
				ServerPlayer again = TestHouse.joins(helper, t.owner.getGameProfile());
				helper.assertTrue(again.level() == nether && again.position().distanceTo(there) < 2, "they are elsewhere");
				t.until(200, () -> with(t, again, id), () -> {
					Elf found = with(t, again, id);
					helper.assertValueEqual(bag(found), bag, "its bag");
					helper.assertValueEqual(self(t, found), self, "itself");
					go(again, t.level(), yard(t));
					helper.assertValueEqual(bag(with(t, again, id)), bag, "its bag at home");
					finish(t, again);
				});
			}));
		});
	}

	/** It was too far away to come. Its land is unloaded, and is there again with everything when they come back for it. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 2400)
	public void leftInAnotherWorldItWaitsAndItsHouseholderKnowsWhere(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel end = world(t, Level.END);
		Vec3 there = floor(end, new BlockPos(3800, 80, 3000));
		Elf first = traveler(t);
		UUID id = first.getUUID();
		go(t.owner, t.level(), yard(t));
		t.after(5, () -> {
			List<Object> bag = bag(first);
			go(t.owner, end, there.add(-8, 0, 0));
			Elf elf = with(t, t.owner, id);
			elf.snapTo(there.x + 8, there.y, there.z);
			t.after(1, () -> {
				go(t.owner, t.level(), yard(t));
				helper.assertTrue(only(t, id) == elf, "it came from too far");
				t.until(1200, () -> helper.assertTrue(all(t, id).isEmpty(), "the land stays loaded"), () -> {
					toldOnce(t, t.owner, elf, "elf.waits_far_off");
					t.after(20, () -> {
						go(t.owner, end, there.add(6, 0, 0));
						t.until(200, () -> with(t, t.owner, id), () -> {
							Elf found = with(t, t.owner, id);
							helper.assertValueEqual(bag(found), bag, "its bag");
							helper.assertTrue(found.isHoused() && found.wish() == Wish.FOLLOW, "it forgot what it was told");
							finish(t, t.owner, found);
						});
					});
				});
			});
		});
	}

	/** Whoever has a home to go to does not have to be fetched, so nobody is told. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 1800)
	public void leftNearItsHomeItGoesBackToWorkAndSaysNothing(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		Vec3 there = floor(nether, new BlockPos(7000, 80, 5000));
		Elf elf = traveler(t);
		go(t.owner, t.level(), helper.absoluteVec(new Vec3(16.5, 1, 29.5)));
		elf.snapTo(yard(t));
		t.after(1, () -> {
			go(t.owner, nether, there);
			helper.assertTrue(only(t, elf.getUUID()) == elf && elf.level() == t.level(), "it came from too far");
			t.after(1400, () -> {
				helper.assertTrue(elf.wish() == Wish.WORK && elf.isAlive(), "it does not go home: " + elf.wish());
				helper.assertTrue(told(t.owner, elf).isEmpty(), "said for nothing: " + told(t.owner, elf));
				finish(t, t.owner);
			});
		});
	}

	/** At work it goes nowhere by itself, but it can be carried off. Then it waits, and is not without a nook. Below the End is no end of it either. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 600)
	public void carriedOffFromWorkItWaitsAndOutOfTheWorldItFallsHome(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel end = world(t, Level.END);
		Vec3 there = floor(end, new BlockPos(4200, 80, 3000));
		Elf elf = traveler(t);
		List<Object> bag = bag(elf);
		elf.wish(Wish.WORK);
		helper.assertTrue(!elf.canUsePortal(false) && t.wild(helper.absoluteVec(new Vec3(4.5, 1, 4.5))).canUsePortal(false), "who may step into portals");
		go(t.owner, end, there);
		helper.assertTrue(only(t, elf.getUUID()) == elf, "it left its work");
		Elf off = (Elf) elf.teleport(new TeleportTransition(end, there, Vec3.ZERO, 0, 0, Set.of(), TeleportTransition.PLACE_PORTAL_TICKET));
		t.after(40, () -> {
			helper.assertTrue(off.wish() == Wish.FOLLOW && off.isHoused() && off.isAbroad(), "far from its work it is at " + off.wish());
			helper.assertValueEqual(bag(off), bag, "its bag");
			off.setPos(there.x, end.getMinY() - 80, there.z);
			t.until(100, () -> helper.assertTrue(only(t, off.getUUID()).level() == t.level(), "it still falls"), () -> {
				Elf home = only(t, off.getUUID());
				helper.assertTrue(home.position().distanceTo(t.nook().inside()) < 4 && home.nook().isPresent(), "it is not at home but at " + home.position());
				helper.assertValueEqual(bag(home), bag, "its bag");
				helper.assertTrue(told(t.owner, home).stream().filter(said -> said.startsWith("vailor_household.elf.back_home")).count() == 1, "told: " + told(t.owner, home));
				finish(t, t.owner);
			});
		});
	}

	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 300)
	public void nobodyGoesOnTakingFromTheBagOfTheOneThatLeft(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		Vec3 there = floor(nether, new BlockPos(6200, 80, 5000));
		Elf elf = traveler(t);
		go(t.owner, t.level(), elf.position().add(0, 0, 3));
		t.after(2, () -> {
			List<Object> bag = bag(elf);
			t.use(elf, t.owner);
			helper.assertTrue(t.owner.containerMenu instanceof ElfMenu, "it shows nothing");
			go(t.owner, nether, there);
			Elf now = with(t, t.owner, elf.getUUID());
			helper.assertTrue(!(t.owner.containerMenu instanceof ElfMenu), "its old bag is still open");
			helper.assertValueEqual(bag(now), bag, "its bag");
			t.use(now, t.owner);
			helper.assertTrue(t.owner.containerMenu instanceof ElfMenu menu && menu.elf() == now, "it shows nothing over there");
			t.owner.closeContainer();
			finish(t, t.owner, now);
		});
	}

	/** Who has lost its nook on the way may be shown one there. What it carries was meant for chests at home, and there are others in the same places. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 400)
	public void itSettlesInAnotherWorldAndForgetsTheChestsOfTheFirst(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		ServerLevel nether = world(t, Level.NETHER);
		BlockPos middle = new BlockPos(6600, 80, 5000);
		Vec3 there = floor(nether, middle);
		Elf elf = traveler(t);
		List<Object> goods = bag(elf).subList(0, 9);
		helper.setBlock(TestHouse.NOOK, Blocks.AIR);
		go(t.owner, t.level(), yard(t));
		t.after(30, () -> {
			helper.assertTrue(!elf.isHoused(), "it lives in the air");
			go(t.owner, nether, there);
			Elf now = with(t, t.owner, elf.getUUID());
			nether.setBlockAndUpdate(middle.offset(0, 1, -4), HouseholdContent.NOOK.defaultBlockState());
			var nook = (NookBlockEntity) nether.getBlockEntity(middle.offset(0, 1, -4));
			t.until(100, () -> helper.assertTrue(nether.getEntity(now.getUUID()) == now, "still loading"), () -> {
				nook.belongTo(t.owner);
				helper.assertTrue(now.livesAt(nook) && !now.isAbroad() && now.wish() == Wish.WORK, "it does not settle");
				helper.assertValueEqual(bag(now).subList(0, 9), goods, "its bag");
				helper.assertTrue(now.bag().loads().stream().allMatch(load -> load.back() == null && load.to() == null), "it would put things away in the wrong world");
				nether.setBlockAndUpdate(middle.offset(0, 1, -4), Blocks.AIR.defaultBlockState());
				finish(t, t.owner, now);
			});
		});
	}

	/** Version 2 did not write down which world a nook is in. */
	@GameTest(structure = TestHouse.YARD, environment = TestHouse.NIGHT, padding = TestHouse.APART, skyAccess = true, maxTicks = 700)
	public void anElfOfVersionTwoStillKnowsItsNook(GameTestHelper helper) {
		TestHouse t = new TestHouse(helper);
		Elf elf = traveler(t);
		elf.wish(Wish.WORK);
		List<Object> bag = bag(elf);
		Elf again = t.reload(elf, saved -> {
			helper.assertTrue(saved.contains("nook_world") && saved.contains("comfort"), "the test is out of date");
			saved.remove("nook_world");
			saved.remove("comfort");
		});
		helper.assertTrue(again.livesAt(t.nook()) && !again.isAbroad() && again.wish() == Wish.WORK, "it has lost its nook");
		helper.assertValueEqual(bag(again), bag, "its bag");
		t.until(600, () -> t.mustHold(STORE, Items.COAL, 9), t::finish);
	}
}
