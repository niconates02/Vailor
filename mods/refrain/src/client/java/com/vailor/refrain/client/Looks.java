package com.vailor.refrain.client;

import com.vailor.refrain.RefrainMod;
import com.vailor.refrain.domain.Color;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.resources.Identifier;

/** Which picture an allay of each color wears. */
public final class Looks {
	/** The color, on its way from the allay to whoever draws it. */
	public static final RenderStateDataKey<Color> COLOR = RenderStateDataKey.create(() -> "vailor_refrain:color");
	private static final Map<Color, Identifier> TEXTURES = new EnumMap<>(Color.class);

	static {
		for (Color color : Color.values()) {
			TEXTURES.put(color, RefrainMod.id("textures/entity/allay/" + color.id() + ".png"));
		}
	}

	private Looks() {
	}

	public static Identifier texture(Color color) {
		return TEXTURES.get(color);
	}
}
