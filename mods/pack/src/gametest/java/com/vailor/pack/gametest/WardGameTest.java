package com.vailor.pack.gametest;

import com.vailor.arcana.infrastructure.ArcanaContent;
import com.vailor.arcana.infrastructure.ward.Wards;
import com.vailor.dread.domain.Dread;
import com.vailor.dread.domain.StalkPhase;
import com.vailor.dread.infrastructure.DreadContent;
import com.vailor.dread.infrastructure.PlayerDread;
import com.vailor.dread.infrastructure.Tarrier;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What Arcana adds to the others. */
public final class WardGameTest {
	/** The same player is struck without the ward, so this cannot pass by the stalker doing nothing. */
	@GameTest(environment = PackGameTest.NIGHT, padding = PackGameTest.APART, maxTicks = 500)
	public void aWardHoldsOffTheTarrierUntilItsAltarFalls(GameTestHelper helper) {
		PackGameTest.floor(helper);
		BlockPos altar = new BlockPos(1, 1, 6);
		helper.setBlock(altar, ArcanaContent.RITUAL_ALTAR);
		Wards.raise(helper.getLevel(), helper.absolutePos(altar), 12, 12000);
		ServerPlayer player = PackGameTest.survivalPlayer(helper);
		Tarrier tarrier = helper.spawn(DreadContent.TARRIER, new Vec3(6.5, 1, 6.5));
		boolean[] warded = {true};
		helper.onEachTick(() -> {
			PlayerDread.set(player, new Dread(100));
			Vec3 away = player.position().scale(2).subtract(tarrier.position()).subtract(player.position());
			player.setYRot((float) Math.toDegrees(Math.atan2(-away.x, away.z)));
			player.setYHeadRot(player.getYRot());
			if (warded[0]) {
				helper.assertTrue(tarrier.stalk().phase() != StalkPhase.HUNTING, "hunted a warded player");
				helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "health inside the ward");
			} else if (player.getHealth() < player.getMaxHealth()) {
				PackGameTest.finish(helper, player);
			}
		});
		helper.runAfterDelay(120, () -> {
			warded[0] = false;
			helper.setBlock(altar, Blocks.AIR);
		});
	}
}
