package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Compat;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;

/**
 * Removes the delay between broken blocks and optionally speeds up the client-side break progress.
 * A vanilla server recomputes progress itself (it accepts the break once roughly 70% of the real
 * time has elapsed), so "Boost" only helps up to that point unless your server is relaxed about it.
 */
public final class FastBreak extends Feature {
	private static final Compat.FieldRef DELAY = new Compat.FieldRef(MultiPlayerGameMode.class, "destroyDelay");
	private static final Compat.FieldRef PROGRESS = new Compat.FieldRef(MultiPlayerGameMode.class, "destroyProgress");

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
		if (!mc.options.keyAttack.isDown()) {
			return;
		}
		float p = PROGRESS.getFloat(mc.gameMode);
		if (p > 0f && p < 1f) {
			PROGRESS.setFloat(mc.gameMode, instant.get() ? 1f : Math.min(1f, p * boost.getFloat()));
		}
	}

	@Override
	public String info() {
		return instant.get() ? "instant" : "x" + boost.get();
	}
}
