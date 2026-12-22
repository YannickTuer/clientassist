package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * Eats food automatically when hunger drops below the threshold. It selects a food item in the hotbar,
 * starts eating, holds the use key so the meal finishes, then puts the selected slot back. Golden apples
 * count as food (they restore hunger and saturation too).
 */
public final class AutoEat extends Feature {
	private final NumSetting hunger = add(new NumSetting("Hunger", 16, 1, 20, 1));

	private boolean eating;
	private int prevSlot = -1;

	public AutoEat() {
		super("AutoEat", "Eats food automatically when you get hungry.", Category.PLAYER);
	}

	@Override
	public void onTick() {
		LocalPlayer p = mc.player;
		if (p == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (eating) {
			if (p.isUsingItem() && p.getUseItem().getComponents().has(DataComponents.FOOD)) {
				return; // keep holding until the bite finishes
			}
			stopEating(p);
			return;
		}
		if (p.getFoodData().getFoodLevel() > hunger.getInt() || !p.canEat(false)) {
			return;
		}
		int slot = findFood(p);
		if (slot < 0) {
			return;
		}
		prevSlot = p.getInventory().getSelectedSlot();
		p.getInventory().setSelectedSlot(slot);
		mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
		mc.options.keyUse.setDown(true);
		eating = true;
	}

	private static int findFood(LocalPlayer p) {
		for (int i = 0; i < 9; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.isEmpty() && s.getComponents().has(DataComponents.FOOD)) {
				return i;
			}
		}
		return -1;
	}

	private void stopEating(LocalPlayer p) {
		mc.options.keyUse.setDown(false);
		if (prevSlot >= 0 && p.getInventory().getSelectedSlot() != prevSlot) {
			p.getInventory().setSelectedSlot(prevSlot);
		}
		prevSlot = -1;
		eating = false;
	}

	@Override
	public void onDisable() {
		eating = false;
		mc.options.keyUse.setDown(false);
		if (mc.player != null && prevSlot >= 0) {
			mc.player.getInventory().setSelectedSlot(prevSlot);
			prevSlot = -1;
		}
	}
}
