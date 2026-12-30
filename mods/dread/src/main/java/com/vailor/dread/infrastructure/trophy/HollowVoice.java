package com.vailor.dread.infrastructure.trophy;

import com.vailor.core.CoreMod;
import com.vailor.core.game.Positions;
import com.vailor.core.published.NoiseMade;
import com.vailor.dread.infrastructure.DreadSounds;
import com.vailor.dread.infrastructure.Voices;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * What a wight called with. Whoever holds it can call as well, and it sounds as if some animal were over there, where they look.
 * Whatever goes by its ears goes to see: horrors that listen, and everything that sculk tells.
 */
public final class HollowVoice extends Item {
	public static final double THROWS = 24;
	/** A noise of this reach is one that nearby creatures come for, and no more. */
	public static final double HEARD_WITHIN = 24;
	private static final int TICKS_TO_DRAW_BREATH = 200;
	/** Before the wall it hits, not in it. */
	private static final double SHORT_OF_IT = 0.5;

	public HollowVoice(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (level instanceof ServerLevel serverLevel) {
			Vec3 from = whereThey(serverLevel, player);
			if (!Voices.throwTo(serverLevel, from)) {
				serverLevel.playSound(null, from.x, from.y, from.z, DreadSounds.HOLLOW_VOICE_CALL, SoundSource.PLAYERS, 2, 0.8F);
			}
			serverLevel.gameEvent(player, GameEvent.INSTRUMENT_PLAY, from);
			CoreMod.bus().publish(new NoiseMade(Positions.of(serverLevel, from), HEARD_WITHIN));
			player.getCooldowns().addCooldown(player.getItemInHand(hand), TICKS_TO_DRAW_BREATH);
			player.awardStat(Stats.ITEM_USED.get(this));
		}
		return InteractionResult.SUCCESS;
	}

	private static Vec3 whereThey(ServerLevel level, Player look) {
		Vec3 eye = look.getEyePosition(), way = look.getViewVector(1);
		Vec3 hit = level.clip(new ClipContext(eye, eye.add(way.scale(THROWS)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, look)).getLocation();
		return hit.subtract(way.scale(Math.min(SHORT_OF_IT, hit.distanceTo(eye))));
	}
}
