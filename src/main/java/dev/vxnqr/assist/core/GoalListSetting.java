package dev.vxnqr.assist.core;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** An ordered list of (block id, count) goals chosen from the full block list, e.g. for AutoMiner. */
public final class GoalListSetting extends Setting<List<GoalListSetting.Entry>> implements SelectableList {
	private static final int DEFAULT_COUNT = 64;

	public static final class Entry {
		public final String id;
		public int count;

		public Entry(String id, int count) {
			this.id = id;
			this.count = count;
		}
	}

	public GoalListSetting(String name) {
		super(name, new ArrayList<>());
	}

	public Entry find(String id) {
		for (Entry e : value) {
			if (e.id.equals(id)) {
				return e;
			}
		}
		return null;
	}

	@Override
	public boolean isSelected(String id) {
		return find(id) != null;
	}

	@Override
	public void toggle(String id) {
		Entry e = find(id);
		if (e != null) {
			value.remove(e);
		} else {
			value.add(new Entry(id, DEFAULT_COUNT));
		}
	}

	@Override
	public List<String> selectedOrder() {
		List<String> out = new ArrayList<>();
		for (Entry e : value) {
			out.add(e.id);
		}
		return out;
	}

	@Override
	public boolean withCounts() {
		return true;
	}

	@Override
	public int countOf(String id) {
		Entry e = find(id);
		return e == null ? 0 : e.count;
	}

	@Override
	public void setCount(String id, int count) {
		Entry e = find(id);
		if (e != null) {
			e.count = Math.max(1, count);
		}
	}

	@Override
	public JsonElement save() {
		JsonArray a = new JsonArray();
		for (Entry e : value) {
			JsonObject o = new JsonObject();
			o.addProperty("id", e.id);
			o.addProperty("count", e.count);
			a.add(o);
		}
		return a;
	}

	@Override
	public void load(JsonElement e) {
		List<Entry> out = new ArrayList<>();
		for (JsonElement el : e.getAsJsonArray()) {
			JsonObject o = el.getAsJsonObject();
			out.add(new Entry(o.get("id").getAsString(), o.get("count").getAsInt()));
		}
		value = out;
	}
}
