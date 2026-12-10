package io.github.forgestove.flexconfig.foundation.tree;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.foundation.ConfigText;
import org.jetbrains.annotations.Nullable;
public interface ConfigNode {
	@Nullable ConfigText getTooltip();
	void resetToDefault();
	void resetToActive(Object config);
	@Nullable RestartType restartType(Object config);
	boolean isDefaultValue(Object config);
	boolean isActiveValue(Object config);
	@Nullable ConfigText validate(Object config);
	void copy(Object from, Object to);
	void copyForRuntime(Object from, Object to);
	void flushPending(Object to);
	void applyRestart(Object saved, Object active, RestartType restartType);
	void syncPending(Object saved, Object active);
	void writeEditingToConfig(Object config);
	default String getPath() {
		return "";
	}
}
