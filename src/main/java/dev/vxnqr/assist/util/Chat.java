package dev.vxnqr.assist.util;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class Chat {
	private Chat() {
	}

	public static void send(String msg) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal("[Assist] " + msg), false);
		}
	}
}
