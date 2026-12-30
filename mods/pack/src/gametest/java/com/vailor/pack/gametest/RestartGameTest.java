package com.vailor.pack.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.pack.gametest.LoadGameTest.Home;
import com.vailor.pack.gametest.RealWorld.Walker;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.TagValueOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The server stops and starts again, and everybody is still there with all that was theirs. Two runs, one after the other:
 * {@code -Ptests='restart_game_test_first*'}, then {@code -Ptests='restart_game_test_then*'}. A test server makes a new world every time,
 * so the first run puts its saved world by, and the second lays it back before any land is loaded.
 */
public class RestartGameTest {
	private static final Logger LOG = LoggerFactory.getLogger("Restart");
	private static final Path KEPT = Path.of(System.getProperty("java.io.tmpdir"), "vailor-restart");
	private static final UUID OWNER = UUID.nameUUIDFromBytes("restart".getBytes());
	/** What has to be the very same afterwards. Where somebody stands and how hungry it is may change. */
	private static final Set<String> THEIRS = Set.of("CustomName", "PersistenceRequired", "owner", "owner_name", "shackles", "nook", "housed", "slips", "bag", "looks", "wish", "picks_up",
			"parents", "Owner", "Sitting", "Trust", "Collar", "Variant", "equipment",
			"order", "leads", "golem_home", "bundle", "fabric:attachments");
	private static List<Entity> everybody = List.of();

