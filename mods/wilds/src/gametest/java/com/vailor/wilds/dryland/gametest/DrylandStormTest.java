package com.vailor.wilds.dryland.gametest;

import static com.vailor.wilds.dryland.gametest.DrylandTest.check;

import com.vailor.wilds.dryland.domain.Sandstorm;
import com.vailor.wilds.dryland.domain.Sandstorm.Phase;
import com.vailor.wilds.dryland.infrastructure.Sandstorms;
import com.vailor.wilds.infrastructure.desert.DesertAnimals;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.LevelResource;

/** The weather itself. All in one test, because the game rule is the same for the whole server. */
public final class DrylandStormTest {
	private static int run(ServerLevel level, String command) {
		var server = level.getServer();
		int[] result = new int[1];
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(level).withSuppressedOutput()
				.withCallback((success, value) -> result[0] = value), command);
		return result[0];
	}

	private static Phase phase(ServerLevel level) {
		return Sandstorms.in(level).phaseAt(level.getGameTime());
	}

	@GameTest(environment = "vailor_wilds_test:day", maxTicks = 200)
	public void aStormComesBlowsEndsAndIsSaved(GameTestHelper helper) {
		DryPlaces dry = DryPlaces.of(helper);
		ServerLevel level = dry.level();
		BlockPos desert = dry.find(1, 16, 0, b -> b.is(Biomes.DESERT)).getFirst();
		BlockPos plains = dry.find(1, 16, 0, b -> b.is(Biomes.PLAINS)).getFirst();
		var lizard = DesertAnimals.LIZARD.create(level, EntitySpawnReason.COMMAND);
		Sandstorms.set(level, null);
		helper.startSequence().thenIdle(3).thenExecute(() -> {
			check(helper, phase(level) == Phase.FAR_OFF, "no storm planned");
			long wait = Sandstorms.in(level).begins() - level.getGameTime();
			check(helper, wait > Sandstorm.SOONEST - 10 && wait <= Sandstorm.LATEST, "it comes in " + wait + " ticks");
			check(helper, Sandstorms.strengthIn(level) == 0, "it blows already");

			check(helper, run(level, "sandstorm start 60") == 1, "the command failed");
			check(helper, phase(level) == Phase.COMING, "not announced but " + phase(level));
			check(helper, run(level, "sandstorm query") == 0, "it blows before it begins");
		}).thenIdle(5).thenExecute(() -> {
			long now = level.getGameTime();
			Sandstorm full = new Sandstorm(now - 1000, 5000);
			Sandstorms.set(level, full);
			check(helper, Sandstorms.strengthIn(level) == 1 && run(level, "sandstorm query") == 1, "it does not blow");
			lizard.setPos(desert.getX(), desert.getY(), desert.getZ());
			check(helper, Sandstorms.drivesToShelter(level, desert) && !lizard.isActiveNow(), "a lizard stays out in it");
			lizard.setPos(plains.getX(), plains.getY(), plains.getZ());
			check(helper, !Sandstorms.drivesToShelter(level, plains) && lizard.isActiveNow(), "it blows over the plains");

			level.save(null, true, false);
			CompoundTag saved = saved(level);
			check(helper, saved != null && saved.getLongOr("begins", 0) == full.begins() && saved.getIntOr("lasts", 0) == full.lasts(), "saved as " + saved);

			run(level, "sandstorm stop");
			check(helper, phase(level) == Phase.BLOWING && Sandstorms.in(level).phaseAt(now + 310) == Phase.OVER, "it does not die down");
			Sandstorms.set(level, new Sandstorm(now - 6000, 5000));
		}).thenIdle(3).thenExecute(() -> {
			check(helper, phase(level) == Phase.FAR_OFF, "over, but no new one is planned");
			Sandstorms.set(level, new Sandstorm(level.getGameTime() - 1000, 5000));
			level.getGameRules().set(Sandstorms.RULE, false, level.getServer());
		}).thenIdle(3).thenExecute(() -> {
			check(helper, Sandstorms.in(level) == null && Sandstorms.strengthIn(level) == 0, "the rule does not stop it");
			check(helper, run(level, "sandstorm start") == 0 && Sandstorms.in(level) == null, "the command goes round the rule");
			level.getGameRules().set(Sandstorms.RULE, true, level.getServer());
			CalmSkies.calm(level.getServer().overworld());
		}).thenIdle(3).thenExecute(() -> check(helper, phase(level) == Phase.FAR_OFF, "the rule does not bring them back")).thenSucceed();
	}

	/** Reads the storm of that dimension out of the files of the world. */
	private static CompoundTag saved(ServerLevel level) {
		level.getDataStorage().saveAndJoin();
		Path world = level.getServer().getWorldPath(LevelResource.ROOT);
		try (Stream<Path> files = Files.walk(world)) {
			List<Path> found = files.filter(f -> f.toString().contains("real") && f.getFileName().toString().endsWith(".dat")).toList();
			for (Path file : found) {
				CompoundTag storm = find(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
				if (storm != null) {
					return storm;
				}
			}
			return null;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static CompoundTag find(CompoundTag tag) {
		for (String key : tag.keySet()) {
			if (tag.get(key) instanceof CompoundTag inner) {
				CompoundTag storm = key.equals("vailor_wilds:sandstorm") ? inner : find(inner);
				if (storm != null) {
					return storm;
				}
			}
		}
		return null;
	}
}
