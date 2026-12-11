package dev.vxnqr.assist.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Finds loaded blocks of a given set within a (possibly very large) sphere, without doing it all in one
 * tick: {@link #restart} queues every chunk column in range sorted by distance, and each {@link #tick}
 * processes a bounded number of chunk sections, so a huge range stays smooth instead of freezing a tick.
 * Call tick() every client tick until it returns true (a full pass is done); results() holds the current
 * matches the whole time, nearest first, updated as sections are scanned.
 */
public final class RadiusScanner {
	private final List<long[]> chunkQueue = new ArrayList<>();
	private int chunkIndex;
	private BlockPos center = BlockPos.ZERO;
	private int range;
	private Set<Block> wanted = Set.of();
	private int cap = 128;
	private final List<BlockPos> results = new ArrayList<>();

	/** Begins a fresh pass. Cheap to call often; the actual scanning happens incrementally in tick(). */
	public void restart(ClientLevel level, BlockPos center, int range, Set<Block> wanted, int cap) {
		this.center = center;
		this.range = range;
		this.wanted = wanted;
		this.cap = cap;
		results.clear();
		chunkQueue.clear();
		chunkIndex = 0;
		if (wanted.isEmpty()) {
			return;
		}
		int minCx = (center.getX() - range) >> 4, maxCx = (center.getX() + range) >> 4;
		int minCz = (center.getZ() - range) >> 4, maxCz = (center.getZ() + range) >> 4;
		for (int cx = minCx; cx <= maxCx; cx++) {
			for (int cz = minCz; cz <= maxCz; cz++) {
				chunkQueue.add(new long[] {cx, cz, sqDistToChunk(cx, cz)});
			}
		}
		chunkQueue.sort(Comparator.comparingLong(a -> a[2]));
	}

	/** Scans up to sectionBudget chunk sections; returns true once the whole queued area has been covered. */
	public boolean tick(ClientLevel level, int sectionBudget) {
		if (wanted.isEmpty()) {
			return true;
		}
		int minY = center.getY() - range, maxY = center.getY() + range;
		long r2 = (long) range * range;
		int budget = sectionBudget;
		while (budget > 0 && chunkIndex < chunkQueue.size()) {
			long[] cc = chunkQueue.get(chunkIndex);
			int cx = (int) cc[0], cz = (int) cc[1];
			LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
			chunkIndex++;
			if (chunk == null) {
				continue;
			}
			LevelChunkSection[] sections = chunk.getSections();
			for (int i = 0; i < sections.length && budget > 0; i++) {
				budget--;
				LevelChunkSection sec = sections[i];
				int baseY = (level.getMinSectionY() + i) << 4;
				if (baseY + 15 < minY || baseY > maxY || sec.hasOnlyAir()) {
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
								results.add(bp);
							}
						}
					}
				}
			}
			break; // one chunk's worth of budget consumption is enough bookkeeping per call
		}
		boolean done = chunkIndex >= chunkQueue.size();
		if (done) {
			results.sort(Comparator.comparingDouble(b -> b.distSqr(center)));
			if (results.size() > cap) {
				results.subList(cap, results.size()).clear();
			}
		}
		return done;
	}

	public List<BlockPos> results() {
		return results;
	}

	private long sqDistToChunk(int cx, int cz) {
		long dx = (long) (cx * 16 + 8) - center.getX();
		long dz = (long) (cz * 16 + 8) - center.getZ();
		return dx * dx + dz * dz;
	}
}
