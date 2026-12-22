package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Clicks left (attack) and/or right (use) at a fixed rate. "HoldToClick" only clicks while the matching
 * key is held, so it behaves like a rapid auto-clicker instead of a runaway one.
 */
public final class AutoClicker extends Feature {
	private final BoolSetting left = add(new BoolSetting("Left", true));
	private final BoolSetting right = add(new BoolSetting("Right", false));
	private final NumSetting cps = add(new NumSetting("CPS", 10, 1, 20, 1));
	private final BoolSetting hold = add(new BoolSetting("HoldToClick", true));

	private int tick;

	public AutoClicker() {
		super("AutoClicker", "Clicks left/right automatically at a set rate.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.gameMode == null) {
			return;
		}
		if (hold.get() && !mc.options.keyAttack.isDown() && !mc.options.keyUse.isDown()) {
			return;
		}
		if (++tick % Math.max(1, 20 / cps.getInt()) != 0) {
			return;
		}
		if (left.get() && mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) {
			Entity hit = ((EntityHitResult) mc.hitResult).getEntity();
			if (hit instanceof LivingEntity && hit != mc.player) {
				mc.gameMode.attack(mc.player, hit);
				mc.player.swing(InteractionHand.MAIN_HAND);
			}
		}
		if (right.get()) {
			mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
		}
	}
}
