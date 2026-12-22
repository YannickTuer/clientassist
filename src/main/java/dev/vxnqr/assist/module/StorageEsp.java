package dev.vxnqr.assist.module;

import java.util.List;
import java.util.Set;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.BlockScan;
import dev.vxnqr.assist.util.Gfx;
import dev.vxnqr.assist.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * Outlines storage containers (chests, barrels, ender chests, shulker boxes, hoppers) through walls.
 * A cheap block scan per HUD frame; the radius is small so it stays smooth.
 */
public final class StorageEsp extends Feature {
	private static final Set<Block> STORAGE = Set.of(Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.ENDER_CHEST,
			Blocks.BARREL, Blocks.HOPPER, Blocks.SHULKER_BOX, Blocks.WHITE_SHULKER_BOX, Blocks.ORANGE_SHULKER_BOX,
			Blocks.MAGENTA_SHULKER_BOX, Blocks.LIGHT_BLUE_SHULKER_BOX, Blocks.YELLOW_SHULKER_BOX,
			Blocks.LIME_SHULKER_BOX, Blocks.PINK_SHULKER_BOX, Blocks.GRAY_SHULKER_BOX, Blocks.LIGHT_GRAY_SHULKER_BOX,
			Blocks.CYAN_SHULKER_BOX, Blocks.PURPLE_SHULKER_BOX, Blocks.BLUE_SHULKER_BOX, Blocks.BROWN_SHULKER_BOX,
			Blocks.GREEN_SHULKER_BOX, Blocks.RED_SHULKER_BOX, Blocks.BLACK_SHULKER_BOX);

	private final NumSetting range = add(new NumSetting("Range", 32, 8, 128, 8));

	public StorageEsp() {
		super("StorageESP", "Outlines chests, barrels and shulker boxes.", Category.RENDER);
		persist = true;
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, float pt) {
		List<BlockPos> found = BlockScan.scan(mc.level, mc.player.blockPosition(), range.getInt(), STORAGE, 256);
		for (BlockPos pos : found) {
			double[] r = Render.boxRect(new AABB(pos));
			if (r != null) {
				Gfx.rectOutline(g, (int) r[0], (int) r[1], (int) r[2], (int) r[3], 0xFFFFD27C);
			}
		}
	}
}
