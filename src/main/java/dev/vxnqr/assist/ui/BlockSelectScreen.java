package dev.vxnqr.assist.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import dev.vxnqr.assist.core.SelectableList;
import dev.vxnqr.assist.util.BlockQuery;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

/**
 * Searchable checklist of every block for Xray/AutoMiner. Left: all blocks, filtered by the search box,
 * click to select/deselect. Right: the current selection (with a count stepper when the model wants
 * counts, e.g. AutoMiner's goals). The up/down arrows scroll each list; there is no mouse-wheel handler
 * since that Screen method's signature was not available to check against this Minecraft version.
 */
public final class BlockSelectScreen extends Screen {
	private static final int ROW_H = 12;
	private static final int VISIBLE = 16;
	private static final int LIST_X = 10;
	private static final int LIST_Y = 34;
	private static final int LIST_W = 170;
	private static final int SEL_X = LIST_X + LIST_W + 10;
	private static final int SEL_W = 150;
	private static final int ACCENT = 0xFF8A5CFF;

	private final Screen parent;
	private final SelectableList model;
	private String search = "";
	private int allScroll;
	private int selScroll;

	private record Hit(int x0, int x1, int y, Runnable action) {
	}

	private final List<Hit> hits = new ArrayList<>();

	public BlockSelectScreen(Screen parent, String title, SelectableList model) {
		super(Component.literal(title));
		this.parent = parent;
		this.model = model;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		net.minecraft.client.Minecraft.getInstance().setScreen(parent);
	}

	private List<Block> filtered() {
		List<Block> out = new ArrayList<>();
		String needle = search.toLowerCase(Locale.ROOT).trim();
		for (Block b : BlockQuery.all()) {
			if (needle.isEmpty() || BlockQuery.name(b).contains(needle)) {
				out.add(b);
			}
		}
		return out;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		hits.clear();
		g.fill(0, 0, width, height, 0xC0000000);
		g.text(font, getTitle().getString() + " - type to search, click to toggle, Esc to close", LIST_X, 10, 0xFFFFFFFF);

		// search box
		g.fill(LIST_X, 20, LIST_X + LIST_W, 20 + ROW_H, 0xE0101018);
		g.text(font, search.isEmpty() ? "search..." : search, LIST_X + 4, 22, search.isEmpty() ? 0xFF777777 : 0xFFFFFFFF);

		List<Block> list = filtered();
		drawArrows(g, LIST_X + LIST_W - 20, LIST_Y - 12, () -> allScroll = Math.max(0, allScroll - 1),
				() -> allScroll = Math.min(Math.max(0, list.size() - VISIBLE), allScroll + 1));
		allScroll = Math.max(0, Math.min(allScroll, Math.max(0, list.size() - VISIBLE)));
		for (int i = 0; i < VISIBLE && allScroll + i < list.size(); i++) {
			Block b = list.get(allScroll + i);
			String id = BlockQuery.name(b);
			int y = LIST_Y + i * ROW_H;
			boolean sel = model.isSelected(id);
			g.fill(LIST_X, y, LIST_X + LIST_W, y + ROW_H, hover(mouseX, mouseY, LIST_X, y, LIST_W) ? 0xE0303040 : 0xE0181820);
			if (sel) {
				g.fill(LIST_X, y, LIST_X + 2, y + ROW_H, 0xFF7CFFB0);
			}
			g.text(font, id, LIST_X + 5, y + 2, sel ? 0xFF7CFFB0 : 0xFFCCCCCC);
			hits.add(new Hit(LIST_X, LIST_X + LIST_W, y, () -> model.toggle(id)));
		}

		g.text(font, "Selected (" + model.selectedOrder().size() + ")", SEL_X, 10, 0xFFFFD27C);
		List<String> sel = model.selectedOrder();
		drawArrows(g, SEL_X + SEL_W - 20, LIST_Y - 12, () -> selScroll = Math.max(0, selScroll - 1),
				() -> selScroll = Math.min(Math.max(0, sel.size() - VISIBLE), selScroll + 1));
		selScroll = Math.max(0, Math.min(selScroll, Math.max(0, sel.size() - VISIBLE)));
		for (int i = 0; i < VISIBLE && selScroll + i < sel.size(); i++) {
			String id = sel.get(selScroll + i);
			int y = LIST_Y + i * ROW_H;
			g.fill(SEL_X, y, SEL_X + SEL_W, y + ROW_H, 0xE0181820);
			if (model.withCounts()) {
				int count = model.countOf(id);
				String suffix = " x" + count;
				String name = id;
				while (font.width(name + suffix) > SEL_W - 34 && name.length() > 1) {
					name = name.substring(0, name.length() - 1);
				}
				g.text(font, name + suffix, SEL_X + 4, y + 2, 0xFFE0E0FF);
				g.fill(SEL_X + SEL_W - 28, y, SEL_X + SEL_W - 14, y + ROW_H, 0xFF3A3A4A);
				g.text(font, "-", SEL_X + SEL_W - 24, y + 2, 0xFFFFFFFF);
				g.fill(SEL_X + SEL_W - 14, y, SEL_X + SEL_W, y + ROW_H, 0xFF3A3A4A);
				g.text(font, "+", SEL_X + SEL_W - 11, y + 2, 0xFFFFFFFF);
			} else {
				g.text(font, id, SEL_X + 4, y + 2, 0xFFE0E0FF);
				hits.add(new Hit(SEL_X, SEL_X + SEL_W, y, () -> model.toggle(id)));
			}
		}
	}

	private void drawArrows(GuiGraphicsExtractor g, int x, int y, Runnable up, Runnable down) {
		g.fill(x, y, x + 10, y + 10, 0xFF3A3A4A);
		g.text(font, "^", x + 2, y + 1, 0xFFFFFFFF);
		hits.add(new Hit(x, x + 10, y, up));
		g.fill(x + 12, y, x + 22, y + 10, 0xFF3A3A4A);
		g.text(font, "v", x + 14, y + 1, 0xFFFFFFFF);
		hits.add(new Hit(x + 12, x + 22, y, down));
	}

	private boolean hover(int mx, int my, int x, int y, int w) {
		return mx >= x && mx < x + w && my >= y && my < y + ROW_H;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int mx = (int) event.x();
		int my = (int) event.y();
		// search box
		if (mx >= LIST_X && mx < LIST_X + LIST_W && my >= 20 && my < 20 + ROW_H) {
			return true;
		}
		// plus/minus columns for the selected list use a wider hit test than the row's own action
		if (model.withCounts() && mx >= SEL_X + SEL_W - 28 && mx < SEL_X + SEL_W) {
			List<String> sel = model.selectedOrder();
			for (int i = 0; i < VISIBLE && selScroll + i < sel.size(); i++) {
				int y = LIST_Y + i * ROW_H;
				if (my >= y && my < y + ROW_H) {
					String id = sel.get(selScroll + i);
					int delta = mx < SEL_X + SEL_W - 14 ? -1 : 1;
					model.setCount(id, model.countOf(id) + delta);
					return true;
				}
			}
		}
		for (Hit h : hits) {
			if (my >= h.y() && my < h.y() + ROW_H && mx >= h.x0() && mx < h.x1()) {
				h.action().run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
			onClose();
			return true;
		}
		if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
			search = search.substring(0, search.length() - 1);
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		search += new String(Character.toChars(event.codepoint()));
		return true;
	}
}
