package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.MoveInput;
import net.minecraft.world.phys.Vec3;

/** Creative-style flight by setting the velocity directly. Needs allow-flight on the server or it will kick. */
public final class Flight extends Feature {
	private final NumSetting speed = add(new NumSetting("Speed", 0.6, 0.1, 3.0, 0.05));
	private final NumSetting vertical = add(new NumSetting("Vertical", 0.4, 0.1, 2.0, 0.05));

	public Flight() {
		super("Flight", "Fly with WASD, jump to rise, sneak to descend.", Category.MOVEMENT);
		stopOnWorldLeave = true;
	}

	@Override
	public void onTick() {
		if (mc.player.isFallFlying()) {
			return;
		}
		Vec3 dir = MoveInput.horizontal(mc.options, mc.player.getYRot());
		double vy = (mc.options.keyJump.isDown() ? vertical.get() : 0) - (mc.options.keyShift.isDown() ? vertical.get() : 0);
		mc.player.setDeltaMovement(dir.x * speed.get(), vy, dir.z * speed.get());
		mc.player.fallDistance = 0;
	}
}
