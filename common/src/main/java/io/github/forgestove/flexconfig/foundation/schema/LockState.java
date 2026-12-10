package io.github.forgestove.flexconfig.foundation.schema;
import org.jetbrains.annotations.Nullable;
public final class LockState {
	private Object original;
	private boolean hasOriginal;
	private @Nullable Object value;
	private boolean locked;
	private @Nullable Boolean pending;
	public boolean isLocked() {
		return locked;
	}
	public boolean hasPending() {
		return pending != null;
	}
	public boolean effectiveLocked() {
		return pending != null ? pending : locked;
	}
	public boolean pendingLocked() {
		return pending != null && pending;
	}
	public void togglePending() {
		pending = pending != null ? null : !locked;
	}
	public void clearPending() {
		pending = null;
	}
	public boolean beginLock() {
		if (locked) return false;
		locked = true;
		return true;
	}
	public void captureOriginal(Object original) {
		this.original = original;
		hasOriginal = true;
	}
	public boolean hasOriginal() {
		return hasOriginal;
	}
	public @Nullable Object original() {
		return original;
	}
	public void setValue(@Nullable Object value) {
		this.value = value;
	}
	public @Nullable Object value() {
		return value;
	}
	public void unlock() {
		locked = false;
		value = null;
		original = null;
		hasOriginal = false;
	}
	public void clear() {
		unlock();
		pending = null;
	}
}
