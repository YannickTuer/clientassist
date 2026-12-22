package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;

/** Respawns immediately after you die, so you are back in the world as fast as the server allows. */
public final class AutoRespawn extends Feature {
	public AutoRespawn() {
		super("AutoRespawn", "Respawns automatically when you die.", Category.PLAYER);
		persist = true;
	}

	@Override
	public void onTick() {
		if (mc.player != null && mc.player.isDeadOrDying()) {
			mc.player.respawn();
		}
	}
}
