package dev.vxnqr.assist.module;

import java.util.List;

import dev.vxnqr.assist.core.BlockListSetting;
import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.BlockQuery;
import dev.vxnqr.assist.util.Gfx;
import dev.vxnqr.assist.util.RadiusScanner;
import dev.vxnqr.assist.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Block finder: pick blocks from the list ("Blocks" row opens the picker). Matches in loaded chunks are
 * boxed through walls (an overlay, not real see-through terrain) and a tracer points to the nearest one.
 * Scanning is spread over several ticks (RadiusScanner) so a huge range does not freeze the game.
 */
public final class Xray extends Feature {
	public final BlockListSetting blocks = add(new BlockListSetting("Blocks", "diamond_ore", "ancient_debris"));
	private final NumSetting range = add(new NumSetting("Range", 64, 8, 512, 8));
	private final NumSetting maxBoxes = add(new NumSetting("MaxBoxes", 64, 8, 256, 8));
	private final BoolSetting tracer = add(new BoolSetting("Tracer", true));
	private final BoolSetting distance = add(new BoolSetting("Distance", true));

	private final RadiusScanner scanner = new RadiusScanner();
	private int restartTimer;

	public Xray() {
		super("Xray", "Highlights the picked blocks through walls, tracer to the nearest.", Category.MINING);
		persist = true;
	}

	@Override
	public void onEnable() {
		restartTimer = 0;
	}

	@Override
	public void onTick() {
		if (restartTimer-- <= 0) {
			// a bigger range needs a longer refresh interval so one pass has time to finish before the next starts
			restartTimer = Math.min(400, 40 + range.getInt() / 2);
			scanner.restart(mc.level, mc.player.blockPosition(), range.getInt(), blocks.resolve(), maxBoxes.getInt());
		}
		scanner.tick(mc.level, 24);
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, float pt) {
		List<BlockPos> found = scanner.results();
		int drawn = 0;
		for (BlockPos pos : found) {
			if (drawn >= maxBoxes.getInt()) {
				break;
			}
			Block b = mc.level.getBlockState(pos).getBlock();
			int color = 0xFF000000 | java.awt.Color.HSBtoRGB((Math.abs(BlockQuery.name(b).hashCode()) % 360) / 360f, 0.75f, 1f);
			double[] r = Render.boxRect(new AABB(pos));
			if (r != null) {
				Gfx.rectOutline(g, (int) r[0], (int) r[1], (int) r[2], (int) r[3], color);
			}
			if (drawn == 0) {
				Vec3 c = Vec3.atCenterOf(pos);
				if (tracer.get()) {
					Render.tracer(g, c, color);
				}
				if (distance.get()) {
					String label = BlockQuery.name(b) + " " + Math.round(mc.player.position().distanceTo(c)) + "m";
					g.text(mc.font, label, g.guiWidth() / 2 + 6, g.guiHeight() / 2 + 8, color);
				}
			}
			drawn++;
		}
	}

	@Override
	public String info() {
		return scanner.results().isEmpty() ? "none" : String.valueOf(scanner.results().size());
	}
}
