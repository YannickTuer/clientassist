package dev.vxnqr.assist.path;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

/**
 * Drives WASD/jump along a path from {@link Pathfinder}, one call per client tick. Shared by AutoMiner
 * (allowDig = true: an obstacle is reported so the caller can mine it) and AutoBuild (allowDig = false:
 * an obstacle means the world changed since the path was built, so it is reported as stuck instead,
 * so the caller repaths rather than ever mining part of what it is building).
 */
public final class PathFollower {
	public enum Kind { ARRIVED, MOVING, BLOCKED, STUCK }

	public record Result(Kind kind, BlockPos blocker) {
		static final Result ARRIVED = new Result(Kind.ARRIVED, null);
		static final Result MOVING = new Result(Kind.MOVING, null);
		static final Result STUCK = new Result(Kind.STUCK, null);
	}

	private static final int STUCK_AFTER = 40;

	private final boolean allowDig;
	private List<BlockPos> path;
	private int index;
	private int stuckTicks;
	private net.minecraft.world.phys.Vec3 lastPos;

	public PathFollower(boolean allowDig) {
		this.allowDig = allowDig;
	}

	public boolean hasPath() {
		return path != null;
	}

	public void setPath(List<BlockPos> path, LocalPlayer p) {
		this.path = path;
		this.index = 0;
		this.stuckTicks = 0;
		this.lastPos = p.position();
	}

	public void clear() {
		path = null;
	}

	public Result step(ClientLevel level, LocalPlayer p) {
		Minecraft mc = Minecraft.getInstance();
		BlockPos cur = p.blockPosition();
		for (int j = path.size() - 1; j >= index; j--) {
			if (cur.equals(path.get(j))) {
				index = j + 1;
				break;
			}
		}
		if (index >= path.size()) {
			release(mc);
			return Result.ARRIVED;
		}

		BlockPos next = path.get(index);
		BlockPos blocker = null;
		if (Pathfinder.solid(level, next)) {
			blocker = next;
		} else if (Pathfinder.solid(level, next.above())) {
			blocker = next.above();
		} else if (next.getY() > cur.getY() && Pathfinder.solid(level, cur.above(2))) {
			blocker = cur.above(2);
		} else if (next.getY() < cur.getY() && Pathfinder.solid(level, next.above(2))) {
			blocker = next.above(2);
		}
		if (blocker != null) {
			release(mc);
			if (allowDig) {
				return new Result(Kind.BLOCKED, blocker);
			}
			path = null;
			return Result.STUCK;
		}

		double dx = next.getX() + 0.5 - p.getX();
		double dz = next.getZ() + 0.5 - p.getZ();
		boolean needMove = dx * dx + dz * dz > 0.01;
		if (needMove) {
			p.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
			p.setXRot(0f);
		}
		mc.options.keyUp.setDown(needMove);
		mc.options.keyJump.setDown(next.getY() > cur.getY() && p.onGround());

		if (p.position().distanceToSqr(lastPos) < 0.0004) {
			if (++stuckTicks > STUCK_AFTER) {
				path = null;
				release(mc);
				return Result.STUCK;
			}
		} else {
			stuckTicks = 0;
			lastPos = p.position();
		}
		return Result.MOVING;
	}

	public void release(Minecraft mc) {
		mc.options.keyUp.setDown(false);
		mc.options.keyJump.setDown(false);
	}
}
