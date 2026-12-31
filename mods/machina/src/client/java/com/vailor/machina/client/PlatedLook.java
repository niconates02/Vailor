package com.vailor.machina.client;

import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.platform.NativeImage;
import com.vailor.machina.MachinaMod;
import com.vailor.machina.client.mixin.ItemStackRenderStateAccessor;
import com.vailor.machina.client.mixin.LayerRenderStateAccessor;
import com.vailor.machina.domain.metal.Metallurgy;
import com.vailor.machina.domain.metal.Plating;
import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

/**
 * Gives plated gear, ours or not, a thin rim of its coat along the edges of the metal. What it is made of stays in sight, and so does
 * every armor trim: the rim is never drawn over one. Nothing of it is on disk.
 */
public final class PlatedLook {
	/** The wood, cord and leather of handles, which take no metal: the game's own, its netherite ones, and ours. */
	private static final Set<Integer> HANDLES = Set.of(0x281E0B, 0x493615, 0x684E1E, 0x896727, 0x411805, 0x67290B, 0x834121, 0xA34B22, 0xBA5F34,
			0x231012, 0x2F2122, 0x4F3C3E, 0x603432, 0x734543,
			0x2A1F0C, 0x664D1E, 0x89692D, 0x4A3716, 0x4A2412, 0x864322, 0xA85C33, 0x1B1012, 0x432B2D, 0x5B3D3E, 0x2E1D20, 0x2B1518, 0x4E2A2B, 0x6B3F3B, 0x2E1C12, 0x4A2F1E, 0x6A4630);
	private static final String WORN = "worn";
	private static final Set<Identifier> KNOWN = new HashSet<>();
	/** How far the rim stands out from the faces below it, in blocks. */
	private static final float OUT = 0.003F;
	/** By identity, for a list of quads is long to compare, and gone when the game loads its models anew. */
	private static final Map<ItemQuads, Map<Plating, ItemQuads>> QUADS = new MapMaker().weakKeys().makeMap();

	/** Which of the six shades the rim runs between, counted from 0. */
	private static final float DARK = 2.2F;
	private static final float LIGHT = 4.7F;
	private static final float GROOVE = 0.86F;
	private static final Set<Integer> SHARED = Set.of(0x231012, 0x2F2122);

	private PlatedLook() {
	}

	/** The texture of worn armor with a rim. Trims are drawn over it by the game. */
	public static Identifier texture(Identifier plain, Plating plating) {
		return texture(plain, plating, WORN, PlatedLook::inlay);
	}

	/** It is made when it is first drawn, and again whenever resources are loaded. */
	private static Identifier texture(Identifier plain, Plating plating, String use, BiConsumer<NativeImage, Map<Pixel, Integer>> painter) {
		Identifier to = MachinaMod.id("plated/" + plating.id() + "/" + use + "/" + plain.getNamespace() + "/" + plain.getPath());
		if (KNOWN.add(to)) {
			Minecraft.getInstance().getTextureManager().registerProvider(to, new TextureProvider2d() {
				@Override
				public TextureContents prepareState(ResourceManager resources, Identifier self) throws IOException {
					TextureContents contents = TextureContents.load(resources, plain);
					painter.accept(contents.image(), rim(contents.image(), Metallurgy.SHADES.get(plating.id()), use.equals(WORN)));
					return contents;
				}
			});
		}
		return to;
	}

	/** For the layers of an item from this one on. */
	public static void plate(ItemStackRenderState item, int first, Plating plating) {
		ItemStackRenderStateAccessor all = (ItemStackRenderStateAccessor) item;
		for (int i = first; i < all.vailor_machina$count(); i++) {
			ItemStackRenderState.LayerRenderState layer = all.vailor_machina$layers()[i];
			ItemQuads quads = ((LayerRenderStateAccessor) layer).vailor_machina$quads();
			if (!quads.isEmpty()) {
				layer.setQuads(QUADS.computeIfAbsent(quads, q -> new EnumMap<>(Plating.class)).computeIfAbsent(plating, p -> rimmed(quads, p)));
			}
		}
		item.appendModelIdentityElement(plating);
	}

