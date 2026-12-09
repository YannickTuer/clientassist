package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Client-side night vision effect. Removing it also removes a real night vision effect if you had one. */
public final class Fullbright extends Feature {
	public Fullbright() {
		super("Fullbright", "Permanent night vision on the client.", Category.RENDER);
		persist = true;
	}

	@Override
	public void onTick() {
		MobEffectInstance cur = mc.player.getEffect(MobEffects.NIGHT_VISION);
		if (cur == null || cur.getDuration() < 400) {
			mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1000, 0, false, false, false));
		}
	}

	@Override
	public void onDisable() {
		if (mc.player != null) {
			mc.player.removeEffect(MobEffects.NIGHT_VISION);
		}
	}
}
