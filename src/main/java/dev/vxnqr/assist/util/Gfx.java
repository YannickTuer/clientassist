package dev.vxnqr.assist.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** 2D drawing helpers on top of GuiGraphicsExtractor.fill (the only primitive used). */
public final class Gfx {
	private Gfx() {
	}

	public static void rectOutline(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int color) {
		g.fill(x1, y1, x2 + 1, y1 + 1, color);
		g.fill(x1, y2, x2 + 1, y2 + 1, color);
		g.fill(x1, y1, x1 + 1, y2 + 1, color);
		g.fill(x2, y1, x2 + 1, y2 + 1, color);
	}

	/** Line clipped to the screen (Liang-Barsky), drawn as 1px fills. */
	public static void line(GuiGraphicsExtractor g, double x0, double y0, double x1, double y1, int color, int w, int h) {
		double dx = x1 - x0, dy = y1 - y0;
		double[] p = {-dx, dx, -dy, dy};
		double[] q = {x0, (w - 1) - x0, y0, (h - 1) - y0};
		double t0 = 0, t1 = 1;
		for (int i = 0; i < 4; i++) {
			if (p[i] == 0) {
				if (q[i] < 0) {
					return;
				}
			} else {
				double r = q[i] / p[i];
				if (p[i] < 0) {
					if (r > t1) {
						return;
					}
					t0 = Math.max(t0, r);
				} else {
					if (r < t0) {
						return;
					}
					t1 = Math.min(t1, r);
				}
			}
		}
		double ax = x0 + t0 * dx, ay = y0 + t0 * dy, bx = x0 + t1 * dx, by = y0 + t1 * dy;
		int steps = (int) Math.min(4000, Math.ceil(Math.max(Math.abs(bx - ax), Math.abs(by - ay))));
		if (steps <= 0) {
			g.fill((int) ax, (int) ay, (int) ax + 1, (int) ay + 1, color);
			return;
		}
		for (int i = 0; i <= steps; i++) {
			int x = (int) (ax + (bx - ax) * i / steps);
			int y = (int) (ay + (by - ay) * i / steps);
			g.fill(x, y, x + 1, y + 1, color);
		}
	}
}
