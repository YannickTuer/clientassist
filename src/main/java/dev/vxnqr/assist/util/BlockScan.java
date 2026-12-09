package dev.vxnqr.assist.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** Finds loaded blocks of a given set within a sphere, nearest first. Skips chunk sections that cannot contain them. */
public final class BlockScan {
	private BlockScan() {
	}

	public static List<BlockPos> scan(ClientLevel level, BlockPos center, int range, Set<Block> wanted, int cap) {
		List<BlockPos> out = new ArrayList<>();
		if (wanted.isEmpty()) {
			return out;
		}
		Predicate<BlockState> pred = s -> wanted.contains(s.getBlock());
		int minCx = (center.getX() - range) >> 4, maxCx = (center.getX() + range) >> 4;
		int minCz = (center.getZ() - range) >> 4, maxCz = (center.getZ() + range) >> 4;
		int minY = center.getY() - range, maxY = center.getY() + range;
		double r2 = (double) range * range;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					LevelChunkSection sec = sections[i];
					int baseY = (level.getMinSectionY() + i) << 4;
					if (baseY + 15 < minY || baseY > maxY || sec.hasOnlyAir() || !sec.maybeHas(pred)) {
						continue;
					}
					for (int lx = 0; lx < 16; lx++) {
						for (int lz = 0; lz < 16; lz++) {
							for (int ly = 0; ly < 16; ly++) {
								if (!wanted.contains(sec.getBlockState(lx, ly, lz).getBlock())) {
									continue;
								}
								BlockPos bp = new BlockPos((cx << 4) + lx, baseY + ly, (cz << 4) + lz);
								if (bp.distSqr(center) <= r2) {
									out.add(bp);
								}
							}
						}
					}
				}
			}
		}
		out.sort(Comparator.comparingDouble(b -> b.distSqr(center)));
		return out.size() > cap ? new ArrayList<>(out.subList(0, cap)) : out;
	}
}
