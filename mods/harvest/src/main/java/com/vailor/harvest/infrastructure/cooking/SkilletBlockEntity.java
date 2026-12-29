package com.vailor.harvest.infrastructure.cooking;

import com.vailor.harvest.domain.cooking.Cooking;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** One thing frying. Once done it keeps cooking until someone takes it or it burns. */
public final class SkilletBlockEntity extends StationBlockEntity {
	/** A skillet does what a campfire does in this fraction of the time. */
	private static final int QUICKER_THAN_CAMPFIRE = 4;

	/** What frying one item gives, and how long it takes. */
	record Fry(ItemStack result, int ticks) {
	}

	private Cooking cooking = Cooking.NONE;

	public SkilletBlockEntity(BlockPos pos, BlockState state) {
		super(CookingContent.SKILLET_ENTITY, pos, state, 1);
	}

	public ItemStack inPan() {
		return items.getFirst();
	}

	public Cooking cooking() {
		return cooking;
	}

	/** Frying recipes first, then anything a campfire cooks, so meat from any mod works. */
	static Optional<Fry> fry(ServerLevel level, ItemStack raw) {
		SingleRecipeInput input = new SingleRecipeInput(raw);
		return level.recipeAccess().getRecipeFor(CookingContent.FRYING, input, level)
				.map(recipe -> new Fry(recipe.value().assemble(input), recipe.value().ticks()))
				.or(() -> level.recipeAccess().getRecipeFor(RecipeType.CAMPFIRE_COOKING, input, level)
						.map(recipe -> new Fry(recipe.value().assemble(input), recipe.value().cookingTime() / QUICKER_THAN_CAMPFIRE))
						.filter(fry -> !fry.result().has(DataComponents.USE_REMAINDER)));
	}

	boolean put(ServerLevel level, Player player, ItemStack held) {
		Optional<Fry> fry = fry(level, held);
		if (!inPan().isEmpty() || fry.isEmpty()) {
			return false;
		}
		items.set(0, held.consumeAndReturn(1, player));
		cooking = Cooking.of(fry.get().ticks());
		changed();
		return true;
	}

	ItemStack take() {
		ItemStack taken = items.set(0, ItemStack.EMPTY);
		cooking = Cooking.NONE;
		changed();
		return taken;
	}

	void serverTick(ServerLevel level) {
		if (!cooking.isCooking() || inPan().isEmpty() || !Heat.reaches(level, worldPosition)) {
			return;
		}
		boolean wasDone = cooking.isDone();
		cooking = cooking.tick(true);
		if (cooking.isBurnt()) {
			items.set(0, new ItemStack(CookingContent.BURNT_FOOD));
			cooking = Cooking.NONE;
			level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.4F);
			changed();
		} else if (cooking.isDone() && !wasDone) {
			fry(level, inPan()).ifPresentOrElse(fry -> items.set(0, fry.result()), () -> cooking = Cooking.NONE);
			level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 2.0F);
			changed();
		} else {
			setChanged();
		}
	}

	@Override
	public void clearContent() {
		super.clearContent();
		cooking = Cooking.NONE;
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		cooking = load(input, "cooking");
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		save(output, "cooking", cooking);
	}
}
