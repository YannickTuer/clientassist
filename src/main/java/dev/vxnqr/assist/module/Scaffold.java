package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Places the block you are holding underneath you as you walk off an edge, letting you bridge without
 * aiming. It only acts while moving forward and when the cell below your feet is empty, and it clicks
 * against the nearest solid neighbour, so you can hold forward and it lays a path for you.
 */
public final class Scaffold extends Feature {
	private final NumSetting reach = add(new NumSetting("Reach", 4.0, 2.0, 4.5, 0.5));
	private final BoolSetting onlyForward = add(new BoolSetting("OnlyForward", true));

	public Scaffold() {
		super("Scaffold", "Places blocks under your feet while you walk.", Category.BUILDING);
		stopOnWorldLeave = true;
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.screen != null || mc.level == null) {
			return;
		}
		if (!mc.options.keyUp.isDown()) {
			return;
		}
		if (onlyForward.get() && (mc.options.keyLeft.isDown() || mc.options.keyRight.isDown()
				|| mc.options.keyDown.isDown())) {
			return;
		}
		BlockPos below = p.blockPosition().below();
		if (p.onGround() || !mc.level.getBlockState(below).isAir()) {
			return;
		}
		int slot = p.getInventory().getSelectedSlot();
		ItemStack stack = p.getInventory().getItem(slot);
		if (!(stack.getItem() instanceof BlockItem)) {
			return;
		}
		Vec3 eye = p.getEyePosition();
		for (Direction d : Direction.values()) {
			BlockPos support = below.relative(d);
			if (mc.level.getBlockState(support).getCollisionShape(mc.level, support).isEmpty()) {
				continue;
			}
			Direction face = d.getOpposite();
			Vec3 hit = Vec3.atCenterOf(support)
					.add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
			if (eye.distanceTo(hit) > reach.get()) {
				continue;
			}
			mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, new BlockHitResult(hit, face, support, false));
			p.swing(InteractionHand.MAIN_HAND);
			return;
		}
	}
}
