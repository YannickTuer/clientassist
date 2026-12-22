package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.ReachState;

/**
 * Insane reach. Extends the client's entity and block interaction ranges via the ReachMixin, so you can
 * hit, place and break from much farther than vanilla's 3.0 / 4.5 blocks. KillAura also honours a large
 * range on its own, but this module is what makes your own crosshair (manual hits and block reach) go
 * long. The server must accept the extra distance: vanilla lets some slack through, Paper/Spigot and
 * anti-cheats may cap or flag it.
 */
public final class Reach extends Feature {
	private final NumSetting range = add(new NumSetting("Range", 6.0, 3.0, 100.0, 0.5));
	private final BoolSetting entities = add(new BoolSetting("Entities", true));
	private final BoolSetting blocks = add(new BoolSetting("Blocks", true));

	public Reach() {
		super("Reach", "Hit, place and break from much farther away.", Category.COMBAT);
		persist = true;
	}

	@Override
	public void onEnable() {
		apply();
	}

	@Override
	public void onDisable() {
		ReachState.entityRange = -1;
		ReachState.blockRange = -1;
	}

	@Override
	public void onTick() {
		apply();
	}

	private void apply() {
		double r = range.get();
		ReachState.entityRange = entities.get() ? r : -1;
		ReachState.blockRange = blocks.get() ? r : -1;
	}

	@Override
	public String info() {
		return String.valueOf(range.get());
	}
}
