package com.vailor.harvest.infrastructure.cooking;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** What one item becomes under a knife. */
public record CuttingRecipe(Ingredient ingredient, List<ItemStackTemplate> results) implements StationRecipe<SingleRecipeInput> {
	private static final MapCodec<CuttingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Ingredient.CODEC.fieldOf("ingredient").forGetter(CuttingRecipe::ingredient),
			ItemStackTemplate.CODEC.listOf(1, 4).fieldOf("results").forGetter(CuttingRecipe::results)
	).apply(i, CuttingRecipe::new));
	private static final StreamCodec<RegistryFriendlyByteBuf, CuttingRecipe> STREAM_CODEC = StreamCodec.composite(
			Ingredient.CONTENTS_STREAM_CODEC, CuttingRecipe::ingredient,
			ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()), CuttingRecipe::results,
			CuttingRecipe::new);
	public static final RecipeSerializer<CuttingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return ingredient.test(input.item());
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input) {
		return results.getFirst().create();
	}

	@Override
	public RecipeSerializer<CuttingRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<CuttingRecipe> getType() {
		return CookingContent.CUTTING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.create(ingredient);
	}
}
