package dev.vxnqr.assist.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Small A* for walking, and optionally tunnelling, on loaded chunks. A node is the block the player's
 * feet occupy. Moves: traverse, ascend 1, descend 1, dig down 1. Fluids, fire/cactus/magma/webs and
 * cells next to fluids are never entered or mined. With allowDig=false (used for building, so the bot
 * never breaks the structure it is building) a solid cell is simply impassable instead of minable.
 */
public final class Pathfinder {
	public static final double INF = Double.POSITIVE_INFINITY;
	private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
	private static final Set<Block> DANGER = Set.of(Blocks.FIRE, Blocks.SOUL_FIRE, Blocks.COBWEB,
			Blocks.SWEET_BERRY_BUSH, Blocks.POWDER_SNOW, Blocks.MAGMA_BLOCK, Blocks.CACTUS, Blocks.WITHER_ROSE,
			Blocks.CAMPFIRE, Blocks.SOUL_CAMPFIRE);

	private static final class Node implements Comparable<Node> {
		final BlockPos pos;
		final Node parent;
		final double g;
		final double f;
		boolean closed;

		Node(BlockPos pos, Node parent, double g, double f) {
			this.pos = pos;
			this.parent = parent;
			this.g = g;
			this.f = f;
		}

		@Override
		public int compareTo(Node o) {
			return Double.compare(f, o.f);
		}
	}

	private Pathfinder() {
	}

	/** True if the player standing at feetPos can mine target (it touches the feet or head cell). */
	public static boolean reaches(BlockPos feetPos, BlockPos target) {
		return feetPos.distManhattan(target) == 1 || feetPos.above().distManhattan(target) == 1;
	}

	/** Cost to have this cell passable: 0 free, positive = must be mined, INF = never (or always, if !allowDig). */
	public static double enterCost(ClientLevel level, BlockPos pos, boolean allowDig) {
		if (!level.hasChunkAt(pos) || pos.getY() <= level.getMinY() || pos.getY() >= level.getMaxY()) {
			return INF;
		}
		BlockState s = level.getBlockState(pos);
		if (!s.getFluidState().isEmpty() || DANGER.contains(s.getBlock())) {
			return INF;
		}
		if (s.getCollisionShape(level, pos).isEmpty()) {
			return 0;
		}
		if (!allowDig) {
			return INF;
		}
		float hardness = s.getDestroySpeed(level, pos);
		if (hardness < 0) {
			return INF;
		}
		for (Direction d : Direction.values()) {
			if (!level.getBlockState(pos.relative(d)).getFluidState().isEmpty()) {
				return INF;
			}
		}
		double cost = 6 + hardness * 5;
		if (level.getBlockState(pos.above()).getBlock() instanceof FallingBlock) {
			cost += 15;
		}
		return cost;
	}

	public static boolean solid(ClientLevel level, BlockPos pos) {
		return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
	}

	private static boolean standable(ClientLevel level, BlockPos floor) {
		if (!level.hasChunkAt(floor)) {
			return false;
		}
		BlockState s = level.getBlockState(floor);
		return s.getFluidState().isEmpty() && !DANGER.contains(s.getBlock()) && s.isFaceSturdy(level, floor, Direction.UP);
	}

	/** Returns the feet positions from start (inclusive) to a cell from which target can be mined, or null. Digs. */
	public static List<BlockPos> find(ClientLevel level, BlockPos start, BlockPos target, int maxNodes, int maxDist) {
		return find(level, start, feet -> reaches(feet, target), target, maxNodes, maxDist, true);
	}

	/** Generic search to the first feet position satisfying goalTest; nearPoint only guides the heuristic. */
	public static List<BlockPos> find(ClientLevel level, BlockPos start, Predicate<BlockPos> goalTest,
			BlockPos nearPoint, int maxNodes, int maxDist, boolean allowDig) {
		if (goalTest.test(start)) {
			return List.of(start);
		}
		Map<Long, Node> best = new HashMap<>();
		PriorityQueue<Node> open = new PriorityQueue<>();
		Node s = new Node(start, null, 0, heuristic(start, nearPoint));
		best.put(start.asLong(), s);
		open.add(s);
		int pops = 0;
		while (!open.isEmpty() && pops < maxNodes) {
			Node n = open.poll();
			if (n.closed || best.get(n.pos.asLong()) != n) {
				continue;
			}
			n.closed = true;
			pops++;
			if (goalTest.test(n.pos)) {
				return build(n);
			}
			expand(level, n, start, nearPoint, maxDist, allowDig, best, open);
		}
		return null;
	}

	private static void expand(ClientLevel level, Node n, BlockPos start, BlockPos target, int maxDist,
			boolean allowDig, Map<Long, Node> best, PriorityQueue<Node> open) {
		BlockPos p = n.pos;
		for (Direction d : HORIZONTAL) {
			BlockPos f1 = p.relative(d);
			// traverse
			if (standable(level, f1.below())) {
				relax(n, f1, enterCost(level, f1, allowDig) + enterCost(level, f1.above(), allowDig) + 1, start, target,
						maxDist, best, open);
			}
			// ascend one block: floor of the destination is f1, which must be solid
			if (standable(level, f1)) {
				BlockPos to = f1.above();
				relax(n, to, enterCost(level, p.above(2), allowDig) + enterCost(level, to, allowDig)
						+ enterCost(level, to.above(), allowDig) + 1.5, start, target, maxDist, best, open);
			}
			// descend one block
			BlockPos down = f1.below();
			if (standable(level, down.below())) {
				relax(n, down, enterCost(level, f1, allowDig) + enterCost(level, f1.above(), allowDig)
						+ enterCost(level, down, allowDig) + 1, start, target, maxDist, best, open);
			}
		}
		// dig straight down (a no-op cost check when !allowDig, since enterCost already returns INF then)
		BlockPos below = p.below();
		if (standable(level, below.below())) {
			relax(n, below, enterCost(level, below, allowDig) + 1, start, target, maxDist, best, open);
		}
	}

	private static void relax(Node from, BlockPos to, double cost, BlockPos start, BlockPos target, int maxDist,
			Map<Long, Node> best, PriorityQueue<Node> open) {
		if (cost == INF || Math.abs(to.getX() - start.getX()) > maxDist || Math.abs(to.getZ() - start.getZ()) > maxDist
				|| Math.abs(to.getY() - start.getY()) > maxDist) {
			return;
		}
		double g = from.g + cost;
		Node old = best.get(to.asLong());
		if (old != null && old.g <= g) {
			return;
		}
		Node nn = new Node(to, from, g, g + heuristic(to, target));
		best.put(to.asLong(), nn);
		open.add(nn);
	}

	private static double heuristic(BlockPos a, BlockPos b) {
		return Math.sqrt(a.distSqr(b));
	}

	private static List<BlockPos> build(Node end) {
		List<BlockPos> out = new ArrayList<>();
		for (Node n = end; n != null; n = n.parent) {
			out.add(n.pos);
		}
		Collections.reverse(out);
		return out;
	}
}
