package dev.vxnqr.assist.util;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/** Resolves user-typed block names ("diamond_ore, ancient_debris") to block sets. Substring match on the registry path. */
public final class BlockQuery {
	private static final Map<String, Set<Block>> CACHE = new HashMap<>();

	private BlockQuery() {
	}

	public static Set<Block> resolve(String csv) {
		String key = csv == null ? "" : csv.toLowerCase(Locale.ROOT).trim();
		Set<Block> cached = CACHE.get(key);
		if (cached != null) {
			return cached;
		}
		Set<Block> out = new HashSet<>();
		for (String raw : key.split(",")) {
			String token = raw.trim();
			if (token.startsWith("minecraft:")) {
				token = token.substring("minecraft:".length());
			}
			if (token.isEmpty()) {
				continue;
			}
			for (Block b : BuiltInRegistries.BLOCK) {
				String path = BuiltInRegistries.BLOCK.getKey(b).getPath();
				if (path.contains(token) && !path.equals("air") && !path.endsWith("_air")) {
					out.add(b);
				}
			}
		}
		if (CACHE.size() > 64) {
			CACHE.clear();
		}
		CACHE.put(key, out);
		return out;
	}

	public static String name(Block b) {
		return BuiltInRegistries.BLOCK.getKey(b).getPath();
	}
}