	static {
		if (RealWorld.isAskedFor("restart_game_test_first")) {
			RealWorld.beginsAnew();
			ServerLifecycleEvents.SERVER_STOPPING.register(server -> writeDown(server));
			ServerLifecycleEvents.SERVER_STOPPED.register(server -> copy(server.getWorldPath(LevelResource.ROOT), KEPT.resolve("world")));
		} else if (RealWorld.isAskedFor("restart_game_test_then")) {
			ServerLifecycleEvents.SERVER_STARTING.register(server -> {
				RealWorld.clear(server);
				copy(KEPT.resolve("world"), server.getWorldPath(LevelResource.ROOT));
			});
			ServerLifecycleEvents.SERVER_STARTED.register(server -> ((ServerLevelData) server.overworld().getLevelData()).setGameTime(read().getLongOr("time", 0)));
		}
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = 2000)
	public void firstEverybodySettles(GameTestHelper helper) {
		if (!RealWorld.isAskedFor("restart")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		BlockPos place = RealWorld.stretches(level, biome -> biome.is(Biomes.PLAINS), 96, 1).getFirst();
		Walker owner = Walker.join(level, place, "settler", OWNER);
		Home home = new Home(helper, level, owner, place);
		home.wallIn();
		home.fillStores();
		int number = 0;
		for (Entity one : home.movedIn) {
			if (number++ % 3 == 0) {
				one.setCustomName(Component.literal("Nr " + number));
			}
		}
		List<Entity> guests = guests(level, home.store.offset(0, 0, -5));
		helper.runAfterDelay(1200, () -> {
			LOG.info("RESTART before: {}", home.fates());
			helper.assertTrue(home.elves() == 6 && home.pets() == 30, "before the stop: " + home.fates());
			guests.forEach(one -> helper.assertTrue(one.isAlive(), "lost before the stop: " + one + " " + (one instanceof LivingEntity it ? it.getLastDamageSource() : "")));
			everybody = Stream.concat(home.movedIn.stream(), guests.stream()).toList();
			// Nobody leaves: the server stops with a player at home, which is when most are awake.
			helper.succeed();
		});
	}

	/** Golems of the owner and wild allays that were given something, as far as their mods are here. */
	private static List<Entity> guests(ServerLevel level, BlockPos place) {
		List<Entity> guests = new ArrayList<>();
		for (String what : new String[] {"stonewake:hay_golem REST", "stonewake:clay_golem FOLLOW", "stonewake:mossy_golem FOLLOW", "stonewake:amethyst_golem REST", "stonewake:obsidian_golem FOLLOW",
				"refrain:green", "refrain:red", "refrain:orange", "refrain:pink", "refrain:yellow"}) {
			String mod = what.substring(0, what.indexOf(':')), name = what.substring(what.indexOf(':') + 1);
			if (!FabricLoader.getInstance().isModLoaded("vailor_" + mod)) {
				continue;
			}
			CompoundTag tag;
			try {
				tag = TagParser.parseCompoundFully(mod.equals("stonewake")
						? "{id:\"vailor_stonewake:%s\",order:\"%s\"}".formatted((Object[]) name.split(" "))
						: "{id:\"minecraft:allay\",\"fabric:attachments\":{\"vailor_refrain:color\":\"%s\"},equipment:{mainhand:{id:\"minecraft:cookie\",count:1}},PersistenceRequired:1b}".formatted(name));
			} catch (CommandSyntaxException e) {
				throw new IllegalStateException(e);
			}
			if (mod.equals("stonewake")) {
				tag.store("Owner", UUIDUtil.CODEC, OWNER);
			}
			int number = guests.size();
			Entity one = EntityType.loadEntityRecursive(tag, level, new EntitySpawnRequest(EntitySpawnReason.COMMAND, false), it -> {
				it.snapTo(place.getX() + number % 5 - 1.5, place.getY(), place.getZ() + number / 5 - 0.5, 0, 0);
				return it;
			});
			level.addFreshEntityWithPassengers(one);
			guests.add(one);
		}
		return guests;
	}

	@GameTest(environment = "vailor_pack_test:living_world", maxTicks = 1200)
	public void thenEverybodyIsStillThere(GameTestHelper helper) throws IOException {
		if (!RealWorld.isAskedFor("restart")) {
			helper.succeed();
			return;
		}
		ServerLevel level = RealWorld.of(helper);
		CompoundTag before = read(), people = before.getCompoundOrEmpty("people");
		// A world of an older version has only the 36 of the home.
		LOG.info("RESTART written down: {}", people.size());
		helper.assertTrue(people.size() >= 36, "written down: " + people.size());
		long loaded = people.keySet().stream().filter(id -> !people.getCompoundOrEmpty(id).getListOrEmpty("bag").isEmpty()).count();
		helper.assertValueEqual((int) loaded, 6, "elves that carried something at the stop");
		Walker owner = Walker.join(level, BlockPos.of(before.getLongOr("place", 0)), "settler", OWNER);
		TreeMap<String, String> changed = new TreeMap<>();
		Set<String> missing = new TreeSet<>(people.keySet());
		helper.onEachTick(() -> {
			for (String id : new ArrayList<>(missing)) {
				Entity found = level.getEntity(UUID.fromString(id));
				if (found != null) {
					missing.remove(id);
					compare(people.getCompoundOrEmpty(id), save(found), changed);
				}
			}
		});
		helper.runAfterDelay(1000, () -> {
			LOG.info("RESTART found {} of {}; changed: {}", people.size() - missing.size(), people.size(), changed);
			missing.forEach(id -> LOG.info("RESTART missing: {}", people.getCompoundOrEmpty(id)));
			long still = level.getEntitiesOfClass(Entity.class, owner.getBoundingBox().inflate(100), one -> people.contains(one.getStringUUID())).size();
			owner.leave();
			helper.assertTrue(missing.isEmpty(), missing.size() + " did not come back");
			List<String> lost = changed.keySet().stream().filter(what -> THEIRS.contains(what.substring(what.indexOf(' ') + 1))).map(what -> what + " " + changed.get(what)).toList();
			helper.assertTrue(lost.isEmpty(), "not what it was: " + lost);
			helper.assertValueEqual((int) still, people.size(), "of them there after fifty seconds");
			helper.succeed();
		});
	}

	private static void compare(CompoundTag before, CompoundTag after, TreeMap<String, String> changed) {
		Set<String> keys = new TreeSet<>(before.keySet());
		keys.addAll(after.keySet());
		for (String key : keys) {
			if (!String.valueOf(before.get(key)).equals(String.valueOf(after.get(key)))) {
				changed.put(before.getStringOr("id", "?").replaceAll(".*:", "") + " " + key, before.get(key) + " -> " + after.get(key));
			}
		}
	}

	private static CompoundTag save(Entity entity) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, entity.registryAccess());
		entity.save(output);
		return output.buildResult();
	}

	private static void writeDown(MinecraftServer server) {
		CompoundTag all = new CompoundTag(), people = new CompoundTag();
		for (int i = 0; i < everybody.size(); i++) {
			if (everybody.get(i) instanceof Elf elf) {
				elf.bag().add(new ItemStack(Items.DIAMOND, i + 1), null, null);
			} else if (everybody.get(i) instanceof Mob pet && pet.canUseSlot(EquipmentSlot.SADDLE)) {
				pet.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
			}
		}
		everybody.forEach(one -> people.put(one.getStringUUID(), save(one)));
		all.put("people", people);
		all.putLong("time", server.overworld().getGameTime());
		if (!everybody.isEmpty()) {
			all.putLong("place", ((Elf) everybody.getFirst()).blockPosition().asLong());
		}
		try {
			Files.createDirectories(KEPT);
			NbtIo.writeCompressed(all, KEPT.resolve("people.nbt"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static CompoundTag read() {
		try {
			return NbtIo.readCompressed(KEPT.resolve("people.nbt"), NbtAccounter.unlimitedHeap());
		} catch (IOException e) {
			throw new UncheckedIOException("the first run has to come first", e);
		}
	}

	private static void copy(Path from, Path to) {
		try (var files = Files.walk(from)) {
			for (Path file : (Iterable<Path>) files::iterator) {
				Path goal = to.resolve(from.relativize(file).toString());
				String name = file.getFileName().toString();
				if (Files.isDirectory(file)) {
					Files.createDirectories(goal);
				} else if (!name.startsWith("level.dat") && !name.equals("session.lock")) {
					Files.copy(file, goal, StandardCopyOption.REPLACE_EXISTING);
				}
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
