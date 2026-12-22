package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.util.Inv;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Keeps a totem of undying in the offhand whenever one is in the hotbar. When it finds a totem it swaps
 * the current offhand item back into the hotbar slot the totem came from, so nothing is dropped.
 */
public final class AutoTotem extends Feature {
	public AutoTotem() {
		super("AutoTotem", "Keeps a totem of undying in your offhand.", Category.COMBAT);
		persist = true;
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null) {
			return;
		}
		if (!p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)) {
			int slot = Inv.findHotbar(p.getInventory(), Items.TOTEM_OF_UNDYING);
			if (slot >= 0) {
				ItemStack totem = p.getInventory().getItem(slot);
				p.getInventory().setItem(slot, p.getOffhandItem());
				p.getInventory().setItem(Inventory.SLOT_OFFHAND, totem);
			}
		}
	}
}
