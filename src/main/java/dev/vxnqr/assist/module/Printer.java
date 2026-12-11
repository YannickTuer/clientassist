package dev.vxnqr.assist.module;

import java.util.HashMap;
import java.util.Map;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Inv;
import dev.vxnqr.assist.util.SchematicPlace;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Places the blocks of the loaded Litematica schematic that are within reach, with the right orientation.
 * The orientation solving and the actual click live in {@link SchematicPlace}, shared with AutoBuild.
 */
public final class Printer extends Feature {
	private final NumSetting range = add(new NumSetting("Range", 4.0, 1.0, 4.5, 0.5));
	private final NumSetting delay = add(new NumSetting("Delay", 2, 0, 20, 1));
	private final NumSetting burst = add(new NumSetting("PerBurst", 1, 1, 4, 1));

	private final Map<Long, Integer> failedUntil = new HashMap<>();
	private int cooldown;
	private int tickCounter;
	private boolean warned;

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
		for (BlockPos pos : SchematicPlace.candidates(schematic, level, p.getEyePosition(), range.get())) {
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
	}

	@Override
	public String info() {
		Level s = Litematica.world();
		return s == null ? "no schematic" : null;
	}
}
