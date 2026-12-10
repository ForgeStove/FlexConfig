package io.github.forgestove.flexconfig.foundation;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Map;
public interface ConfigSerializer<C> {
	void setTargetPath(Path path);
	@Nullable Loaded<C> load() throws SerializationException;
	void serialize(C config, Map<String, String> keybinds) throws SerializationException;
	String serializeToString(C config, Map<String, String> keybinds) throws SerializationException;
	default String serializeToString(C config) throws SerializationException {
		return serializeToString(config, Map.of());
	}
	C deserializeFrom(String content) throws SerializationException;
	record Loaded<C>(C config, Map<String, String> keybinds) {}
	@FunctionalInterface
	interface Factory<C> {
		ConfigSerializer<C> create(Class<C> configClass, String modId);
	}
}
