package com.vailor.machina.client;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.domain.gremlin.GremlinKind;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;

/**
 * One look of one family.
 *
 * @param glow only what glows in the dark: eyes, and what burns or shines in its skin
 */
record GremlinLook(GremlinKind kind, int number, ModelLayerLocation layer, Identifier texture, Identifier glow) {
	static final List<GremlinLook> ALL = new ArrayList<>();

	static {
		for (GremlinKind kind : GremlinKind.values()) {
			for (int number = 0; number < GremlinKind.LOOKS; number++) {
				String id = kind.id() + "_" + (number + 1);
				ALL.add(new GremlinLook(kind, number, new ModelLayerLocation(MachinaMod.id("gremlin"), id), MachinaMod.id("textures/entity/gremlin/" + id + ".png"),
						MachinaMod.id("textures/entity/gremlin/" + id + "_glow.png")));
			}
		}
	}

	static GremlinLook of(GremlinKind kind, int number) {
		return ALL.get(kind.ordinal() * GremlinKind.LOOKS + Math.floorMod(number, GremlinKind.LOOKS));
	}
}
