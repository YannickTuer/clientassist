package dev.vxnqr.assist.module;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.path.PathFollower;
import dev.vxnqr.assist.path.Pathfinder;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Inv;
import dev.vxnqr.assist.util.SchematicPlace;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Walks the loaded Litematica schematic and builds it: wherever something is already in reach it is
 * placed (same orientation solving as Printer, via SchematicPlace); when nothing is in reach it walks
 * toward the nearest remaining position, never digging (Pathfinder with allowDig = false), so it can
 * never break part of what it is building.
 *
 * It only looks for new positions to walk toward every {@code RESCAN_TICKS} ticks over a cubic area
 * ("WalkArea") around the player, because that scan checks every block in the cube and doing it every
 * tick would be far too slow for a large area. Support that does not exist yet (the position below/
 * beside it is still pending too) is retried later instead of forcing an order.
 */
public final class AutoBuild extends Feature {
	private static final int RESCAN_TICKS = 40;
	private static final int MAX_NODES = 6000;

	private final NumSetting range = add(new NumSetting("Range", 4.0, 1.0, 4.5, 0.5));
	private final NumSetting walkArea = add(new NumSetting("WalkArea", 24, 8, 48, 4));
	private final NumSetting burst = add(new NumSetting("PerBurst", 2, 1, 6, 1));

	private final PathFollower follower = new PathFollower(false);
	private final Map<Long, Integer> failedUntil = new HashMap<>();
	private final Set<Long> unreachable = new HashSet<>();
	private BlockPos walkTarget;
	private int rescanTimer;
	private int tickCounter;
	private boolean warned;

	public AutoBuild() {
		super("AutoBuild", "Walks the loaded schematic and builds it, placing whatever is in reach.", Category.BUILDING);
		stopOnWorldLeave = true;
	}

	@Override
	public void onEnable() {
		warned = false;
		failedUntil.clear();
		unreachable.clear();
		walkTarget = null;
		follower.clear();
		rescanTimer = 0;
		if (Litematica.world() == null) {
			Chat.send("AutoBuild: no schematic world found (Litematica missing, not loaded, or API differs). Waiting.");
			warned = true;
		}
	}

	@Override
	public void onDisable() {
		follower.release(mc);
	}

	@Override
	public void onTick() {
		tickCounter++;
		Level schematic = Litematica.world();
		if (schematic == null) {
			if (!warned) {
				Chat.send("AutoBuild: no schematic loaded.");
				warned = true;
			}
			return;
		}
		warned = false;
		if (mc.screen != null || mc.gameMode == null) {
			follower.release(mc);
			return;
		}

		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		int placed = placeInReach(schematic, level, p);

		if (walkTarget != null && !SchematicPlace.isPending(schematic, level, walkTarget)) {
			walkTarget = null;
			follower.clear();
		}

		if (walkTarget == null) {
			if (placed > 0 || rescanTimer-- > 0) {
				return;
			}
			rescanTimer = RESCAN_TICKS;
			if (tickCounter % (RESCAN_TICKS * 10) < RESCAN_TICKS) {
				// forget old "unreachable" marks every ~10 rescans, in case support has since been built
				unreachable.clear();
			}
			pickWalkTarget(schematic, level, p);
			return;
		}

		if (!follower.hasPath()) {
			double goalDist = Math.max(1.0, range.get() - 1.0);
			List<BlockPos> path = Pathfinder.find(level, p.blockPosition(),
					feet -> Vec3.atCenterOf(feet).distanceTo(Vec3.atCenterOf(walkTarget)) <= goalDist, walkTarget,
					MAX_NODES, walkArea.getInt() + 8, false);
			if (path == null) {
				unreachable.add(walkTarget.asLong());
				walkTarget = null;
				return;
			}
			follower.setPath(path, p);
		}

		PathFollower.Result r = follower.step(level, p);
		if (r.kind() == PathFollower.Kind.STUCK) {
			unreachable.add(walkTarget.asLong());
			walkTarget = null;
		}
		// ARRIVED/MOVING/BLOCKED: next tick's placeInReach will place it if we are now close enough,
		// or we keep walking; BLOCKED cannot happen here since allowDig = false never emits it.
	}

	private int placeInReach(Level schematic, ClientLevel level, LocalPlayer p) {
		int prevSlot = p.getInventory().getSelectedSlot();
		int placed = 0;
		int examined = 0;
		for (BlockPos pos : SchematicPlace.candidates(schematic, level, p.getEyePosition(), range.get())) {
			if (placed >= burst.getInt() || examined >= 16) {
				break;
			}
			if (failedUntil.getOrDefault(pos.asLong(), 0) > tickCounter) {
				continue;
			}
			examined++;
			BlockState want = schematic.getBlockState(pos);
			Item item = want.getBlock().asItem();
			int slot = Inv.findHotbar(p.getInventory(), item);
			SchematicPlace.Solution sol = slot < 0 ? null
					: SchematicPlace.solve(level, p, pos, want, p.getInventory().getItem(slot), range.get());
			if (sol == null) {
				failedUntil.put(pos.asLong(), tickCounter + 40);
				continue;
			}
			SchematicPlace.place(p, slot, sol);
			placed++;
		}
		if (placed > 0 && p.getInventory().getSelectedSlot() != prevSlot) {
			p.getInventory().setSelectedSlot(prevSlot);
		}
		if (failedUntil.size() > 4096) {
			failedUntil.clear();
		}
		return placed;
	}

	private void pickWalkTarget(Level schematic, ClientLevel level, LocalPlayer p) {
		List<BlockPos> pending = SchematicPlace.pendingInArea(schematic, level, p.blockPosition(), walkArea.getInt());
		for (BlockPos pos : pending) {
			if (!unreachable.contains(pos.asLong())) {
				walkTarget = pos;
				follower.clear();
				return;
			}
		}
		if (pending.isEmpty() && unreachable.isEmpty()) {
			Chat.send("AutoBuild: nothing pending within " + walkArea.getInt() + " blocks. Move closer or it is done.");
		}
	}

	@Override
	public String info() {
		return walkTarget != null ? "walking" : null;
	}
}
