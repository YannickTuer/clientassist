package dev.vxnqr.assist.module;

import java.lang.reflect.Method;

import net.minecraft.world.level.Level;

/**
 * Optional bridge to Litematica, resolved by reflection so this mod builds and loads without it.
 * Assumes fi.dy.masa.litematica.world.SchematicWorldHandler#getSchematicWorld() is a static method
 * returning the schematic world (a Level subclass). That is how Litematica has exposed it in earlier
 * versions; it is NOT verified against the Litematica build for 26.1.2.
 */
final class Litematica {
	private static Method getWorld;
	private static boolean resolved;

	private Litematica() {
	}

	/** The loaded schematic as a Level, or null if Litematica is absent or nothing is loaded. */
	static Level world() {
		try {
			if (!resolved) {
				resolved = true;
				getWorld = Class.forName("fi.dy.masa.litematica.world.SchematicWorldHandler")
						.getMethod("getSchematicWorld");
			}
			return getWorld == null ? null : (Level) getWorld.invoke(null);
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			return null;
		}
	}
}
