package com.vailor.dread.client;

import com.vailor.dread.DreadMod;
import com.vailor.dread.domain.LastLooks;
import com.vailor.dread.infrastructure.trophy.WatchingLens;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * What a player sees through a watching lens: an outline round whatever looks at them, or just did. The lens
 * itself is not drawn in the hand then. It is before the eye, so all there is of it is its rim and its colour.
 */
public final class LensSight {
	/** Old amber. The outline is as bright as its colour, so a dull one is a faint one. */
	public static final int GLOW = 0xFF8A6428;
	private static final Identifier VIEW = DreadMod.id("textures/misc/watching_lens_view.png");
	private static final int TICKS_BETWEEN_LOOKS = 4;
	private static final LastLooks<Integer> LOOKS = new LastLooks<>();

	private LensSight() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(LensSight::tick);
		HudElementRegistry.attachElementBefore(VanillaHudElements.CROSSHAIR, DreadMod.id("watching_lens"), LensSight::drawView);
	}

	private static void drawView(GuiGraphicsExtractor graphics) {
		Minecraft game = Minecraft.getInstance();
		if (game.player != null && game.options.getCameraType().isFirstPerson() && WatchingLens.isHeldUpBy(game.player)) {
			int width = graphics.guiWidth();
			int height = graphics.guiHeight();
			graphics.blit(GuiPipeline.TEXTURED, VIEW, 0, 0, 0, 0, width, height, width, height);
		}
	}

	private static void tick(Minecraft game) {
		Player player = game.player;
		if (player == null || game.level == null || !WatchingLens.isHeldUpBy(player)) {
			LOOKS.clear();
			return;
		}
		long now = game.level.getGameTime();
		if (now % TICKS_BETWEEN_LOOKS != 0) {
			return;
		}
		LOOKS.forgetOld(now);
		for (Entity entity : game.level.getEntities(player, player.getBoundingBox().inflate(WatchingLens.RANGE))) {
			if (WatchingLens.isLookingAt(entity, player)) {
				LOOKS.looked(entity.getId(), now);
			}
		}
	}

	public static boolean shows(Entity entity) {
		return LOOKS.wasLooking(entity.getId(), entity.level().getGameTime());
	}
}
