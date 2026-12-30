package com.vailor.stonewake.gametest;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Land where a mod like those servers use lets nobody but its owners break a block. It keeps count of who asks. */
final class Claim {
	private static final List<Claim> ALL = new CopyOnWriteArrayList<>();

	static {
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> {
			for (Claim claim : ALL) {
				if (claim.area.contains(Vec3.atCenterOf(pos))) {
					claim.asked++;
					return claim.owners.contains(player.getUUID());
				}
			}
			return true;
		});
	}

	private final AABB area;
	private final Set<UUID> owners = ConcurrentHashMap.newKeySet();
	private int asked;

	private Claim(AABB area) {
		this.area = area;
	}

	/** From one corner to the other, both within. */
	static Claim over(GameTestHelper helper, int x0, int y0, int z0, int x1, int y1, int z1) {
		Claim claim = new Claim(AABB.encapsulatingFullBlocks(helper.absolutePos(new BlockPos(x0, y0, z0)), helper.absolutePos(new BlockPos(x1, y1, z1))));
		ALL.add(claim);
		return claim;
	}

	/** All of the test and some way around it. */
	static Claim overAll(GameTestHelper helper) {
		return over(helper, -12, -4, -12, 44, 20, 44);
	}

	void admit(UUID owner) {
		owners.add(owner);
	}

	void lift() {
		ALL.remove(this);
	}

	boolean covers(BlockPos pos) {
		return area.contains(Vec3.atCenterOf(pos));
	}

	int asked() {
		return asked;
	}
}
