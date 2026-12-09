package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.MoveInput;
import net.minecraft.world.phys.Vec3;

/** Sets horizontal ground speed in blocks per tick (vanilla sprint is about 0.28). */
public final class Speed extends Feature {
	private final NumSetting speed = add(new NumSetting("Speed", 0.4, 0.1, 1.5, 0.02));

	public Speed() {
		super("Speed", "Faster walking on the ground.", Category.MOVEMENT);
	}

	@Override
	public void onTick() {
		if (!mc.player.onGround() || mc.player.isFallFlying()) {
			return;
		}
		Vec3 dir = MoveInput.horizontal(mc.options, mc.player.getYRot());
		if (dir == Vec3.ZERO) {
			return;
		}
		Vec3 v = mc.player.getDeltaMovement();
		mc.player.setDeltaMovement(dir.x * speed.get(), v.y, dir.z * speed.get());
	}
}
