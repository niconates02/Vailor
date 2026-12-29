package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.drive.Spot;
import com.vailor.machina.domain.lift.Haul;
import com.vailor.machina.domain.lift.Ties;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Ties blocks together for a windlass. Used on two corners, it ties everything between them; used
 * again it ties more to it. Sneaking unties. Whoever holds it sees what is tied.
 */
public final class RopeItem extends Item {
	/** Corners further apart than this cannot hold a load that fits a rope. */
	private static final int LONGEST_SIDE = Haul.MOST;
	private static final int MOST_LOOKED_AT = 4096;
	private static final int TICKS_BETWEEN_GLIMPSES = 10;
	private static final int SEEN_FROM = 24;

	public RopeItem(Item.Properties properties) {
		super(properties);
	}

	/** A rope in the hand goes before what the block would do, so that trapdoors and fence gates can be tied too. */
	static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			ItemStack held = player.getItemInHand(hand);
			return held.getItem() instanceof RopeItem && !player.isSpectator() ? held.useOn(new UseOnContext(player, hand, hit)) : InteractionResult.PASS;
		});
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		BlockPos pos = context.getClickedPos();
		ItemStack rope = context.getItemInHand();
		Player player = context.getPlayer();
		GlobalPos start = rope.get(MachinaContent.ROPE_END);
		if (player != null && player.isShiftKeyDown()) {
			rope.remove(MachinaContent.ROPE_END);
			boolean untied = Ropes.in(level).untie(Sides.of(pos));
			if (untied) {
				level.playSound(null, pos, SoundEvents.LEAD_UNTIED, SoundSource.BLOCKS, 1, 1);
			}
			tell(player, Component.translatable("rope.vailor_machina." + (untied ? "untied" : start != null ? "let_go" : "not_tied")));
			return InteractionResult.SUCCESS;
		}
		if (start == null || start.dimension() != level.dimension()) {
			if (!WindlassBlockEntity.canLift(level, pos, level.getBlockState(pos))) {
				tell(player, Component.translatable("rope.vailor_machina.unliftable", level.getBlockState(pos).getBlock().getName()));
				return InteractionResult.SUCCESS;
			}
			rope.set(MachinaContent.ROPE_END, GlobalPos.of(level.dimension(), pos));
			level.playSound(null, pos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.7F, 1.3F);
			tell(player, Component.translatable("rope.vailor_machina.started"));
			return InteractionResult.SUCCESS;
		}
		rope.remove(MachinaContent.ROPE_END);
		tell(player, tie(level, start.pos(), pos));
		return InteractionResult.SUCCESS;
	}

	/** Ties what stands between two corners and says how that went. */
	private static Component tie(ServerLevel level, BlockPos one, BlockPos other) {
		int wide = Math.abs(one.getX() - other.getX()) + 1;
		int high = Math.abs(one.getY() - other.getY()) + 1;
		int deep = Math.abs(one.getZ() - other.getZ()) + 1;
		Component tooMuch = Component.translatable("rope.vailor_machina.too_much", Haul.MOST);
		if (Math.max(wide, Math.max(high, deep)) > LONGEST_SIDE || (long) wide * high * deep > MOST_LOOKED_AT) {
			return tooMuch;
		}
		Map<Spot, Block> blocks = new HashMap<>();
		for (BlockPos pos : BlockPos.betweenClosed(one, other)) {
			if (!level.isLoaded(pos)) {
				return Component.translatable("rope.vailor_machina.apart");
			}
			BlockState state = level.getBlockState(pos);
			if (state.isAir()) {
				continue;
			}
			if (!WindlassBlockEntity.canLift(level, pos, state)) {
				return Component.translatable("rope.vailor_machina.unliftable", state.getBlock().getName());
			}
			blocks.put(Sides.of(pos), state.getBlock());
		}
		Ropes ropes = Ropes.in(level);
		Ties.Result result = ropes.tie(blocks);
		if (result == Ties.Result.TIED) {
			level.playSound(null, other, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 1, 1);
			Set<Spot> tied = ropes.at(level, Sides.of(other)).keySet();
			tied.forEach(spot -> glimpse(level, null, spot, ParticleTypes.WAX_ON));
			return Component.translatable("rope.vailor_machina.tied", tied.size());
		}
		return result == Ties.Result.TOO_MUCH ? tooMuch : Component.translatable("rope.vailor_machina.apart");
	}

	private static void tell(@Nullable Player player, Component message) {
		if (player != null) {
			player.sendOverlayMessage(message);
		}
	}

	/** Shows the one who holds the rope what is tied near them, and where a loose end is. */
	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
		if (slot == null || slot.getType() != EquipmentSlot.Type.HAND || !(owner instanceof ServerPlayer player)
				|| owner.tickCount % TICKS_BETWEEN_GLIMPSES != 0) {
			return;
		}
		Ropes.in(level).near(level, owner.blockPosition(), SEEN_FROM)
				.forEach(bundle -> bundle.keySet().forEach(spot -> glimpse(level, player, spot, ParticleTypes.WAX_ON)));
		GlobalPos start = stack.get(MachinaContent.ROPE_END);
		if (start != null && start.dimension() == level.dimension()) {
			glimpse(level, player, Sides.of(start.pos()), ParticleTypes.HAPPY_VILLAGER);
		}
	}

	private static void glimpse(ServerLevel level, @Nullable ServerPlayer only, Spot spot, ParticleOptions look) {
		double x = spot.x() + 0.5;
		double y = spot.y() + 0.5;
		double z = spot.z() + 0.5;
		if (only == null) {
			level.sendParticles(look, x, y, z, 4, 0.4, 0.4, 0.4, 0);
		} else {
			level.sendParticles(only, look, false, false, x, y, z, 2, 0.4, 0.4, 0.4, 0);
		}
	}
}
