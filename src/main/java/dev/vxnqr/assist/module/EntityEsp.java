package dev.vxnqr.assist.module;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import dev.vxnqr.assist.util.Gfx;
import dev.vxnqr.assist.util.Render;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** 2D boxes with name, health and distance for players and mobs, drawn through walls. */
public final class EntityEsp extends Feature {
	private final BoolSetting players = add(new BoolSetting("Players", true));
	private final BoolSetting mobs = add(new BoolSetting("Mobs", false));
	private final NumSetting range = add(new NumSetting("Range", 64, 16, 128, 4));

	public EntityEsp() {
		super("EntityESP", "Boxes and name tags for players and mobs.", Category.RENDER);
		persist = true;
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, float pt) {
		int count = 0;
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e == mc.player || !(e instanceof LivingEntity le) || !le.isAlive() || count >= 128) {
				continue;
			}
			boolean isPlayer = e instanceof Player;
			if (isPlayer ? !players.get() : !mobs.get()) {
				continue;
			}
			float dist = e.distanceTo(mc.player);
			if (dist > range.get()) {
				continue;
			}
			AABB box = e.getBoundingBox().move(e.getPosition(pt).subtract(e.position()));
			double[] r = Render.boxRect(box);
			if (r == null) {
				continue;
			}
			count++;
			int color = isPlayer ? 0xFFFF5555 : 0xFFFFAA00;
			Gfx.rectOutline(g, (int) r[0], (int) r[1], (int) r[2], (int) r[3], color);
			String label = e.getName().getString() + " " + Math.round(le.getHealth()) + "hp " + Math.round(dist) + "m";
			g.text(mc.font, label, (int) r[0], (int) r[1] - 10, 0xFFFFFFFF);
		}
	}
}
