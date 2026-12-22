package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.MoveInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Steps up full blocks automatically while moving into them. It scans ahead along the movement keys and,
 * when a wall sits at foot height with two free cells above it, teleports the player up by the step
 * height. This is the teleport style (visible to a strict anti-cheat); it does not touch velocity or
 * collision so it can never rubber-band your client-side position on its own.
 */
public final class Step extends Feature {
	private final NumSetting height = add(new NumSetting("Height", 1.0, 1.0, 2.0, 0.5));

	public Step() {
		super("Step", "Step up full blocks without jumping.", Category.MOVEMENT);
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || !p.onGround() || p.isInWater() || p.isFallFlying() || mc.level == null) {
			return;
		}
		Vec3 dir = MoveInput.horizontal(mc.options, p.getYRot());
		if (dir == Vec3.ZERO) {
			return;
		}
		BlockPos ahead = p.blockPosition().offset((int) Math.round(dir.x), 0, (int) Math.round(dir.z));
		int h = height.getInt();
		for (int i = 1; i <= h; i++) {
			BlockPos wall = ahead.above(i - 1);
			BlockPos feet = ahead.above(i);
			BlockPos head = feet.above();
			boolean solid = !mc.level.getBlockState(wall).getCollisionShape(mc.level, wall).isEmpty();
			boolean roomFeet = mc.level.getBlockState(feet).getCollisionShape(mc.level, feet).isEmpty();
			boolean roomHead = mc.level.getBlockState(head).getCollisionShape(mc.level, head).isEmpty();
			if (solid && roomFeet && roomHead) {
				p.setPos(p.getX(), p.getY() + i, p.getZ());
				return;
			}
		}
	}
}
