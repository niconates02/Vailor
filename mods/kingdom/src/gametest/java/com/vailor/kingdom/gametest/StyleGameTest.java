package com.vailor.kingdom.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.style.Look;
import com.vailor.kingdom.domain.style.Look.Shape;
import com.vailor.kingdom.infrastructure.style.BracedDaubBlock;
import com.vailor.kingdom.infrastructure.style.BracedDaubBlock.Brace;
import com.vailor.kingdom.infrastructure.style.ChimneyPotBlock;
import com.vailor.kingdom.infrastructure.style.FlowerBoxBlock;
import com.vailor.kingdom.infrastructure.style.Looks;
import com.vailor.kingdom.infrastructure.style.ShutterBlock;
import com.vailor.kingdom.infrastructure.style.ShutterBlock.Leaves;
import com.vailor.kingdom.infrastructure.style.StyleContent;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The building blocks: placing, turning, using, breaking, crafting, and that each has everything it is drawn with. */
public final class StyleGameTest {
	private static final BlockPos CENTER = new BlockPos(3, 2, 3);
	private static final Block BRACED = StyleContent.BRACED.getFirst();

	/** The timber's foot is where the player aims, from either side of the wall. */
	@GameTest
	public void aBraceStandsWhereItIsAimed(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		helper.setBlock(CENTER, Blocks.STONE);
		for (Direction face : Direction.Plane.HORIZONTAL) {
			Direction.Axis along = face.getClockWise().getAxis();
			for (double foot : new double[] {0.1, 0.5, 0.9}) {
				BlockPos at = CENTER.relative(face);
				helper.setBlock(at, Blocks.AIR);
				Vec3 spot = Vec3.atLowerCornerOf(helper.absolutePos(CENTER)).add(0.5, 0.5, 0.5).relative(face, 0.5)
						.add(along == Direction.Axis.X ? foot - 0.5 : 0, 0, along == Direction.Axis.Z ? foot - 0.5 : 0);
				new ItemStack(BRACED).useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(BRACED),
						new BlockHitResult(spot, face, helper.absolutePos(CENTER), false)));
				helper.assertBlockProperty(at, BracedDaubBlock.AXIS, face.getAxis());
				helper.assertBlockProperty(at, BracedDaubBlock.BRACE, foot < 0.3 ? Brace.RISING : foot > 0.7 ? Brace.FALLING : Brace.UPRIGHT);
			}
		}
		helper.succeed();
	}

	@GameTest
	public void anAxeTurnsABrace(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack axe = new ItemStack(Items.IRON_AXE);
		player.setItemInHand(InteractionHand.MAIN_HAND, axe);
		helper.setBlock(CENTER, BRACED);
		for (Brace next : List.of(Brace.FALLING, Brace.CROSS, Brace.UPRIGHT, Brace.RISING)) {
			helper.useBlock(CENTER, player);
			helper.assertBlockProperty(CENTER, BracedDaubBlock.BRACE, next);
		}
		helper.assertValueEqual(axe.getDamageValue(), 4, "wear on the axe");
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		helper.useBlock(CENTER, player);
		helper.assertBlockProperty(CENTER, BracedDaubBlock.BRACE, Brace.RISING);
		helper.succeed();
	}

	/** Four quarter turns, or two mirrorings, bring back the same wall, and a half turn makes a rising timber fall. */
	@GameTest
	public void copiedWallsKeepTheirBraces(GameTestHelper helper) {
		for (BlockState state : BRACED.getStateDefinition().getPossibleStates()) {
			BlockState turned = state;
			for (int i = 0; i < 4; i++) {
				turned = turned.rotate(Rotation.CLOCKWISE_90);
				helper.assertTrue(turned.getValue(BracedDaubBlock.AXIS) == state.getValue(BracedDaubBlock.AXIS) == (i % 2 == 1), "the way it faces after a turn");
			}
			helper.assertValueEqual(turned, state, "after a whole turn");
			helper.assertValueEqual(state.rotate(Rotation.CLOCKWISE_90).rotate(Rotation.CLOCKWISE_90), state.rotate(Rotation.CLOCKWISE_180), "after half a turn");
			for (Mirror mirror : Mirror.values()) {
				helper.assertValueEqual(state.mirror(mirror).mirror(mirror), state, "mirrored twice");
			}
		}
		BlockState rising = BRACED.defaultBlockState();
		helper.assertValueEqual(rising.rotate(Rotation.CLOCKWISE_180).getValue(BracedDaubBlock.BRACE), Brace.FALLING, "seen after half a turn");
		helper.succeed();
	}

	/** Two by three shutters are one pair, whichever way they face, and move together; the one window along does not. */
	@GameTest
	public void theShuttersOfAWindowMoveTogether(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.CREATIVE);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		Block shutter = StyleContent.SHUTTERS.getFirst();
		for (Direction facing : Direction.Plane.HORIZONTAL) {
			Direction left = facing.getClockWise();
			BlockState hung = shutter.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, facing).setValue(ShutterBlock.OPEN, true);
			BlockPos right = CENTER.relative(left.getOpposite());
			for (int up = 0; up < 3; up++) {
				helper.setBlock(right.above(up), hung);
				helper.assertBlockProperty(right.above(up), ShutterBlock.LEAVES, Leaves.SINGLE);
				helper.setBlock(CENTER.above(up), hung);
			}
			BlockPos other = CENTER.relative(left, 2);
			helper.setBlock(other, hung);
			for (int up = 0; up < 3; up++) {
				helper.assertBlockProperty(CENTER.above(up), ShutterBlock.LEAVES, Leaves.LEFT);
				helper.assertBlockProperty(right.above(up), ShutterBlock.LEAVES, Leaves.RIGHT);
			}
			for (boolean open : new boolean[] {false, true, false}) {
				helper.useBlock(open ? right : CENTER.above(), player);
				for (int up = 0; up < 3; up++) {
					helper.assertBlockProperty(CENTER.above(up), ShutterBlock.OPEN, open);
					helper.assertBlockProperty(right.above(up), ShutterBlock.OPEN, open);
				}
				helper.assertBlockProperty(other, ShutterBlock.OPEN, true);
			}
			helper.setBlock(CENTER, Blocks.AIR);
			helper.assertBlockProperty(right, ShutterBlock.LEAVES, Leaves.SINGLE);
			BlockPos.betweenClosed(1, 2, 1, 5, 4, 5).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
		}
		helper.succeed();
	}

	@GameTest
	public void aFlowerBoxIsPlantedAndEmptied(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		helper.setBlock(CENTER, StyleContent.FLOWER_BOX);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CORNFLOWER, 3));
		helper.useBlock(CENTER, player);
		helper.useBlock(CENTER, player);
		helper.assertBlockProperty(CENTER, FlowerBoxBlock.PLANTS, FlowerBoxBlock.Plants.CORNFLOWERS);
		helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "flowers left");
		helper.assertValueEqual(drops(helper, CENTER, ItemStack.EMPTY).stream().map(ItemStack::getItem).toList(),
				List.of(StyleContent.FLOWER_BOX.asItem(), Items.CORNFLOWER), "what a planted box drops");
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(CENTER, player);
		helper.assertBlockProperty(CENTER, FlowerBoxBlock.PLANTS, FlowerBoxBlock.Plants.EMPTY);
		helper.assertValueEqual(player.getInventory().countItem(Items.CORNFLOWER), 1, "flowers taken out");
		helper.succeed();
	}

	/** Adventure mode: a visitor may open shutters, as any door, but not change what somebody built. */
	@GameTest
	public void whoMayNotBuildChangesNothing(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.ADVENTURE);
		player.getAbilities().mayBuild = false;
		helper.setBlock(CENTER, BRACED);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
		helper.useBlock(CENTER, player);
		helper.assertBlockProperty(CENTER, BracedDaubBlock.BRACE, Brace.RISING);
		helper.setBlock(CENTER, StyleContent.FLOWER_BOX);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POPPY));
		helper.useBlock(CENTER, player);
		helper.assertBlockProperty(CENTER, FlowerBoxBlock.PLANTS, FlowerBoxBlock.Plants.EMPTY);
		helper.setBlock(CENTER, StyleContent.FLOWER_BOX.defaultBlockState().setValue(FlowerBoxBlock.PLANTS, FlowerBoxBlock.Plants.POPPIES));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		helper.useBlock(CENTER, player);
		helper.assertBlockProperty(CENTER, FlowerBoxBlock.PLANTS, FlowerBoxBlock.Plants.POPPIES);
		helper.succeed();
	}

	/** Through a chimney of solid bricks, and only while the fire is lit. */
	@GameTest
	public void aChimneyPotSmokesOverAFire(GameTestHelper helper) {
		BlockPos pot = CENTER.above(3);
		helper.setBlock(pot, StyleContent.CHIMNEY_POT);
		helper.setBlock(pot.below(), Blocks.BRICKS);
		helper.assertFalse(ChimneyPotBlock.smokes(helper.getLevel(), helper.absolutePos(pot)), "smoke without fire");
		for (Block hearth : List.of(Blocks.FURNACE, Blocks.SMOKER, Blocks.BLAST_FURNACE)) {
			for (boolean lit : new boolean[] {true, false}) {
				helper.setBlock(CENTER, hearth.defaultBlockState().setValue(AbstractFurnaceBlock.LIT, lit));
				helper.assertValueEqual(ChimneyPotBlock.smokes(helper.getLevel(), helper.absolutePos(pot)), lit, "smoke over " + hearth);
			}
		}
		helper.setBlock(CENTER, Blocks.CAMPFIRE);
		helper.assertTrue(ChimneyPotBlock.smokes(helper.getLevel(), helper.absolutePos(pot)), "no smoke over a campfire");
		helper.succeed();
	}

	/** Every block drops itself for the right tool, double slabs twice, and all but the pot for a bare hand too. */
	@GameTest
	public void everyBlockDropsItself(GameTestHelper helper) {
		for (Block block : StyleContent.all()) {
			helper.setBlock(CENTER, block);
			List<ItemStack> drops = drops(helper, CENTER, new ItemStack(Items.IRON_PICKAXE));
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), block + " drops " + drops);
			helper.assertValueEqual(helper.getBlockState(CENTER).requiresCorrectToolForDrops(), block == StyleContent.CHIMNEY_POT, "needs a tool: " + block);
			var tools = Stream.of(Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE, Items.IRON_PICKAXE)
					.filter(tool -> new ItemStack(tool).getDestroySpeed(helper.getBlockState(CENTER)) > 1).toList();
			helper.assertTrue(tools.size() == (block == StyleContent.LEADED_GLASS_PANE ? 0 : 1), block + " is dug fast with " + tools);
		}
		helper.succeed();
	}

	/** Each has a recipe that a table accepts. The basic ones are tried with what a player would lay out. */
	@GameTest
	public void everyBlockCanBeMade(GameTestHelper helper) {
		for (Block block : StyleContent.all()) {
			Identifier id = BuiltInRegistries.BLOCK.getKey(block);
			helper.assertTrue(helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent(), "no recipe for " + id);
		}
		ItemStack clay = new ItemStack(Items.CLAY_BALL), sand = new ItemStack(Items.SAND), wheat = new ItemStack(Items.WHEAT), stick = new ItemStack(Items.STICK);
		makes(helper, StyleContent.DAUB, 16, clay, sand, clay, sand, wheat, sand, clay, sand, clay);
		ItemStack daub = new ItemStack(StyleContent.DAUB);
		makes(helper, StyleContent.OCHRE_DAUB, 8, around(daub, new ItemStack(Items.DYE.pick(DyeColor.YELLOW))));
		makes(helper, StyleContent.FADED_RED_DAUB, 8, around(daub, new ItemStack(Items.DYE.pick(DyeColor.RED))));
		makes(helper, BRACED, 8, around(daub, new ItemStack(Items.STRIPPED_OAK_LOG)));
		makes(helper, StyleContent.BRACED.get(2), 8, around(daub, new ItemStack(Items.DARK_OAK_LOG)));
		makes(helper, StyleContent.THATCH, 6, wheat, wheat, wheat, stick, stick, stick);
		makes(helper, StyleContent.DARK_SHINGLES, 6, copies(new ItemStack(Items.SPRUCE_SLAB), 6));
		makes(helper, StyleContent.WEATHERED_SHINGLES, 6, copies(new ItemStack(Items.OAK_SLAB), 6));
		helper.succeed();
	}

	private static ItemStack[] copies(ItemStack stack, int count) {
		ItemStack[] all = new ItemStack[count];
		Arrays.fill(all, stack);
		return all;
	}

	private static ItemStack[] around(ItemStack outside, ItemStack middle) {
		ItemStack[] all = copies(outside, 9);
		all[4] = middle;
		return all;
	}

	private static void makes(GameTestHelper helper, Block what, int count, ItemStack... grid) {
		ServerLevel level = helper.getLevel();
		CraftingInput input = CraftingInput.of(3, grid.length / 3, List.of(grid));
		ItemStack made = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).map(found -> found.value().assemble(input)).orElse(ItemStack.EMPTY);
		helper.assertTrue(made.is(what.asItem()) && made.getCount() == count, "wanted " + count + " " + what + ", made " + made);
	}

	private static List<ItemStack> drops(GameTestHelper helper, BlockPos pos, ItemStack tool) {
		return Block.getDrops(helper.getBlockState(pos), helper.getLevel(), helper.absolutePos(pos), helper.getLevel().getBlockEntity(helper.absolutePos(pos)), null, tool);
	}

	/** No server ever loads these files, so a missing picture would otherwise be found by the first player who sees it. */
	@GameTest
	public void everyStateCanBeDrawn(GameTestHelper helper) {
		JsonObject words = json(helper, "lang/en_us.json");
		for (Block block : StyleContent.all()) {
			String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
			helper.assertTrue(words.has(block.getDescriptionId()), "no name for " + name);
			drawable(helper, json(helper, "items/" + name + ".json").getAsJsonObject("model").get("model").getAsString());
			JsonObject states = json(helper, "blockstates/" + name + ".json");
			if (states.has("multipart")) {
				states.getAsJsonArray("multipart").forEach(part -> drawable(helper, part.getAsJsonObject().getAsJsonObject("apply").get("model").getAsString()));
				continue;
			}
			JsonObject variants = states.getAsJsonObject("variants");
			for (BlockState state : block.getStateDefinition().getPossibleStates()) {
				List<String> fits = variants.keySet().stream().filter(when -> when.isEmpty() || Arrays.stream(when.split(",")).allMatch(part -> holds(state, part))).toList();
				helper.assertTrue(fits.size() == 1, state + " is drawn by " + fits);
				drawable(helper, variants.getAsJsonObject(fits.getFirst()).get("model").getAsString());
			}
		}
		helper.succeed();
	}

	private static boolean holds(BlockState state, String part) {
		String[] pair = part.split("=");
		Property<?> property = state.getBlock().getStateDefinition().getProperty(pair[0]);
		return property != null && valueOf(state, property).equals(pair[1]);
	}

	private static <T extends Comparable<T>> String valueOf(BlockState state, Property<T> property) {
		return property.getName(state.getValue(property));
	}

	private static void drawable(GameTestHelper helper, String model) {
		JsonObject drawn = json(helper, "models/" + own(model) + ".json");
		for (JsonElement texture : drawn.has("textures") ? drawn.getAsJsonObject("textures").asMap().values() : List.<JsonElement>of()) {
			String picture = texture.isJsonObject() ? texture.getAsJsonObject().get("sprite").getAsString() : texture.getAsString();
			if (picture.startsWith(KingdomMod.MOD_ID)) {
				helper.assertTrue(KingdomMod.class.getResource("/assets/vailor_kingdom/textures/" + own(picture) + ".png") != null, "no picture " + picture);
			}
		}
	}

	private static String own(String id) {
		return id.substring(id.indexOf(':') + 1);
	}

	private static JsonObject json(GameTestHelper helper, String path) {
		InputStream in = KingdomMod.class.getResourceAsStream("/assets/vailor_kingdom/" + path);
		helper.assertTrue(in != null, "no file " + path);
		return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** What the grades of a house are read from. */
	@GameTest
	public void blocksLookLikeWhatTheyAre(GameTestHelper helper) {
		looks(helper, Blocks.OAK_LOG, "minecraft:oak_log", Shape.POST, false);
		looks(helper, Blocks.QUARTZ_PILLAR, "minecraft:quartz_pillar", Shape.POST, true);
		looks(helper, Blocks.STONE_BRICKS, "minecraft:stone_brick", Shape.PLAIN, true);
		looks(helper, Blocks.STONE_BRICK_STAIRS, "minecraft:stone_brick", Shape.SLOPE, true);
		looks(helper, Blocks.GLASS, "minecraft:glass", Shape.WINDOW, false);
		looks(helper, StyleContent.LEADED_GLASS_PANE, "vailor_kingdom:leaded_glass_pane", Shape.WINDOW, false);
		looks(helper, StyleContent.DAUB, "vailor_kingdom:daub", Shape.PLAIN, false);
		for (Block block : List.of(Blocks.AIR, Blocks.OAK_DOOR, Blocks.OAK_FENCE, Blocks.BARREL, Blocks.LANTERN, Blocks.CRAFTING_TABLE, Blocks.OAK_LEAVES, StyleContent.CHIMNEY_POT,
				StyleContent.FLOWER_BOX)) {
			helper.assertTrue(Looks.of(block.defaultBlockState()) == null, block + " is not part of a wall");
		}
		helper.succeed();
	}

	private static void looks(GameTestHelper helper, Block block, String material, Shape shape, boolean stone) {
		helper.assertValueEqual(Looks.of(block.defaultBlockState()), new Look(material, shape, stone), "how " + block + " looks");
	}
}
