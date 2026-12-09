package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.world.phys.Vec3;

/**
 * Fast elytra flight without fireworks. While gliding: hold forward to accelerate toward your look
 * direction up to "Speed" blocks/second, hold sneak to brake. The server must accept the movement
 * (vanilla allows large per-tick distances while fall-flying, custom anti-cheat may not).
 */
public final class ElytraBoost extends Feature {
	private final NumSetting speed = add(new NumSetting("Speed", 60, 10, 200, 5));
	private final NumSetting accel = add(new NumSetting("Accel", 0.15, 0.02, 1.0, 0.01));

	public ElytraBoost() {
		super("ElytraBoost", "Fly fast with the elytra, no fireworks needed.", Category.MOVEMENT);
	}

	@Override
	public void onTick() {
		if (!mc.player.isFallFlying()) {
			return;
		}
		Vec3 v = mc.player.getDeltaMovement();
		if (mc.options.keyUp.isDown()) {
			Vec3 target = mc.player.getLookAngle().scale(speed.get() / 20.0);
			mc.player.setDeltaMovement(v.lerp(target, accel.get()));
		} else if (mc.options.keyShift.isDown()) {
			mc.player.setDeltaMovement(v.scale(0.85));
		}
	}

	@Override
	public String info() {
		return speed.getInt() + " b/s";
	}
}
