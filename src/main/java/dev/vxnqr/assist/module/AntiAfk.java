package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;

/**
 * Keeps the connection from idling out: every few seconds it swings the arm and, when on solid ground,
 * taps jump for a couple of ticks. A tiny, honest movement loop - enough to defeat most AFK kicks
 * without walking anywhere.
 */
public final class AntiAfk extends Feature {
	private static final int INTERVAL = 240;

	private int timer;
	private int jumpTicks;

	public AntiAfk() {
		super("AntiAFK", "Swing and hop so the server does not kick you for idling.", Category.PLAYER);
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null) {
			return;
		}
		if (jumpTicks > 0 && --jumpTicks == 0) {
			mc.options.keyJump.setDown(false);
		}
		if (++timer < INTERVAL) {
			return;
		}
		timer = 0;
		p.swing(InteractionHand.MAIN_HAND);
		if (p.onGround()) {
			mc.options.keyJump.setDown(true);
			jumpTicks = 3;
		}
	}

	@Override
	public void onDisable() {
		mc.options.keyJump.setDown(false);
		jumpTicks = 0;
	}
}
