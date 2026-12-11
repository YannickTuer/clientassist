package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Compat;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Removes the delay between broken blocks and makes the one you are hitting break faster.
 *
 * An earlier version wrote the private "destroyProgress" field directly. Minecraft's own tick loop also
 * calls continueDestroyBlock() on the same block in the same tick (that is how normal mining advances at
 * all), so our write and the game's own update raced over the same float: the crack overlay would jump
 * forward and back within a frame, which looked like the block "glitching". The fix is to never write
 * that field ourselves; only call the real continueDestroyBlock() method extra times per tick (reading
 * the progress field afterwards, never writing it, just to know when to stop).
 */
public final class FastBreak extends Feature {
	private static final Compat.FieldRef DELAY = new Compat.FieldRef(MultiPlayerGameMode.class, "destroyDelay");
	private static final Compat.FieldRef PROGRESS = new Compat.FieldRef(MultiPlayerGameMode.class, "destroyProgress");
	private static final int MAX_EXTRA_CALLS = 48;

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
		if (mc.gameMode == null) {
			return;
		}
		DELAY.setInt(mc.gameMode, 0);
		if (!mc.options.keyAttack.isDown() || !(mc.hitResult instanceof BlockHitResult hit)
				|| hit.getType() != HitResult.Type.BLOCK) {
			return;
		}
		int extra = instant.get() ? MAX_EXTRA_CALLS : Math.max(0, boost.getInt() - 1);
		for (int i = 0; i < extra; i++) {
			mc.gameMode.continueDestroyBlock(hit.getBlockPos(), hit.getDirection());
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
