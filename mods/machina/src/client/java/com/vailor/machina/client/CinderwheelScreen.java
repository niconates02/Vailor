package com.vailor.machina.client;

import com.vailor.machina.infrastructure.CinderwheelMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

final class CinderwheelScreen extends MachineScreen<CinderwheelMenu> {
	CinderwheelScreen(CinderwheelMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, "cinderwheel");
	}

	@Override
	protected void drawWork(GuiGraphicsExtractor graphics) {
		int flame = menu.workScaled(14);
		part(graphics, 81, 31 + 14 - flame, 188, 14 - flame, 14, flame);
	}
}
