package com.vailor.harvest.infrastructure.cooking;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.vailor.harvest.domain.cooking.Matching;
import com.vailor.harvest.domain.cooking.Portions;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * What several ingredients become in a hearthpot, in whatever order they went in.
 *
 * @param result  one portion
 * @param serving what a portion is taken out with, or empty when it is taken by hand
 */
public record PotRecipe(List<Ingredient> ingredients, ItemStackTemplate result, int portions,
		Optional<ItemStackTemplate> serving, int ticks) implements StationRecipe<PotRecipe.Contents> {
	/** The filled places of a pot. */
	public record Contents(List<ItemStack> stacks) implements RecipeInput {
		@Override
		public ItemStack getItem(int index) {
			return stacks.get(index);
		}

		@Override
		public int size() {
			return stacks.size();
		}
	}

	public static final int DEFAULT_TICKS = 400;
	private static final MapCodec<PotRecipe> CODEC = RecordCodecBuilder.<PotRecipe>mapCodec(i -> i.group(
			Ingredient.CODEC.listOf(1, Portions.POT_SIZE).fieldOf("ingredients").forGetter(PotRecipe::ingredients),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(PotRecipe::result),
			ExtraCodecs.POSITIVE_INT.fieldOf("portions").forGetter(PotRecipe::portions),
			ItemStackTemplate.CODEC.optionalFieldOf("serving").forGetter(PotRecipe::serving),
			ExtraCodecs.intRange(1, Short.MAX_VALUE).optionalFieldOf("cooking_time", DEFAULT_TICKS).forGetter(PotRecipe::ticks)
	).apply(i, PotRecipe::new)).validate(recipe -> recipe.portions > recipe.ingredients.size()
			? DataResult.error(() -> "A pot cannot give more portions than ingredients")
			: DataResult.success(recipe));
	private static final StreamCodec<RegistryFriendlyByteBuf, PotRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), PotRecipe::ingredients,
			ItemStackTemplate.STREAM_CODEC, PotRecipe::result,
			ByteBufCodecs.VAR_INT, PotRecipe::portions,
			ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs::optional), PotRecipe::serving,
			ByteBufCodecs.VAR_INT, PotRecipe::ticks,
			PotRecipe::new);
	public static final RecipeSerializer<PotRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	@Override
	public boolean matches(Contents contents, Level level) {
		return Matching.exact(ingredients.size(), contents.size(),
				(want, i) -> ingredients.get(want).test(contents.getItem(i)));
	}

	@Override
	public ItemStack assemble(Contents contents) {
		return result.create();
	}

	@Override
	public RecipeSerializer<PotRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<PotRecipe> getType() {
		return CookingContent.HEARTHPOT_COOKING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(ingredients);
	}
}
