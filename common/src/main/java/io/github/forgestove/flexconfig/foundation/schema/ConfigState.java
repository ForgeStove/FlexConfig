package io.github.forgestove.flexconfig.foundation.schema;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
public final class ConfigState {
	private final Map<String, LockState> locks = new HashMap<>();
	private final Map<String, Object> pending = new HashMap<>();
	private final Map<String, TriggerState> triggers = new HashMap<>();
	public LockState lock(String key) {
		return locks.computeIfAbsent(key, ignored -> new LockState());
	}
	public boolean hasPending(String key) {
		return pending.containsKey(key);
	}
	public @Nullable Object pending(String key) {
		return pending.get(key);
	}
	public void pending(String key, @Nullable Object value) {
		if (value == null) pending.remove(key);
		else pending.put(key, FieldAccess.deepCopy(value));
	}
	public TriggerState trigger(String key) {
		return triggers.computeIfAbsent(key, ignored -> new TriggerState());
	}
	public void clearPendingLocks() {
		locks.values().forEach(LockState::clearPending);
	}
	public boolean hasPendingLocks() {
		for (var lock : locks.values()) if (lock.hasPending()) return true;
		return false;
	}
	public void clearLocks() {
		locks.values().forEach(LockState::clear);
	}
}
