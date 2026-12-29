package com.vailor.pack.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What a tick costs and for whom, who lives there and how much memory is held. Other programs on the computer make it slower. */
public final class Meter {
	private static final Logger LOG = LoggerFactory.getLogger("Meter");
	private static final List<Double> TICKS = new ArrayList<>();
	/** Whose turn it is in the tick, or null between them. Set by a mixin. */
	public static volatile EntityType<?> turn;
	private static long began;
	private static Sampler sampler;

	static {
		ServerTickEvents.START_SERVER_TICK.register(server -> began = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (sampler != null) {
				TICKS.add((System.nanoTime() - began) / 1e6);
			}
		});
	}

	private Meter() {
	}

	/** On the server's own thread. */
	static void start() {
		TICKS.clear();
		sampler = new Sampler(Thread.currentThread());
		sampler.start();
	}

	static void stop() {
		sampler.running = false;
		report(sampler);
		sampler = null;
	}

	static long memory() {
		for (int i = 0; i < 3; i++) {
			System.gc();
		}
		Runtime runtime = Runtime.getRuntime();
		return (runtime.totalMemory() - runtime.freeMemory()) >> 20;
	}

	/** By mod and by kind of life, then every kind there is. */
	static String creatures(ServerLevel level) {
		Map<String, Integer> lives = new TreeMap<>();
		Map<String, Integer> kinds = new TreeMap<>();
		int all = 0;
		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof Mob) {
				all++;
				var id = EntityType.getKey(entity.getType());
				lives.merge(id.getNamespace().replace("vailor_", "") + " " + entity.getType().getCategory().getName(), 1, Integer::sum);
				kinds.merge(id.toString().replace("vailor_", "").replace("minecraft:", ""), 1, Integer::sum);
			}
		}
		return all + " creatures, " + lives + " | " + kinds;
	}

	private static void report(Sampler sampler) {
		double[] sorted = TICKS.stream().mapToDouble(Double::doubleValue).sorted().toArray();
		double mean = Arrays.stream(sorted).average().orElseThrow();
		LOG.info("METER {} ticks: mean {} ms, half under {}, 95% under {}, 99% under {}, worst {}, over 50 ms {}", sorted.length, ms(mean), ms(sorted[sorted.length / 2]),
				ms(sorted[sorted.length * 95 / 100]), ms(sorted[sorted.length * 99 / 100]), ms(sorted[sorted.length - 1]), Arrays.stream(sorted).filter(t -> t > 50).count());
		double each = mean / sampler.samples;
		print("whose code", sampler.owners, each, 12);
		print("whose turn, by mod", sampler.turns, each, 12);
		print("whose turn, by kind", sampler.kinds, each, 40);
		print("what for", sampler.deeds, each, 60);
	}

	private static void print(String title, Map<String, Integer> samples, double each, int most) {
		samples.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed()).limit(most)
				.forEach(line -> LOG.info("METER {}: {} {} ms a tick", title, line.getKey(), ms(each * line.getValue())));
	}

	private static String ms(double time) {
		return String.format("%.3f", time);
	}

	/** Looks at the server's own thread every few milliseconds. */
	private static final class Sampler extends Thread {
		private final Thread server;
		/** The mod whose code was called last. */
		private final Map<String, Integer> owners = new ConcurrentHashMap<>();
		/** The mod, or the kind, that was having its turn: the game's own work for it is in this too. */
		private final Map<String, Integer> turns = new ConcurrentHashMap<>();
		private final Map<String, Integer> kinds = new ConcurrentHashMap<>();
		private final Map<String, Integer> deeds = new ConcurrentHashMap<>();
		private volatile boolean running = true;
		private volatile int samples;

		private Sampler(Thread server) {
			super("sampler");
			setDaemon(true);
			this.server = server;
		}

		@Override
		public void run() {
			while (running) {
				look(server.getStackTrace(), turn);
				try {
					Thread.sleep(3);
				} catch (InterruptedException e) {
					return;
				}
			}
		}

		private void look(StackTraceElement[] stack, EntityType<?> turn) {
			boolean inTick = false;
			String ours = null, goal = null, kindOfWork = "";
			for (StackTraceElement frame : stack) {
				String name = frame.getClassName();
				String shortName = name.substring(name.lastIndexOf('.') + 1);
				inTick |= frame.getMethodName().equals("tickServer");
				if (ours == null && name.startsWith("com.vailor.") && !name.startsWith("com.vailor.pack.")) {
					ours = name.split("\\.")[2] + " " + shortName + "." + frame.getMethodName();
				}
				if (goal == null && shortName.endsWith("Goal")) {
					goal = shortName;
				}
				if (shortName.equals("PathFinder")) {
					kindOfWork = " (path search)";
				} else if (kindOfWork.isEmpty() && (shortName.startsWith("EntitySection") || shortName.startsWith("LevelEntityGetter"))) {
					kindOfWork = " (looks for others)";
				}
			}
			if (!inTick) {
				return;
			}
			samples++;
			owners.merge(ours == null ? "the game" : ours.substring(0, ours.indexOf(' ')), 1, Integer::sum);
			var id = turn == null ? null : EntityType.getKey(turn);
			turns.merge(id == null ? "nobody" : id.getNamespace(), 1, Integer::sum);
			kinds.merge(id == null ? "nobody" : id.toString(), 1, Integer::sum);
			// Only from the stack: by the time the turn is read, it may be the next one's.
			if (ours != null) {
				deeds.merge((goal == null ? ours : ours.substring(0, ours.indexOf(' ') + 1) + goal) + kindOfWork, 1, Integer::sum);
			}
		}
	}
}
