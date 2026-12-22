package dev.vxnqr.assist.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.lwjgl.glfw.GLFW;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Config;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.FeatureManager;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.core.SelectableList;
import dev.vxnqr.assist.core.Setting;
import dev.vxnqr.assist.core.StrSetting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Modern click GUI. Open with RIGHT SHIFT. A search bar filters the modules of the active category,
 * picked from the tab row. Left-click a module to toggle it, right-click to open its settings in the
 * side panel. Sliders drag, text fields take keyboard input (Enter/Esc to finish), "Bind" listens for
 * the next key (Esc clears), the list scrolls with the arrow keys or the scrollbar.
 */
public final class ClickGui extends Screen {
	public static final int OPEN_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

	// palette
	private static final int BG = 0xF00B0B12;
	private static final int PANEL = 0xFF12121C;
	private static final int PANEL2 = 0xFF181826;
	private static final int HOVER = 0xFF232333;
	private static final int BORDER = 0x1AFFFFFF;
	private static final int ACCENT = 0xFF8A5CFF;
	private static final int ACCENT_SOFT = 0xFF5B3CC0;
	private static final int GREEN = 0xFF5CFF9D;
	private static final int TEXT = 0xFFECECF2;
	private static final int MUTED = 0xFF8A8A99;
	private static final int TRACK = 0xFF2A2A38;

	// layout
	private static final int MARGIN = 16;
	private static final int TOP_H = 44;
	private static final int TAB_H = 28;
	private static final int ROW = 22;
	private static final int R = 5;

	private int contentY, bottom, leftW, settingsX, settingsW;
	private int mouseX, mouseY;

	private static Category active = Category.BUILDING;
	private static Feature selected;

	private String search = "";
	private int listScroll;
	private int settingsScroll;
	private StrSetting editing;
	private Feature binding;

	private record Slider(NumSetting s, int x, int w) {
	}

