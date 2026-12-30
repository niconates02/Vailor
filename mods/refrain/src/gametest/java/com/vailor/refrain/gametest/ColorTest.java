package com.vailor.refrain.gametest;

import static com.vailor.refrain.gametest.Scene.check;

import com.vailor.refrain.domain.Color;
import com.vailor.refrain.infrastructure.Colors;
import com.vailor.refrain.infrastructure.Eggs;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.context.PacketContext;
import net.fabricmc.fabric.impl.attachment.sync.AttachmentSync;
import net.fabricmc.fabric.impl.attachment.sync.clientbound.ClientboundAttachmentSyncPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ServerboundPickItemFromEntityPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The color itself: kept, seen, passed on, named and asked for. */
public final class ColorTest {
	private static final Vec3 HERE = new Vec3(4.5, 3, 4.5);

	private static Allay allay(GameTestHelper helper, Color color) {
		return Scene.allay(helper.getLevel(), helper.absoluteVec(HERE), color);
	}

	@GameTest
	public void isSavedInTheGamesOwnAllay(GameTestHelper helper) {
		for (Color color : Color.values()) {
			Allay allay = allay(helper, color);
			CompoundTag tag = Scene.save(allay);
			allay.discard();
			helper.assertValueEqual(tag.getCompoundOrEmpty("fabric:attachments").getStringOr("vailor_refrain:color", ""), color.id(), "what is written down");
			Allay again = Scene.load(helper.getLevel(), tag);
			Scene.color(helper, again, color, "color after loading");
			check(helper, again.getType() == EntityTypes.ALLAY && again.getClass() == Allay.class, "it is no longer the game's own allay");
		}
		helper.succeed();
	}

	/** As every allay of a world from before this mod, and one whose color a later version may have taken away. */
	@GameTest
	public void withoutAColorItIsBlue(GameTestHelper helper) {
		Allay blue = allay(helper, null);
		CompoundTag tag = Scene.save(blue);
		check(helper, !tag.toString().contains("vailor_refrain"), "a trace in a blue one: " + tag);
		check(helper, Colors.of(Scene.load(helper.getLevel(), tag)) == null, "a blue one took a color");
		var attachments = new CompoundTag();
		attachments.putString("vailor_refrain:color", "octarine");
		tag.put("fabric:attachments", attachments);
		Allay unknown = Scene.load(helper.getLevel(), tag);
		check(helper, Colors.of(unknown) == null && unknown.getHealth() == blue.getHealth(), "an unknown color harmed it");
		helper.assertValueEqual(blue.getName(), EntityTypes.ALLAY.getDescription(), "name of a blue one");
		blue.discard();
		helper.succeed();
	}

	@GameTest
	public void goesThroughAPortalWithIt(GameTestHelper helper) {
		Allay allay = allay(helper, Color.PINK);
		ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
		var there = (Allay) allay.teleport(new TeleportTransition(nether, new Vec3(allay.getX(), 100, allay.getZ()), Vec3.ZERO, 0, 0, TeleportTransition.DO_NOTHING));
		check(helper, there != null && there != allay && there.level() == nether, "it did not go");
		Scene.color(helper, there, Color.PINK, "color beyond the portal");
		there.discard();
		helper.succeed();
	}

	/** Nobody is near for a while, the land falls asleep and is written to disk, and somebody comes back. */
	@GameTest(maxTicks = 12000)
	public void isKeptWhileTheLandSleeps(GameTestHelper helper) {
		ServerLevel level = Scene.land(helper, "waste");
		Vec3 at = new Vec3(3000.5, -58, 0.5);
		TestPlayer player = TestPlayer.join(level, at);
		var uuid = new java.util.UUID[1];
		helper.startSequence().thenIdle(40).thenExecute(() -> {
			Allay allay = Scene.allay(level, at, Color.ORANGE);
			allay.setNoAi(true);
			uuid[0] = allay.getUUID();
			player.go(level, at.add(1000, 0, 0));
		}).thenWaitUntil(() -> check(helper, level.getEntity(uuid[0]) == null, "still awake")).thenIdle(20)
				.thenExecute(() -> player.go(level, at))
				.thenWaitUntil(() -> check(helper, level.getEntity(uuid[0]) != null, "not back yet"))
				.thenExecute(() -> {
					Scene.color(helper, level.getEntity(uuid[0]), Color.ORANGE, "color after the land slept");
					level.getEntity(uuid[0]).discard();
					player.leave();
				}).thenSucceed();
	}

