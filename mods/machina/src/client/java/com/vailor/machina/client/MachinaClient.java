package com.vailor.machina.client;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.infrastructure.BellowsBlockEntity;
import com.vailor.machina.infrastructure.BeltBlockEntity;
import com.vailor.machina.infrastructure.CinderwheelBlockEntity;
import com.vailor.machina.infrastructure.GristjawBlockEntity;
import com.vailor.machina.infrastructure.HandCrankBlockEntity;
import com.vailor.machina.infrastructure.HauledBlockEntity;
import com.vailor.machina.infrastructure.MachinaContent;
import com.vailor.machina.infrastructure.MillHubBlockEntity;
import com.vailor.machina.infrastructure.MillstoneBlockEntity;
import com.vailor.machina.infrastructure.SawmillBlockEntity;
import com.vailor.machina.infrastructure.TurningBlockEntity;
import com.vailor.machina.infrastructure.WaterWheelBlockEntity;
import com.vailor.machina.infrastructure.WindlassBlockEntity;
import com.vailor.machina.infrastructure.metal.ConverterBlockEntity;
import com.vailor.machina.infrastructure.metal.CrucibleBlockEntity;
import com.vailor.machina.infrastructure.metal.DrawingBenchBlockEntity;
import com.vailor.machina.infrastructure.metal.LatheBlockEntity;
import com.vailor.machina.infrastructure.metal.PlatingBathBlockEntity;
import com.vailor.machina.infrastructure.metal.RollingMillBlockEntity;
import com.vailor.machina.infrastructure.metal.StampingPressBlockEntity;
import com.vailor.machina.infrastructure.metal.TripHammerBlockEntity;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class MachinaClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		WritableRegistry<MenuScreens.ScreenConstructor<?, ?>> screens =
				(WritableRegistry<MenuScreens.ScreenConstructor<?, ?>>) BuiltInClientRegistries.MENU_SCREEN;
		MenuScreens.register(screens, MachinaContent.CINDERWHEEL_MENU, CinderwheelScreen::new);
		MenuScreens.register(screens, MachinaContent.GRISTJAW_MENU, GristjawScreen::new);

		MovingModels.register();
		AlloyTrims.register();
		GremlinRenderer.register();
		renderer("turning", TurningRenderer.<TurningBlockEntity>big());
		renderer("hand_crank", TurningRenderer.<HandCrankBlockEntity>small());
		renderer("water_wheel", TurningRenderer.<WaterWheelBlockEntity>big());
		renderer("mill_hub", TurningRenderer.<MillHubBlockEntity>big());
		renderer("millstone", TurningRenderer.<MillstoneBlockEntity>small());
		renderer("belt", (BlockEntityRendererProvider<BeltBlockEntity, BeltRenderer.State>) BeltRenderer::new);
		renderer("bellows", TurningRenderer.<BellowsBlockEntity>small());
		renderer("windlass", (BlockEntityRendererProvider<WindlassBlockEntity, WindlassRenderer.State>) context -> new WindlassRenderer());
		renderer("hauled", (BlockEntityRendererProvider<HauledBlockEntity, HauledRenderer.State>) context -> new HauledRenderer());
		renderer("sawmill", TurningRenderer.<SawmillBlockEntity>small());
		renderer("cinderwheel", TurningRenderer.<CinderwheelBlockEntity>small());
		renderer("gristjaw", TurningRenderer.<GristjawBlockEntity>small());
		renderer("crucible", (BlockEntityRendererProvider<CrucibleBlockEntity, CrucibleRenderer.State>) CrucibleRenderer::new);
		renderer("plating_bath", (BlockEntityRendererProvider<PlatingBathBlockEntity, PlatingBathRenderer.State>) PlatingBathRenderer::new);
		renderer("trip_hammer", TurningRenderer.<TripHammerBlockEntity>big());
		renderer("rolling_mill", TurningRenderer.<RollingMillBlockEntity>big());
		renderer("drawing_bench", TurningRenderer.<DrawingBenchBlockEntity>big());
		renderer("lathe", TurningRenderer.<LatheBlockEntity>big());
		renderer("stamping_press", TurningRenderer.<StampingPressBlockEntity>big());
		renderer("converter", (BlockEntityRendererProvider<ConverterBlockEntity, ConverterRenderer.State>) context -> new ConverterRenderer());
	}

	/**
	 * The game finds a renderer by the id of its block entity type. Its registry refuses the same object
	 * twice, and the shared turning renderers are one object each, so every type gets a wrapper of its own.
	 */
	private static <T extends BlockEntity, S extends BlockEntityRenderState> void renderer(String type,
			BlockEntityRendererProvider<T, S> renderer) {
		Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER, MachinaMod.id(type),
				new BlockEntityRendererProvider<T, S>() {
					@Override
					public BlockEntityRenderer<T, S> create(Context context) {
						return renderer.create(context);
					}
				});
	}
}
