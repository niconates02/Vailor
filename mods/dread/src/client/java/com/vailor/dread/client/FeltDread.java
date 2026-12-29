package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.Phantoms;
import com.vailor.dread.domain.Unease;
import com.vailor.dread.infrastructure.DreadSounds;
import com.vailor.dread.infrastructure.PlayerDread;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the player's own dread does to what they see and hear. Only on their own screen; the rules are in {@link Unease} and {@link Phantoms}. */
public final class FeltDread {
	private static final Identifier EDGES = DreadMod.id("textures/misc/dread_edges.png");
	/** From nothing to all of it in ten seconds, so that nothing ever comes or goes at once. */
	private static final float STEP = 0.005F;
	private static final int BETWEEN_HALVES = 5;
	private static final int BETWEEN_BREATHS = 100;
	private static final int BREATH_TAKES = 15;
	/** The puff's picture: its stages side by side. */
	private static final int PUFFS = 5;
	private static final int PUFF_WIDTH = 32;
	private static final int PUFF_HEIGHT = 20;
	private static final Identifier BREATH = DreadMod.id("textures/misc/dread_breath.png");
	private static final Identifier[] FROST = IntStream.range(0, Unease.FROST_RINGS)
			.mapToObj(ring -> DreadMod.id("textures/misc/dread_frost_" + ring + ".png")).toArray(Identifier[]::new);
	/** How much the edges move with the heart, at most. */
	private static final float PULSE = 0.18F;
	private static final double OWN_SOUND = 2.5;

	private static final Phantoms PHANTOMS = new Phantoms();
	private static final RandomSource RANDOM = RandomSource.create();
	private static float edges;
	private static float edgesBefore;
	private static int untilBeat;
	private static int sinceBeat = Integer.MAX_VALUE / 2;
	private static int breathing;
	private static @Nullable Identifier lastOwnSound;

