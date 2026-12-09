package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Compat;
import net.minecraft.client.Minecraft;

/** Removes the 4-tick delay between block placements by capping Minecraft.rightClickDelay. */
public final class FastPlace extends Feature {
	private static final Compat.FieldRef DELAY = new Compat.FieldRef(Minecraft.class, "rightClickDelay");
	private final NumSetting delay = add(new NumSetting("Delay", 0, 0, 4, 1));

	public FastPlace() {
		super("FastPlace", "Place blocks without the right-click delay.", Category.BUILDING);
		persist = true;
	}

	@Override
	public void onEnable() {
		if (!DELAY.ok()) {
			Chat.send("FastPlace: field Minecraft.rightClickDelay not found in this version, module disabled.");
			setEnabled(false);
		}
	}

	@Override
	public void onTick() {
		if (DELAY.getInt(mc) > delay.getInt()) {
			DELAY.setInt(mc, delay.getInt());
		}
	}

	@Override
	public String info() {
		return delay.getInt() + "t";
	}
}
