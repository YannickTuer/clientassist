package dev.vxnqr.assist.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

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
 * Shared logic for placing one schematic block with the right orientation, used by both Printer
 * (stand still, place everything in reach) and AutoBuild (walk to each position, then place).
 *
 * Orientation is solved by simulation: for each free neighbouring support block, click position
 * (upper/lower half, left/right on sides) and look direction, the block's own getStateForPlacement
 * is evaluated with a temporary player rotation. The first combination whose facing/half/axis/face/
 * rotation/slab-type equals the schematic state is used; rotation packets are sent before and after
 * the click so the server sees the same rotation.
 *
 * Limits: the block item must be in the hotbar; double slabs, stair corner shapes, connection states
 * and waterlogging are not forced; support blocks that open a GUI on right-click are not avoided.
 */
public final class SchematicPlace {
	private static final Set<String> ORIENTATION = Set.of("facing", "half", "axis", "face", "rotation", "orientation");
	private static final float[] CARDINAL_YAWS = {0f, 90f, 180f, -90f};
	private static final float[] ALL_YAWS = new float[16];
	static {
		for (int i = 0; i < 16; i++) {
			ALL_YAWS[i] = -180f + 22.5f * i;
		}
	}

	public record Solution(BlockHitResult hit, float yaw, float pitch) {
	}

	private SchematicPlace() {
	}

	/** True if the schematic wants a real block here that the world does not already have and has room for. */
	public static boolean isPending(Level schematic, ClientLevel level, BlockPos pos) {
		BlockState want = schematic.getBlockState(pos);
		if (want.isAir() || !want.getFluidState().isEmpty() || want.getBlock().asItem() == Items.AIR
				|| !(want.getBlock().asItem() instanceof BlockItem)) {
			return false;
		}
		BlockState have = level.getBlockState(pos);
		return have.getBlock() != want.getBlock() && (have.isAir() || have.canBeReplaced());
	}

	/** Pending positions within range of the eye, lowest Y first (so lower support exists before upper blocks). */
	public static List<BlockPos> candidates(Level schematic, ClientLevel level, Vec3 eye, double range) {
		int r = (int) Math.ceil(range);
		BlockPos base = BlockPos.containing(eye);
		List<BlockPos> out = new ArrayList<>();
		for (int dx = -r; dx <= r; dx++) {
			for (int dy = -r - 1; dy <= r; dy++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos pos = base.offset(dx, dy, dz);
					if (Vec3.atCenterOf(pos).distanceTo(eye) > range + 1.0 || !isPending(schematic, level, pos)) {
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

	/**
	 * Every pending position within a cubic radius of center, lowest Y first then nearest - used by
	 * AutoBuild to pick where to walk next, over a much larger area than the placement reach itself.
	 */
	public static List<BlockPos> pendingInArea(Level schematic, ClientLevel level, BlockPos center, int radius) {
		List<BlockPos> out = new ArrayList<>();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					BlockPos pos = center.offset(dx, dy, dz);
					if (isPending(schematic, level, pos)) {
						out.add(pos);
					}
				}
			}
		}
		out.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingDouble(b -> b.distSqr(center)));
		return out;
	}

	/** Hotbar item for the schematic's wanted block at pos, or null (air item / not a block item). */
	public static Item wantedItem(Level schematic, BlockPos pos) {
		Item item = schematic.getBlockState(pos).getBlock().asItem();
		return item == Items.AIR ? null : item;
	}

	public static Solution solve(ClientLevel level, LocalPlayer p, BlockPos pos, BlockState want, ItemStack stack,
			double range) {
		Vec3 eye = p.getEyePosition();
		boolean hasFacing = want.getProperties().stream()
				.anyMatch(pr -> pr.getName().equals("facing") || pr.getName().equals("orientation"));
		boolean hasRotation = want.getProperties().stream().anyMatch(pr -> pr.getName().equals("rotation"));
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
					if (eye.distanceTo(hitVec) > range) {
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
		for (Property<?> prop : want.getProperties()) {
			String n = prop.getName();
			boolean relevant = ORIENTATION.contains(n) || (n.equals("type") && want.getBlock() instanceof SlabBlock);
			if (relevant && (!got.hasProperty(prop) || !got.getValue(prop).equals(want.getValue(prop)))) {
				return false;
			}
		}
		return true;
	}

	public static void place(LocalPlayer p, int slot, Solution s) {
		float yaw0 = p.getYRot();
		float pitch0 = p.getXRot();
		p.getInventory().setSelectedSlot(slot);
		sendRotation(p, s.yaw(), s.pitch());
		p.setYRot(s.yaw());
		p.setXRot(s.pitch());
		InteractionResult r = net.minecraft.client.Minecraft.getInstance().gameMode.useItemOn(p, InteractionHand.MAIN_HAND,
				s.hit());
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
