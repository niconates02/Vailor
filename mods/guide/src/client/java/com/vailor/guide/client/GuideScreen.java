package com.vailor.guide.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.vailor.guide.GuideMod;
import com.vailor.guide.domain.Book;
import com.vailor.guide.domain.Chapter;
import com.vailor.guide.domain.Plan;
import com.vailor.guide.infrastructure.Library;
import com.vailor.guide.infrastructure.OpenBook;
import com.vailor.guide.infrastructure.ShownRecipe;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** The open book: two pages where there is room for them, one where there is not. The game goes on behind it. */
final class GuideScreen extends Screen {
	private static final Identifier PAPER = GuideMod.id("textures/gui/guide.png");
	private static final int SHEET = 512;
	private static final int PAGE_WIDTH = 148;
	private static final int PAGE_HEIGHT = 196;
	private static final int TAB = 25;
	private static final int TAB_STEP = 21;
	private static final int WIDE_FROM = 2 * PAGE_WIDTH + 2 * TAB - 2;
	private static final int DONE_WIDTH = 100;
	private static final int DONE_HEIGHT = 20;
	private static final int WORDS_X = 14;
	private static final int WORDS_Y = 14;
	private static final int FOOT_Y = 172;
	private static final int ICON = 16;
	private static final int STEPS_WIDTH = 13;
	private static final float DEGREES_A_TICK = 1.5F;
	/** How far from above a creature is seen. */
	private static final double TILT = Math.toRadians(12);
	/** How much of its picture a creature fills at most. */
	private static final float FILLED = 0.94F;
	private static final int TICKS_AN_ALTERNATIVE = 30;

	private final Book book;
	private final Map<String, ShownRecipe> recipes;
	private final Map<Integer, Integer> steps = new HashMap<>();
	private final Map<String, Optional<Entity>> creatures = new HashMap<>();
	private final Map<String, Girth> girths = new HashMap<>();
	/** Ready to draw, and made anew when the window changes, as resource packs may have. */
	private final Map<Layout.Scene, List<PlanPicture.Part>> plans = new HashMap<>();
	private Layout layout;
	private PageButton back;
	private PageButton forward;
	private int leaf;
	private int left;
	private int top;
	private int ticks;

	/** An item somewhere on the screen. */
	private record Spot(ItemStack stack, int x, int y) {
		boolean holds(double mouseX, double mouseY) {
			return mouseX >= x && mouseY >= y && mouseX < x + ICON && mouseY < y + ICON;
		}
	}

	GuideScreen(OpenBook opened) {
		super(Component.translatable("item.vailor_guide.guide"));
		book = Library.book(opened.mods());
		recipes = opened.recipes();
		leaf = book.find(opened.at().isEmpty() ? Bookmark.get() : opened.at()).orElse(0);
	}

	// ---- Turning pages ----

	private boolean wide() {
		return width >= WIDE_FROM;
	}

	private int pages() {
		return wide() ? 2 : 1;
	}

	private int first() {
		return wide() ? Book.leftOf(leaf) : leaf;
	}

	/** The leaves that lie open. */
	private List<Integer> open() {
		List<Integer> open = new ArrayList<>();
		for (int i = first(); i < Math.min(book.size(), first() + pages()); i++) {
			open.add(i);
		}
		return open;
	}

