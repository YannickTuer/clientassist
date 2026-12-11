package dev.vxnqr.assist.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import dev.vxnqr.assist.AssistClient;
import dev.vxnqr.assist.module.AutoBuild;
import dev.vxnqr.assist.module.AutoFarm;
import dev.vxnqr.assist.module.AutoMiner;
import dev.vxnqr.assist.module.AutoTool;
import dev.vxnqr.assist.module.ElytraBoost;
import dev.vxnqr.assist.module.EntityEsp;
import dev.vxnqr.assist.module.FastBreak;
import dev.vxnqr.assist.module.FastPlace;
import dev.vxnqr.assist.module.Flight;
import dev.vxnqr.assist.module.Fullbright;
import dev.vxnqr.assist.module.HudList;
import dev.vxnqr.assist.module.NoFallDamage;
import dev.vxnqr.assist.module.Printer;
import dev.vxnqr.assist.module.Speed;
import dev.vxnqr.assist.module.Sprint;
import dev.vxnqr.assist.module.Xray;
import dev.vxnqr.assist.ui.ClickGui;
import dev.vxnqr.assist.util.Chat;
import dev.vxnqr.assist.util.Compat;
import net.minecraft.client.Minecraft;

public final class FeatureManager {
	public static final List<Feature> ALL = new ArrayList<>();
	private static final Map<Integer, Boolean> KEY_DOWN = new HashMap<>();

	private FeatureManager() {
	}

	public static void init() {
		ALL.add(new FastPlace());
		ALL.add(new Printer());
		ALL.add(new AutoBuild());
		ALL.add(new FastBreak());
		ALL.add(new AutoTool());
		ALL.add(new AutoMiner());
		ALL.add(new AutoFarm());
		ALL.add(new Xray());
		ALL.add(new ElytraBoost());
		ALL.add(new NoFallDamage());
		ALL.add(new Flight());
		ALL.add(new Speed());
		ALL.add(new Sprint());
		ALL.add(new Fullbright());
		ALL.add(new EntityEsp());
		ALL.add(new HudList());
	}

	public static List<Feature> in(Category c) {
		List<Feature> out = new ArrayList<>();
		for (Feature f : ALL) {
			if (f.category == c) {
				out.add(f);
			}
		}
		return out;
	}

	public static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			for (Feature f : ALL) {
				if (f.isEnabled() && f.stopOnWorldLeave) {
					f.setEnabled(false);
				}
			}
			return;
		}
		pollKeys(mc);
		for (Feature f : ALL) {
			if (!f.isEnabled()) {
				continue;
			}
			try {
				f.onTick();
			} catch (Throwable t) {
				AssistClient.LOG.error("Feature {} crashed in onTick, disabling it", f.name, t);
				f.setEnabled(false);
				Chat.send(f.name + " crashed and was disabled: " + t);
			}
		}
	}

	private static void pollKeys(Minecraft mc) {
		if (mc.screen != null) {
			// keep tracking so a key still held when a screen closes does not count as a new press
			KEY_DOWN.put(ClickGui.OPEN_KEY, Compat.keyDown(mc, ClickGui.OPEN_KEY));
			for (Feature f : ALL) {
				if (f.key > 0) {
					KEY_DOWN.put(f.key, Compat.keyDown(mc, f.key));
				}
			}
			return;
		}
		if (edge(mc, ClickGui.OPEN_KEY)) {
			mc.setScreen(new ClickGui());
			return;
		}
		for (Feature f : ALL) {
			if (f.key > 0 && edge(mc, f.key)) {
				f.toggle();
			}
		}
	}

	/** True once per key press. */
	private static boolean edge(Minecraft mc, int key) {
		boolean down = Compat.keyDown(mc, key);
		boolean was = KEY_DOWN.getOrDefault(key, false);
		KEY_DOWN.put(key, down);
		return down && !was;
	}
}
