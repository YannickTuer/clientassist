package dev.vxnqr.assist.util;

/**
 * Pure camera projection (no game classes) so it can be unit-checked.
 * Coordinate system: Minecraft world, +Y up, yaw 0 looks toward +Z, yaw increases clockwise seen from above,
 * pitch positive looks down. fovY is the vertical field of view in degrees.
 * Screen output is in GUI-scaled pixels with the origin top-left.
 */
public final class Projection {
	public static final double NEAR = 0.05;

	public final int w;
	public final int h;
	private final double ex, ey, ez;
	private final double fx, fy, fz, rx, rz, ux, uy, uz;
	private final double tanHalf, aspect;

	public Projection(double ex, double ey, double ez, double yawDeg, double pitchDeg, double fovYDeg, int w, int h) {
		this.ex = ex;
		this.ey = ey;
		this.ez = ez;
		this.w = w;
		this.h = h;
		double yaw = Math.toRadians(yawDeg);
		double pitch = Math.toRadians(pitchDeg);
		double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(pitch), cp = Math.cos(pitch);
		fx = -sy * cp;
		fy = -sp;
		fz = cy * cp;
		rx = -cy;
		rz = -sy;
		// up = right x forward with right = (rx, 0, rz)
		ux = 0 * fz - rz * fy;
		uy = rz * fx - rx * fz;
		uz = rx * fy - 0 * fx;
		tanHalf = Math.tan(Math.toRadians(fovYDeg) / 2.0);
		aspect = (double) w / Math.max(1, h);
	}

	/** World point to camera space: {right, up, forward}. */
	public double[] camera(double x, double y, double z) {
		double dx = x - ex, dy = y - ey, dz = z - ez;
		return new double[] {dx * rx + dz * rz, dx * ux + dy * uy + dz * uz, dx * fx + dy * fy + dz * fz};
	}

	/** Camera-space point (forward must be > 0) to screen pixels. */
	public double[] screen(double[] cam) {
		double sx = w / 2.0 + (cam[0] / cam[2]) / (tanHalf * aspect) * (w / 2.0);
		double sy = h / 2.0 - (cam[1] / cam[2]) / tanHalf * (h / 2.0);
		return new double[] {sx, sy};
	}

	/** World point to screen pixels, or null when it is behind the near plane. */
	public double[] project(double x, double y, double z) {
		double[] c = camera(x, y, z);
		return c[2] <= NEAR ? null : screen(c);
	}

	/** Screen position on a circle around the centre, in the lateral direction of a point behind the camera. */
	public double[] edgePoint(double[] cam, double radius) {
		double len = Math.hypot(cam[0], cam[1]);
		if (len < 1e-6) {
			return new double[] {w / 2.0, h / 2.0 + radius};
		}
		return new double[] {w / 2.0 + cam[0] / len * radius, h / 2.0 - cam[1] / len * radius};
	}
}
