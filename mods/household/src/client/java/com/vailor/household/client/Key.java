package com.vailor.household.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** A small button that asks the server to press the button of that number. */
final class Key extends AbstractButton {
	private final int menu;
	private final int button;

	Key(int x, int y, int width, int height, Component label, int menu, int button) {
		super(x, y, width, height, label);
		this.menu = menu;
		this.button = button;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu, button);
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		extractDefaultSprite(graphics);
		var font = Minecraft.getInstance().font;
		graphics.text(font, getMessage(), getX() + (getWidth() - font.width(getMessage()) + 1) / 2, getY() + (getHeight() - 8) / 2 + 1, active ? 0xFFFFFFFF : 0xFFA0A0A0, true);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
