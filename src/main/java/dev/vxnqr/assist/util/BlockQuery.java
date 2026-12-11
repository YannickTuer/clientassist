package dev.vxnqr.assist.util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Resolves block names to block sets, and lists all blocks for the picker UI. */
public final class BlockQuery {
	private static final Map<String, Set<Block>> CACHE = new HashMap<>();
	private static List<Block> allSorted;
	private static Map<String, Block> byIdCache;

	private BlockQuery() {
	}

	/** Every placeable, non-air block, sorted by registry path. Cached after the first call. */
	public static List<Block> all() {
		if (allSorted == null) {
			List<Block> out = new ArrayList<>();
			for (Block b : BuiltInRegistries.BLOCK) {
				if (b != Blocks.AIR && b != Blocks.CAVE_AIR && b != Blocks.VOID_AIR) {
					out.add(b);
				}
			}
			out.sort(Comparator.comparing(BlockQuery::name));
			allSorted = out;
		}
		return allSorted;
	}

	/** Exact-id lookup ("diamond_ore" or "minecraft:diamond_ore"), or null if unknown. */
	public static Block byId(String id) {
		if (byIdCache == null) {
			Map<String, Block> m = new HashMap<>();
			for (Block b : BuiltInRegistries.BLOCK) {
				m.put(name(b), b);
			}
			byIdCache = m;
		}
		String p = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
		return byIdCache.get(p);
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
