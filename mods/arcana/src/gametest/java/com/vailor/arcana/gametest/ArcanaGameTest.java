package com.vailor.arcana.gametest;

import com.vailor.arcana.domain.ritual.Attunement;
import com.vailor.arcana.domain.ward.Ward;
import com.vailor.arcana.infrastructure.ArcanaContent;
import com.vailor.arcana.infrastructure.PlayerAttunement;
import com.vailor.arcana.infrastructure.block.OfferingPedestalBlockEntity;
import com.vailor.arcana.infrastructure.block.RitualAltarBlock;
import com.vailor.arcana.infrastructure.ritual.RitualLibrary;
import com.vailor.arcana.infrastructure.ward.WardSavedData;
import com.vailor.arcana.infrastructure.ward.Wards;
import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import io.netty.channel.embedded.EmbeddedChannel;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

public final class ArcanaGameTest {
	private static final BlockPos ALTAR = new BlockPos(3, 1, 3);
	private static final List<BlockPos> PEDESTALS =
			List.of(ALTAR.north(3), ALTAR.east(3), ALTAR.south(3), ALTAR.west(3));
	private static final List<BlockPos> LIGHTS = List.of(ALTAR.offset(2, 0, -2), ALTAR.offset(2, 0, 2),
			ALTAR.offset(-2, 0, 2), ALTAR.offset(-2, 0, -2));
	private static final List<Item> OFFERINGS = List.of(Items.CHARCOAL, Items.BREAD, Items.WOOL.white(), Items.CANDLE);
	private static final String MESSAGE = "message.vailor_arcana.";

	@GameTest
	public void modLoadsInARealServer(GameTestHelper helper) {
		if (!FabricLoader.getInstance().isModLoaded("vailor_arcana")) {
			throw new IllegalStateException("vailor_arcana is not loaded");
		}
		helper.succeed();
	}

	@GameTest
	public void theRitualTakesTheOfferingsRaisesAWardAndTeaches(GameTestHelper helper) {
		RecordingPlayer player = buildAndOffer(helper);
		helper.useBlock(ALTAR, player);

		helper.assertTrue(player.heard(MESSAGE + "completed"), "player should hear that it worked");
		PEDESTALS.forEach(at -> helper.assertTrue(offeringAt(helper, at).isEmpty(), "offering should be taken"));
		helper.assertValueEqual(PlayerAttunement.of(player), new Attunement(1), "attunement");
		helper.assertBlockProperty(ALTAR, RitualAltarBlock.LIT, true);
		ServerLevel level = helper.getLevel();
		Vec3 altar = Vec3.atCenterOf(helper.absolutePos(ALTAR));
		Ward ward = Wards.covering(level, altar.add(11.9, 0, 0)).orElseThrow();
		helper.assertTrue(Wards.covering(level, altar.add(0, 12.1, 0)).isEmpty(), "ward should end at 12 blocks");
		helper.assertTrue(CoreMod.sanctuaries().protects(Positions.of(level, altar)), "other mods should see the ward");
		helper.assertFalse(CoreMod.sanctuaries().protects(Positions.of(level, altar.add(0, 12.1, 0))), "protected too far out");
		helper.assertValueEqual(ward.ticksLeft(level.getGameTime()), 12000L, "ward duration");
		helper.succeed();
	}

	@GameTest
	public void aFailedRitualKeepsEverythingAndSaysWhatIsMissing(GameTestHelper helper) {
		RecordingPlayer player = buildAndOffer(helper);
		helper.setBlock(LIGHTS.get(0), Blocks.AIR);
		helper.useBlock(PEDESTALS.get(1), player);
		helper.assertTrue(player.getMainHandItem().is(Items.BREAD), "using a full pedestal should give the item back");
		helper.useBlock(ALTAR, player);

		helper.assertTrue(player.heard(MESSAGE + "incomplete"), "player should hear that it failed");
		helper.assertTrue(player.heard("tag.block.vailor_arcana.hearth_lights"), "player should hear about the light");
		helper.assertTrue(player.heard("item.minecraft.bread"), "player should hear about the bread");
		helper.assertFalse(player.heard("tag.item.vailor_arcana.offering.wool"), "wool is there, so it is not missing");
		for (int i : new int[] {0, 2, 3}) {
			helper.assertTrue(offeringAt(helper, PEDESTALS.get(i)).is(OFFERINGS.get(i)), "offering should be kept");
		}
		helper.assertTrue(player.getMainHandItem().is(Items.BREAD), "bread in hand should be kept");
		helper.assertValueEqual(PlayerAttunement.of(player), Attunement.NONE, "attunement");
		helper.assertTrue(Wards.heldBy(helper.getLevel(), helper.absolutePos(ALTAR)).isEmpty(), "no ward should rise");
		helper.succeed();
	}

