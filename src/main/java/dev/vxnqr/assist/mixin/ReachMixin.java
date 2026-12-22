package dev.vxnqr.assist.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import dev.vxnqr.assist.util.ReachState;
import net.minecraft.world.entity.player.Player;

/**
 * Extends the interaction ranges Minecraft uses to raycast what you are looking at. Player computes
 * entityInteractionRange (attack/interact) and blockInteractionRange (break/place) from the game mode;
 * overriding their return value makes the client pick targets from much farther away. The server still
 * applies its own reach check, so this only fully takes effect on a server that allows it.
 */
@Mixin(Player.class)
public abstract class ReachMixin {
	@Inject(method = "entityInteractionRange", at = @At("RETURN"), cancellable = true)
	private void assist$extendEntityReach(CallbackInfoReturnable<Double> cir) {
		double r = ReachState.entityRange;
		if (r > 0) {
			cir.setReturnValue(r);
		}
	}

	@Inject(method = "blockInteractionRange", at = @At("RETURN"), cancellable = true)
	private void assist$extendBlockReach(CallbackInfoReturnable<Double> cir) {
		double r = ReachState.blockRange;
		if (r > 0) {
			cir.setReturnValue(r);
		}
	}
}
