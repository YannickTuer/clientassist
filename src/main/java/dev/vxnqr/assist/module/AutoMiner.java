package dev.vxnqr.assist.module;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.core.StrSetting;
import dev.vxnqr.assist.path.Pathfinder;
import dev.vxnqr.assist.util.BlockQuery;
import dev.vxnqr.assist.util.BlockScan;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Inv;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Baritone-style miner. Goals are typed as "name:count" pairs, e.g. "diamond_ore:5, iron_ore:32".
 * Goals are worked through in order; a block counts when the targeted block turns into something else.
 * It finds the nearest matching block in loaded chunks, walks/tunnels there with the A* in Pathfinder,
 * and mines it. It does not collect drops, eat, fight, build bridges, or pillar up.
 */
public final class AutoMiner extends Feature {
	private static final int MAX_NODES = 6000;
	private static final int MAX_CANDIDATES = 12;

	private final StrSetting goals = add(new StrSetting("Goals", "diamond_ore:5,iron_ore:16"));
	private final NumSetting range = add(new NumSetting("Range", 40, 10, 64, 2));

	private static final class Goal {
		final String name;
		final Set<Block> blocks;
		int remaining;

		Goal(String name, Set<Block> blocks, int remaining) {
			this.name = name;
			this.blocks = blocks;
			this.remaining = remaining;
		}
	}

	private final List<Goal> queue = new ArrayList<>();
	private final Set<Long> unreachable = new HashSet<>();
	private List<BlockPos> candidates = new ArrayList<>();
	private BlockPos target;
	private List<BlockPos> path;
	private int index;
	private int stuckTicks;
	private int repaths;
	private int idleTicks;
	private int searchFails;
	private Vec3 lastPos = Vec3.ZERO;

	public AutoMiner() {
		super("AutoMiner", "Mines a list of blocks for you (name:count), walking and tunnelling.", Category.MINING);
		stopOnWorldLeave = true;
	}

	@Override
	public void onEnable() {
		queue.clear();
		unreachable.clear();
		candidates.clear();
		target = null;
		path = null;
		searchFails = 0;
		for (String part : goals.get().split(",")) {
			String s = part.trim();
			if (s.isEmpty()) {
				continue;
			}
			String name = s;
			int count = 1;
			int colon = s.lastIndexOf(':');
			if (colon > 0 && !s.endsWith(":")) {
				name = s.substring(0, colon).trim();
				try {
					count = Integer.parseInt(s.substring(colon + 1).trim());
				} catch (NumberFormatException e) {
					Chat.send("AutoMiner: bad count in '" + s + "'.");
					setEnabled(false);
					return;
				}
			}
			Set<Block> blocks = BlockQuery.resolve(name);
			if (blocks.isEmpty() || count <= 0) {
				Chat.send("AutoMiner: no block matches '" + name + "' (or count <= 0).");
				setEnabled(false);
				return;
			}
			queue.add(new Goal(name, blocks, count));
		}
		if (queue.isEmpty()) {
			Chat.send("AutoMiner: goal list is empty.");
			setEnabled(false);
		}
	}

	@Override
	public void onDisable() {
		releaseKeys();
		target = null;
		path = null;
	}

	@Override
	public String info() {
		Goal g = current();
		return g == null ? null : g.name + " " + g.remaining;
	}

	private Goal current() {
		for (Goal g : queue) {
			if (g.remaining > 0) {
				return g;
			}
		}
		return null;
	}

	@Override
	public void onTick() {
		Goal goal = current();
		if (goal == null) {
			Chat.send("AutoMiner: all goals done.");
			setEnabled(false);
			return;
		}
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (mc.screen != null) {
			releaseKeys();
			return;
		}

		if (target != null && !goal.blocks.contains(level.getBlockState(target).getBlock())) {
			goal.remaining--;
			target = null;
			path = null;
			return;
		}
		if (target == null) {
			releaseKeys();
			if (idleTicks-- > 0) {
				return;
			}
			chooseTarget(goal, level, p);
			return;
		}
		if (path == null) {
			path = Pathfinder.find(level, p.blockPosition(), target, MAX_NODES, range.getInt() + 8);
			if (path == null) {
				unreachable.add(target.asLong());
				target = null;
				return;
			}
			index = 0;
			stuckTicks = 0;
			lastPos = p.position();
		}
		follow(level, p);
	}

