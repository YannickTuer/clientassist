package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/**
 * Prevents fall damage, including right after Flight or ElytraBoost drop you. Fall damage in vanilla is
 * computed server-side from how far the server thinks you have fallen; the server resets that distance
 * whenever it receives a movement packet with onGround = true. This sends one such packet (with your
 * real position, so you do not actually teleport) every few ticks while you are falling fast but are not
 * really on the ground yet, which keeps resetting the server's counter before it ever adds up to lethal
 * fall damage. It does not touch anything client-side (no client fall effects are suppressed), and it
 * only acts while you are actually falling (not flying/gliding/swimming), so it should not look different
 * from a normal landing. A server with its own movement/fall-distance validation may still apply damage
 * or flag the packet; this is unverified in a live game.
 */
public final class NoFallDamage extends Feature {
	private final NumSetting threshold = add(new NumSetting("Threshold", 2.5, 1.0, 4.0, 0.25));
	private int cooldown;

	public NoFallDamage() {
		super("NoFallDamage", "Spoofs a grounded packet while falling so fall damage never accumulates.", Category.MOVEMENT);
		persist = true;
	}

	@Override
	public void onTick() {
		if (mc.player.onGround() || mc.player.isFallFlying() || mc.player.isFlying() || mc.player.isSwimming()
				|| mc.player.isInWater() || mc.player.getAbilities().flying) {
			cooldown = 0;
			return;
		}
		if (mc.player.fallDistance < threshold.get() || cooldown-- > 0) {
			return;
		}
		cooldown = 3;
		var p = mc.player;
		p.connection.send(new ServerboundMovePlayerPacket.Pos(p.getX(), p.getY(), p.getZ(), true, p.horizontalCollision));
	}
}
