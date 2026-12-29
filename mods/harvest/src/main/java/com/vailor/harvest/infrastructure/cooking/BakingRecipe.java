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

/** What one item becomes in a clay oven. */
public record BakingRecipe(Ingredient ingredient, ItemStackTemplate result, int ticks) implements StationRecipe<SingleRecipeInput> {
	private static final MapCodec<BakingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(BakingRecipe::ingredient),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(BakingRecipe::result),
			ExtraCodecs.intRange(1, Short.MAX_VALUE).optionalFieldOf("cooking_time", 200).forGetter(BakingRecipe::ticks)
	).apply(i, BakingRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, BakingRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, BakingRecipe::ingredient,
			ItemStackTemplate.STREAM_CODEC, BakingRecipe::result,
			ByteBufCodecs.VAR_INT, BakingRecipe::ticks,
			BakingRecipe::new);
	public static final RecipeSerializer<BakingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return ingredient.test(input.item());
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return result.create();
	}

	@Override
	public RecipeSerializer<BakingRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<BakingRecipe> getType() {
		return CookingContent.BAKING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(ingredient);
	}
}
