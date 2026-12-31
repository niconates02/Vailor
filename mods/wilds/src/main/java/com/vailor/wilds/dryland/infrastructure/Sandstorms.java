package com.vailor.wilds.dryland.infrastructure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.wilds.WildsMod;
import com.vailor.wilds.dryland.domain.Sandstorm;
import com.vailor.wilds.dryland.domain.Sandstorm.Phase;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import org.jspecify.annotations.Nullable;

/**
 * Keeps the next sandstorm of each dimension with the dimension: it is saved there, and Fabric tells every player who
 * is in it. Nothing is counted down; server and players read the storm off the time of the world.
 */
public final class Sandstorms {
	public static final GameRule<Boolean> RULE = GameRuleBuilder.forBoolean(true).category(GameRuleCategory.UPDATES)
			.buildAndRegister(id("sandstorms"));
	public static final TagKey<Biome> BIOMES = TagKey.create(Registries.BIOME, id("sandstorms"));
	public static final SoundEvent WIND = Registry.register(BuiltInRegistries.SOUND_EVENT, id("weather.sandstorm"),
			SoundEvent.createVariableRangeEvent(id("weather.sandstorm")));
	public static final SimpleParticleType GRAIN = Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("sand_grain"), FabricParticleTypes.simple());
	public static final SimpleParticleType WISP = Registry.register(BuiltInRegistries.PARTICLE_TYPE, id("sand_wisp"), FabricParticleTypes.simple());

	private static final Codec<Sandstorm> CODEC = RecordCodecBuilder.create(fields -> fields.group(
			Codec.LONG.fieldOf("begins").forGetter(Sandstorm::begins),
			Codec.INT.fieldOf("lasts").forGetter(Sandstorm::lasts)
	).apply(fields, Sandstorm::new));
	private static final AttachmentType<Sandstorm> STORM = AttachmentRegistry.create(id("sandstorm"), builder -> builder
			.persistent(CODEC)
			.syncWith(StreamCodec.composite(ByteBufCodecs.VAR_LONG, Sandstorm::begins, ByteBufCodecs.VAR_INT, Sandstorm::lasts, Sandstorm::new),
					AttachmentSyncPredicate.all()));

	private Sandstorms() {
	}

	static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(Sandstorms::tick);
		CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> dispatcher.register(Commands.literal("sandstorm")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.literal("start").executes(c -> start(c.getSource(), 240))
						.then(Commands.argument("seconds", IntegerArgument.integer(15, Sandstorm.LONGEST / 20))
								.executes(c -> start(c.getSource(), IntegerArgument.getInteger(c, "seconds")))))
				.then(Commands.literal("stop").executes(c -> stop(c.getSource())))
				.then(Commands.literal("query").executes(c -> query(c.getSource())))));
	}

	public static @Nullable Sandstorm in(Level level) {
		return level.getAttached(STORM);
	}

	public static void set(ServerLevel level, @Nullable Sandstorm storm) {
		if (storm == null) {
			level.removeAttached(STORM);
		} else {
			level.setAttached(STORM, storm);
		}
	}

	/** From 0, calm, to 1, as strong as it gets, for the dimension as a whole. */
	public static float strengthIn(Level level) {
		Sandstorm storm = in(level);
		return storm == null ? 0 : storm.strengthAt(level.getGameTime());
	}

	/** Whether animals there want to lie down until it is over. */
	public static boolean drivesToShelter(Level level, BlockPos pos) {
		return strengthIn(level) > 0 && level.getBiome(pos).is(BIOMES);
	}

	/** Dimensions without a sky have no weather. */
	private static void tick(ServerLevel level) {
		if (!level.dimensionType().hasSkyLight()) {
			return;
		}
		Sandstorm storm = in(level);
		long now = level.getGameTime();
		if (!level.getGameRules().get(RULE)) {
			if (storm != null) {
				set(level, null);
			}
		} else if (storm == null || storm.phaseAt(now) == Phase.OVER) {
			set(level, Sandstorm.next(now, level.getRandom()::nextInt));
		}
	}

	private static int start(CommandSourceStack source, int seconds) {
		ServerLevel level = source.getLevel();
		if (!level.getGameRules().get(RULE)) {
			source.sendFailure(Component.translatable("commands.vailor.sandstorm.off"));
			return 0;
		}
		set(level, Sandstorm.called(level.getGameTime(), seconds * 20));
		source.sendSuccess(() -> Component.translatable("commands.vailor.sandstorm.called"), true);
		return 1;
	}

	private static int stop(CommandSourceStack source) {
		ServerLevel level = source.getLevel();
		Sandstorm storm = in(level);
		long now = level.getGameTime();
		if (storm != null) {
			set(level, storm.phaseAt(now) == Phase.BLOWING ? storm.settling(now) : Sandstorm.next(now, level.getRandom()::nextInt));
		}
		source.sendSuccess(() -> Component.translatable("commands.vailor.sandstorm.stopped"), true);
		return 1;
	}

	private static int query(CommandSourceStack source) {
		ServerLevel level = source.getLevel();
		Sandstorm storm = in(level);
		if (storm == null) {
			source.sendSuccess(() -> Component.translatable("commands.vailor.sandstorm.off"), false);
			return 0;
		}
		long now = level.getGameTime();
		source.sendSuccess(() -> switch (storm.phaseAt(now)) {
			case FAR_OFF, OVER -> Component.translatable("commands.vailor.sandstorm.far", Math.max(1, (storm.begins() - now) / 1200));
			case COMING -> Component.translatable("commands.vailor.sandstorm.coming");
			case BLOWING -> Component.translatable("commands.vailor.sandstorm.blowing", (storm.begins() + storm.lasts() - now) / 20);
		}, false);
		return storm.phaseAt(now) == Phase.BLOWING ? 1 : 0;
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(WildsMod.MOD_ID, path);
	}
}
