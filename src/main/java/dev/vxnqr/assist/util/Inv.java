package dev.vxnqr.assist.util;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class Inv {
	private Inv() {
	}

	/** Hotbar slot (0-8) holding the item, or -1. */
	public static int findHotbar(Inventory inv, Item item) {
		for (int i = 0; i < 9; i++) {
			ItemStack s = inv.getItem(i);
			if (!s.isEmpty() && s.is(item)) {
				return i;
			}
		}
		return -1;
	}

	/** Hotbar slot with the highest destroy speed for the state; keeps the current slot on ties. */
	public static int bestToolSlot(Inventory inv, BlockState state) {
		int cur = inv.getSelectedSlot();
		int best = cur;
		float bestSpeed = inv.getItem(cur).getDestroySpeed(state);
		for (int i = 0; i < 9; i++) {
			float sp = inv.getItem(i).getDestroySpeed(state);
			if (sp > bestSpeed + 0.01f) {
				bestSpeed = sp;
				best = i;
			}
		}
		return best;
	}
}
