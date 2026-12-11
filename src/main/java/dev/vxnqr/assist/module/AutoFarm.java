package dev.vxnqr.assist.module;

import java.util.List;
import java.util.Map;

import dev.vxnqr.assist.core.BlockListSetting;
import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.BlockScan;
import dev.vxnqr.assist.util.Inv;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Nuker-style crop farm: every fully grown block in the "Crops" pick-list within range is broken, no
 * aiming needed, and (for the four tilled-soil crops below) a matching seed from the hotbar is replanted
 * on the spot. "Fully grown" is read generically from the block's own "age" property (current value at
 * its maximum); a crop with no age property is treated as always ready.
 *
 * Replanting is only wired up for wheat, carrots, potatoes, beetroots and nether wart - the one vanilla
 * seed-item-to-crop-block mapping that is fixed and certain. Sweet berry bush and cocoa can be picked for
 * harvesting but are not replanted (different placement rules: a bush needs grass-like soil, cocoa needs
 * a jungle log face), so pick those only if you do not need them replanted automatically.
 */
public final class AutoFarm extends Feature {
	private static final Map<Block, Item> SEED_FOR = Map.of(
			Blocks.WHEAT, Items.WHEAT_SEEDS,
			Blocks.CARROTS, Items.CARROT,
			Blocks.POTATOES, Items.POTATO,
			Blocks.BEETROOTS, Items.BEETROOT_SEEDS,
			Blocks.NETHER_WART, Items.NETHER_WART);
	private static final int MAX_BREAK_CALLS = 24;

	public final BlockListSetting crops = add(
			new BlockListSetting("Crops", "wheat", "carrots", "potatoes", "beetroots", "nether_wart"));
	private final NumSetting range = add(new NumSetting("Range", 4, 1, 8, 1));
	private final BoolSetting replant = add(new BoolSetting("Replant", true));

	private int harvested;

	public AutoFarm() {
		super("AutoFarm", "Breaks grown crops in range and replants seeds (nuker-style, no aiming).", Category.MINING);
		persist = true;
	}

	@Override
	public void onEnable() {
		harvested = 0;
	}

	@Override
	public void onTick() {
		if (mc.screen != null) {
			return;
		}
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		List<BlockPos> found = BlockScan.scan(level, p.blockPosition(), range.getInt(), crops.resolve(), 32);
		Vec3 eye = p.getEyePosition();
		for (BlockPos pos : found) {
			if (eye.distanceTo(Vec3.atCenterOf(pos)) > range.get() + 1.0) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			if (!isMature(state)) {
				continue;
			}
			Block block = state.getBlock();
			Item seed = SEED_FOR.get(block);
			BlockPos support = pos.below();
			int seedSlot = replant.get() && seed != null ? Inv.findHotbar(p.getInventory(), seed) : -1;
			breakBlock(pos, level, p);
			if (seedSlot >= 0 && level.getBlockState(pos).isAir()) {
				replant(pos, support, seedSlot, p);
			}
			harvested++;
		}
	}

	private static boolean isMature(BlockState state) {
		for (Property<?> prop : state.getProperties()) {
			if (prop instanceof IntegerProperty ip && prop.getName().equals("age")) {
				int max = ip.getPossibleValues().stream().max(Integer::compareTo).orElse(0);
				return state.getValue(ip) >= max;
			}
		}
		return true;
	}

	private void breakBlock(BlockPos pos, ClientLevel level, LocalPlayer p) {
		// crops have 0 hardness, so one real call almost always breaks them already; the loop is just a
		// safety margin, and like FastBreak this only ever calls the real method, never writes its fields.
		for (int i = 0; i < MAX_BREAK_CALLS && !level.getBlockState(pos).isAir(); i++) {
			mc.gameMode.continueDestroyBlock(pos, Direction.UP);
		}
		p.swing(InteractionHand.MAIN_HAND);
	}

	private void replant(BlockPos cropPos, BlockPos support, int seedSlot, LocalPlayer p) {
		int prevSlot = p.getInventory().getSelectedSlot();
		ItemStack stack = p.getInventory().getItem(seedSlot);
		Vec3 hitVec = Vec3.atCenterOf(support).add(0, 0.5, 0);
		BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, support, false);
		p.getInventory().setSelectedSlot(seedSlot);
		mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
		p.getInventory().setSelectedSlot(prevSlot);
	}

	@Override
	public String info() {
		return harvested == 0 ? null : String.valueOf(harvested);
	}
}
