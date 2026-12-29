package com.vailor.household.client;

import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.chore.Chore;
import com.vailor.household.infrastructure.slip.SlipMenu;
import com.vailor.household.infrastructure.ui.Words;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/** What a slip says about which things, and how many. Its places are shown by clicking them in the world. */
final class SlipScreen extends AbstractContainerScreen<SlipMenu> {
	private static final Identifier PANEL = HouseholdMod.id("textures/gui/container/chore_slip.png");
	private static final int INK = 0xFF404040;
	private static final int RIGHT = 76;
	/** The keys. What they are for stands above them, in two lines at most. */
	private static final int LEAVE_Y = 47;
	private static final int MOST_Y = 83;
	private static final int LINE = 9;
	private static final int MARK = 6;
	private static final int[] WIDTHS = {20, 13, 13, 13, 13, 20};

	private final List<Key> leave = new ArrayList<>();
	private final List<Key> most = new ArrayList<>();
	private Key turn;

	SlipScreen(SlipMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, SlipMenu.WIDTH, SlipMenu.HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		leave.clear();
		most.clear();
		row(leave, LEAVE_Y, SlipMenu.LEAVE);
		row(most, MOST_Y, SlipMenu.MOST);
		turn = addRenderableWidget(new Key(leftPos + 13, topPos + 89, 56, 13, Component.empty(), menu.containerId, SlipMenu.TURN_FILTER));
		addRenderableWidget(new Key(leftPos + 134, topPos + 5, 36, 12, Words.text("slip.wipe"), menu.containerId, SlipMenu.WIPE));
		arrange();
	}

	private void row(List<Key> keys, int y, int first) {
		int x = leftPos + RIGHT;
		for (int i = 0; i < SlipMenu.STEPS.length; i++) {
			int step = SlipMenu.STEPS[i];
			keys.add(addRenderableWidget(new Key(x, topPos + y, WIDTHS[i], 13, Component.literal(step > 0 ? "+" + step : String.valueOf(step)), menu.containerId, first + i)));
			x += WIDTHS[i];
		}
	}

	private boolean isRecipe() {
		return menu.chore().kind() == Chore.Kind.STOCK;
	}

	private boolean canLeave() {
		return !isRecipe() && menu.chore().kind() != Chore.Kind.FARM && menu.chore().kind() != Chore.Kind.LARDER;
	}

	/** Only what the chore on it can use. */
	private void arrange() {
		Chore chore = menu.chore();
		boolean larder = chore.kind() == Chore.Kind.LARDER;
		leave.forEach(key -> key.setVisible(canLeave()));
		most.forEach(key -> key.setVisible(!larder));
		turn.setVisible(!isRecipe() && !larder);
		turn.setMessage(Words.text(chore.filter().allBut() ? "slip.turn.all_but" : "slip.turn.only"));
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		arrange();
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
		if (isRecipe()) {
			graphics.blit(GuiPipeline.TEXTURED, PANEL, leftPos + SlipMenu.RESULT_X - 1, topPos + SlipMenu.RESULT_Y - 1, 7, 161, 18, 18, 256, 256);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		Chore chore = menu.chore();
		graphics.text(font, title, 8, 7, INK, false);
		graphics.text(font, Words.heading(chore), 8, 19, INK, false);
		if (chore.kind() == Chore.Kind.LARDER) {
			return;
		}
		if (canLeave()) {
			caption(graphics, Words.leaving(minecraft.level, chore), LEAVE_Y, PlacesShown.FROM);
		}
		caption(graphics, Words.bringing(minecraft.level, chore), MOST_Y, PlacesShown.TO);
	}

	/** Which place a row of keys is about, with the colour that place has in the world. */
	private void caption(GuiGraphicsExtractor graphics, Component text, int keysY, int colour) {
		List<FormattedCharSequence> lines = font.split(text, imageWidth - 6 - RIGHT - MARK - 3);
		int shown = Math.min(2, lines.size());
		int y = keysY - 1 - shown * LINE;
		graphics.fill(RIGHT, y, RIGHT + MARK, y + MARK + 1, INK);
		graphics.fill(RIGHT + 1, y + 1, RIGHT + MARK - 1, y + MARK, colour);
		for (int i = 0; i < shown; i++) {
			graphics.text(font, lines.get(i), RIGHT + MARK + 3, y + i * LINE, INK, false);
		}
	}
}
