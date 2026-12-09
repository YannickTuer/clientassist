package dev.vxnqr.assist.core;

import java.util.ArrayList;
import java.util.List;

import dev.vxnqr.assist.AssistClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** One toggleable module. Lifecycle hooks run on the client thread. */
public abstract class Feature {
	protected static final Minecraft mc = Minecraft.getInstance();

	public final String name;
	public final String description;
	public final Category category;
	public int key = -1;
	public final List<Setting<?>> settings = new ArrayList<>();
	/** Whether the enabled state is saved and restored on the next launch. */
	public boolean persist = false;
	/** Whether the module is switched off when the player leaves the world. */
	public boolean stopOnWorldLeave = false;
	private boolean enabled;

	protected Feature(String name, String description, Category category) {
		this.name = name;
		this.description = description;
		this.category = category;
	}

	protected <S extends Setting<?>> S add(S s) {
		settings.add(s);
		return s;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void toggle() {
		setEnabled(!enabled);
	}

	public void setEnabled(boolean v) {
		if (v == enabled) {
			return;
		}
		enabled = v;
		try {
			if (v) {
				onEnable();
			} else {
				onDisable();
			}
		} catch (Throwable t) {
			AssistClient.LOG.error("Feature {} failed in {}", name, v ? "onEnable" : "onDisable", t);
			enabled = false;
		}
	}

	public void onEnable() {
	}

	public void onDisable() {
	}

	public void onTick() {
	}

	public void onHud(GuiGraphicsExtractor g, float partialTick) {
	}

	/** Short status text shown next to the name in the module list, or null. */
	public String info() {
		return null;
	}
}