	private FeltDread() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(FeltDread::tick);
		ClientLifecycleEvents.CLIENT_STARTED.register(game ->
				game.getSoundManager().addListener((sound, event, range, loaded) -> remember(game, sound)));
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, DreadMod.id("dread_edges"), FeltDread::drawEdges);
	}

	private static void tick(Minecraft game) {
		LocalPlayer player = game.player;
		if (player == null || game.level == null) {
			edges = edgesBefore = 0;
			breathing = 0;
			lastOwnSound = null;
			return;
		}
		if (game.isPaused()) {
			return;
		}
		Unease unease = new Unease(PlayerDread.of(player), FeelingOption.chosen());
		edgesBefore = edges;
		edges = Mth.approach(edges, (float) unease.edges(), STEP);
		sinceBeat++;
		if (!player.isAlive() || player.isSleeping()) {
			breathing = 0;
			return;
		}
		beat(game, unease);
		breathe(player, unease);
		PHANTOMS.tick(unease.hearsThings(), RANDOM::nextDouble).ifPresent(phantom -> hear(game, player, phantom));
	}

	private static void beat(Minecraft game, Unease unease) {
		float volume = (float) unease.heartbeat();
		if (--untilBeat > 0 || volume <= 0) {
			return;
		}
		untilBeat = unease.ticksBetweenBeats();
		sinceBeat = 0;
		game.getSoundManager().play(inside(volume, 1));
		game.getSoundManager().playDelayed(inside(volume * 0.7F, 0.86F), BETWEEN_HALVES);
	}

	private static SoundInstance inside(float volume, float pitch) {
		return new SimpleSoundInstance(DreadSounds.HEARTBEAT.location(), SoundSource.AMBIENT, volume, pitch, RANDOM, false, 0,
				SoundInstance.Attenuation.NONE, 0, 0, 0, true);
	}

	/** The first one as soon as there is any. */
	private static void breathe(LocalPlayer player, Unease unease) {
		breathing = unease.seesBreath() && !player.isUnderWater() ? breathing + 1 : 0;
	}

	/** Below the crosshair and above the hearts, down and to the side. Not a particle: those are large and solid so close to the eye. */
	private static void drawBreath(GuiGraphicsExtractor graphics, float partialTick) {
		if (breathing == 0 || !Minecraft.getInstance().options.getCameraType().isFirstPerson()) {
			return;
		}
		float age = (breathing - 1) % BETWEEN_BREATHS + partialTick;
		if (age >= BREATH_TAKES) {
			return;
		}
		float gone = age / BREATH_TAKES;
		// To the left once, to the right the next time.
		int side = (breathing - 1) / BETWEEN_BREATHS % 2 == 0 ? 1 : -1;
		int x = graphics.guiWidth() / 2 - PUFF_WIDTH / 2 + side * Math.round(6 + 26 * gone);
		int y = graphics.guiHeight() - 82 + Math.round(12 * gone);
		int stage = Math.min(PUFFS - 1, (int) (gone * PUFFS));
		int alpha = Math.round(255 * Math.min(1, Math.min(age / 2, (BREATH_TAKES - age) / 4)));
		if (alpha > 0) {
			graphics.blit(GuiPipeline.TEXTURED, BREATH, x, y, stage * PUFF_WIDTH, 0, PUFF_WIDTH, PUFF_HEIGHT, PUFF_WIDTH * PUFFS, 32, alpha << 24 | 0xFFFFFF);
		}
	}

	/** Always behind them, and never close enough to be a blow. */
	private static void hear(Minecraft game, LocalPlayer player, Phantoms.Phantom phantom) {
		float away = 180 + (RANDOM.nextFloat() - 0.5F) * 80;
		Vec3 behind = player.position().add(Vec3.directionFromRotation(0, player.getYRot() + away).scale(phantom == Phantoms.Phantom.DOOR ? 11 : 4));
		switch (phantom) {
			case STEP -> {
				BlockSoundSet ground = player.level().getBlockState(player.getOnPos()).getSounds(player.level());
				ground.stepSound().ifPresent(step ->
						play(game, step.value().location(), SoundSource.PLAYERS, ground.volume() * 0.4F, ground.pitch() * 0.9F, behind));
			}
			case DOOR -> play(game, SoundEvents.WOODEN_DOOR_CLOSE.location(), SoundSource.BLOCKS, 0.6F, 0.9F, behind);
			case ECHO -> {
				if (lastOwnSound != null) {
					play(game, lastOwnSound, SoundSource.BLOCKS, 0.4F, 0.85F, behind);
				}
			}
		}
	}

	private static void play(Minecraft game, Identifier sound, SoundSource source, float volume, float pitch, Vec3 at) {
		game.getSoundManager().play(new SimpleSoundInstance(sound, source, volume, pitch, RANDOM, false, 0,
				SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false));
	}

	/** Only the game's own, and only what is set down, broken or stepped on: a blow on wood could be taken for a knock. */
	private static void remember(Minecraft game, SoundInstance sound) {
		Identifier id = sound.getIdentifier();
		String path = id.getPath();
		if (game.player != null && !sound.isRelative() && id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE) && path.startsWith("block.")
				&& (path.endsWith(".place") || path.endsWith(".break") || path.endsWith(".step"))
				&& game.player.distanceToSqr(sound.getX(), sound.getY(), sound.getZ()) < OWN_SOUND * OWN_SOUND) {
			lastOwnSound = id;
		}
	}

	private static void drawEdges(GuiGraphicsExtractor graphics) {
		Minecraft game = Minecraft.getInstance();
		float partialTick = game.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		drawBreath(graphics, partialTick);
		float shade = Mth.lerp(partialTick, edgesBefore, edges);
		if (shade <= 0.01F) {
			return;
		}
		// The game's own slider for pulsing darkness holds for this as well.
		float swell = PULSE * game.options.darknessEffectScale().get().floatValue() * Math.max(0, 1 - sinceBeat / 14F);
		int alpha = Math.round(255 * shade * (1 - PULSE + swell));
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		graphics.blit(GuiPipeline.TEXTURED, EDGES, 0, 0, 0, 0, width, height, width, height, alpha << 24 | 0xFFFFFF);
		// It reaches in by a pixel or two with each beat.
		int out = Math.round(2 * (1 - swell / PULSE));
		for (int ring = 0; ring < FROST.length; ring++) {
			int here = (int) Math.round(255 * Unease.frost(shade, ring) * (1 - PULSE + swell));
			if (here > 0) {
				graphics.blit(GuiPipeline.TEXTURED, FROST[ring], -out, -out, 0, 0, width + 2 * out, height + 2 * out, width + 2 * out, height + 2 * out,
						here << 24 | 0xFFFFFF);
			}
		}
	}
}
