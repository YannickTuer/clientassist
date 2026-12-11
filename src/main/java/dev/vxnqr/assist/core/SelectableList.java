package dev.vxnqr.assist.core;

import java.util.List;

/** Adapter the block picker screen drives, so it works for both a plain set (Xray) and counted goals (AutoMiner). */
public interface SelectableList {
	boolean isSelected(String blockId);

	void toggle(String blockId);

	/** Ids currently selected, in the order they should be listed at the top. */
	List<String> selectedOrder();

	default boolean withCounts() {
		return false;
	}

	default int countOf(String blockId) {
		return 0;
	}

	default void setCount(String blockId, int count) {
	}
}
