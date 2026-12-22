package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.client.player.LocalPlayer;

/**
 * Climbs straight walls like a ladder. While pushed against a wall and moving forward, it adds upward
 * velocity each tick so you scale the face. Client-side velocity only, so a strict server anti-cheat
 * may still pull you back.
 */
public final class Spider extends Feature {
	private final NumSetting climbSpeed = add(new NumSetting("ClimbSpeed", 0.2, 0.05, 1.0, 0.05));

	public Spider() {
		super("Spider", "Climb walls like a ladder.", Category.MOVEMENT);
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || !p.horizontalCollision || !mc.options.keyUp.isDown()) {
			return;
		}
		p.setDeltaMovement(p.getDeltaMovement().x, climbSpeed.get(), p.getDeltaMovement().z);
	}
}