	private record Hit(int x, int y, int w, int h, Runnable left, Runnable right) {
		boolean inside(int mx, int my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private final List<Hit> hits = new ArrayList<>();
	private Slider dragSlider;

	public ClickGui() {
		super(Component.literal("ClientAssist"));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void onClose() {
		Config.save();
		super.onClose();
	}

	private void layout() {
		contentY = MARGIN + TOP_H + 8 + TAB_H + 10;
		bottom = height - MARGIN;
		leftW = 280;
		settingsX = MARGIN + leftW + 10;
		settingsW = Math.max(200, width - MARGIN - settingsX);
	}

	private List<Feature> modules() {
		List<Feature> out = new ArrayList<>();
		String q = search.trim().toLowerCase(Locale.ROOT);
		for (Feature f : FeatureManager.in(active)) {
			if (q.isEmpty() || f.name.toLowerCase(Locale.ROOT).contains(q)) {
				out.add(f);
			}
		}
		return out;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
		layout();
		hits.clear();

		g.fill(0, 0, width, height, BG);
		drawTopBar(g);
		drawTabs(g);
		drawModuleList(g);
		drawSettings(g);
		drawFooter(g);
	}

	private void drawTopBar(GuiGraphicsExtractor g) {
		int y = MARGIN;
		g.text(font, "ClientAssist", MARGIN, y + 8, ACCENT);
		g.text(font, "v0.2.0", MARGIN + font.width("ClientAssist") + 6, y + 10, MUTED);

		int sw = 240;
		int sx = width / 2 - sw / 2;
		boolean hover = inside(mouseX, mouseY, sx, y + 2, sw, TOP_H - 12);
		roundRect(g, sx, y + 2, sw, TOP_H - 12, R, PANEL2, BG);
		if (hover) {
			g.outline(sx, y + 2, sx + sw, y + TOP_H - 10, 0x55FFFFFF);
		}
		String shown = search.isEmpty() ? "Search modules..." : search + (searchFocused() ? "_" : "");
		g.text(font, shown, sx + 8, y + 10, search.isEmpty() ? MUTED : TEXT);
		hits.add(new Hit(sx, y + 2, sw, TOP_H - 12, () -> {
			editing = null;
			binding = null;
		}, null));
	}

	private boolean searchFocused() {
		return editing == null && binding == null;
	}

	private void drawTabs(GuiGraphicsExtractor g) {
		int y = MARGIN + TOP_H + 8;
		Category[] cats = Category.values();
		int tabW = (width - 2 * MARGIN) / cats.length;
		for (int i = 0; i < cats.length; i++) {
			Category c = cats[i];
			int x = MARGIN + i * tabW;
			boolean isActive = c == active;
			boolean hover = inside(mouseX, mouseY, x, y, tabW - 2, TAB_H);
			roundRect(g, x, y, tabW - 2, TAB_H, R, isActive ? PANEL2 : hover ? HOVER : PANEL, BG);
			if (isActive) {
				g.fill(x + 3, y + TAB_H - 2, x + tabW - 5, y + TAB_H - 1, ACCENT);
			}
			g.centeredText(font, c.label, x + (tabW - 2) / 2, y + 7, isActive ? TEXT : MUTED);
			final Category cc = c;
			hits.add(new Hit(x, y, tabW - 2, TAB_H, () -> {
				active = cc;
				listScroll = 0;
			}, null));
		}
	}

	private void drawModuleList(GuiGraphicsExtractor g) {
		int x = MARGIN;
		int w = leftW;
		int y = contentY;
		int h = bottom - contentY;
		roundRect(g, x, y, w, h, R, PANEL, BG);
		g.outline(x, y, x + w, y + h, BORDER);

		List<Feature> list = modules();
		int visible = Math.max(1, h / ROW);
		int maxScroll = Math.max(0, list.size() - visible);
		listScroll = clamp(listScroll, 0, maxScroll);

		int cy = y + 6;
		if (list.isEmpty()) {
			g.text(font, "no modules", x + 8, cy + 4, MUTED);
		}
		for (int i = 0; i < visible && listScroll + i < list.size(); i++) {
			Feature f = list.get(listScroll + i);
			int ry = cy + i * ROW;
			boolean on = f.isEnabled();
			boolean sel = f == selected;
			boolean hover = inside(mouseX, mouseY, x + 5, ry, w - 10, ROW);
			if (sel) {
				g.fill(x + 5, ry, x + w - 5, ry + ROW, ACCENT_SOFT);
			} else if (hover) {
				g.fill(x + 5, ry, x + w - 5, ry + ROW, HOVER);
			}
			g.fill(x + 6, ry + 3, x + 8, ry + ROW - 3, on ? GREEN : 0xFF3A3A46);
			g.text(font, f.name, x + 14, ry + 5, on ? TEXT : MUTED);
			String info = f.info();
			if (info != null) {
				int iw = font.width(info);
				g.text(font, info, x + w - 12 - iw, ry + 5, MUTED);
			}
			if (f.key > 0) {
				String key = keyName(f.key);
				g.text(font, key, x + 14 + font.width(f.name) + 8, ry + 5, ACCENT);
			}
			final Feature ff = f;
			hits.add(new Hit(x + 5, ry, w - 10, ROW, () -> {
				selected = ff;
				ff.toggle();
				settingsScroll = 0;
			}, () -> {
				selected = ff;
				settingsScroll = 0;
			}));
		}

		if (maxScroll > 0) {
			int sbX = x + w - 4;
			int sbH = Math.max(24, (int) ((double) visible / list.size() * h));
			int sbY = y + (int) ((double) listScroll / maxScroll * (h - sbH));
			g.fill(sbX, y, sbX + 2, y + h, 0xFF1A1A26);
			g.fill(sbX, sbY, sbX + 2, sbY + sbH, ACCENT);
			hits.add(new Hit(sbX - 4, y, 8, h, () -> {
				double frac = (mouseY - y - sbH / 2.0) / (double) (h - sbH);
				listScroll = (int) Math.round(clamp(frac, 0, 1) * maxScroll);
			}, null));
		}
	}

	private void drawSettings(GuiGraphicsExtractor g) {
		int x = settingsX;
		int w = settingsW;
		int y = contentY;
		int h = bottom - contentY;
		roundRect(g, x, y, w, h, R, PANEL, BG);
		g.outline(x, y, x + w, y + h, BORDER);

		if (selected == null) {
			g.centeredText(font, "right-click a module to configure it", x + w / 2, y + h / 2 - 4, MUTED);
			return;
		}

		Feature f = selected;
		g.fillGradient(x, y, x + w, y + 34, ACCENT_SOFT, PANEL);
		g.text(font, f.name, x + 10, y + 6, TEXT);
		g.text(font, f.category.label, x + w - 10 - font.width(f.category.label), y + 7, MUTED);
		g.text(font, truncate(f.description, w - 20), x + 10, y + 20, MUTED);

		int cy = y + 40;
		int rows = f.settings.size() + 1;
		int visible = Math.max(1, (h - 46) / ROW);
		int maxScroll = Math.max(0, rows - visible);
		settingsScroll = clamp(settingsScroll, 0, maxScroll);

		int idx = 0;
		for (Setting<?> s : f.settings) {
			if (idx >= settingsScroll && idx < settingsScroll + visible) {
				drawSetting(g, x, cy + (idx - settingsScroll) * ROW, w, s);
			}
			idx++;
		}
		if (idx >= settingsScroll && idx < settingsScroll + visible) {
			drawBind(g, x, cy + (idx - settingsScroll) * ROW, w, f);
		}
	}

	private void drawSetting(GuiGraphicsExtractor g, int px, int ry, int w, Setting<?> s) {
		int x = px + 10;
		int rw = w - 20;
		if (s instanceof BoolSetting b) {
			boolean hover = inside(mouseX, mouseY, x, ry, rw, ROW);
			if (hover) {
				g.fill(x, ry, x + rw, ry + ROW, HOVER);
			}
			g.text(font, b.name, x, ry + 5, TEXT);
			drawToggle(g, x + rw - 26, ry + 5, b.get());
			hits.add(new Hit(x, ry, rw, ROW, b::toggle, null));
		} else if (s instanceof NumSetting n) {
			g.text(font, n.name, x, ry + 5, TEXT);
			String val = trimNumber(n.get());
			g.text(font, val, x + rw - font.width(val), ry + 5, MUTED);
			int trackY = ry + 15;
			g.fill(x, trackY + 3, x + rw, trackY + 5, TRACK);
			double frac = (n.get() - n.min) / (n.max - n.min);
			int filled = (int) (rw * frac);
			g.fill(x, trackY + 3, x + filled, trackY + 5, ACCENT);
			g.fill(x + filled - 2, trackY, x + filled + 2, trackY + 8, TEXT);
			hits.add(new Hit(x, ry, rw, ROW, () -> {
				dragSlider = new Slider(n, x, rw);
				applySlider();
			}, null));
		} else if (s instanceof StrSetting st) {
			boolean hover = inside(mouseX, mouseY, x, ry, rw, ROW);
			g.fill(x, ry, x + rw, ry + ROW, hover ? HOVER : PANEL2);
			String text = st.name + ": " + st.get() + (editing == st ? "_" : "");
			g.text(font, truncate(text, rw - 8), x + 4, ry + 5, editing == st ? TEXT : MUTED);
			hits.add(new Hit(x, ry, rw, ROW, () -> {
				editing = st;
				binding = null;
			}, null));
		} else if (s instanceof SelectableList sl) {
			boolean hover = inside(mouseX, mouseY, x, ry, rw, ROW);
			g.fill(x, ry, x + rw, ry + ROW, hover ? HOVER : PANEL2);
			g.text(font, s.name + ": " + sl.selectedOrder().size(), x + 4, ry + 5, 0xFFFFD27C);
			g.text(font, "open", x + rw - font.width("open") - 4, ry + 5, ACCENT);
			hits.add(new Hit(x, ry, rw, ROW, () -> net.minecraft.client.Minecraft.getInstance()
					.setScreen(new BlockSelectScreen(this, s.name, sl)), null));
		}
	}

	private void drawBind(GuiGraphicsExtractor g, int px, int ry, int w, Feature f) {
		int x = px + 10;
		int rw = w - 20;
		boolean hover = inside(mouseX, mouseY, x, ry, rw, ROW);
		g.fill(x, ry, x + rw, ry + ROW, hover ? HOVER : PANEL2);
		String k = binding == f ? "press a key..." : "Bind: " + (f.key > 0 ? keyName(f.key) : "none");
		g.text(font, k, x + 4, ry + 5, binding == f ? 0xFFFFD27C : MUTED);
		hits.add(new Hit(x, ry, rw, ROW, () -> {
			binding = f;
			editing = null;
		}, null));
	}

	private void drawToggle(GuiGraphicsExtractor g, int x, int y, boolean on) {
		g.fill(x, y, x + 24, y + 12, on ? GREEN : 0xFF3A3A46);
		int kx = on ? x + 13 : x + 1;
		g.fill(kx, y + 1, kx + 10, y + 11, TEXT);
	}

	private void drawFooter(GuiGraphicsExtractor g) {
		g.centeredText(font, "left: toggle  |  right: settings  |  arrows: scroll  |  Esc: close", width / 2,
				height - 11, MUTED);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int mx = (int) event.x();
		int my = (int) event.y();
		boolean right = event.button() == 1;
		for (Hit h : hits) {
			if (h.inside(mx, my)) {
				Runnable action = right ? h.right() : h.left();
				if (action != null) {
					action.run();
				}
				return true;
			}
		}
		editing = null;
		binding = null;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragSlider != null) {
			applySlider();
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragSlider = null;
		return super.mouseReleased(event);
	}

	private void applySlider() {
		if (dragSlider == null) {
			return;
		}
		NumSetting s = dragSlider.s();
		double frac = (mouseX - dragSlider.x()) / (double) dragSlider.w();
		s.set(s.min + clamp(frac, 0, 1) * (s.max - s.min));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int key = event.key();
		if (binding != null) {
			binding.key = key == GLFW.GLFW_KEY_ESCAPE ? -1 : key;
			binding = null;
			return true;
		}
		if (editing != null) {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_ESCAPE) {
				editing = null;
			} else if (key == GLFW.GLFW_KEY_BACKSPACE && !editing.get().isEmpty()) {
				editing.set(editing.get().substring(0, editing.get().length() - 1));
			}
			return true;
		}
		if (key == GLFW.GLFW_KEY_ESCAPE || key == OPEN_KEY) {
			onClose();
			return true;
		}
		if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
			search = search.substring(0, search.length() - 1);
			listScroll = 0;
			return true;
		}
		if (key == GLFW.GLFW_KEY_UP) {
			scroll(-1);
			return true;
		}
		if (key == GLFW.GLFW_KEY_DOWN) {
			scroll(1);
			return true;
		}
		return super.keyPressed(event);
	}