	/** Amethyst while it dances: the game's own way, with the game's own jukebox. */
	@GameTest(maxTicks = 1200)
	public void aDoubledOneTakesAfterItsParent(GameTestHelper helper) {
		BlockPos jukebox = new BlockPos(4, 1, 4);
		helper.setBlock(jukebox, Blocks.JUKEBOX);
		TestPlayer player = TestPlayer.join(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
		List<Color> parents = new ArrayList<>(List.of(Color.values()));
		parents.add(null);
		for (Color color : parents) {
			Allay parent = allay(helper, color);
			parent.setJukeboxPlaying(helper.absolutePos(jukebox), true);
			Scene.use(player, parent, new ItemStack(Items.AMETHYST_SHARD));
			List<Allay> both = Scene.allays(helper.getLevel(), helper.absoluteVec(HERE), 3);
			helper.assertValueEqual(both.size(), 2, "allays after doubling");
			both.forEach(allay -> Scene.color(helper, allay, color, "color of parent and child"));
			both.forEach(Allay::discard);
		}
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void isCalledByItsColorUnlessItHasAName(GameTestHelper helper) {
		Allay allay = allay(helper, Color.GREEN);
		helper.assertValueEqual(allay.getDisplayName().getString(), Component.translatable("entity.vailor_refrain.green_allay").getString(), "name");
		allay.setCustomName(Component.literal("Clover"));
		helper.assertValueEqual(allay.getDisplayName().getString(), "Clover", "own name");
		allay.discard();
		helper.succeed();
	}

	@GameTest
	public void anEggBringsItsColorAndAPickGivesThatEgg(GameTestHelper helper) {
		TestPlayer player = TestPlayer.join(helper.getLevel(), helper.absoluteVec(new Vec3(3.5, 2, 4.5)));
		player.setGameMode(GameType.CREATIVE);
		helper.setBlock(4, 1, 4, Blocks.STONE);
		BlockPos on = helper.absolutePos(new BlockPos(4, 1, 4));
		for (Color color : Color.values()) {
			player.getInventory().clearContent();
			player.setItemInHand(InteractionHand.MAIN_HAND, Eggs.of(color));
			player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, .5, 0), Direction.UP, on, false)));
			List<Allay> born = Scene.allays(helper.getLevel(), helper.absoluteVec(HERE), 3);
			helper.assertValueEqual(born.size(), 1, "allays from the egg");
			Scene.color(helper, born.getFirst(), color, "color from the egg");
			player.getInventory().clearContent();
			player.connection.handlePickItemFromEntity(new ServerboundPickItemFromEntityPacket(born.getFirst().getId(), false));
			check(helper, ItemStack.isSameItemSameComponents(player.getMainHandItem(), Eggs.of(color)), "picked " + player.getMainHandItem() + " from " + color);
			born.forEach(Allay::discard);
		}
		Allay blue = allay(helper, null);
		player.getInventory().clearContent();
		player.connection.handlePickItemFromEntity(new ServerboundPickItemFromEntityPacket(blue.getId(), false));
		check(helper, ItemStack.isSameItemSameComponents(player.getMainHandItem(), new ItemStack(Items.ALLAY_SPAWN_EGG)), "a blue one no longer gives the game's egg");
		blue.discard();
		player.leave();
		helper.succeed();
	}

	@GameTest
	public void aCommandCanAskForOne(GameTestHelper helper) {
		Vec3 at = helper.absoluteVec(HERE);
		var server = helper.getLevel().getServer();
		server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withLevel(helper.getLevel()),
				String.format(java.util.Locale.ROOT, "summon minecraft:allay %.1f %.1f %.1f ", at.x, at.y, at.z) + "{\"fabric:attachments\":{\"vailor_refrain:color\":\"yellow\"}}");
		List<Allay> summoned = Scene.allays(helper.getLevel(), at, 3);
		helper.assertValueEqual(summoned.size(), 1, "allays summoned");
		Scene.color(helper, summoned.getFirst(), Color.YELLOW, "color");
		summoned.getFirst().discard();
		helper.succeed();
	}

	/** What the server sends to somebody who comes later, and to them again when it changes, as their game would read it. */
	@GameTest(maxTicks = 1200)
	public void anotherPlayerIsTold(GameTestHelper helper) {
		Allay allay = allay(helper, Color.RED);
		allay.setNoAi(true);
		TestPlayer other = TestPlayer.join(helper.getLevel(), helper.absoluteVec(new Vec3(60, 1, 60)));
		// A real game says at the door which attachments it knows.
		other.connection.getPacketContext().set(knownAttachments(), Set.of(Colors.COLOR.identifier()));
		other.sent.clear();
		other.go(helper.getLevel(), helper.absoluteVec(new Vec3(2.5, 1, 2.5)));
		helper.startSequence().thenWaitUntil(() -> helper.assertValueEqual(told(helper, other), List.of(Color.RED), "colors told"))
				.thenExecute(() -> Colors.paint(allay, Color.PINK))
				.thenWaitUntil(() -> helper.assertValueEqual(told(helper, other), List.of(Color.RED, Color.PINK), "colors told"))
				.thenExecute(() -> {
					allay.discard();
					other.leave();
				}).thenSucceed();
	}

	@SuppressWarnings("unchecked")
	private static PacketContext.Key<Set<Identifier>> knownAttachments() {
		try {
			var key = AttachmentSync.class.getDeclaredField("SUPPORTED_ATTACHMENTS_KEY");
			key.setAccessible(true);
			return (PacketContext.Key<Set<Identifier>>) key.get(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static List<Color> told(GameTestHelper helper, TestPlayer player) {
		List<Color> colors = new ArrayList<>();
		for (Packet<?> packet : player.sent) {
			List<Packet<?>> parts = new ArrayList<>();
			if (packet instanceof ClientboundBundlePacket bundle) {
				bundle.subPackets().forEach(parts::add);
			} else {
				parts.add(packet);
			}
			for (Packet<?> part : parts) {
				if (part instanceof ClientboundCustomPayloadPacket custom && custom.payload() instanceof ClientboundAttachmentSyncPayload payload) {
					var bytes = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), helper.getLevel().registryAccess());
					ClientboundAttachmentSyncPayload.CODEC.encode(bytes, payload);
					if (ClientboundAttachmentSyncPayload.CODEC.decode(bytes).attachment().value() instanceof Color color) {
						colors.add(color);
					}
				}
			}
		}
		return colors;
	}
}
