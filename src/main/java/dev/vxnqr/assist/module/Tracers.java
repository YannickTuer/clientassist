package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Draws a line from the screen centre to every player/mob within range. Shares the projection built by
 * {@link Render} each HUD frame, the same one EntityESP and Xray use.
 */
public final class Tracers extends Feature {
	private final BoolSetting players = add(new BoolSetting("Players", true));
	private final BoolSetting mobs = add(new BoolSetting("Mobs", false));
	private final NumSetting range = add(new NumSetting("Range", 64, 16, 256, 8));

	public Tracers() {
		super("Tracers", "Lines from the crosshair to players and mobs.", Category.RENDER);
		persist = true;
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, float pt) {
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || !(e instanceof LivingEntity le) || !le.isAlive()) {
				continue;
			}
			if (e instanceof Player ? !players.get() : !mobs.get()) {
				continue;
			}
			if (e.distanceTo(mc.player) > range.get()) {
				continue;
			}
			Render.tracer(g, e.getPosition(pt).add(0, e.getBbHeight() / 2.0, 0),
					e instanceof Player ? 0xFFFF5555 : 0xFFFFAA00);
		}
	}
}
