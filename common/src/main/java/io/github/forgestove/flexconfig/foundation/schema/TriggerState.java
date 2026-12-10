package io.github.forgestove.flexconfig.foundation.schema;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
public final class TriggerState {
	private @Nullable String serialized;
	private @Nullable String session;
	private boolean initialized;
	public @Nullable String serialized() {
		return serialized;
	}
	public void set(@Nullable String serialized) {
		this.serialized = serialized;
		initialized = true;
	}
	public void initialize(@Nullable String serialized) {
		if (initialized) return;
		this.serialized = serialized;
		session = serialized;
		initialized = true;
	}
	public void beginSession() {
		session = serialized;
	}
	public void restoreSession() {
		serialized = session;
	}
	public boolean changed() {
		return !Objects.equals(serialized, session);
	}
}
