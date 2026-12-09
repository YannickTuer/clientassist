package dev.vxnqr.assist.util;

import net.minecraft.client.Options;
import net.minecraft.world.phys.Vec3;

public final class MoveInput {
	private MoveInput() {
	}

	/** Unit horizontal direction the movement keys ask for, relative to the given yaw (degrees); ZERO if no key. */
	public static Vec3 horizontal(Options o, float yawDeg) {
		double fwd = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
		double left = (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0);
		if (fwd == 0 && left == 0) {
			return Vec3.ZERO;
		}
		double y = Math.toRadians(yawDeg);
		double sin = Math.sin(y);
		double cos = Math.cos(y);
		// forward = (-sin, cos), left = (cos, sin) in Minecraft's yaw convention (yaw 0 faces +Z).
		double x = -sin * fwd + cos * left;
		double z = cos * fwd + sin * left;
		double len = Math.sqrt(x * x + z * z);
		return new Vec3(x / len, 0, z / len);
	}
}
