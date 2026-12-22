package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Compat;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Removes the delay between broken blocks and makes the one you are hitting break faster, without the
 * block "glitching back".
 *
 * The glitch has two causes. First: writing MultiPlayerGameMode.destroyProgress directly raced with the
 * game's own per-tick continueDestroyBlock, so the crack overlay jumped and the server could resend the
 * block. The fix is to never write that field, only call the real continueDestroyBlock method. Second:
 * "Instant" used to call continueDestroyBlock a fixed 48 times, which is not enough to finish a hard
 * block in one tick, so it broke over 2-3 ticks while the overlay flickered. Now Instant drives the
 * break to completion in a single tick (bounded, reading whether the block is actually gone), so it
 * snaps clean and the server only ever sees one start/stop pair.
 *
 * Vanilla already starts the break on the same tick the attack key is held (its own continueDestroyBlock
 * calls startDestroyBlock when nothing is being broken), so this module only adds extra continues.
 */
public final class FastBreak extends Feature {
	private static final Compat.FieldRef DELAY = new Compat.FieldRef(MultiPlayerGameMode.class, "destroyDelay");
	private static final Compat.FieldRef PROGRESS = new Compat.FieldRef(MultiPlayerGameMode.class, "destroyProgress");
	private static final int MAX_INSTANT_CALLS = 128;

	private final BoolSetting instant = add(new BoolSetting("Instant", false));
	private final NumSetting boost = add(new NumSetting("Boost", 1.5, 1.0, 5.0, 0.25));

	public FastBreak() {
		super("FastBreak", "No break delay, optional faster progress (Boost) or instant breaking.", Category.MINING);
		persist = true;
	}

	@Override
	public void onEnable() {
		if (!DELAY.ok() || !PROGRESS.ok()) {
			Chat.send("FastBreak: fields destroyDelay/destroyProgress not found in this version, module disabled.");
			setEnabled(false);
		}
	}

	@Override
	public void onTick() {
		if (mc.gameMode == null || !mc.options.keyAttack.isDown() || !(mc.hitResult instanceof BlockHitResult hit)
				|| hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		BlockPos pos = hit.getBlockPos();
		if (mc.level.getBlockState(pos).isAir()) {
			return;
		}
		DELAY.setInt(mc.gameMode, 0);
		if (instant.get()) {
			mc.gameMode.continueDestroyBlock(pos, hit.getDirection());
			for (int i = 0; i < MAX_INSTANT_CALLS && !mc.level.getBlockState(pos).isAir(); i++) {
				mc.gameMode.continueDestroyBlock(pos, hit.getDirection());
			}
			return;
		}
		int extra = boost.getInt() - 1;
		for (int i = 0; i < extra; i++) {
			mc.gameMode.continueDestroyBlock(pos, hit.getDirection());
			if (PROGRESS.getFloat(mc.gameMode) >= 1f) {
				break;
			}
		}
	}

	@Override
	public String info() {
		return instant.get() ? "instant" : "x" + boost.get();
	}
}
