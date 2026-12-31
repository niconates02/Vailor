package com.vailor.refrain.client;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Color;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Which picture an allay of each color wears. */
public final class Looks {
	/** The color, on its way from the allay to whoever draws it. */
	public static final RenderStateDataKey<Color> COLOR = RenderStateDataKey.create(() -> "vailor_refrain:color");
	/** Only for a gray one: how much better it feels, from 0 to 1. */
	public static final RenderStateDataKey<Float> CHEER = RenderStateDataKey.create(() -> "vailor_refrain:cheer");
	private static final Identifier WIDE_AWAKE = RefrainMod.id("textures/entity/allay/gray_awake.png");
	private static final Map<Color, Identifier> TEXTURES = new EnumMap<>(Color.class);
	private static final Map<Color, Identifier> GLOWS = new EnumMap<>(Color.class);

	static {
		for (Color color : Color.values()) {
			TEXTURES.put(color, RefrainMod.id("textures/entity/allay/" + color.id() + ".png"));
			GLOWS.put(color, RefrainMod.id("textures/entity/allay/" + color.id() + "_glow.png"));
		}
	}

	private Looks() {
	}

	public static Identifier glow(Color color) {
		return GLOWS.get(color);
	}

	public static Identifier texture(Color color, @Nullable Float cheer) {
		return cheer != null && cheer > .5F ? WIDE_AWAKE : TEXTURES.get(color);
	}
}
