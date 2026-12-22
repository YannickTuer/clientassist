package dev.vxnqr.assist.module;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import dev.vxnqr.assist.core.BoolSetting;
import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.NumSetting;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Automatically attacks the closest valid entity within range, aiming at it first. Respects the 1.9
 * attack cooldown so it never swings into the cooldown. "Criticals" spoofs a jump packet right before
 * the hit so the server registers a critical, matching how ghost clients do it without a real jump.
 */
public final class KillAura extends Feature {
	private final NumSetting range = add(new NumSetting("Range", 6.0, 1.0, 50.0, 0.5));
	private final BoolSetting players = add(new BoolSetting("Players", true));
	private final BoolSetting monsters = add(new BoolSetting("Monsters", true));
	private final BoolSetting animals = add(new BoolSetting("Animals", false));
	private final BoolSetting rotate = add(new BoolSetting("Rotate", true));
	private final BoolSetting criticals = add(new BoolSetting("Criticals", false));
	private final BoolSetting swing = add(new BoolSetting("Swing", true));
	private final BoolSetting throughWalls = add(new BoolSetting("ThroughWalls", true));

	public KillAura() {
		super("KillAura", "Attacks the closest entity in range, aiming at it.", Category.COMBAT);
		stopOnWorldLeave = true;
	}

	@Override
	public void onTick() {
		if (mc.player == null || mc.level == null || mc.gameMode == null || mc.screen != null) {
			return;
		}
		if (mc.player.getAttackStrengthScale(0f) < 0.9f) {
			return;
		}
		LivingEntity target = pickTarget();
		if (target == null) {
			return;
		}
		if (rotate.get()) {
			aimAt(mc.player.getEyePosition(), target.getEyePosition());
		}
		if (criticals.get() && mc.player.onGround() && !mc.player.isInWater() && !mc.player.isInLava()) {
			mc.player.connection.send(new ServerboundMovePlayerPacket.Pos(mc.player.getX(),
					mc.player.getY() + 0.0625, mc.player.getZ(), false, mc.player.horizontalCollision));
			mc.player.connection.send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
		}
		mc.gameMode.attack(mc.player, target);
		if (swing.get()) {
			mc.player.swing(InteractionHand.MAIN_HAND);
		}
	}

	private LivingEntity pickTarget() {
		List<LivingEntity> candidates = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof LivingEntity le) || e == mc.player || !le.isAlive()) {
				continue;
			}
			if (e instanceof Player ? !players.get()
					: e instanceof Monster ? !monsters.get() : e instanceof Animal ? !animals.get() : true) {
				continue;
			}
			if (!throughWalls.get() && !mc.player.hasLineOfSight(le)) {
				continue;
			}
			if (e.distanceTo(mc.player) <= range.get() + 1.0) {
				candidates.add(le);
			}
		}
		candidates.sort(Comparator.comparingDouble(a -> a.distanceToSqr(mc.player)));
		return candidates.isEmpty() ? null : candidates.get(0);
	}

	private void aimAt(Vec3 eye, Vec3 target) {
		double dx = target.x - eye.x, dy = target.y - eye.y, dz = target.z - eye.z;
		mc.player.setYRot((float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
		mc.player.setXRot((float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
	}
}
