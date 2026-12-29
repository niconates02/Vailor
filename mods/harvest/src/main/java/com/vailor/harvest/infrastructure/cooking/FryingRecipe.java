package com.vailor.harvest.infrastructure.cooking;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** What one item becomes in a skillet. */
public record FryingRecipe(Ingredient ingredient, ItemStackTemplate result, int ticks) implements StationRecipe<SingleRecipeInput> {
	private static final MapCodec<FryingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(FryingRecipe::ingredient),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(FryingRecipe::result),
			ExtraCodecs.intRange(1, Short.MAX_VALUE).optionalFieldOf("cooking_time", 100).forGetter(FryingRecipe::ticks)
	).apply(i, FryingRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, FryingRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, FryingRecipe::ingredient,
			ItemStackTemplate.STREAM_CODEC, FryingRecipe::result,
			ByteBufCodecs.VAR_INT, FryingRecipe::ticks,
			FryingRecipe::new);
	public static final RecipeSerializer<FryingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return ingredient.test(input.item());
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return result.create();
	}

	@Override
	public RecipeSerializer<FryingRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<FryingRecipe> getType() {
		return CookingContent.FRYING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(ingredient);
	}
}
