package io.github.forgestove.flexconfig.api.registration;
import com.electronwill.nightconfig.core.CommentedConfig;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.api.menu.MenuOptions;
import io.github.forgestove.flexconfig.foundation.ConfigNaming;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigWatchService;
import io.github.forgestove.flexconfig.foundation.SerializationException;
import io.github.forgestove.flexconfig.foundation.tree.ConfigPathNode;
import io.github.forgestove.flexconfig.foundation.tree.RootConfigNode;
import io.github.forgestove.flexconfig.foundation.tree.ValueConfigNode;
import io.github.forgestove.flexconfig.foundation.ui.factory.EntryKeybind;
import io.github.forgestove.flexconfig.foundation.ui.factory.Keybinds;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Function;
public class ConfigHandler<C, V> {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Map<String, Runnable> triggerActions = new LinkedHashMap<>();
	private final Class<C> configClass;
	private final RootConfigNode configTree;
	private final ConfigSerializer<C> serializer;
	private final C savedConfig;
	private final C activeConfig;
	private final String modId;
	private final ConfigType type;
	private final String fileName;
	private final boolean lockable;
	private final MenuOptions menuOptions;
	private final Accent accent;
	private final Map<String, String> triggerKeybinds = new LinkedHashMap<>();
	private final List<ConfigSaveListener<C>> saveListeners = new ArrayList<>();
	private final List<ConfigLoadListener<C>> loadListeners = new ArrayList<>();
	private final List<ConfigValidator<C>> validators = new ArrayList<>();
	@Nullable private Path resolvedPath;
	private ConfigHandler(Builder<C, V> builder) {
		configClass = builder.configClass;
		modId = ConfigStore.getModId(configClass);
		type = builder.type;
		fileName = builder.fileName;
		lockable = builder.lockable;
		menuOptions = buildMenuOptions(builder);
		accent = builder.accent;
		serializer = builder.serializerBuilder.build();
		configTree = RootConfigNode.create(newInstance(), modId, fileName, type);
		savedConfig = newInstance();
		activeConfig = newInstance();
		if (loadsAtRegistration()) loadFromDisk(null);
	}
	public static <C, V> @NotNull Builder<C, V> builder(Class<C> configClass) {
		return new Builder<>(configClass);
	}
	private @NotNull C newInstance() {
		try {
			return configClass.getDeclaredConstructor().newInstance();
		} catch (Exception e) {
			throw new RuntimeException("Failed to create config instance", e);
		}
	}
	private boolean loadsAtRegistration() {
		return switch (type) {
			case SERVER -> false;
			case CLIENT -> FlexConfigServices.PLATFORM.isClient();
			case COMMON -> true;
		};
	}
	public void loadFromDisk(@Nullable MinecraftServer server) {
		resolvedPath = ConfigNaming.resolve(type, fileName, server);
		serializer.setTargetPath(resolvedPath);
		reloadAndCopy();
	}
	public void reloadAndCopy() {
		if (resolvedPath == null) return;
		CommentedConfig toml;
		try {
			toml = serializer.read();
		} catch (SerializationException e) {
			LOGGER.error("Failed to read configuration, keeping current values", e);
			return;
		}
		var fresh = acceptLoaded(toml == null ? newInstance() : deserialize(toml));
		configTree.copy(fresh, savedConfig);
		configTree.copyForRuntime(fresh, activeConfig);
		triggerKeybinds.clear();
		if (toml != null) triggerKeybinds.putAll(ConfigSerializer.readKeybinds(toml));
		ConfigWatchService.markCurrent(new FileKey(modId, fileName));
	}
	private C deserialize(CommentedConfig toml) {
		try {
			return serializer.deserializeFrom(toml);
		} catch (SerializationException e) {
			LOGGER.error("Failed to load configuration, using defaults", e);
			return newInstance();
		}
	}
	public void applySynced(CommentedConfig toml) {
		var fresh = acceptLoaded(deserialize(toml));
		configTree.copy(fresh, savedConfig);
		configTree.copy(fresh, activeConfig);
	}
	public void unload() {
		resolvedPath = null;
		var defaults = newInstance();
		configTree.copy(defaults, savedConfig);
		configTree.copy(defaults, activeConfig);
		triggerKeybinds.clear();
	}
	@Internal
	public RootConfigNode getConfigTree() {
		return configTree;
	}
	public C getConfig() {
		return activeConfig;
	}
	public C getSavedConfig() {
		return savedConfig;
	}
	public Class<C> getConfigClass() {
		return configClass;
	}
	@Internal
	public ConfigSerializer<C> getSerializer() {
		return serializer;
	}
	public String getModId() {
		return modId;
	}
	public ConfigType getType() {
		return type;
	}
	public boolean isLockable() {
		return lockable;
	}
	public MenuOptions getMenuOptions() {
		return menuOptions;
	}
	public Accent getAccent() {
		return accent;
	}
	private @NotNull MenuOptions buildMenuOptions(Builder<C, V> builder) {
		return builder.menuLogo == null ? MenuOptions.NONE : new MenuOptions(builder.menuLogo);
	}
	public String getFileName() {
		return fileName;
	}
	public @Nullable Path getPath() {
		return resolvedPath;
	}
	@SuppressWarnings("unchecked")
	public ConfigHandler<Object, Object> cast() {
		return (ConfigHandler<Object, Object>) this;
	}
	public boolean save(C config) {
		var message = validateConfig(config);
		if (message != null) {
			LOGGER.warn("Configuration '{}' failed validation: {}", fileName, message);
			return false;
		}
		for (var listener : saveListeners)
			if (!listener.onSave(config)) {
				LOGGER.warn("Configuration '{}' save canceled by listener", fileName);
				return false;
			}
		configTree.copy(config, savedConfig);
		configTree.flushPending(savedConfig);
		configTree.copyForRuntime(config, activeConfig);
		if (resolvedPath == null) return true;
		try {
			serializer.serialize(savedConfig, triggerKeybinds);
		} catch (SerializationException e) {
			LOGGER.error("Failed to save configuration", e);
		}
		ConfigWatchService.markCurrent(new FileKey(modId, fileName));
		return true;
	}
	public void registerSaveListener(ConfigSaveListener<C> listener) {
		saveListeners.add(listener);
	}
	public void registerLoadListener(ConfigLoadListener<C> listener) {
		loadListeners.add(listener);
	}
	public void registerValidator(ConfigValidator<C> validator) {
		validators.add(validator);
	}
	private @Nullable String validateConfig(C config) {
		for (var validator : validators) {
			var message = validator.validate(config);
			if (message != null) return message;
		}
		return null;
	}
	private C acceptLoaded(C fresh) {
		for (var listener : loadListeners)
			if (!listener.onLoad(fresh)) {
				LOGGER.warn("Configuration '{}' load rejected by listener, using defaults", fileName);
				return newInstance();
			}
		var message = validateConfig(fresh);
		if (message != null) {
			LOGGER.warn("Configuration '{}' failed validation: {}, using defaults", fileName, message);
			return newInstance();
		}
		return fresh;
	}
	/** 退出世界或服务端停止时调用，让 WORLD 型延迟生效的改动写入活动配置。 */
	public void applyWorldRestart() {
		configTree.applyRestart(savedConfig, activeConfig, RestartType.WORLD);
	}
	/** {@code serialized} 为空时清除绑定；{@code action} 为 {@code null} 时保留已有动作。 */
	public void setTriggerKeybind(String path, @Nullable String serialized, @Nullable Runnable action) {
		if (serialized == null || serialized.isEmpty()) triggerKeybinds.remove(path);
		else triggerKeybinds.put(path, serialized);
		if (action != null) triggerActions.put(path, action);
	}
	public @Nullable String getTriggerKeybind(String path) {
		return triggerKeybinds.get(path);
	}
	public Map<String, String> getAllTriggerKeybinds() {
		return Collections.unmodifiableMap(triggerKeybinds);
	}
	/** 为磁盘恢复的绑定补齐动作；已由配置界面注册的动作保持不变。 */
	@Internal
	public void ensureTriggerActions(Function<ValueConfigNode, Runnable> factory) {
		for (var path : triggerKeybinds.keySet()) {
			if (triggerActions.containsKey(path)) continue;
			var node = configTree.getValueNode(path);
			// 列表元素路径（如 foo[0]）不在配置树里，按路径临时解析出节点
			if (node == null) node = ConfigPathNode.create(configClass, modId, path);
			if (node == null) continue;
			var action = factory.apply(node);
			if (action != null) triggerActions.put(path, action);
		}
	}
	/** 删除列表元素后，同级后续元素的快捷键路径整体前移一位；被删元素自身的绑定一并丢弃。 */
	public void shiftElementKeybinds(String parentPath, int removedIndex) {
		var prefix = parentPath + "[";
		var shiftedBindings = new ArrayList<Entry<String, String>>();
		var shiftedActions = new LinkedHashMap<String, Runnable>();
		var iterator = triggerKeybinds.entrySet().iterator();
		while (iterator.hasNext()) {
			var entry = iterator.next();
			var path = entry.getKey();
			if (!path.startsWith(prefix)) continue;
			var close = path.indexOf(']', prefix.length());
			if (close < 0) continue;
			int index;
			try {
				index = Integer.parseInt(path.substring(prefix.length(), close));
			} catch (NumberFormatException e) {
				continue;
			}
			if (index < removedIndex) continue;
			iterator.remove();
			var action = triggerActions.remove(path);
			if (index == removedIndex) continue;
			var shifted = "%s[%d]%s".formatted(parentPath, index - 1, path.substring(close + 1));
			shiftedBindings.add(Map.entry(shifted, entry.getValue()));
			if (action != null) shiftedActions.put(shifted, action);
		}
		shiftedBindings.forEach(entry -> triggerKeybinds.put(entry.getKey(), entry.getValue()));
		triggerActions.putAll(shiftedActions);
	}
	/** 列表整体重置时丢弃挂在其元素上的全部快捷键。 */
	public void clearElementKeybinds(String parentPath) {
		var prefix = parentPath + "[";
		triggerKeybinds.keySet().removeIf(path -> path.startsWith(prefix));
		triggerActions.keySet().removeIf(path -> path.startsWith(prefix));
	}
	public void tickTriggerKeybinds(long window, Map<String, Boolean> previousStates) {
		triggerKeybinds.forEach((path, value) -> {
			var keybind = EntryKeybind.deserialize(value);
			if (keybind.isUnbound()) return;
			var isPressed = Keybinds.support().isPressed(window, keybind);
			var wasPressed = previousStates.getOrDefault(path, false);
			previousStates.put(path, isPressed);
			if (isPressed && !wasPressed) {
				var action = triggerActions.get(path);
				if (action != null) action.run();
			}
		});
	}
	/** 用快照整体覆盖当前快捷键绑定，取消编辑时回撤到快照。 */
	public void restoreTriggerKeybinds(Map<String, String> snapshot) {
		triggerKeybinds.clear();
		triggerKeybinds.putAll(snapshot);
	}
	public static class Builder<C, V> {
		private final Class<C> configClass;
		private final ConfigSerializer.Builder<C> serializerBuilder;
		private ConfigType type;
		private String fileName;
		private boolean lockable;
		private Accent accent = Accent.DEFAULT;
		private @Nullable ResourceLocation menuLogo;
		private Builder(Class<C> configClass) {
			this.configClass = configClass;
			serializerBuilder = ConfigSerializer.builder(configClass);
			type = ConfigStore.requireAnnotation(configClass).type();
		}
		public Builder<C, V> type(ConfigType type) {
			this.type = type;
			return this;
		}
		public Builder<C, V> fileName(String fileName) {
			this.fileName = fileName;
			return this;
		}
		public Builder<C, V> lockable(boolean lockable) {
			this.lockable = lockable;
			return this;
		}
		public Builder<C, V> theme(int accent) {
			this.accent = Accent.of(accent);
			return this;
		}
		public Builder<C, V> menuLogo(@Nullable ResourceLocation logo) {
			menuLogo = logo;
			return this;
		}
		public @NotNull ConfigHandler<C, V> build() {
			if (fileName == null || fileName.isBlank()) fileName = ConfigNaming.fileName(ConfigStore.getModId(configClass), type, "");
			var handler = new ConfigHandler<>(this);
			ConfigStore.register(handler);
			return handler;
		}
	}
}
