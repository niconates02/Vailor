package com.vailor.household.client;

import com.vailor.household.domain.chore.Chore;
import com.vailor.household.domain.chore.Field;
import com.vailor.household.domain.chore.Place;
import com.vailor.household.infrastructure.HouseholdContent;
import com.vailor.household.infrastructure.Spots;
import com.vailor.household.infrastructure.slip.SlipItem;
import com.vailor.household.infrastructure.ui.Words;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** While a slip is in the hand, the world shows the places written on it. */
final class PlacesShown {
	/** The slip's screen marks its lines with the same colours. */
	static final int FROM = 0xFF4E9BE0;
	static final int TO = 0xFF6BBF4A;
	private static final int BY = 0xFFE59A3A;
	private static final int FIELD = 0xFFD9C24A;
	private static final int FAR = 96;

	private PlacesShown() {
	}

	static void tick(Minecraft game) {
		Player player = game.player;
		if (player == null || game.level == null) {
			return;
		}
		ItemStack held = player.getMainHandItem().is(HouseholdContent.CHORE_SLIP) ? player.getMainHandItem() : player.getOffhandItem();
		if (!held.is(HouseholdContent.CHORE_SLIP)) {
			return;
		}
		Chore chore = SlipItem.read(held);
		if (!chore.world().equals(Spots.world(game.level))) {
			return;
		}
		try (var ignored = game.collectPerTickGizmos()) {
			boolean larder = chore.kind() == Chore.Kind.LARDER;
			mark(player, chore.from(), larder ? "place.larder" : "place.from", FROM);
			mark(player, chore.by(), chore.kind() == Chore.Kind.STOCK ? "place.bench" : "place.machine", BY);
			if (chore.to() != null) {
				mark(player, List.of(chore.to()), larder ? "place.nook" : "place.to", TO);
			}
			if (chore.field() != null) {
				field(chore.field());
			}
		}
	}

	private static void mark(Player player, List<Place> places, String label, int colour) {
		for (Place place : places) {
			BlockPos pos = Spots.pos(place);
			if (player.distanceToSqr(Vec3.atCenterOf(pos)) < FAR * FAR) {
				Gizmos.cuboid(pos, 0.02F, style(colour)).setAlwaysOnTop();
				Gizmos.billboardTextOverBlock(Words.text(label).getString(), pos, 0, colour, 0.4F).setAlwaysOnTop();
			}
		}
	}

	private static void field(Field field) {
		BlockPos min = Spots.pos(field.min()), max = Spots.pos(field.max());
		Gizmos.cuboid(new AABB(min.getX(), min.getY(), min.getZ(), max.getX() + 1, max.getY() + 1, max.getZ() + 1).inflate(0.02), style(FIELD));
	}

	private static GizmoStyle style(int colour) {
		return GizmoStyle.strokeAndFill(colour, 2.5F, colour & 0xFFFFFF | 0x30000000);
	}
}
