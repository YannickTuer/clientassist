package dev.vxnqr.assist;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dev.vxnqr.assist.core.Config;
import dev.vxnqr.assist.core.Feature;
import dev.vxnqr.assist.core.FeatureManager;
import dev.vxnqr.assist.util.Render;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class AssistClient implements ClientModInitializer {
	public static final String MOD_ID = "clientassist";
	public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		FeatureManager.init();
		Config.load();
		ClientTickEvents.END_CLIENT_TICK.register(FeatureManager::tick);
		HudElementRegistry.attachElementAfter(VanillaHudElements.MISC_OVERLAYS,
				Identifier.fromNamespaceAndPath(MOD_ID, "overlay"), AssistClient::extractHud);
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());
		LOG.info("ClientAssist loaded with {} features", FeatureManager.ALL.size());
	}

	private static void extractHud(GuiGraphicsExtractor g, DeltaTracker dt) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.options.hideGui) {
			return;
		}
		float pt = dt.getGameTimeDeltaPartialTick(false);
		Render.begin(mc, g, pt);
		for (Feature f : FeatureManager.ALL) {
			if (!f.isEnabled()) {
				continue;
			}
			try {
				f.onHud(g, pt);
			} catch (Throwable t) {
				LOG.error("Feature {} crashed in onHud, disabling it", f.name, t);
				f.setEnabled(false);
			}
		}
	}
}