	@GameTest
	public void aSecondRitualIsRefusedWhileTheWardStands(GameTestHelper helper) {
		RecordingPlayer player = buildAndOffer(helper);
		helper.useBlock(ALTAR, player);
		offer(helper, player);
		player.forget();
		helper.useBlock(ALTAR, player);

		helper.assertTrue(player.heard(MESSAGE + "ward.already_held"), "player should hear why");
		helper.assertTrue(offeringAt(helper, PEDESTALS.get(1)).is(Items.BREAD), "offering should be kept");
		helper.assertValueEqual(PlayerAttunement.of(player), new Attunement(1), "attunement");
		helper.succeed();
	}

	@GameTest(maxTicks = 100)
	public void theWardExpiresAndTheAltarGoesOut(GameTestHelper helper) {
		helper.setBlock(ALTAR, ArcanaContent.RITUAL_ALTAR);
		Wards.raise(helper.getLevel(), helper.absolutePos(ALTAR), 5, 30);
		helper.assertBlockProperty(ALTAR, RitualAltarBlock.LIT, true);
		helper.runAfterDelay(15, () -> helper.assertTrue(isHeld(helper), "ward should still stand"));
		helper.runAfterDelay(70, () -> {
			helper.assertFalse(isRecorded(helper), "expired ward should be forgotten");
			helper.assertBlockProperty(ALTAR, RitualAltarBlock.LIT, false);
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void replacingTheAltarBreaksTheWard(GameTestHelper helper) {
		helper.setBlock(ALTAR, ArcanaContent.RITUAL_ALTAR);
		Wards.raise(helper.getLevel(), helper.absolutePos(ALTAR), 5, 12000);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(isHeld(helper), "ward should stand while its altar does");
			helper.setBlock(ALTAR, Blocks.AIR);
			helper.setBlock(ALTAR, ArcanaContent.RITUAL_ALTAR);
		});
		helper.runAfterDelay(60, () -> {
			helper.assertFalse(isRecorded(helper), "ward should break with its altar");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void aPlayerIsToldAboutTheWardAndSentItsEdge(GameTestHelper helper) {
		// High above the other tests, whose larger wards would overlap this one.
		BlockPos high = ALTAR.above(40);
		helper.setBlock(high, ArcanaContent.RITUAL_ALTAR);
		Vec3 altar = Vec3.atCenterOf(helper.absolutePos(high));
		RecordingPlayer player = new RecordingPlayer(helper);
		EmbeddedChannel sent = player.join();
		player.setPos(altar.add(0, 1, 0));
		Wards.raise(helper.getLevel(), helper.absolutePos(high), 5, 12000);
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(player.heard(MESSAGE + "ward.entered"), "player should hear they are inside");
			player.setPos(altar.add(7, 0, 0));
		});
		helper.runAfterDelay(60, () -> {
			helper.getLevel().getServer().getPlayerList().remove(player);
			helper.setBlock(high, Blocks.AIR);
			helper.assertTrue(player.heard(MESSAGE + "ward.left"), "player should hear they left");
			List<Double> distances = sent.outboundMessages().stream()
					.filter(ClientboundLevelParticlesPacket.class::isInstance).map(ClientboundLevelParticlesPacket.class::cast)
					.filter(packet -> packet.particle() == ParticleTypes.FLAME)
					.map(packet -> altar.distanceTo(new Vec3(packet.x(), packet.y(), packet.z())))
					.filter(distance -> distance < 6).toList();
			helper.assertFalse(distances.isEmpty(), "player should be sent the edge");
			helper.assertTrue(distances.stream().allMatch(distance -> Math.abs(distance - 5) < 0.001),
					"every edge point should be exactly 5 blocks out");
			helper.succeed();
		});
	}

	@GameTest
	public void theWardIsReadBackFromDisk(GameTestHelper helper) throws ReflectiveOperationException {
		ServerLevel level = helper.getLevel();
		helper.setBlock(ALTAR, ArcanaContent.RITUAL_ALTAR);
		Ward raised = Wards.raise(level, helper.absolutePos(ALTAR), 7.5, 12000);
		SavedDataStorage storage = level.getDataStorage();
		storage.saveAndJoin();

		// A second storage on the same folder has nothing cached, as after a restart.
		Field folder = SavedDataStorage.class.getDeclaredField("dataFolder");
		folder.setAccessible(true);
		try (SavedDataStorage restarted = new SavedDataStorage(
				(Path) folder.get(storage), level.getServer().getFixerUpper(), level.registryAccess())) {
			WardSavedData loaded = restarted.get(WardSavedData.TYPE);
			helper.assertTrue(loaded != null && loaded.ledger().wards().contains(raised), "ward should come back unchanged");
		}
		helper.succeed();
	}

	@GameTest
	public void attunementIsSavedWithThePlayerAndKeptThroughDeath(GameTestHelper helper) {
		RecordingPlayer player = new RecordingPlayer(helper);
		PlayerAttunement.set(player, new Attunement(7));
		TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
		player.saveWithoutId(saved);
		RecordingPlayer rejoined = new RecordingPlayer(helper);
		rejoined.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved.buildResult()));
		helper.assertValueEqual(PlayerAttunement.of(rejoined), new Attunement(7), "attunement after rejoining");

		rejoined.join();
		PlayerList players = helper.getLevel().getServer().getPlayerList();
		ServerPlayer respawned = players.respawn(rejoined, false, Entity.RemovalReason.KILLED);
		players.remove(respawned);
		helper.assertValueEqual(PlayerAttunement.of(respawned), new Attunement(7), "attunement after death");
		helper.succeed();
	}

