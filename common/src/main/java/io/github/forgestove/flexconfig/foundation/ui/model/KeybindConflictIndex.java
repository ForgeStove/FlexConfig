package io.github.forgestove.flexconfig.foundation.ui.model;
import io.github.forgestove.flexconfig.foundation.ui.core.UiText;
import io.github.forgestove.flexconfig.foundation.keybind.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.factory.KeybindState;
import io.github.forgestove.flexconfig.foundation.client.MinecraftKeybinds;
import io.github.forgestove.flexconfig.foundation.ui.row.ConfigRow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
public class KeybindConflictIndex {
	public static void apply(List<ConfigRow> rows) {
		var aware = new ArrayList<KeybindConflictAware>();
		for (var row : rows) if (row instanceof KeybindConflictAware target) aware.add(target);
		if (aware.isEmpty()) return;
		var localCount = new HashMap<EntryKeybind, Integer>();
		var localUsages = new HashMap<EntryKeybind, List<KeybindConflictAware>>();
		for (var target : aware) {
			var keybind = target.keybind();
			if (keybind.isUnbound()) continue;
			var physical = keybind.physicalKey();
			localCount.merge(physical, 1, Integer::sum);
			localUsages.computeIfAbsent(physical, ignored -> new ArrayList<>()).add(target);
		}
		for (var target : aware) {
			var keybind = target.keybind();
			if (keybind.isUnbound()) {
				target.applyConflict(KeybindState.UNBOUND, List.of());
				continue;
			}
			var physical = keybind.physicalKey();
			var registered = MinecraftKeybinds.INSTANCE.registeredUsages(physical);
			var self = target.displayTitle().getString();
			var registeredOthers = new ArrayList<UiText>(registered.size());
			var skippedSelf = false;
			for (var usage : registered) {
				if (!skippedSelf && usage.getString().equals(self)) {
					skippedSelf = true;
					continue;
				}
				registeredOthers.add(usage);
			}
			var conflict = localCount.getOrDefault(physical, 0) > 1 || !registeredOthers.isEmpty();
			if (!conflict) {
				target.applyConflict(KeybindState.BOUND, List.of());
				continue;
			}
			var usages = new ArrayList<UiText>();
			for (var other : localUsages.getOrDefault(physical, List.of())) if (other != target) usages.add(other.displayTitle());
			usages.addAll(registeredOthers);
			target.applyConflict(KeybindState.CONFLICT, usages);
		}
	}
}
