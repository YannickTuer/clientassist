package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.util.Inv;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Switches to the fastest hotbar tool for the block you are breaking. */
public final class AutoTool extends Feature {
	public AutoTool() {
		super("AutoTool", "Selects the best hotbar tool while breaking.", Category.MINING);
		persist = true;
	}

	@Override
	public void onTick() {
		if (mc.screen != null || !mc.options.keyAttack.isDown() || !(mc.hitResult instanceof BlockHitResult hit)
				|| hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockState state = mc.level.getBlockState(hit.getBlockPos());
		int slot = Inv.bestToolSlot(mc.player.getInventory(), state);
		if (slot != mc.player.getInventory().getSelectedSlot()) {
			mc.player.getInventory().setSelectedSlot(slot);
		}
	}
}
