package com.vailor.machina.infrastructure;

import com.vailor.machina.domain.machine.Job;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** A machine that can make several things of the same item. It keeps to what was chosen last wherever that is possible. */
public abstract class ChoosingBlockEntity extends HandWorkedBlockEntity {
	private final MachineRecipe.Kind kind;
	/** The id of the item to make, or empty for the first it can. */
	private String chosen = "";

	protected ChoosingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, double load, MachineRecipe.Kind kind) {
		super(type, pos, state, load);
		this.kind = kind;
	}

	@Override
	protected Optional<Work> workFor(Level level, ItemStack input) {
		if (input.isEmpty()) {
			return Optional.empty();
		}
		List<RecipeHolder<MachineRecipe>> choices = MachineRecipe.choices(kind, level, input);
		return choices.isEmpty() ? Optional.empty() : Optional.of(choices.get(place(choices)))
				.map(found -> new Work(new Job(found.id().identifier().toString(), found.value().turns()), 1, found.value().result().create()));
	}

	private int place(List<RecipeHolder<MachineRecipe>> choices) {
		for (int i = 0; i < choices.size(); i++) {
			if (idOf(choices.get(i)).equals(chosen)) {
				return i;
			}
		}
		return 0;
	}

	private static String idOf(RecipeHolder<MachineRecipe> choice) {
		return BuiltInRegistries.ITEM.getKey(choice.value().result().create().getItem()).toString();
	}

	/** Goes on to the next thing it can make of what is in it, hands out what it made before, and says what comes now. */
	Component chooseNext(Player player) {
		List<RecipeHolder<MachineRecipe>> choices = level == null || getItem(INPUT).isEmpty() ? List.of() : MachineRecipe.choices(kind, level, getItem(INPUT));
		if (choices.isEmpty()) {
			return Component.translatable("work.vailor_machina.choose_empty");
		}
		RecipeHolder<MachineRecipe> next = choices.get((place(choices) + 1) % choices.size());
		if (choices.size() > 1 && !getItem(OUTPUT).isEmpty()) {
			empty(player);
		}
		chosen = idOf(next);
		setChanged();
		return Component.translatable("work.vailor_machina.makes", next.value().result().create().getHoverName());
	}

	@Override
	public Component report() {
		Component said = super.report();
		ItemStack input = getItem(INPUT);
		if (level == null || input.isEmpty()) {
			return said;
		}
		List<RecipeHolder<MachineRecipe>> choices = MachineRecipe.choices(kind, level, input);
		return choices.size() < 2 ? said : Component.empty().append(said).append(" ")
				.append(Component.translatable("work.vailor_machina.makes_choice", choices.get(place(choices)).value().result().create().getHoverName()));
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putString("chosen", chosen);
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		chosen = input.getStringOr("chosen", "");
	}
}
