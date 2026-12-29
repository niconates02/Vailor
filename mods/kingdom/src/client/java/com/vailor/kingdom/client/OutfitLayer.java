package com.vailor.kingdom.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.vailor.kingdom.KingdomMod;
import com.vailor.kingdom.domain.person.Looks;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;

/** Dresses a person: eyes, legs, top, belt and boots, hair, beard, and what their work gives them to wear. */
final class OutfitLayer extends RenderLayer<SettlerRenderState, SettlerModel> {
	private static final int UNDYED = 0xFFFFFF;
	/** The realm's colours as cloth: a little duller than wool. */
	private static final Map<String, Integer> TABARDS = Map.of("red", 0xA8322B, "orange", 0xD9772B, "yellow", 0xDDB33C, "green", 0x5C7A2A,
			"cyan", 0x2A8586, "blue", 0x3A4A9C, "purple", 0x74389A, "white", 0xE8E6DE);

	OutfitLayer(RenderLayerParent<SettlerRenderState, SettlerModel> renderer) {
		super(renderer);
	}

	static Identifier texture(String name) {
		return KingdomMod.id("textures/entity/settler/" + name + ".png");
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, SettlerRenderState state, float yRot, float xRot) {
		Looks looks = state.looks;
		String build = Looks.name(looks.build());
		var pass = new Pass(poseStack, collector, light, state);
		pass.draw(isAsleep(state) ? "eyes_closed" : "eyes_" + Looks.name(looks.eyes()), isAsleep(state) ? looks.skin().colour() : UNDYED);
		pass.draw("bottom_" + Looks.name(looks.bottom()), looks.bottomColour().colour());
		pass.draw("top_" + Looks.name(looks.top()) + "_" + build, looks.topColour().colour());
		pass.draw("trim_" + Looks.name(looks.top()) + "_" + build, UNDYED);
		pass.draw("hair_" + Looks.name(looks.hair()), looks.hairColour().colour());
		if (looks.beard() != Looks.Beard.NONE) {
			pass.draw("beard_" + Looks.name(looks.beard()), looks.hairColour().colour());
		}
		if (isAsleep(state)) {
			return;
		}
		switch (state.post) {
			case "farmer", "hauler", "baker", "cook", "smith", "lumberjack", "fisher", "herder", "miner", "builder", "shopkeeper" -> pass.draw(state.post + "_" + build, UNDYED);
			case "guard", "day_guard", "archer" -> {
				pass.draw("tabard_" + build, TABARDS.getOrDefault(state.colour, UNDYED));
				boolean archer = state.post.equals("archer");
				pass.draw((archer ? "archer_" : "guard_") + build, UNDYED);
				if (!archer && state.headEquipment.isEmpty()) {
					pass.draw("guard_helmet", UNDYED);
				}
				if (!state.rank.isEmpty() && !state.rank.equals("recruit")) {
					pass.draw("rank_" + state.rank + "_" + build, UNDYED);
				}
			}
			default -> {
			}
		}
		if (state.hasBanner) {
			pass.draw("armband_" + build, TABARDS.getOrDefault(state.colour, UNDYED));
		}
	}

	private static boolean isAsleep(SettlerRenderState state) {
		return state.hasPose(Pose.SLEEPING) || state.isLying();
	}

	/** Each layer is drawn just over the last. */
	private final class Pass {
		private final PoseStack poseStack;
		private final SubmitNodeCollector collector;
		private final int light;
		private final SettlerRenderState state;
		private int order = 1;

		private Pass(PoseStack poseStack, SubmitNodeCollector collector, int light, SettlerRenderState state) {
			this.poseStack = poseStack;
			this.collector = collector;
			this.light = light;
			this.state = state;
		}

		private void draw(String texture, int colour) {
			coloredCutoutModelCopyLayerRender(getParentModel(), texture(texture), poseStack, collector, light, state, 0xFF000000 | colour, order++);
		}
	}
}
