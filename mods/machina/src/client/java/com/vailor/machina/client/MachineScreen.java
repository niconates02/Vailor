package com.vailor.machina.client;

import com.vailor.machina.MachinaMod;
import com.vailor.machina.infrastructure.MachineMenu;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Draws a machine's background, load gauge and status line. The filled parts of the gauges sit
 * to the right of the 176-pixel background in the same texture.
 */
abstract class MachineScreen<T extends MachineMenu> extends AbstractContainerScreen<T> {
	private static final int GAUGE_X = 152;
	private static final int GAUGE_Y = 18;
	private static final int GAUGE_WIDTH = 12;
	private static final int GAUGE_HEIGHT = 50;
	private static final int TEXT_COLOR = 0xFF404040;
	private final Identifier texture;

	MachineScreen(T menu, Inventory inventory, Component title, String texture) {
		super(menu, inventory, title);
		this.texture = MachinaMod.id("textures/gui/container/" + texture + ".png");
	}

	/** Draws the fire or the progress bar. */
	protected abstract void drawWork(GuiGraphicsExtractor graphics);

	protected void part(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		if (width > 0 && height > 0) {
			graphics.blit(GuiPipeline.TEXTURED, texture, leftPos + x, topPos + y, u, v, width, height, 256, 256);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		part(graphics, 0, 0, 0, 0, imageWidth, imageHeight);
		int filled = menu.loadScaled(GAUGE_HEIGHT);
		part(graphics, GAUGE_X, GAUGE_Y + GAUGE_HEIGHT - filled, 176, GAUGE_HEIGHT - filled, GAUGE_WIDTH, filled);
		drawWork(graphics);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		graphics.text(font, Component.translatable(menu.statusKey()), 8, 18, TEXT_COLOR, false);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int x = graphics.mouseX() - leftPos - GAUGE_X;
		int y = graphics.mouseY() - topPos - GAUGE_Y;
		if (x >= 0 && x < GAUGE_WIDTH && y >= 0 && y < GAUGE_HEIGHT) {
			graphics.setTooltipForNextFrame(font, List.of(
					Component.translatable("screen.vailor_machina.speed", number(menu.speed())),
					Component.translatable("screen.vailor_machina.load", number(menu.load()), number(menu.strength()))), Optional.empty(),
					graphics.mouseX(), graphics.mouseY());
		}
	}

	private static String number(double value) {
		return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
	}
}