	@GameTest
	public void aPedestalSavesItsOfferingAndDropsItWhenBroken(GameTestHelper helper) {
		helper.setBlock(ALTAR, ArcanaContent.OFFERING_PEDESTAL);
		RecordingPlayer player = new RecordingPlayer(helper);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
		helper.useBlock(ALTAR, player);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "bread left in hand");

		var pedestal = helper.getBlockEntity(ALTAR, OfferingPedestalBlockEntity.class);
		var registries = helper.getLevel().registryAccess();
		CompoundTag saved = pedestal.saveWithFullMetadata(registries);
		BlockEntity loaded = BlockEntity.loadStatic(pedestal.getBlockPos(), pedestal.getBlockState(), saved, registries);
		helper.assertTrue(loaded instanceof OfferingPedestalBlockEntity copy && copy.offering().is(Items.BREAD)
				&& copy.offering().getCount() == 1, "offering should survive saving");

		helper.getLevel().destroyBlock(helper.absolutePos(ALTAR), true);
		helper.assertItemEntityCountIs(Items.BREAD, ALTAR, 2, 1);
		helper.assertItemEntityCountIs(ArcanaContent.OFFERING_PEDESTAL.asItem(), ALTAR, 2, 1);
		helper.succeed();
	}

	@GameTest
	public void theGameLoadsTheRitualAndBothRecipes(GameTestHelper helper) {
		helper.assertTrue(RitualLibrary.rituals().containsKey("vailor_arcana:kept_hearth"), "ritual should load");
		for (String name : List.of("ritual_altar", "offering_pedestal")) {
			Identifier id = Identifier.fromNamespaceAndPath("vailor_arcana", name);
			helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
					.byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent(), name + " should be craftable");
		}
		helper.succeed();
	}

	private static RecordingPlayer buildAndOffer(GameTestHelper helper) {
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				helper.setBlock(x, 0, z, Blocks.STONE);
			}
		}
		helper.setBlock(ALTAR, ArcanaContent.RITUAL_ALTAR);
		PEDESTALS.forEach(at -> helper.setBlock(at, ArcanaContent.OFFERING_PEDESTAL));
		LIGHTS.forEach(at -> helper.setBlock(at, Blocks.TORCH));
		RecordingPlayer player = new RecordingPlayer(helper);
		offer(helper, player);
		return player;
	}

	private static void offer(GameTestHelper helper, RecordingPlayer player) {
		for (int i = 0; i < PEDESTALS.size(); i++) {
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(OFFERINGS.get(i)));
			helper.useBlock(PEDESTALS.get(i), player);
			helper.assertTrue(player.getMainHandItem().isEmpty(), "the offering should leave the hand");
		}
	}

	private static ItemStack offeringAt(GameTestHelper helper, BlockPos at) {
		return helper.getBlockEntity(at, OfferingPedestalBlockEntity.class).offering();
	}

	private static boolean isHeld(GameTestHelper helper) {
		return Wards.heldBy(helper.getLevel(), helper.absolutePos(ALTAR)).isPresent();
	}

	private static boolean isRecorded(GameTestHelper helper) {
		Vec3 altar = Vec3.atCenterOf(helper.absolutePos(ALTAR));
		return helper.getLevel().getDataStorage().get(WardSavedData.TYPE).ledger().wards().stream()
				.anyMatch(ward -> ward.center().x() == altar.x && ward.center().y() == altar.y && ward.center().z() == altar.z);
	}
}
