package com.vailor.machina.client;

import com.vailor.machina.infrastructure.GristjawMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class GristjawScreen extends MachineScreen<GristjawMenu> {
	GristjawScreen(GristjawMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "gristjaw");
	}

	@Override
	protected void drawWork(GuiGraphicsExtractor graphics) {
		part(graphics, 79, 35, 188, 0, menu.workScaled(26), 16);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		super.extractLabels(graphics);
		int percent = menu.workPercent();
		if (percent > 0) {
			Component text = Component.translatable("screen.vailor_machina.progress", percent);
			graphics.text(font, text, 92 - font.width(text) / 2, 55, 0xFF404040, false);
		}
	}
}
