package dev.vxnqr.assist.module;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Inv;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Places the blocks of the loaded Litematica schematic that are within reach, with the right orientation.
 *
 * Orientation is solved by simulation: for each free neighbouring support block, click position (upper or
 * lower half) and look direction, the block's own getStateForPlacement is evaluated with a temporary player
 * rotation. The first combination whose facing/half/axis/face/rotation (and slab type) equals the schematic
 * state is used; rotation packets are sent before and after the click so the server sees the same rotation.
 *
 * Limits: the block item must be in the hotbar; double slabs, stair corner shapes, connection states and
 * waterlogging are not forced; support blocks that open a GUI on right-click (chests, crafting tables) are
 * not avoided.
 */
public final class Printer extends Feature {
	private static final Set<String> ORIENTATION = Set.of("facing", "half", "axis", "face", "rotation", "orientation");
	private static final float[] CARDINAL_YAWS = {0f, 90f, 180f, -90f};
	private static final float[] ALL_YAWS = new float[16];
	static {
		for (int i = 0; i < 16; i++) {
			ALL_YAWS[i] = -180f + 22.5f * i;
		}
	}

	private final NumSetting range = add(new NumSetting("Range", 4.0, 1.0, 4.5, 0.5));
	private final NumSetting delay = add(new NumSetting("Delay", 2, 0, 20, 1));
	private final NumSetting burst = add(new NumSetting("PerBurst", 1, 1, 4, 1));

	private final Map<Long, Integer> failedUntil = new HashMap<>();
	private int cooldown;
	private int tickCounter;
	private boolean warned;

	private record Solution(BlockHitResult hit, float yaw, float pitch) {
	}

	public Printer() {
		super("Printer", "Places the loaded Litematica schematic in range, oriented correctly.", Category.BUILDING);
		stopOnWorldLeave = true;
	}

	@Override
	public void onEnable() {
		warned = false;
		failedUntil.clear();
		if (Litematica.world() == null) {
			Chat.send("Printer: no schematic world found (Litematica missing, not loaded, or API differs). Waiting.");
			warned = true;
		}
	}

	@Override
	public void onTick() {
		tickCounter++;
		Level schematic = Litematica.world();
		if (schematic == null) {
			if (!warned) {
				Chat.send("Printer: no schematic loaded.");
				warned = true;
			}
			return;
		}
		warned = false;
		if (mc.screen != null || mc.gameMode == null || cooldown-- > 0) {
			return;
		}
		cooldown = delay.getInt();

		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		int prevSlot = p.getInventory().getSelectedSlot();
		int placed = 0;
		int examined = 0;
		for (BlockPos pos : candidates(schematic, level)) {
			if (placed >= burst.getInt() || examined >= 12) {
				break;
			}
			if (failedUntil.getOrDefault(pos.asLong(), 0) > tickCounter) {
				continue;
			}
			examined++;
			BlockState want = schematic.getBlockState(pos);
			Item item = want.getBlock().asItem();
			int slot = Inv.findHotbar(p.getInventory(), item);
			Solution sol = slot < 0 ? null : solve(pos, want, p.getInventory().getItem(slot));
			if (sol == null) {
				failedUntil.put(pos.asLong(), tickCounter + 40);
				continue;
			}
			place(sol, slot);
			placed++;
		}
		if (placed > 0 && p.getInventory().getSelectedSlot() != prevSlot) {
			p.getInventory().setSelectedSlot(prevSlot);
		}
		if (failedUntil.size() > 4096) {
			failedUntil.clear();
		}
	}

