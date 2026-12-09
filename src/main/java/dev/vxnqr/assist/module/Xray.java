package dev.vxnqr.assist.module;

import java.util.List;
import java.util.Set;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.core.StrSetting;
import dev.vxnqr.assist.util.BlockQuery;
import dev.vxnqr.assist.util.BlockScan;
import dev.vxnqr.assist.util.Gfx;
import dev.vxnqr.assist.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Block finder: type block names (comma separated, substring match, e.g. "diamond_ore,ancient_debris"),
 * matching blocks in loaded chunks are boxed through walls and a tracer points to the nearest one.
 * This is an overlay, not a world-renderer change: terrain stays opaque.
 */
public final class Xray extends Feature {
	private final StrSetting blocks = add(new StrSetting("Blocks", "diamond_ore,ancient_debris"));
	private final NumSetting range = add(new NumSetting("Range", 32, 8, 64, 1));
	private final NumSetting maxBoxes = add(new NumSetting("MaxBoxes", 64, 8, 256, 8));
	private final BoolSetting tracer = add(new BoolSetting("Tracer", true));
	private final BoolSetting distance = add(new BoolSetting("Distance", true));

	private List<BlockPos> found = List.of();
	private int timer;

	public Xray() {
		super("Xray", "Highlights blocks by name through walls, tracer to the nearest.", Category.MINING);
		persist = true;
	}

	@Override
	public void onEnable() {
		timer = 0;
	}

	@Override
	public void onTick() {
		if (timer-- > 0) {
			return;
		}
		timer = 10;
		Set<Block> set = BlockQuery.resolve(blocks.get());
		found = BlockScan.scan(mc.level, mc.player.blockPosition(), range.getInt(), set, 512);
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, float pt) {
		int drawn = 0;
		for (BlockPos pos : found) {
			if (drawn >= maxBoxes.getInt()) {
				break;
			}
			Block b = mc.level.getBlockState(pos).getBlock();
			if (!BlockQuery.resolve(blocks.get()).contains(b)) {
				continue;
			}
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
		return found.isEmpty() ? "none" : String.valueOf(found.size());
	}
}