	/** The item as it is, and over it the rim, which has holes where a trim is. */
	private static ItemQuads rimmed(ItemQuads quads, Plating plating) {
		List<TextureAtlasSprite> trims = quads.all().stream().map(quad -> quad.materialInfo().sprite()).filter(PlatedLook::isTrim).distinct().toList();
		List<BakedQuad> all = new ArrayList<>(quads.all());
		for (BakedQuad quad : quads.all()) {
			TextureAtlasSprite sprite = quad.materialInfo().sprite();
			if (!isTrim(sprite) && !sprite.contents().isAnimated()) {
				all.add(rim(quad, plating, trims));
			}
		}
		return ItemQuads.split(all);
	}

	private static boolean isTrim(TextureAtlasSprite sprite) {
		return sprite.contents().name().getPath().startsWith("trims/");
	}

	/** The same face a hair further out, with a picture of its own instead of a place in the atlas. */
	private static BakedQuad rim(BakedQuad quad, Plating plating, List<TextureAtlasSprite> trims) {
		BakedQuad.MaterialInfo old = quad.materialInfo();
		TextureAtlasSprite sprite = old.sprite();
		int width = sprite.contents().width();
		int height = sprite.contents().height();
		// Copied now: the sprites are gone by the time resources are loaded again.
		BitSet covered = new BitSet(width * height);
		for (TextureAtlasSprite trim : trims) {
			for (int at = 0; at < width * height; at++) {
				if (!trim.contents().isTransparent(0, at % width * trim.contents().width() / width, at / width * trim.contents().height() / height)) {
					covered.set(at);
				}
			}
		}
		String use = trims.isEmpty() ? "item" : "item/" + trims.stream().map(trim -> trim.contents().name().getPath()).collect(Collectors.joining("/"));
		Identifier texture = texture(sprite.contents().name().withPath(path -> "textures/" + path + ".png"), plating, use, (image, rim) -> {
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = 0; x < image.getWidth(); x++) {
					image.setPixel(x, y, covered.get(y * width + x) ? 0 : rim.getOrDefault(new Pixel(x, y), 0));
				}
			}
		});
		BakedQuad.MaterialInfo plated = new BakedQuad.MaterialInfo(sprite, old.layer(), RenderTypes.itemCutout(texture), RenderTypes.itemCutoutGlint(texture),
				RenderTypes.itemCutoutGlintSpecial(texture), -1, old.shadeDirectionOverride(), old.lightEmission());
		Vector3f out = new Vector3f(quad.direction().getStepX(), quad.direction().getStepY(), quad.direction().getStepZ()).mul(OUT);
		return new BakedQuad(out.add(quad.position0(), new Vector3f()), out.add(quad.position1(), new Vector3f()), out.add(quad.position2(), new Vector3f()),
				out.add(quad.position3(), new Vector3f()), own(quad.packedUV0(), sprite), own(quad.packedUV1(), sprite), own(quad.packedUV2(), sprite),
				own(quad.packedUV3(), sprite), quad.direction(), plated);
	}

	private static long own(long uv, TextureAtlasSprite sprite) {
		return UVPair.pack((UVPair.unpackU(uv) - sprite.getU0()) / (sprite.getU1() - sprite.getU0()), (UVPair.unpackV(uv) - sprite.getV0()) / (sprite.getV1() - sprite.getV0()));
	}

	private record Pixel(int x, int y) {
	}

	/** A rectangle of a texture: one side of a box of the armor model, in a picture 64 wide. */
	private record Side(int x, int y, int width, int height) {
	}

	/** The sides of head, hat, body, arm and leg, as the game lays them out. */
	private static final List<Side> SIDES = Stream.of(new int[][] {{0, 0, 8, 8, 8}, {32, 0, 8, 8, 8}, {16, 16, 8, 12, 4}, {40, 16, 4, 12, 4}, {0, 16, 4, 12, 4}}).flatMap(box -> {
		int u = box[0], v = box[1], wide = box[2], high = box[3], deep = box[4];
		return Stream.of(new Side(u + deep, v, wide, deep), new Side(u + deep + wide, v, wide, deep), new Side(u, v + deep, deep, high), new Side(u + deep, v + deep, wide, high),
				new Side(u + deep + wide, v + deep, deep, high), new Side(u + 2 * deep + wide, v + deep, wide, high));
	}).toList();

	/** Where the metal ends, in the shades of the coat: light above and on the left, darker below, as light falls in the game's pictures. */
	private static Map<Pixel, Integer> rim(NativeImage image, List<Integer> shades, boolean worn) {
		Map<Pixel, Integer> rim = new HashMap<>();
		float low = 255;
		float high = 0;
		for (int y = 0; y < image.getHeight(); y++) {
			for (int x = 0; x < image.getWidth(); x++) {
				int color = image.getPixel(x, y);
				if (isMetal(image, x, y) && (ends(image, x, y, -1, 0, worn) || ends(image, x, y, 1, 0, worn) || ends(image, x, y, 0, -1, worn) || ends(image, x, y, 0, 1, worn))) {
					rim.put(new Pixel(x, y), color);
					low = Math.min(low, light(color));
					high = Math.max(high, light(color));
				}
			}
		}
		float darkest = low;
		float range = high - low;
		rim.replaceAll((at, color) -> {
			boolean lit = ends(image, at.x, at.y, -1, 0, worn) || ends(image, at.x, at.y, 0, -1, worn);
			boolean dim = ends(image, at.x, at.y, 1, 0, worn) || ends(image, at.x, at.y, 0, 1, worn);
			float bright = 0.45F * (range < 1 ? 0.5F : (light(color) - darkest) / range) + 0.55F * (lit == dim ? 0.5F : lit ? 1 : 0);
			float shade = DARK + (LIGHT - DARK) * bright;
			int below = (int) shade;
			return color & 0xFF000000 | between(shades.get(below), shades.get(below + 1), shade - below);
		});
		return rim;
	}

	/** On worn armor the rim lies in a shallow groove, which sets it off from the metal below. */
	private static void inlay(NativeImage image, Map<Pixel, Integer> rim) {
		Set<Pixel> groove = new HashSet<>();
		rim.keySet().forEach(at -> {
			for (Direction to : Direction.Plane.HORIZONTAL) {
				Pixel next = new Pixel(at.x + to.getStepX(), at.y + to.getStepZ());
				if (!rim.containsKey(next) && isInside(image, next.x, next.y) && side(image, next.x, next.y) == side(image, at.x, at.y)) {
					groove.add(next);
				}
			}
		});
		groove.forEach(at -> image.setPixel(at.x, at.y, ARGB.scaleRGB(image.getPixel(at.x, at.y), GROOVE)));
		rim.forEach((at, color) -> image.setPixel(at.x, at.y, color));
	}

	/** Whether the metal ends in that direction. Worn armor goes on around the corner where a side of a box ends, an item does not go on beyond its picture. */
	private static boolean ends(NativeImage image, int x, int y, int dx, int dy, boolean worn) {
		if (!isInside(image, x + dx, y + dy)) {
			return !worn;
		}
		return image.getPixel(x + dx, y + dy) >>> 24 == 0 && (!worn || side(image, x, y) == side(image, x + dx, y + dy));
	}

	private static boolean isInside(NativeImage image, int x, int y) {
		return x >= 0 && y >= 0 && x < image.getWidth() && y < image.getHeight();
	}

	/** Which side of a box is drawn there, or -1. Armor of babies is laid out otherwise and counts as one side. */
	private static int side(NativeImage image, int x, int y) {
		if (image.getWidth() != 2 * image.getHeight() || image.getWidth() % 64 != 0) {
			return -1;
		}
		int size = image.getWidth() / 64;
		for (int i = 0; i < SIDES.size(); i++) {
			Side side = SIDES.get(i);
			if (x / size >= side.x && x / size < side.x + side.width && y / size >= side.y && y / size < side.y + side.height) {
				return i;
			}
		}
		return -1;
	}

	/** The darkest pixels of netherite are those of its handles as well, so there it counts what lies beside them. */
	private static boolean isMetal(NativeImage image, int x, int y) {
		int color = image.getPixel(x, y);
		if (!SHARED.contains(color & 0xFFFFFF)) {
			return isMetal(color);
		}
		return Direction.Plane.HORIZONTAL.stream().anyMatch(to -> isInside(image, x + to.getStepX(), y + to.getStepZ()) && isMetal(image.getPixel(x + to.getStepX(), y + to.getStepZ())));
	}

	private static boolean isMetal(int color) {
		return color >>> 24 != 0 && !HANDLES.contains(color & 0xFFFFFF);
	}

	private static float light(int color) {
		return 0.3F * (color >> 16 & 255) + 0.59F * (color >> 8 & 255) + 0.11F * (color & 255);
	}

	private static int between(int a, int b, float part) {
		int color = 0;
		for (int shift = 16; shift >= 0; shift -= 8) {
			color |= Math.round((a >> shift & 255) * (1 - part) + (b >> shift & 255) * part) << shift;
		}
		return color;
	}
}
