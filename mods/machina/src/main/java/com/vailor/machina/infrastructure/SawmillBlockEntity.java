package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.machine.Job;
import com.vailor.machina.domain.wood.Cut;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Saws logs into planks, and planks into whatever it is set to. It asks the crafting grid what a
 * wood gives, so wood from any mod works without recipes of its own.
 */
public final class SawmillBlockEntity extends HandWorkedBlockEntity {
	public static final int LOAD = 6;

	/** The last answer from the crafting grid: the question is asked every tick. */
	private ItemStack askedFor = ItemStack.EMPTY;
	private @Nullable Cut askedCut;
	private @Nullable RecipeManager askedOf;
	private Optional<Work> answer = Optional.empty();

	public SawmillBlockEntity(BlockPos pos, BlockState state) {
		super(MachinaContent.SAWMILL_ENTITY, pos, state, LOAD);
	}

	public Cut cut() {
		return getBlockState().getValue(SawmillBlock.SETTING).cut();
	}

	/** Clients do not know the recipes, but they know what wood is. */
	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		if (!(level instanceof ServerLevel server)) {
			return Optional.empty();
		}
		if (askedCut != cut() || askedOf != server.recipeAccess() || !ItemStack.isSameItemSameComponents(askedFor, input)) {
			askedFor = input.copyWithCount(1);
			askedCut = cut();
			askedOf = server.recipeAccess();
			answer = input.isEmpty() ? Optional.empty() : ask(server, input.copyWithCount(1));
		}
		return answer;
	}

	@Override
	protected boolean isUseful(int slot, ItemStack stack) {
		if (level instanceof ServerLevel) {
			return super.isUseful(slot, stack);
		}
		return stack.is(ItemTags.LOGS) || stack.is(ItemTags.BAMBOO_BLOCKS) || cut() != Cut.PLANKS && stack.is(ItemTags.PLANKS);
	}

	private Optional<Work> ask(ServerLevel level, ItemStack wood) {
		if (!wood.is(ItemTags.PLANKS)) {
			return craft(level, wood, Cut.PLANKS);
		}
		return cut() == Cut.PLANKS ? Optional.empty() : craft(level, wood, cut());
	}

	private static Optional<Work> craft(ServerLevel level, ItemStack wood, Cut cut) {
		return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid(wood, cut), level)
				.map(recipe -> recipe.value().assemble(grid(wood, cut)))
				.filter(made -> isRight(made, cut) && cut.gives(made.getCount()) > 0)
				.map(made -> new Work(new Job(cut.name() + " " + BuiltInRegistries.ITEM.getKey(wood.getItem()), cut.turns()),
						cut.takes(), made.copyWithCount(cut.gives(made.getCount()))));
	}

	private static CraftingInput grid(ItemStack wood, Cut cut) {
		return switch (cut) {
			case PLANKS -> grid(wood, 1, "#");
			case SLABS -> grid(wood, 3, "###");
			case STAIRS -> grid(wood, 3, "#  ## ###");
			case STICKS -> grid(wood, 1, "##");
		};
	}

	private static CraftingInput grid(ItemStack wood, int width, String cells) {
		List<ItemStack> stacks = new ArrayList<>();
		for (char cell : cells.toCharArray()) {
			stacks.add(cell == '#' ? wood.copy() : ItemStack.EMPTY);
		}
		return CraftingInput.of(width, cells.length() / width, stacks);
	}

	private static boolean isRight(ItemStack made, Cut cut) {
		return switch (cut) {
			case PLANKS -> made.is(ItemTags.PLANKS);
			case SLABS -> made.is(ItemTags.WOODEN_SLABS);
			case STAIRS -> made.is(ItemTags.WOODEN_STAIRS);
			case STICKS -> made.is(Items.STICK);
		};
	}

	@Override
	protected double noiseReach() {
		return 24;
	}
}
