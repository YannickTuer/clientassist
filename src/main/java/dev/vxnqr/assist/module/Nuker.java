package dev.vxnqr.assist.module;

import java.util.List;

import dev.vxnqr.assist.core.BlockListSetting;
import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.BlockBreak;
import dev.vxnqr.assist.util.BlockScan;
import dev.vxnqr.assist.util.Inv;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Nuker: breaks every block in the "Blocks" pick-list within range, no aiming needed. This is the
 * general form of AutoFarm (which is limited to crops and replanting); here you pick any breakable
 * blocks. Uses the shared BlockBreak sequence so the break actually starts, and optionally AutoTool.
 */
public final class Nuker extends Feature {
	public final BlockListSetting blocks = add(new BlockListSetting("Blocks", "stone", "dirt", "grass_block"));
	private final NumSetting range = add(new NumSetting("Range", 4, 1, 8, 1));
	private final BoolSetting autoTool = add(new BoolSetting("AutoTool", true));

	public Nuker() {
		super("Nuker", "Breaks the picked blocks around you automatically.", Category.MINING);
		stopOnWorldLeave = true;
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.screen != null || mc.level == null) {
			return;
		}
		List<BlockPos> found = BlockScan.scan(mc.level, p.blockPosition(), range.getInt(), blocks.resolve(), 64);
		Vec3 eye = p.getEyePosition();
		for (BlockPos pos : found) {
			if (eye.distanceTo(Vec3.atCenterOf(pos)) > range.getInt() + 1.0) {
				continue;
			}
			if (autoTool.get()) {
				int slot = Inv.bestToolSlot(p.getInventory(), mc.level.getBlockState(pos));
				if (slot != p.getInventory().getSelectedSlot()) {
					p.getInventory().setSelectedSlot(slot);
				}
			}
			BlockBreak.breakBlock(mc.level, p, pos, BlockBreak.faceToward(p, pos), 4);
		}
	}
}
