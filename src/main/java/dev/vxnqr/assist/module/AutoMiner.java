package dev.vxnqr.assist.module;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.GoalListSetting;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.path.PathFollower;
import dev.vxnqr.assist.path.Pathfinder;
import dev.vxnqr.assist.util.BlockQuery;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Inv;
import dev.vxnqr.assist.util.RadiusScanner;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Baritone-style miner. Pick blocks and a count each with the "Goals" picker. Goals are worked through
 * in order; a block counts when the targeted position turns into something else. It finds the nearest
 * matching block in loaded chunks (RadiusScanner), walks/tunnels there with the A* in Pathfinder, and
 * mines it. It does not collect drops, eat, fight, build bridges, or pillar up.
 */
public final class AutoMiner extends Feature {
	private static final int MAX_NODES = 6000;

	public final GoalListSetting goals = add(new GoalListSetting("Goals"));
	private final NumSetting range = add(new NumSetting("Range", 64, 10, 256, 8));

	private final PathFollower follower = new PathFollower(true);
	private final RadiusScanner scanner = new RadiusScanner();
	private final Set<Long> unreachable = new HashSet<>();
	private int goalIndex;
	private BlockPos target;
	private int rescanTimer;
	private int searchFails;
	private int noPathFails;

	public AutoMiner() {
		super("AutoMiner", "Mines the picked blocks (name + count) for you, walking and tunnelling.", Category.MINING);
		stopOnWorldLeave = true;
	}

	@Override
	public void onEnable() {
		if (goals.get().isEmpty()) {
			Chat.send("AutoMiner: pick at least one block in the Goals list first.");
			setEnabled(false);
			return;
		}
		for (GoalListSetting.Entry e : goals.get()) {
			if (BlockQuery.byId(e.id) == null) {
				Chat.send("AutoMiner: unknown block '" + e.id + "' in Goals, skipping it.");
			}
		}
		goalIndex = 0;
		unreachable.clear();
		target = null;
		follower.clear();
		rescanTimer = 0;
		searchFails = 0;
		noPathFails = 0;
	}

	@Override
	public void onDisable() {
		follower.release(mc);
		target = null;
	}

	@Override
	public String info() {
		GoalListSetting.Entry g = currentGoal();
		return g == null ? null : g.id + " " + g.count;
	}

	private GoalListSetting.Entry currentGoal() {
		List<GoalListSetting.Entry> list = goals.get();
		while (goalIndex < list.size() && list.get(goalIndex).count <= 0) {
			goalIndex++;
		}
		return goalIndex < list.size() ? list.get(goalIndex) : null;
	}

	@Override
	public void onTick() {
		GoalListSetting.Entry goal = currentGoal();
		if (goal == null) {
			Chat.send("AutoMiner: all goals done.");
			setEnabled(false);
			return;
		}
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (mc.screen != null) {
			follower.release(mc);
			return;
		}

		Block wanted = BlockQuery.byId(goal.id);
		if (wanted == null) {
			goal.count = 0;
			goalIndex++;
			return;
		}
		if (target != null && level.getBlockState(target).getBlock() != wanted) {
			// the block is gone: either we mined it, or it was changed by something else; either way move on
			goal.count--;
			target = null;
			follower.clear();
			return;
		}

		if (target == null) {
			findTarget(level, p, wanted);
			return;
		}

		if (!follower.hasPath()) {
			List<BlockPos> path = Pathfinder.find(level, p.blockPosition(), target, MAX_NODES, range.getInt() + 8);
			if (path == null) {
				if (++noPathFails > 2) {
					unreachable.add(target.asLong());
					target = null;
					noPathFails = 0;
				}
				return;
			}
			noPathFails = 0;
			follower.setPath(path, p);
		}

		PathFollower.Result r = follower.step(level, p);
		switch (r.kind()) {
			case ARRIVED -> mine(target, level, p);
			case BLOCKED -> mine(r.blocker(), level, p);
			case STUCK -> {
				unreachable.add(target.asLong());
				target = null;
			}
			case MOVING -> {
			}
		}
	}

	private void findTarget(ClientLevel level, LocalPlayer p, Block wanted) {
		if (rescanTimer <= 0) {
			rescanTimer = 10;
			scanner.restart(level, p.blockPosition(), range.getInt(), Set.of(wanted), 64);
		}
		rescanTimer--;
		boolean done = scanner.tick(level, 24);
		if (!scanner.results().isEmpty()) {
			pickFromResults(level, p);
			return;
		}
		if (done) {
			if (++searchFails >= 6) {
				Chat.send("AutoMiner: no reachable '" + BlockQuery.name(wanted) + "' within " + range.getInt()
						+ " blocks, stopping.");
				setEnabled(false);
			}
			rescanTimer = 30;
		}
	}

	private void pickFromResults(ClientLevel level, LocalPlayer p) {
		for (BlockPos c : scanner.results()) {
			if (unreachable.contains(c.asLong())) {
				continue;
			}
			searchFails = 0;
			target = c;
			follower.clear();
			return;
		}
	}

	private void mine(BlockPos pos, ClientLevel level, LocalPlayer p) {
		Vec3 eye = p.getEyePosition();
		Vec3 center = Vec3.atCenterOf(pos);
		if (eye.distanceTo(center) > 4.5) {
			follower.clear();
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
}