	/** Positions in reach where the schematic wants a block and the world has room for it, lowest first. */
	private List<BlockPos> candidates(Level schematic, ClientLevel level) {
		LocalPlayer p = mc.player;
		Vec3 eye = p.getEyePosition();
		int r = (int) Math.ceil(range.get());
		BlockPos base = p.blockPosition();
		List<BlockPos> out = new ArrayList<>();
		for (int dx = -r; dx <= r; dx++) {
			for (int dy = -r - 1; dy <= r; dy++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos pos = base.offset(dx, dy, dz);
					if (Vec3.atCenterOf(pos).distanceTo(eye) > range.get() + 1.0) {
						continue;
					}
					BlockState want = schematic.getBlockState(pos);
					if (want.isAir() || !want.getFluidState().isEmpty() || want.getBlock().asItem() == Items.AIR
							|| !(want.getBlock().asItem() instanceof BlockItem)) {
						continue;
					}
					BlockState have = level.getBlockState(pos);
					if (have.getBlock() == want.getBlock() || !(have.isAir() || have.canBeReplaced())) {
						continue;
					}
					out.add(pos);
				}
			}
		}
		out.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY)
				.thenComparingDouble(b -> Vec3.atCenterOf(b).distanceToSqr(eye)));
		return out;
	}

	private Solution solve(BlockPos pos, BlockState want, ItemStack stack) {
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		Vec3 eye = p.getEyePosition();
		boolean hasFacing = want.getValues().keySet().stream()
				.anyMatch(pr -> pr.getName().equals("facing") || pr.getName().equals("orientation"));
		boolean hasRotation = want.getValues().keySet().stream().anyMatch(pr -> pr.getName().equals("rotation"));
		float[] yaws = hasRotation ? ALL_YAWS : CARDINAL_YAWS;
		float[] pitches = hasFacing ? new float[] {0f, 90f, -90f} : new float[] {0f};
		float yaw0 = p.getYRot();
		float pitch0 = p.getXRot();
		try {
			for (Direction toSupport : Direction.values()) {
				BlockPos support = pos.relative(toSupport);
				BlockState ss = level.getBlockState(support);
				if (ss.isAir() || ss.canBeReplaced() || !ss.getFluidState().isEmpty()) {
					continue;
				}
				Direction face = toSupport.getOpposite();
				double[] offsets = face.getAxis().isHorizontal() ? new double[] {0.25, 0.75} : new double[] {0.5};
				for (double off : offsets) {
					Vec3 hitVec = hitPoint(support, face, off);
					if (eye.distanceTo(hitVec) > range.get()) {
						continue;
					}
					BlockHitResult hit = new BlockHitResult(hitVec, face, support, false);
					for (float pitch : pitches) {
						for (float yaw : yaws) {
							p.setYRot(yaw);
							p.setXRot(pitch);
							BlockPlaceContext ctx = new BlockPlaceContext(p, InteractionHand.MAIN_HAND, stack, hit);
							if (!ctx.canPlace()) {
								continue;
							}
							BlockState got = want.getBlock().getStateForPlacement(ctx);
							if (got != null && matches(got, want) && got.canSurvive(level, pos)
									&& level.isUnobstructed(got, pos, CollisionContext.empty())) {
								return new Solution(hit, yaw, pitch);
							}
						}
					}
				}
			}
			return null;
		} finally {
			p.setYRot(yaw0);
			p.setXRot(pitch0);
		}
	}

	private static Vec3 hitPoint(BlockPos support, Direction face, double yOffsetOnSides) {
		Vec3 c = Vec3.atCenterOf(support);
		double x = c.x + face.getStepX() * 0.5;
		double z = c.z + face.getStepZ() * 0.5;
		double y = face.getAxis().isHorizontal() ? support.getY() + yOffsetOnSides : c.y + face.getStepY() * 0.5;
		return new Vec3(x, y, z);
	}

	private static boolean matches(BlockState got, BlockState want) {
		if (got.getBlock() != want.getBlock()) {
			return false;
		}
		for (Map.Entry<Property<?>, Comparable<?>> e : want.getValues().entrySet()) {
			Property<?> prop = e.getKey();
			String n = prop.getName();
			boolean relevant = ORIENTATION.contains(n) || (n.equals("type") && want.getBlock() instanceof SlabBlock);
			if (relevant && (!got.hasProperty(prop) || !got.getValue(prop).equals(e.getValue()))) {
				return false;
			}
		}
		return true;
	}

	private void place(Solution s, int slot) {
		LocalPlayer p = mc.player;
		float yaw0 = p.getYRot();
		float pitch0 = p.getXRot();
		p.getInventory().setSelectedSlot(slot);
		sendRotation(p, s.yaw(), s.pitch());
		p.setYRot(s.yaw());
		p.setXRot(s.pitch());
		InteractionResult r = mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, s.hit());
		if (r.consumesAction()) {
			p.swing(InteractionHand.MAIN_HAND);
		}
		p.setYRot(yaw0);
		p.setXRot(pitch0);
		sendRotation(p, yaw0, pitch0);
	}

	private static void sendRotation(LocalPlayer p, float yaw, float pitch) {
		p.connection.send(new ServerboundMovePlayerPacket.Rot(yaw, pitch, p.onGround(), p.horizontalCollision));
	}
}
