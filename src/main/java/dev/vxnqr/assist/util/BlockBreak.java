package dev.vxnqr.assist.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;

/**
 * Shared block-breaking sequence for the modules that break blocks without the player holding the
 * attack button (AutoFarm, AutoMiner, Nuker). Minecraft's MultiPlayerGameMode only advances a break it
 * already started, so the first call must be startDestroyBlock and only then continueDestroyBlock in a
 * loop - calling continueDestroyBlock alone, as an earlier version did, silently does nothing.
 */
public final class BlockBreak {
	private BlockBreak() {
	}

	/** Starts and advances a break until the block is gone or {@code maxCalls} runs out; swings the arm. */
	public static void breakBlock(ClientLevel level, LocalPlayer p, BlockPos pos, Direction face, int maxCalls) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gameMode == null || level.getBlockState(pos).isAir()) {
			return;
		}
		mc.gameMode.startDestroyBlock(pos, face);
		for (int i = 0; i < maxCalls && !level.getBlockState(pos).isAir(); i++) {
			mc.gameMode.continueDestroyBlock(pos, face);
		}
		p.swing(InteractionHand.MAIN_HAND);
	}

	/** The face of {@code pos} the player is looking at, used as the break direction. */
	public static Direction faceToward(LocalPlayer p, BlockPos pos) {
		double dx = pos.getX() + 0.5 - p.getX();
		double dy = pos.getY() + 0.5 - p.getEyeY();
		double dz = pos.getZ() + 0.5 - p.getZ();
		return Direction.getApproximateNearest(-dx, -dy, -dz);
	}
}
