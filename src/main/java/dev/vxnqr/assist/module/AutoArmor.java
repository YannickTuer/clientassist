package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;

/**
 * Equips the best armor found in the inventory into each armor slot. Armor is detected by its EQUIPPABLE
 * data component (there is no ArmorItem subclass in this version) and ranked by material tier read from
 * the equipment asset id, so diamond/netherite win over iron/leather. It only swaps when the candidate is
 * strictly better than what is already worn, and only touches the 36 main inventory slots.
 */
public final class AutoArmor extends Feature {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST,
			EquipmentSlot.HEAD};

	private final NumSetting delay = add(new NumSetting("Delay", 4, 0, 20, 1));
	private int cooldown;

	public AutoArmor() {
		super("AutoArmor", "Equips the best armor from your inventory.", Category.COMBAT);
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || mc.screen != null || cooldown-- > 0) {
			return;
		}
		cooldown = delay.getInt();
		Inventory inv = p.getInventory();
		for (EquipmentSlot slot : SLOTS) {
			ItemStack worn = inv.getItem(36 + slot.getIndex());
			int best = bestArmor(inv, slot, worn);
			if (best >= 0) {
				inv.setItem(36 + slot.getIndex(), inv.getItem(best));
				inv.setItem(best, worn);
			}
		}
	}

	private static int bestArmor(Inventory inv, EquipmentSlot slot, ItemStack worn) {
		int best = -1;
		int bestScore = tier(worn, slot);
		for (int i = 0; i < 36; i++) {
			ItemStack s = inv.getItem(i);
			int sc = tier(s, slot);
			if (sc > bestScore) {
				bestScore = sc;
				best = i;
			}
		}
		return best;
	}

	/** -1 when the stack is not armor for this slot, otherwise a material tier (higher = better). */
	private static int tier(ItemStack stack, EquipmentSlot slot) {
		if (!stack.getComponents().has(DataComponents.EQUIPPABLE)) {
			return -1;
		}
		Equippable eq = stack.getComponents().get(DataComponents.EQUIPPABLE);
		if (eq.slot() != slot) {
			return -1;
		}
		String material = eq.assetId().map(k -> k.identifier().getPath()).orElse("");
		return switch (material) {
			case "netherite" -> 6;
			case "diamond" -> 5;
			case "iron" -> 4;
			case "gold" -> 3;
			case "chainmail" -> 2;
			case "leather", "turtle_scute", "armadillo_scute", "copper" -> 1;
			default -> 0;
		};
	}
}
