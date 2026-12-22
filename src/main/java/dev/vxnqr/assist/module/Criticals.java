package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Makes your own left-click attacks critical without a real jump. When the attack key is pressed while
 * standing on solid ground and looking at a living entity, it sends a grounded=false position packet
 * (a tiny hop the server never renders) then a grounded=true one, so the server treats the hit as a
 * critical. Purely packet-side: it never moves or resets your fall distance.
 */
public final class Criticals extends Feature {
	private boolean wasDown;

	public Criticals() {
		super("Criticals", "Spoofs jump packets so manual hits always crit.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gameMode == null) {
			return;
		}
		boolean down = mc.options.keyAttack.isDown();
		if (down && !wasDown && mc.player.onGround() && !mc.player.isInWater() && !mc.player.isInLava()
				&& mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity) {
			mc.player.connection.send(new ServerboundMovePlayerPacket.Pos(mc.player.getX(),
					mc.player.getY() + 0.0625, mc.player.getZ(), false, mc.player.horizontalCollision));
			mc.player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
		}
		wasDown = down;
	}
}
