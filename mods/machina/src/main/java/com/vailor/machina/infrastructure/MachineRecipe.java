package com.vailor.machina.infrastructure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.machine.Job;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** What a machine makes of one item, and for how many turns. Synced to clients so slots know what they take. */
public record MachineRecipe(Kind kind, Ingredient ingredient, ItemStackTemplate result, int turns)
		implements Recipe<SingleRecipeInput> {
	private static final int MOST_TURNS = Short.MAX_VALUE / Job.WORK_PER_TURN;

	/** One kind for each machine. The names are recipe type ids. */
	public enum Kind {
		GRISTING("gristing"),
		MILLING("milling"),
		HAMMERING("hammering"),
		ROLLING("rolling"),
		DRAWING("drawing"),
		TURNING("turning"),
		STAMPING("stamping");

		private final String id;
		private final RecipeType<MachineRecipe> type;
		private final RecipeSerializer<MachineRecipe> serializer;

		Kind(String id) {
			this.id = id;
			this.type = new RecipeType<>() {
				@Override
				public String toString() {
					return MachinaMod.id(id).toString();
				}
			};
			MapCodec<MachineRecipe> codec = RecordCodecBuilder.mapCodec(i -> i.group(
					Ingredient.CODEC.fieldOf("ingredient").forGetter(MachineRecipe::ingredient),
					ItemStackTemplate.CODEC.fieldOf("result").forGetter(MachineRecipe::result),
					ExtraCodecs.intRange(1, MOST_TURNS).fieldOf("turns").forGetter(MachineRecipe::turns)
			).apply(i, (ingredient, result, turns) -> new MachineRecipe(this, ingredient, result, turns)));
			StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> stream = StreamCodec.composite(
					Ingredient.CONTENTS_STREAM_CODEC, MachineRecipe::ingredient,
					ItemStackTemplate.STREAM_CODEC, MachineRecipe::result,
					ByteBufCodecs.VAR_INT, MachineRecipe::turns,
					(ingredient, result, turns) -> new MachineRecipe(this, ingredient, result, turns));
			this.serializer = new RecipeSerializer<>(codec, stream);
		}

		public RecipeType<MachineRecipe> type() {
			return type;
		}
	}

	static void register() {
		for (Kind kind : Kind.values()) {
			Registry.register(BuiltInRegistries.RECIPE_TYPE, MachinaMod.id(kind.id), kind.type);
			Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, MachinaMod.id(kind.id), kind.serializer);
			RecipeSynchronization.synchronizeRecipeSerializer(kind.serializer);
		}
	}

	public static Optional<WorkingBlockEntity.Work> work(Kind kind, Level level, ItemStack input) {
		return level.recipeAccess().getSynchronizedRecipes().getFirstMatch(kind.type, new SingleRecipeInput(input), level)
				.map(found -> new WorkingBlockEntity.Work(
						new Job(found.id().identifier().toString(), found.value().turns()), 1, found.value().result().create()));
	}

	/** All that a machine can make of an item, in the order a player goes through them: our own things first, then whatever it makes most of. */
	static List<RecipeHolder<MachineRecipe>> choices(Kind kind, Level level, ItemStack input) {
		return level.recipeAccess().getSynchronizedRecipes().getAllMatches(kind.type, new SingleRecipeInput(input), level)
				.sorted(Comparator.comparing((RecipeHolder<MachineRecipe> r) -> BuiltInRegistries.ITEM.getKey(r.value().result().create().getItem()).getNamespace().equals("minecraft"))
						.thenComparing(r -> -r.value().result().create().getCount())
						.thenComparing(r -> r.id().identifier().toString()))
				.toList();
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return ingredient.test(input.item());
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return result.create();
	}

	/** Keeps it out of the recipe book, which has no page for this machine. */
	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public RecipeSerializer<MachineRecipe> getSerializer() {
		return kind.serializer;
	}

	@Override
	public RecipeType<MachineRecipe> getType() {
		return kind.type;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(ingredient);
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.FURNACE_MISC;
	}
}
