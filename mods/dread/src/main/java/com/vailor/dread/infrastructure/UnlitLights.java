package com.vailor.dread.infrastructure;

import com.vailor.dread.DreadMod;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCandleBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.jspecify.annotations.Nullable;

/**
 * Torches and lanterns after something has put them out. Each stands where the lit one stood, gives back
 * the ordinary one when broken, and burns again at the touch of a flame, so nothing is ever lost.
 * They have no items. Candles need none of this: the game's own can be out.
 */
public final class UnlitLights {
	/** What a Snuffwick may put out. A light without an unlit form of ours or its own is left alone, whatever the tag says. */
	public static final TagKey<Block> CAN_BE_SNUFFED = TagKey.create(Registries.BLOCK, DreadMod.id("can_be_snuffed"));

	private static final Map<Block, Block> UNLIT = new HashMap<>();
	private static final Map<Block, Block> LIT = new HashMap<>();

	static {
		register("unlit_torch", Blocks.TORCH, UnlitTorchBlock::new);
		register("unlit_wall_torch", Blocks.WALL_TORCH, UnlitWallTorchBlock::new);
		register("unlit_soul_torch", Blocks.SOUL_TORCH, UnlitTorchBlock::new);
		register("unlit_soul_wall_torch", Blocks.SOUL_WALL_TORCH, UnlitWallTorchBlock::new);
		register("unlit_copper_torch", Blocks.COPPER_TORCH, UnlitTorchBlock::new);
		register("unlit_copper_wall_torch", Blocks.COPPER_WALL_TORCH, UnlitWallTorchBlock::new);
		register("unlit_lantern", Blocks.LANTERN, UnlitLanternBlock::new);
		register("unlit_soul_lantern", Blocks.SOUL_LANTERN, UnlitLanternBlock::new);
		for (Block lantern : Blocks.COPPER_LANTERN.asList()) {
			register("unlit_" + BuiltInRegistries.BLOCK.getKey(lantern).getPath(), lantern, UnlitLanternBlock::new);
		}
	}

	private UnlitLights() {
	}

	/** Loading this class registers the blocks. */
	static void register() {
	}

	private static void register(String path, Block lit, BiFunction<Block, BlockBehaviour.Properties, Block> factory) {
		Identifier id = DreadMod.id(path);
		// Whether on a wall or waxed, it is called the same.
		String name = "block.vailor_dread." + path.replace("wall_", "").replace("waxed_", "");
		Block unlit = Registry.register(BuiltInRegistries.BLOCK, id, factory.apply(lit, BlockBehaviour.Properties.ofFullCopy(lit)
				.lightLevel(state -> 0).overrideLootTable(lit.getLootTable()).overrideDescription(name)
				.setId(ResourceKey.create(Registries.BLOCK, id))));
		UNLIT.put(lit, unlit);
		LIT.put(unlit, lit);
	}

	public static List<Block> all() {
		return List.copyOf(LIT.keySet());
	}

	/** What is left when this is put out, or null if it is not a light that can be. */
	public static @Nullable BlockState putOut(BlockState state) {
		if (!state.is(CAN_BE_SNUFFED)) {
			return null;
		}
		Block unlit = UNLIT.get(state.getBlock());
		if (unlit != null) {
			return unlit.withPropertiesOf(state);
		}
		return AbstractCandleBlock.isLit(state) ? state.setValue(AbstractCandleBlock.LIT, false) : null;
	}

	static ItemStack ordinary(Block unlit) {
		return new ItemStack(LIT.get(unlit));
	}

	/** Flint and steel, a fire charge, or anything that carries a flame of its own. */
	private static boolean isFlame(ItemStack stack) {
		return stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)
				|| stack.getItem() instanceof BlockItem item && item.getBlock() instanceof TorchBlock torch && torch.defaultBlockState().getLightEmission() > 0;
	}

	static InteractionResult light(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand) {
		if (!isFlame(stack) || !player.mayBuild()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}
		if (!level.isClientSide()) {
			burnAgain(state, level, pos, player);
			if (stack.is(Items.FLINT_AND_STEEL)) {
				stack.hurtAndBreak(1, player, hand.asEquipmentSlot());
			} else if (stack.is(Items.FIRE_CHARGE)) {
				stack.consume(1, player);
			}
		}
		return InteractionResult.SUCCESS;
	}

	static void struckBy(Projectile projectile, BlockState state, Level level, BlockPos pos) {
		if (!level.isClientSide() && projectile.isOnFire()) {
			burnAgain(state, level, pos, null);
		}
	}

	private static void burnAgain(BlockState state, Level level, BlockPos pos, @Nullable Player player) {
		level.setBlockAndUpdate(pos, LIT.get(state.getBlock()).withPropertiesOf(state));
		level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 0.8F + 0.4F * level.getRandom().nextFloat());
		level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
	}
}