	private void scroll(int dir) {
		if (mouseX < settingsX) {
			listScroll += dir;
		} else {
			settingsScroll += dir;
		}
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (editing != null) {
			editing.set(editing.get() + new String(Character.toChars(event.codepoint())));
			return true;
		}
		if (binding == null) {
			search += new String(Character.toChars(event.codepoint()));
			listScroll = 0;
			return true;
		}
		return super.charTyped(event);
	}

	// ---- helpers ----

	private static void roundRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color, int cut) {
		g.fill(x, y, x + w, y + h, color);
		if (r <= 0) {
			return;
		}
		for (int i = 0; i < r; i++) {
			int len = r - i;
			g.fill(x, y + i, x + len, y + i + 1, cut);
			g.fill(x + w - len, y + i, x + w, y + i + 1, cut);
			g.fill(x, y + h - i - 1, x + len, y + h - i, cut);
			g.fill(x + w - len, y + h - i - 1, x + w, y + h - i, cut);
		}
	}

	private String truncate(String s, int maxW) {
		if (font.width(s) <= maxW) {
			return s;
		}
		String t = s;
		while (t.length() > 2 && font.width(t + "..") > maxW) {
			t = t.substring(0, t.length() - 1);
		}
		return t + "..";
	}

	private static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	private static int clamp(int v, int lo, int hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private static double clamp(double v, double lo, double hi) {
		return Math.max(lo, Math.min(hi, v));
	}

	private static String trimNumber(double v) {
		return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.2f", v);
	}

	private static String keyName(int key) {
		String n = GLFW.glfwGetKeyName(key, 0);
		return n != null ? n.toUpperCase() : "KEY " + key;
	}
}
