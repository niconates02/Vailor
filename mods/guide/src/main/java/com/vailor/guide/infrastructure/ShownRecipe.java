package com.vailor.guide.infrastructure;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.vailor.guide.domain.Book;
import com.vailor.guide.domain.Page;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/**
 * A recipe as this server has it, ready to be drawn: a client knows no recipes of its own.
 *
 * @param width   slots in a row
 * @param station where it is made; empty for the machines of our mods, whose pages name it themselves
 * @param serving what each portion is filled into, or empty
 */
public record ShownRecipe(int width, List<SlotDisplay> slots, SlotDisplay result, SlotDisplay station, SlotDisplay serving) {
	private static final int ROW = 3;
	static final StreamCodec<RegistryFriendlyByteBuf, ShownRecipe> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ShownRecipe::width,
			SlotDisplay.STREAM_CODEC.apply(ByteBufCodecs.list()), ShownRecipe::slots,
			SlotDisplay.STREAM_CODEC, ShownRecipe::result,
			SlotDisplay.STREAM_CODEC, ShownRecipe::station,
			SlotDisplay.STREAM_CODEC, ShownRecipe::serving,
			ShownRecipe::new);

	/** Every recipe that a book draws. One that this server does not have is left out, and its page says so. */
	public static Map<String, ShownRecipe> in(Book book, MinecraftServer server) {
		Map<String, ShownRecipe> found = new HashMap<>();
		for (Book.Leaf leaf : book.leaves()) {
			if (leaf.page() != null && leaf.page().kind() == Page.Kind.RECIPE) {
				String id = leaf.page().recipe();
				server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse(id)))
						.ifPresent(recipe -> found.put(id, of(recipe.value(), server.registryAccess())));
			}
		}
		return found;
	}

	private static ShownRecipe of(Recipe<?> recipe, RegistryAccess registries) {
		for (RecipeDisplay display : recipe.display()) {
			switch (display) {
				case ShapedCraftingRecipeDisplay shaped -> {
					return new ShownRecipe(shaped.width(), shaped.ingredients(), shaped.result(), shaped.craftingStation(), SlotDisplay.Empty.INSTANCE);
				}
				case ShapelessCraftingRecipeDisplay loose -> {
					return new ShownRecipe(Math.min(ROW, loose.ingredients().size()), loose.ingredients(), loose.result(), loose.craftingStation(), SlotDisplay.Empty.INSTANCE);
				}
				case FurnaceRecipeDisplay furnace -> {
					return new ShownRecipe(1, List.of(furnace.ingredient()), furnace.result(), furnace.craftingStation(), SlotDisplay.Empty.INSTANCE);
				}
				default -> {
				}
			}
		}
		return written(recipe, registries);
	}

	/** The machines of our mods have no display. Their recipes are read as they are written in a data file. */
	private static ShownRecipe written(Recipe<?> recipe, RegistryAccess registries) {
		RegistryOps<JsonElement> ops = registries.createSerializationContext(JsonOps.INSTANCE);
		JsonObject json = Recipe.DIRECT_CODEC.encodeStart(ops, recipe).getOrThrow().getAsJsonObject();
		JsonElement made = json.has("result") ? json.get("result") : json.getAsJsonArray("results").get(0);
		ItemStackTemplate result = ItemStackTemplate.CODEC.parse(ops, made).getOrThrow();
		if (json.has("portions")) {
			result = result.withCount(json.get("portions").getAsInt());
		}
		List<SlotDisplay> slots = recipe.placementInfo().ingredients().stream().map(Ingredient::display).toList();
		SlotDisplay serving = json.has("serving") ? new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.CODEC.parse(ops, json.get("serving")).getOrThrow())
				: SlotDisplay.Empty.INSTANCE;
		return new ShownRecipe(Math.clamp(slots.size(), 1, ROW), slots, new SlotDisplay.ItemStackSlotDisplay(result), SlotDisplay.Empty.INSTANCE, serving);
	}
}
