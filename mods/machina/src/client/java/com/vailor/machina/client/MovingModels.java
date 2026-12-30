package com.vailor.machina.client;

import com.vailor.machina.MachinaMod;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;

/**
 * The models of everything that turns, one JSON file each under models/block/moving. Each is made
 * standing on its axis, which is the vertical line through the middle of the block.
 */
enum MovingModels {
	SHAFT("shaft"),
	/** From the middle of the block to its top. */
	HALF_SHAFT("half_shaft"),
	/** A boss around a shaft where it leaves the top of a machine. */
	SHAFT_END("shaft_end"),
	SMALL_WHEEL("small_wheel"),
	LARGE_WHEEL("large_wheel"),
	CRANK("crank"),
	RUNNER_STONE("runner_stone"),
	WATER_WHEEL("water_wheel"),
	MILL_HUB("mill_hub"),
	SAIL("sail"),
	WHITE_SAIL("white_sail"),
	ORANGE_SAIL("orange_sail"),
	MAGENTA_SAIL("magenta_sail"),
	LIGHT_BLUE_SAIL("light_blue_sail"),
	YELLOW_SAIL("yellow_sail"),
	LIME_SAIL("lime_sail"),
	PINK_SAIL("pink_sail"),
	GRAY_SAIL("gray_sail"),
	LIGHT_GRAY_SAIL("light_gray_sail"),
	CYAN_SAIL("cyan_sail"),
	PURPLE_SAIL("purple_sail"),
	BLUE_SAIL("blue_sail"),
	BROWN_SAIL("brown_sail"),
	GREEN_SAIL("green_sail"),
	RED_SAIL("red_sail"),
	BLACK_SAIL("black_sail"),
	SAW_FRAME("saw_frame"),
	BELT_SLATS("belt_slats"),
	BELLOWS_FOLD("bellows_fold"),
	BELLOWS_LID("bellows_lid"),
	WINDLASS_DRUM("windlass_drum"),
	ROPE("rope"),
	CONVERTER_VESSEL("converter_vessel"),
	HAMMER("hammer"),
	/** Two flywheels on one axle, between which the hammer hangs. */
	HAMMER_WHEELS("hammer_wheels"),
	ROLLER("roller"),
	/** The drum of the drawing bench with its wire. */
	WIRE_DRUM("wire_drum"),
	LATHE_WHEEL("lathe_wheel"),
	/** What is between the centers of the lathe. */
	LATHE_WORK("lathe_work"),
	PRESS_RAM("press_ram"),
	PRESS_WHEELS("press_wheels"),
	/** The top of what is in a crucible, tinted. The only one with a corner of the block for its origin. */
	MELT("melt");

	private final ExtraModelKey<BlockStateModel> key;
	private final String file;

	MovingModels(String file) {
		this.file = file;
		this.key = ExtraModelKey.create(() -> "vailor_machina:" + file);
	}

	static MovingModels sail(Optional<DyeColor> color) {
		return color.map(c -> valueOf(c.name() + "_SAIL")).orElse(SAIL);
	}

	static void register() {
		ModelLoadingPlugin.register(context -> {
			for (MovingModels model : values()) {
				context.addModel(model.key, SimpleUnbakedExtraModel.blockStateModel(MachinaMod.id("block/moving/" + model.file)));
			}
		});
	}

	/** Asked for each time, because reloading resource packs replaces the models. */
	List<BlockStateModelPart> parts() {
		List<BlockStateModelPart> parts = new ArrayList<>(1);
		BlockStateModel model = Minecraft.getInstance().getModelManager().getModel(key);
		if (model != null) {
			model.collectParts(RandomSource.create(0), parts);
		}
		return parts;
	}
}
