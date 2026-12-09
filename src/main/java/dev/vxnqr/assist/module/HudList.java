package dev.vxnqr.assist.module;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import dev.vxnqr.assist.core.Category;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.FeatureManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Watermark and list of enabled modules. */
public final class HudList extends Feature {
	public HudList() {
		super("HUD", "Watermark and enabled-module list.", Category.RENDER);
		persist = true;
		setEnabled(true);
	}

	@Override
	public void onHud(GuiGraphicsExtractor g, float pt) {
		g.text(mc.font, "ClientAssist", 3, 3, 0xFF8A5CFF);
		List<String> lines = new ArrayList<>();
		for (Feature f : FeatureManager.ALL) {
			if (f.isEnabled() && f != this) {
				String info = f.info();
				lines.add(info == null ? f.name : f.name + " " + info);
			}
		}
		lines.sort(Comparator.comparingInt((String s) -> mc.font.width(s)).reversed());
		int y = 3;
		int w = g.guiWidth();
		for (String s : lines) {
			int x = w - mc.font.width(s) - 4;
			g.fill(x - 3, y - 1, w, y + 10, 0x90000000);
			g.fill(w - 2, y - 1, w, y + 10, 0xFF8A5CFF);
			g.text(mc.font, s, x, y, 0xFFFFFFFF);
			y += 11;
		}
	}
}
