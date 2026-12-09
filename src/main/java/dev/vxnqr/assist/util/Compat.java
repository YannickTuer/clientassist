package dev.vxnqr.assist.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.lwjgl.glfw.GLFW;

import dev.vxnqr.assist.AssistClient;
import net.minecraft.client.Minecraft;

/**
 * Everything that touches private game fields or API names that changed between recent versions.
 * Minecraft 26.1 ships unobfuscated, so reflection uses the plain Mojang field names.
 */
public final class Compat {
	private static Method handleMethod;

	private Compat() {
	}

	/** GLFW window handle, or 0 when it cannot be resolved. */
	public static long windowHandle(Minecraft mc) {
		try {
			Object window = mc.getWindow();
			if (handleMethod == null) {
				for (String n : new String[] {"handle", "getWindow"}) {
					try {
						handleMethod = window.getClass().getMethod(n);
						break;
					} catch (NoSuchMethodException ignored) {
						// try the next name
					}
				}
			}
			return handleMethod == null ? 0L : ((Number) handleMethod.invoke(window)).longValue();
		} catch (ReflectiveOperationException | RuntimeException e) {
			return 0L;
		}
	}

	public static boolean keyDown(Minecraft mc, int key) {
		long h = windowHandle(mc);
		return h != 0L && key > 0 && GLFW.glfwGetKey(h, key) == GLFW.GLFW_PRESS;
	}

	/** Reflective access to one private primitive field. {@link #ok()} is false if it could not be resolved. */
	public static final class FieldRef {
		private final Field field;

		public FieldRef(Class<?> owner, String name) {
			Field f = null;
			try {
				f = owner.getDeclaredField(name);
				f.setAccessible(true);
			} catch (ReflectiveOperationException | RuntimeException e) {
				AssistClient.LOG.warn("Field {}.{} not found: {}", owner.getSimpleName(), name, e.toString());
				f = null;
			}
			this.field = f;
		}

		public boolean ok() {
			return field != null;
		}

		public int getInt(Object o) {
			try {
				return field.getInt(o);
			} catch (ReflectiveOperationException | RuntimeException e) {
				return 0;
			}
		}

		public void setInt(Object o, int v) {
			try {
				field.setInt(o, v);
			} catch (ReflectiveOperationException | RuntimeException ignored) {
				// type mismatch means the field changed; ok() already told the caller if it was missing
			}
		}

		public float getFloat(Object o) {
			try {
				return field.getFloat(o);
			} catch (ReflectiveOperationException | RuntimeException e) {
				return 0f;
			}
		}

		public void setFloat(Object o, float v) {
			try {
				field.setFloat(o, v);
			} catch (ReflectiveOperationException | RuntimeException ignored) {
				// see setInt
			}
		}
	}
}
