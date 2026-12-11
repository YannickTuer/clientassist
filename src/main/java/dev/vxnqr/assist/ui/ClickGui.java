package dev.vxnqr.assist.ui;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
 * Click GUI. Open with RIGHT SHIFT. Left click a module to toggle it, right click to expand its settings.
 * Sliders drag, text settings take keyboard input (Enter or Esc to finish), "Bind" listens for the next key
 * (Esc clears the bind). Drag a panel header to move it, right click a header to collapse.
 */
public final class ClickGui extends Screen {
	public static final int OPEN_KEY = GLFW.GLFW_KEY_RIGHT_SHIFT;

	private static final int PW = 120;
	private static final int HEADER = 14;
	private static final int ROW = 12;
	private static final int ACCENT = 0xFF8A5CFF;

	private enum Kind { HEADER, MODULE, BOOL, NUM, STR, PICKER, BIND }

	private static final class Panel {
		final Category cat;
		int x;
		int y;
		boolean open = true;

		Panel(Category cat, int x, int y) {
			this.cat = cat;
			this.x = x;
			this.y = y;
		}
	}

	private record Row(int x, int y, int w, Kind kind, Panel panel, Feature feature, Setting<?> setting) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + (kind == Kind.HEADER ? HEADER : ROW);
		}
	}

	private static final List<Panel> PANELS = new ArrayList<>();
	private static final Set<Feature> EXPANDED = new HashSet<>();

	private final List<Row> rows = new ArrayList<>();
	private Panel dragPanel;
	private int dragOffX;
	private int dragOffY;
	private Row dragSlider;
	private StrSetting editing;
	private Feature binding;

	public ClickGui() {
		super(Component.literal("ClientAssist"));
		if (PANELS.isEmpty()) {
			int x = 10;
			for (Category c : Category.values()) {
				PANELS.add(new Panel(c, x, 10));
				x += PW + 8;
			}
		}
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

	private void rebuild() {
		rows.clear();
		for (Panel p : PANELS) {
			int y = p.y;
			rows.add(new Row(p.x, y, PW, Kind.HEADER, p, null, null));
			y += HEADER;
			if (!p.open) {
				continue;
			}
			for (Feature f : FeatureManager.in(p.cat)) {
				rows.add(new Row(p.x, y, PW, Kind.MODULE, p, f, null));
				y += ROW;
				if (!EXPANDED.contains(f)) {
					continue;
				}
				for (Setting<?> s : f.settings) {
					Kind k = s instanceof BoolSetting ? Kind.BOOL
							: s instanceof NumSetting ? Kind.NUM
							: s instanceof SelectableList ? Kind.PICKER
							: Kind.STR;
					rows.add(new Row(p.x, y, PW, k, p, f, s));
					y += ROW;
				}
				rows.add(new Row(p.x, y, PW, Kind.BIND, p, f, null));
				y += ROW;
			}
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		g.fill(0, 0, width, height, 0x70000000);
		rebuild();
		for (Row r : rows) {
			boolean hover = r.contains(mouseX, mouseY);
			int h = r.kind() == Kind.HEADER ? HEADER : ROW;
			switch (r.kind()) {
				case HEADER -> {
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, ACCENT);
					g.text(font, r.panel().cat.label + (r.panel().open ? "" : " (+)"), r.x() + 4, r.y() + 3, 0xFFFFFFFF);
				}
				case MODULE -> {
					Feature f = r.feature();
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, hover ? 0xE0303040 : 0xE0181820);
					if (f.isEnabled()) {
						g.fill(r.x(), r.y(), r.x() + 2, r.y() + h, 0xFF7CFFB0);
					}
					g.text(font, f.name + (EXPANDED.contains(f) ? " -" : ""), r.x() + 5, r.y() + 2,
							f.isEnabled() ? 0xFF7CFFB0 : 0xFFCCCCCC);
				}
				case BOOL -> {
					BoolSetting s = (BoolSetting) r.setting();
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, hover ? 0xE0282838 : 0xE0101018);
					g.text(font, s.name + ": " + (s.get() ? "on" : "off"), r.x() + 8, r.y() + 2,
							s.get() ? 0xFF7CFFB0 : 0xFF999999);
				}
				case NUM -> {
					NumSetting s = (NumSetting) r.setting();
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, 0xE0101018);
					int filled = (int) (r.w() * (s.get() - s.min) / (s.max - s.min));
					g.fill(r.x(), r.y(), r.x() + filled, r.y() + h, 0xA05B3CC0);
					g.text(font, s.name + ": " + trimNumber(s.get()), r.x() + 8, r.y() + 2, 0xFFFFFFFF);
				}
				case STR -> {
					StrSetting s = (StrSetting) r.setting();
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, editing == s ? 0xE0303050 : 0xE0101018);
					String text = s.name + ": " + s.get() + (editing == s ? "_" : "");
					while (font.width(text) > r.w() - 10 && text.length() > 4) {
						text = text.substring(1);
					}
					g.text(font, text, r.x() + 8, r.y() + 2, 0xFFE0E0FF);
				}
				case PICKER -> {
					SelectableList s = (SelectableList) r.setting();
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, hover ? 0xE0282838 : 0xE0101018);
					g.text(font, r.setting().name + ": " + s.selectedOrder().size() + " [select]", r.x() + 8, r.y() + 2,
							0xFFFFD27C);
				}
				case BIND -> {
					g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + h, hover ? 0xE0282838 : 0xE0101018);
					String k = binding == r.feature() ? "press a key..." : keyName(r.feature().key);
					g.text(font, "Bind: " + k, r.x() + 8, r.y() + 2, 0xFFFFD27C);
				}
			}
		}
		if (width > 0) {
			g.centeredText(font, "RIGHT SHIFT closes  |  left click: toggle  |  right click: settings", width / 2, height - 12,
					0xFFAAAAAA);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();
		int button = event.button();
		rebuild();
		editing = null;
		for (Row r : rows) {
			if (!r.contains(mx, my)) {
				continue;
			}
			switch (r.kind()) {
				case HEADER -> {
					if (button == 1) {
						r.panel().open = !r.panel().open;
					} else {
						dragPanel = r.panel();
						dragOffX = (int) mx - r.panel().x;
						dragOffY = (int) my - r.panel().y;
					}
				}
				case MODULE -> {
					if (button == 0) {
						r.feature().toggle();
					} else if (button == 1 && !EXPANDED.remove(r.feature())) {
						EXPANDED.add(r.feature());
					}
				}
				case BOOL -> ((BoolSetting) r.setting()).toggle();
				case NUM -> {
					dragSlider = r;
					setSlider(r, mx);
				}
				case STR -> editing = (StrSetting) r.setting();
				case PICKER -> net.minecraft.client.Minecraft.getInstance()
						.setScreen(new BlockSelectScreen(this, r.setting().name, (SelectableList) r.setting()));
				case BIND -> binding = r.feature();
			}
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragPanel != null) {
			dragPanel.x = (int) event.x() - dragOffX;
			dragPanel.y = (int) event.y() - dragOffY;
			return true;
		}
		if (dragSlider != null) {
			setSlider(dragSlider, event.x());
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		dragPanel = null;
		dragSlider = null;
		return super.mouseReleased(event);
	}

	private static void setSlider(Row r, double mx) {
		NumSetting s = (NumSetting) r.setting();
		double frac = Math.max(0, Math.min(1, (mx - r.x()) / r.w()));
		s.set(s.min + frac * (s.max - s.min));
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
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_KP_ENTER) {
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
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (editing != null) {
			editing.set(editing.get() + new String(Character.toChars(event.codepoint())));
			return true;
		}
		return super.charTyped(event);
	}

	private static String keyName(int key) {
		if (key <= 0) {
			return "none";
		}
		String n = GLFW.glfwGetKeyName(key, 0);
		return n != null ? n.toUpperCase() : "KEY " + key;
	}

	private static String trimNumber(double v) {
		return v == Math.rint(v) ? String.valueOf((long) v) : String.format("%.2f", v);
	}
}
