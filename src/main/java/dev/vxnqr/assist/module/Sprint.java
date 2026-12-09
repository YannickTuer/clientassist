package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;

/** Sprints automatically while moving forward. */
public final class Sprint extends Feature {
	public Sprint() {
		super("Sprint", "Always sprint while moving forward.", Category.MOVEMENT);
		persist = true;
	}

	@Override
	public void onTick() {
		if (mc.options.keyUp.isDown() && !mc.player.horizontalCollision && !mc.player.isUsingItem()
				&& !mc.player.isShiftKeyDown()) {
			mc.player.setSprinting(true);
		}
	}
}