	private void chooseTarget(Goal goal, ClientLevel level, LocalPlayer p) {
		if (candidates.isEmpty()) {
			for (BlockPos c : BlockScan.scan(level, p.blockPosition(), range.getInt(), goal.blocks, 64)) {
				if (!unreachable.contains(c.asLong())) {
					candidates.add(c);
				}
				if (candidates.size() >= MAX_CANDIDATES) {
					break;
				}
			}
			if (candidates.isEmpty()) {
				if (++searchFails >= 3) {
					Chat.send("AutoMiner: no reachable '" + goal.name + "' within " + range.getInt() + " blocks, stopping.");
					setEnabled(false);
				}
				idleTicks = 40;
				return;
			}
		}
		// try one candidate per tick so the A* cost is spread out
		BlockPos c = candidates.remove(0);
		List<BlockPos> found = Pathfinder.find(level, p.blockPosition(), c, MAX_NODES, range.getInt() + 8);
		if (found == null) {
			unreachable.add(c.asLong());
			return;
		}
		searchFails = 0;
		candidates.clear();
		target = c;
		path = found;
		index = 0;
		stuckTicks = 0;
		repaths = 0;
		lastPos = p.position();
	}

	private void follow(ClientLevel level, LocalPlayer p) {
		BlockPos cur = p.blockPosition();
		for (int j = path.size() - 1; j >= index; j--) {
			if (cur.equals(path.get(j))) {
				index = j + 1;
				break;
			}
		}
		if (index >= path.size()) {
			if (!Pathfinder.reaches(cur, target)) {
				path = null;
				return;
			}
			releaseKeys();
			mine(target, level, p);
			return;
		}

		BlockPos next = path.get(index);
		List<BlockPos> clear = new ArrayList<>(3);
		clear.add(next);
		clear.add(next.above());
		if (next.getY() > cur.getY()) {
			clear.add(cur.above(2));
		} else if (next.getY() < cur.getY()) {
			clear.add(next.above(2));
		}
		for (BlockPos c : clear) {
			if (Pathfinder.solid(level, c)) {
				releaseKeys();
				mine(c, level, p);
				return;
			}
		}

		double dx = next.getX() + 0.5 - p.getX();
		double dz = next.getZ() + 0.5 - p.getZ();
		if (dx * dx + dz * dz > 0.01) {
			p.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
			p.setXRot(0f);
		}
		mc.options.keyUp.setDown(dx * dx + dz * dz > 0.01);
		mc.options.keyJump.setDown(next.getY() > cur.getY() && p.onGround());

		if (p.position().distanceToSqr(lastPos) < 0.0004) {
			if (++stuckTicks > 40) {
				stuckTicks = 0;
				path = null;
				if (++repaths > 4 && target != null) {
					unreachable.add(target.asLong());
					target = null;
					repaths = 0;
				}
			}
		} else {
			stuckTicks = 0;
			lastPos = p.position();
		}
	}

	private void mine(BlockPos pos, ClientLevel level, LocalPlayer p) {
		Vec3 eye = p.getEyePosition();
		Vec3 center = Vec3.atCenterOf(pos);
		if (eye.distanceTo(center) > 4.5) {
			path = null;
			return;
		}
		BlockState state = level.getBlockState(pos);
		int slot = Inv.bestToolSlot(p.getInventory(), state);
		if (slot != p.getInventory().getSelectedSlot()) {
			p.getInventory().setSelectedSlot(slot);
		}
		double dx = center.x - eye.x, dy = center.y - eye.y, dz = center.z - eye.z;
		p.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
		p.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
		Direction face = Direction.getApproximateNearest(-dx, -dy, -dz);
		mc.gameMode.continueDestroyBlock(pos, face);
		p.swing(InteractionHand.MAIN_HAND);
	}

	private void releaseKeys() {
		mc.options.keyUp.setDown(false);
		mc.options.keyJump.setDown(false);
	}
}
