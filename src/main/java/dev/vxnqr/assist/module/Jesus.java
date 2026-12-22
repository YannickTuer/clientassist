package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.MoveInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * Walks on water. While in water (and not swimming/gliding) it cancels the downward drift and adds a
 * small push along the movement keys so you stay on the surface. This is the client-side "visual" Jesus:
 * the server still runs its own water physics, so a strict anti-cheat may still pull you back.
 */
public final class Jesus extends Feature {
	private final NumSetting speed = add(new NumSetting("Speed", 0.3, 0.1, 1.0, 0.05));

	public Jesus() {
		super("Jesus", "Walk on water as if it were solid.", Category.MOVEMENT);
		stopOnWorldLeave = true;
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || !p.isInWater() || p.isSwimming() || p.isFallFlying()) {
			return;
		}
		Vec3 v = p.getDeltaMovement();
		if (v.y < 0) {
			p.setDeltaMovement(v.x, 0, v.z);
		}
		Vec3 dir = MoveInput.horizontal(mc.options, p.getYRot());
		if (dir != Vec3.ZERO) {
			double push = speed.get() * 0.1;
			p.setDeltaMovement(p.getDeltaMovement().add(dir.x * push, 0, dir.z * push));
		}
	}
}
