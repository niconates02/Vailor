package com.vailor.core;

import com.vailor.core.event.DomainEventBus;
import com.vailor.core.game.Journeys;
import com.vailor.core.published.Sanctuaries;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CoreMod implements ModInitializer {
	public static final String MOD_ID = "vailor_core";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	private static final DomainEventBus BUS =
			new DomainEventBus(e -> LOGGER.error("Domain event handler failed", e));

	private static final Sanctuaries SANCTUARIES = new Sanctuaries();
	private static volatile @Nullable MinecraftServer server;

	/** The one bus every context publishes to and subscribes on. */
	public static DomainEventBus bus() {
		return BUS;
	}

	/** Every protected place, whichever context protects it. */
	public static Sanctuaries sanctuaries() {
		return SANCTUARIES;
	}

	/** The running server. Empty on the title screen and while connected to someone else's. */
	public static Optional<MinecraftServer> server() {
		return Optional.ofNullable(server);
	}

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(starting -> server = starting);
		ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> server = null);
		Journeys.register();
		LOGGER.info("Vailor core ready");
	}
}