	private void turnTo(int target) {
		if (target >= 0 && target < book.size() && !open().contains(target)) {
			minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN));
			steps.clear();
		}
		leaf = Math.clamp(target, 0, book.size() - 1);
		showButtons();
	}

	private void turn(int direction) {
		int target = first() + direction * pages();
		if (target >= 0 && target < book.size()) {
			turnTo(target);
		}
	}

	private void showButtons() {
		back.setVisible(first() > 0);
		forward.setVisible(first() + pages() < book.size());
	}

	@Override
	protected void init() {
		plans.clear();
		Language language = Language.getInstance();
		layout = new Layout(book, language::getOrDefault, font.getSplitter());
		left = wide() ? (width - pages() * PAGE_WIDTH) / 2 : (width - PAGE_WIDTH - TAB) / 2;
		top = Math.max(2, (height - PAGE_HEIGHT - DONE_HEIGHT - 4) / 2);
		back = addRenderableWidget(new PageButton(left + 12, top + FOOT_Y, false, button -> turn(-1), false));
		forward = addRenderableWidget(new PageButton(left + pages() * PAGE_WIDTH - 35, top + FOOT_Y, true, button -> turn(1), false));
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
				.pos((width - DONE_WIDTH) / 2, top + PAGE_HEIGHT + 4).size(DONE_WIDTH, DONE_HEIGHT).build());
		showButtons();
	}

	@Override
	public void tick() {
		ticks++;
	}

	@Override
	public void removed() {
		Bookmark.set(book.leaf(leaf).address());
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	// ---- Hands ----

	@Override
	public boolean keyPressed(KeyEvent event) {
		switch (event.key()) {
			case InputConstants.KEY_LEFT, InputConstants.KEY_PAGEUP -> turn(-1);
			case InputConstants.KEY_RIGHT, InputConstants.KEY_PAGEDOWN -> turn(1);
			case InputConstants.KEY_HOME, InputConstants.KEY_BACKSPACE -> turnTo(0);
			default -> {
				return super.keyPressed(event);
			}
		}
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (scrollY != 0) {
			turn(scrollY > 0 ? -1 : 1);
		}
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return event.isLeftMouse() && follow(event.x(), event.y()) || super.mouseClicked(event, doubleClick);
	}

	private boolean follow(double x, double y) {
		for (int i = 0; i < book.chapters().size(); i++) {
			if (isOnTab(i, x, y)) {
				turnTo(book.find(book.chapters().get(i).id()).orElse(0));
				return true;
			}
		}
		ActiveTextCollector.ClickableStyleFinder finder = new ActiveTextCollector.ClickableStyleFinder(font, (int) x, (int) y);
		words(finder);
		Style style = finder.result();
		if (style != null && style.getClickEvent() instanceof ClickEvent.ChangePage link) {
			turnTo(link.page() - 1);
			return true;
		}
		for (int open : open()) {
			for (Layout.Piece piece : pieces(open)) {
				if (piece instanceof Layout.Steps plan) {
					int direction = onSteps(open, plan, x, y);
					if (direction != 0) {
						steps.put(open, Math.clamp(plan.step() + direction, 0, plan.of() - 1));
						return true;
					}
				}
				if (piece instanceof Layout.Scene scene && show(stackAt(scene, open, x, y))) {
					return true;
				}
			}
			for (Spot spot : spots(open)) {
				if (spot.holds(x, y) && show(spot.stack())) {
					return true;
				}
			}
		}
		return false;
	}

	/** Opens the page about a thing, if there is one. */
	private boolean show(ItemStack thing) {
		Optional<Book.Leaf> about = thing.isEmpty() ? Optional.empty() : book.about(id(thing));
		about.ifPresent(page -> turnTo(book.find(page.address()).orElse(leaf)));
		return about.isPresent();
	}

	private static String id(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	// ---- What stands where ----

	private int x(int open) {
		return left + (open - first()) * PAGE_WIDTH + (wide() && open == first() ? WORDS_X : WORDS_X - 1);
	}

	private int y() {
		return top + WORDS_Y;
	}

	private List<Layout.Piece> pieces(int open) {
		return layout.of(book.leaf(open), steps.getOrDefault(open, 0));
	}

	private boolean isOnTab(int chapter, double x, double y) {
		int right = left + pages() * PAGE_WIDTH;
		int tabTop = top + 10 + chapter * TAB_STEP;
		return x >= right && x < right + TAB - 3 && y >= tabTop && y < tabTop + TAB_STEP - 1;
	}

	/** Which way an arrow under a plan points, or 0 beside them. */
	private int onSteps(int open, Layout.Steps plan, double x, double y) {
		if (y < y() + plan.y() - 2 || y >= y() + plan.y() + 11) {
			return 0;
		}
		double at = x - x(open);
		return at >= 8 && at < 8 + STEPS_WIDTH ? -1 : at >= 100 && at < 100 + STEPS_WIDTH ? 1 : 0;
	}

	private static ItemStack stack(String item) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(item)).getDefaultInstance();
	}

	/** Everything on a leaf that shows a tooltip. */
	private List<Spot> spots(int open) {
		List<Spot> spots = new ArrayList<>();
		for (Layout.Piece piece : pieces(open)) {
			switch (piece) {
				case Layout.Icon icon -> spots.add(new Spot(stack(icon.item()), x(open) + icon.x(), y() + icon.y()));
				case Layout.Recipe recipe -> recipe(recipe, x(open) + recipe.x(), y() + recipe.y(), spots);
				default -> {
				}
			}
		}
		return spots;
	}

	private void recipe(Layout.Recipe drawn, int x, int y, List<Spot> spots) {
		ShownRecipe recipe = recipes.get(drawn.id());
		if (recipe == null) {
			return;
		}
		ContextMap context = SlotDisplayContext.fromLevel(minecraft.level);
		for (int i = 0; i < recipe.slots().size(); i++) {
			spots.add(new Spot(one(recipe.slots().get(i), context), slotX(recipe, i, x) + 1, slotY(recipe, i, y) + 1));
		}
		ItemStack station = drawn.station().isEmpty() ? one(recipe.station(), context) : stack(drawn.station());
		spots.add(new Spot(station, x + 66, y + 1));
		spots.add(new Spot(one(recipe.result(), context), x + 93, y + 19));
		spots.add(new Spot(one(recipe.serving(), context), x + 93, y + 38));
		spots.removeIf(spot -> spot.stack().isEmpty());
	}

	private static int slotX(ShownRecipe recipe, int slot, int x) {
		return x + 4 + (3 - recipe.width()) * Layout.SLOT / 2 + slot % recipe.width() * Layout.SLOT;
	}

	private static int slotY(ShownRecipe recipe, int slot, int y) {
		int rows = (recipe.slots().size() + recipe.width() - 1) / recipe.width();
		return y + (3 - rows) * Layout.SLOT / 2 + slot / recipe.width() * Layout.SLOT;
	}

	/** One of the things that fit, a different one after a while. */
	private ItemStack one(SlotDisplay display, ContextMap context) {
		List<ItemStack> all = display.resolveForStacks(context);
		return all.isEmpty() ? ItemStack.EMPTY : all.get(ticks / TICKS_AN_ALTERNATIVE % all.size());
	}

	// ---- Drawing ----

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		super.extractBackground(graphics);
		Chapter reading = book.leaf(leaf).chapter();
		for (int i = 0; i < book.chapters().size(); i++) {
			boolean here = book.chapters().get(i) == reading;
			paper(graphics, left + pages() * PAGE_WIDTH - 3, top + 10 + i * TAB_STEP, here ? 190 : 160, 200, here ? TAB : TAB - 3, 20);
		}
		paper(graphics, left, top, 0, wide() ? 0 : 200, pages() * PAGE_WIDTH, PAGE_HEIGHT);
	}

	private static void paper(GuiGraphicsExtractor graphics, int x, int y, int u, int v, int width, int height) {
		graphics.blit(GuiPipeline.TEXTURED, PAPER, x, y, u, v, width, height, SHEET, SHEET);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		int mouseX = graphics.mouseX();
		int mouseY = graphics.mouseY();
		Chapter reading = book.leaf(leaf).chapter();
		for (int i = 0; i < book.chapters().size(); i++) {
			Chapter chapter = book.chapters().get(i);
			graphics.item(stack(chapter.icon()), left + pages() * PAGE_WIDTH + (chapter == reading ? 2 : 0), top + 12 + i * TAB_STEP);
			if (isOnTab(i, mouseX, mouseY)) {
				graphics.setTooltipForNextFrame(font, Component.translatable(Layout.key(chapter)), mouseX, mouseY);
			}
		}
		for (int open : open()) {
			leaf(graphics, open, mouseX, mouseY);
		}
		words(graphics.textRenderer(GuiGraphicsExtractor.HoveredTextEffects.TOOLTIP_AND_CURSOR));
	}

	private void leaf(GuiGraphicsExtractor graphics, int open, int mouseX, int mouseY) {
		centered(graphics, Component.literal(String.valueOf(open + 1)), open, FOOT_Y - WORDS_Y + 2);
		for (Layout.Piece piece : pieces(open)) {
			switch (piece) {
				case Layout.Recipe recipe -> recipeFrame(graphics, recipe, open);
				case Layout.Scene scene -> scene(graphics, scene, open, mouseX, mouseY);
				case Layout.Creature creature -> creature(graphics, creature, x(open) + creature.x(), y() + creature.y());
				case Layout.Steps plan -> {
					centered(graphics, Component.translatable("screen.vailor_guide.step", plan.step() + 1, plan.of()), open, plan.y());
					int pointed = onSteps(open, plan, mouseX, mouseY);
					if (plan.step() > 0) {
						paper(graphics, x(open) + 12, y() + plan.y() - 1, pointed < 0 ? 284 : 264, 200, 4, 11);
					}
					if (plan.step() < plan.of() - 1) {
						paper(graphics, x(open) + 104, y() + plan.y() - 1, pointed > 0 ? 297 : 277, 200, 4, 11);
					}
				}
				default -> {
				}
			}
		}
		for (Spot spot : spots(open)) {
			graphics.item(spot.stack(), spot.x(), spot.y());
			graphics.itemDecorations(font, spot.stack(), spot.x(), spot.y());
			if (spot.holds(mouseX, mouseY)) {
				graphics.setTooltipForNextFrame(font, spot.stack(), mouseX, mouseY);
			}
		}
	}

	private void scene(GuiGraphicsExtractor graphics, Layout.Scene scene, int open, int mouseX, int mouseY) {
		List<PlanPicture.Part> parts = plans.computeIfAbsent(scene, drawn -> PlanPicture.parts(drawn.blocks(), drawn.blocks().stream().map(this::state).toList(), minecraft.level));
		int x = x(open);
		int y = y() + scene.y();
		graphics.guiRenderState.addPicturesInPictureState(
				new PlanPicture.State(parts, scene.view(), x, y, x + scene.width(), y + scene.height(), graphics.scissorStack.peek()));
		ItemStack pointed = stackAt(scene, open, mouseX, mouseY);
		if (!pointed.isEmpty()) {
			graphics.setTooltipForNextFrame(font, pointed, mouseX, mouseY);
		}
	}

	private BlockState state(Plan.Block block) {
		try {
			return BlockStateParser.parseForBlock(minecraft.level.registryAccess().lookupOrThrow(Registries.BLOCK), block.state(), false).blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalStateException("a plan names " + block.state(), e);
		}
	}

	/** The block of a plan under the mouse, or nothing. */
	private ItemStack stackAt(Layout.Scene scene, int open, double x, double y) {
		double right = x - x(open) - scene.width() / 2.0;
		double above = y() + scene.y() + scene.height() / 2.0 - y;
		if (Math.abs(right) > scene.width() / 2.0 || Math.abs(above) > scene.height() / 2.0) {
			return ItemStack.EMPTY;
		}
		return scene.view().at(scene.blocks(), right, above).map(block -> state(block).getBlock().asItem().getDefaultInstance()).orElse(ItemStack.EMPTY);
	}

	private void centered(GuiGraphicsExtractor graphics, Component text, int open, int y) {
		graphics.text(font, text, x(open) + (Layout.WIDTH - font.width(text)) / 2, y() + y, Layout.FAINT, false);
	}

	private void recipeFrame(GuiGraphicsExtractor graphics, Layout.Recipe drawn, int open) {
		int x = x(open) + drawn.x();
		int y = y() + drawn.y();
		ShownRecipe recipe = recipes.get(drawn.id());
		if (recipe == null) {
			centered(graphics, Component.translatable("screen.vailor_guide.no_recipe"), open, drawn.y() + 22);
			return;
		}
		for (int i = 0; i < recipe.slots().size(); i++) {
			paper(graphics, slotX(recipe, i, x), slotY(recipe, i, y), 220, 200, Layout.SLOT, Layout.SLOT);
		}
		paper(graphics, x + 65, y + 20, 242, 200, 18, 15);
		paper(graphics, x + 92, y + 18, 220, 200, Layout.SLOT, Layout.SLOT);
	}

	private void creature(GuiGraphicsExtractor graphics, Layout.Creature box, int x, int y) {
		Entity creature = creatures.computeIfAbsent(box.id(), id -> Optional.ofNullable(born(id))).orElse(null);
		if (creature == null) {
			return;
		}
		Girth girth = girths.computeIfAbsent(box.id(), id -> measured(creature));
		float scale = girth.scale(box.width() * FILLED, box.height() * FILLED, TILT);
		Quaternionf turned = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) -TILT).rotateY((float) Math.toRadians(ticks * DEGREES_A_TICK));
		Vector3f middle = turned.transform(new Vector3f(girth.middle())).negate();
		graphics.entity(stateOf(creature, ticks), scale, middle, turned, null, x, y, x + box.width(), y + box.height());
	}

	private EntityRenderState stateOf(Entity creature, float age) {
		EntityRenderState state = minecraft.getEntityRenderDispatcher().getRenderer(creature).createRenderState(creature, 1);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		state.ageInTicks = age;
		if (state instanceof LivingEntityRenderState living) {
			living.bodyRot = 180;
			living.yRot = 0;
			living.xRot = 0;
		}
		return state;
	}

	/** Looked at several times, as it breathes and wags its tail. */
	private Girth measured(Entity creature) {
		Tape tape = new Tape();
		for (int age = 0; age < 200; age += 7) {
			minecraft.getEntityRenderDispatcher().submit(stateOf(creature, age), new CameraRenderState(), 0, 0, 0, new PoseStack(), tape);
		}
		float wide = creature.getBbWidth() / 2;
		return Girth.of(tape.points().isEmpty() ? List.of(new Vector3f(-wide, 0, -wide), new Vector3f(wide, creature.getBbHeight(), wide)) : tape.points());
	}

	private @Nullable Entity born(String id) {
		Entity creature = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id)).create(minecraft.level, EntitySpawnReason.LOAD);
		if (creature != null) {
			// It is in no world. Without a number some renderers cannot tell it from others.
			creature.setId(-1 - creatures.size());
		}
		return creature;
	}

	private void words(ActiveTextCollector collector) {
		for (int open : open()) {
			for (Layout.Piece piece : pieces(open)) {
				if (piece instanceof Layout.Line line) {
					collector.accept(x(open) + line.x(), y() + line.y(), Language.getInstance().getVisualOrder(line.text()));
				}
			}
		}
	}

	@Override
	public Component getNarrationMessage() {
		List<Component> said = new ArrayList<>();
		for (int open : open()) {
			for (Layout.Piece piece : pieces(open)) {
				if (piece instanceof Layout.Line line) {
					said.add(Component.literal(line.text().getString(Integer.MAX_VALUE)));
				}
			}
		}
		return CommonComponents.joinLines(said);
	}
}
