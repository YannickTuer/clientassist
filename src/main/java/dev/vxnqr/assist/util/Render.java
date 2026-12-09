package dev.vxnqr.assist.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Per-frame projection shared by the HUD-drawn overlays (ESP boxes and tracers).
 * The effective FOV can differ slightly from the option value while sprinting or gliding,
 * so overlays may drift a few pixels in those states.
 */
public final class Render {
	public static Projection proj;

	private Render() {
	}

	public static void begin(Minecraft mc, GuiGraphicsExtractor g, float pt) {
		LocalPlayer p = mc.player;
		Vec3 e = p.getEyePosition(pt);
		proj = new Projection(e.x, e.y, e.z, p.getViewYRot(pt), p.getViewXRot(pt), mc.options.fov().get(),
				g.guiWidth(), g.guiHeight());
	}

	/** Screen rectangle {minX, minY, maxX, maxY} around the box, or null if any corner is behind the camera. */
	public static double[] boxRect(AABB b) {
		double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
		for (int i = 0; i < 8; i++) {
			double x = (i & 1) == 0 ? b.minX : b.maxX;
			double y = (i & 2) == 0 ? b.minY : b.maxY;
			double z = (i & 4) == 0 ? b.minZ : b.maxZ;
			double[] s = proj.project(x, y, z);
			if (s == null) {
				return null;
			}
			minX = Math.min(minX, s[0]);
			minY = Math.min(minY, s[1]);
			maxX = Math.max(maxX, s[0]);
			maxY = Math.max(maxY, s[1]);
		}
		return new double[] {minX, minY, maxX, maxY};
	}

	/** Line from the screen centre toward a world point; points behind the camera aim at the screen edge. */
	public static void tracer(GuiGraphicsExtractor g, Vec3 point, int color) {
		double[] cam = proj.camera(point.x, point.y, point.z);
		double cx = proj.w / 2.0, cy = proj.h / 2.0;
		double[] end = cam[2] > Projection.NEAR ? proj.screen(cam) : proj.edgePoint(cam, Math.min(cx, cy) * 0.9);
		Gfx.line(g, cx, cy, end[0], end[1], color, proj.w, proj.h);
	}
}
