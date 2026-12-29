package com.vailor.household.client;

import com.vailor.household.HouseholdMod;
import com.vailor.household.domain.elf.Wish;
import com.vailor.household.infrastructure.elf.Elf;
import com.vailor.household.infrastructure.elf.ElfMenu;
import com.vailor.household.infrastructure.ui.Words;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/** An elf's slips, its report on them, and what it has on it. */
final class ElfScreen extends AbstractContainerScreen<ElfMenu> {
	private static final Identifier PANEL = HouseholdMod.id("textures/gui/container/elf.png");
	private static final int INK = 0xFF404040;
	private static final int REPORT_X = 11;
	private static final int REPORT_Y = 42;
	private static final int REPORT_WIDTH = 155;
	private static final int LINES = 7;
	private static final int LINE = 9;
	private static final List<Wish> WISHES = List.of(Wish.FOLLOW, Wish.WAIT, Wish.WORK);

	/** The first line shown, when there are more than fit. */
	private int scrolled;
	private List<Key> wishes = List.of();
	private Key picksUp;
	private Key letGo;
	private Key keep;

	ElfScreen(ElfMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, ElfMenu.WIDTH, ElfMenu.HEIGHT);
	}

	@Override
	protected void init() {
		super.init();
		wishes = List.of(key(84, 4, 28, "follow", ElfMenu.FOLLOW), key(113, 4, 28, "wait", ElfMenu.WAIT), key(142, 4, 28, "work", ElfMenu.WORK));
		picksUp = key(118, 20, 52, "pick_up", ElfMenu.PICK_UP);
		letGo = key(12, 88, 76, "let_go", ElfMenu.LET_GO);
		keep = key(90, 88, 76, "keep", ElfMenu.KEEP);
		containerTick();
	}

	private Key key(int x, int y, int width, String name, int button) {
		return addRenderableWidget(new Key(leftPos + x, topPos + y, width, 13, Words.text("elf.key." + name), menu.containerId, button));
	}

	/** The wish it has already is pressed in. */
	@Override
	protected void containerTick() {
		super.containerTick();
		for (int i = 0; i < wishes.size(); i++) {
			wishes.get(i).active = i != WISHES.indexOf(menu.wish());
			wishes.get(i).setVisible(!menu.asks());
		}
		picksUp.setVisible(!menu.asks());
		letGo.setVisible(menu.asks());
		keep.setVisible(menu.asks());
		picksUp.setMessage(Words.text(menu.picksUp() ? "elf.key.leave_be" : "elf.key.pick_up"));
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		graphics.blit(GuiPipeline.TEXTURED, PANEL, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
	}

	private List<FormattedCharSequence> report() {
		Elf elf = menu.elf();
		return elf == null ? List.of() : menu.asks() ? font.split(Words.text("elf.asks_to_go", elf.getName()), REPORT_WIDTH) : font.split(elf.report().orElse(Component.empty()), REPORT_WIDTH);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics) {
		graphics.text(font, title, 8, 6, INK, false);
		graphics.text(font, playerInventoryTitle, 8, ElfMenu.INVENTORY_Y - 11, INK, false);
		var lines = report();
		scrolled = Math.clamp(scrolled, 0, Math.max(0, lines.size() - LINES));
		for (int i = 0; i < Math.min(LINES, lines.size() - scrolled); i++) {
			graphics.text(font, lines.get(scrolled + i), REPORT_X, REPORT_Y + i * LINE, INK, false);
		}
		if (scrolled + LINES < lines.size()) {
			graphics.text(font, Words.text("report.more"), REPORT_X + REPORT_WIDTH - 8, REPORT_Y + (LINES - 1) * LINE, INK, false);
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double up) {
		scrolled -= (int) Math.signum(up);
		return true;
	}
}
