package dev.vxnqr.assist.core;

import java.util.LinkedHashSet;
import java.util.Set;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import dev.vxnqr.assist.util.BlockQuery;
import net.minecraft.world.level.block.Block;

/** A set of block ids chosen from the full block list (picker UI), e.g. for Xray. */
public final class BlockListSetting extends Setting<Set<String>> implements SelectableList {
	public BlockListSetting(String name, String... defaultIds) {
		super(name, new LinkedHashSet<>(java.util.List.of(defaultIds)));
	}

	public boolean contains(String id) {
		return value.contains(id);
	}

	@Override
	public boolean isSelected(String id) {
		return value.contains(id);
	}

	@Override
	public void toggle(String id) {
		if (!value.remove(id)) {
			value.add(id);
		}
	}

	@Override
	public java.util.List<String> selectedOrder() {
		return new java.util.ArrayList<>(value);
	}

	public Set<Block> resolve() {
		Set<Block> out = new java.util.HashSet<>();
		for (String id : value) {
			Block b = BlockQuery.byId(id);
			if (b != null) {
				out.add(b);
			}
		}
		return out;
	}

	@Override
	public JsonElement save() {
		JsonArray a = new JsonArray();
		value.forEach(a::add);
		return a;
	}

	@Override
	public void load(JsonElement e) {
		Set<String> s = new LinkedHashSet<>();
		for (JsonElement el : e.getAsJsonArray()) {
			s.add(el.getAsString());
		}
		value = s;
	}
}
