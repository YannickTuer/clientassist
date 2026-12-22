package dev.vxnqr.assist.util;

/**
 * Shared reach-override state: written by the Reach module, read by the Reach mixin. Deliberately free
 * of any Minecraft reference so the mixin can read it before the client is fully initialised. A value
 * of -1 means "leave vanilla alone".
 */
public final class ReachState {
	public static volatile double entityRange = -1;
	public static volatile double blockRange = -1;

	private ReachState() {
	}
}
