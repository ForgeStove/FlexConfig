package io.github.forgestove.flexconfig.api.registration;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.api.menu.MenuOptions;
import io.github.forgestove.flexconfig.foundation.ClientEnvironment;
import io.github.forgestove.flexconfig.foundation.ConfigChangeDispatcher;
import io.github.forgestove.flexconfig.foundation.ConfigNaming;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer.Factory;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer.Loaded;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigWatchService;
import io.github.forgestove.flexconfig.foundation.FieldAccess;
import io.github.forgestove.flexconfig.foundation.SerializationException;
import io.github.forgestove.flexconfig.foundation.TomlConfigSerializer;
import io.github.forgestove.flexconfig.foundation.TriggerKeybinds;
import io.github.forgestove.flexconfig.foundation.schema.ConfigSchema;
import io.github.forgestove.flexconfig.foundation.schema.ConfigState;
import io.github.forgestove.flexconfig.foundation.schema.Option;
import io.github.forgestove.flexconfig.foundation.schema.SchemaBuilder;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
public class ConfigHandler<C> {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Class<C> configClass;
	private final ConfigSchema schema;
	private final ConfigState state = new ConfigState();
	private final ConfigSerializer<C> serializer;
	private final C savedConfig;
	private final C activeConfig;
	private final String modId;
	private final ConfigType type;
	private final String fileName;
	private final boolean lockable;
	private final MenuOptions menuOptions;
	private final Accent accent;
	private final TriggerKeybinds triggerKeybinds = new TriggerKeybinds();
	@Nullable private Path resolvedPath;
	private boolean loadFailed;
	@Nullable private String lastLoadFailure;
	private ConfigHandler(Builder<C> builder) {
		configClass = builder.configClass;
		modId = ConfigStore.getModId(configClass);
		type = builder.type;
		fileName = builder.fileName;
		lockable = builder.lockable;
		menuOptions = buildMenuOptions(builder);
		accent = builder.accent;
		serializer = builder.serializerFactory.create(configClass, modId);
		schema = SchemaBuilder.build(newInstance(), modId, fileName, type);
		savedConfig = newInstance();
		activeConfig = newInstance();
		if (loadsAtRegistration()) loadFromDisk(null);
	}
	public static <C> @NonNull Builder<C> builder(Class<C> configClass) {
		return new Builder<>(configClass);
	}
	private @NonNull C newInstance() {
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
		lastLoadFailure = null;
		reloadAndCopy(false);
	}
	public void reloadAndCopy() {
		reloadAndCopy(true);
	}
	private void reloadAndCopy(boolean live) {
		reload(live, Map.of());
	}
	/**
	 * 从磁盘重新加载配置，并把指定选项（以 {@link Option#key()} 为键）的活跃值覆盖为给定值。
	 * 每个有实际变化的选项只按最终值触发一次 OnChange。
	 */
	public void reloadAndApply(Map<String, Object> activeOverrides) {
		reload(true, activeOverrides);
	}
	private void reload(boolean live, Map<String, Object> activeOverrides) {
		if (resolvedPath == null) {
			if (!activeOverrides.isEmpty()) applyOverrides(activeOverrides);
			return;
		}
		Loaded<C> loaded;
		try {
			loaded = serializer.load();
		} catch (SerializationException e) {
			loadFailed = true;
			var failure = describeFailure(e);
			if (!failure.equals(lastLoadFailure)) {
				lastLoadFailure = failure;
				LOGGER.error("Failed to read configuration, keeping current values", e);
			} else LOGGER.debug("Failed to read configuration again, keeping current values: {}", failure);
			if (!activeOverrides.isEmpty()) applyOverrides(activeOverrides);
			return;
		}
		var fresh = loaded == null ? newInstance() : loaded.config();
		copy(fresh, savedConfig);
		if (live) syncPending();
		if (live) ConfigChangeDispatcher.begin();
		try {
			for (var option : schema.options()) {
				if (activeOverrides.containsKey(option.key())) {
					writeActive(option, activeOverrides.get(option.key()));
					continue;
				}
				if (state.hasPending(option.key())) continue;
				var oldValue = option.read(activeConfig);
				var newValue = option.read(fresh);
				option.write(activeConfig, FieldAccess.deepCopy(newValue));
				var callback = option.changeCallback();
				if (live && callback != null && !FieldAccess.deepEquals(oldValue, newValue)) callback.onChange(oldValue, newValue);
			}
		} finally {
			if (live) ConfigChangeDispatcher.end();
		}
		triggerKeybinds.load(loaded == null || !supportsTriggerKeybinds() ? Map.of() : loaded.keybinds());
		loadFailed = false;
		lastLoadFailure = null;
		ConfigWatchService.markCurrent(new FileKey(modId, fileName), resolvedPath);
	}
	private void applyOverrides(Map<String, Object> activeOverrides) {
		ConfigChangeDispatcher.begin();
		try {
			for (var option : schema.options())
				if (activeOverrides.containsKey(option.key())) writeActive(option, activeOverrides.get(option.key()));
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	/**
	 * 写入活跃配置的单个选项值，仅在值发生实际变化时触发 OnChange。
	 * 批量写入时，调用方需用 {@link ConfigChangeDispatcher#begin()} 与 {@link ConfigChangeDispatcher#end()} 包住整批写入。
	 */
	public void writeActive(Option option, @Nullable Object value) {
		var oldValue = option.read(activeConfig);
		option.write(activeConfig, FieldAccess.deepCopy(value));
		var callback = option.changeCallback();
		if (callback != null && !FieldAccess.deepEquals(oldValue, value)) callback.onChange(oldValue, value);
	}
	public boolean applySynced(String toml) {
		C fresh;
		try {
			fresh = serializer.deserializeFrom(toml);
		} catch (SerializationException e) {
			LOGGER.error("Failed to load synced configuration", e);
			return false;
		}
		copy(fresh, savedConfig);
		ConfigChangeDispatcher.begin();
		try {
			for (var option : schema.options()) writeActive(option, option.read(fresh));
		} finally {
			ConfigChangeDispatcher.end();
		}
		syncPending();
		return true;
	}
	public void unload() {
		resolvedPath = null;
		loadFailed = false;
		lastLoadFailure = null;
		ConfigWatchService.markCurrent(new FileKey(modId, fileName));
		var defaults = newInstance();
		copy(defaults, savedConfig);
		ConfigChangeDispatcher.begin();
		try {
			for (var option : schema.options()) writeActive(option, option.read(defaults));
		} finally {
			ConfigChangeDispatcher.end();
		}
		syncPending();
		triggerKeybinds.clearAll();
	}
	public ConfigSchema getSchema() {
		return schema;
	}
	public ConfigState getState() {
		return state;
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
	public boolean isEditable() {
		return type != ConfigType.SERVER || ClientEnvironment.singleplayerServer();
	}
	public boolean supportsTriggerKeybinds() {
		return type != ConfigType.SERVER;
	}
	public MenuOptions getMenuOptions() {
		return menuOptions;
	}
	public Accent getAccent() {
		return accent;
	}
	private @NonNull MenuOptions buildMenuOptions(Builder<C> builder) {
		return builder.menuLogo == null ? MenuOptions.NONE : new MenuOptions(builder.menuLogo);
	}
	public String getFileName() {
		return fileName;
	}
	public @Nullable Path getPath() {
		return resolvedPath;
	}
	@SuppressWarnings("unchecked")
	public ConfigHandler<Object> cast() {
		return (ConfigHandler<Object>) this;
	}
	public boolean save(C config) {
		return save(config, triggerKeybinds.all());
	}
	public boolean save(C config, Map<String, String> triggers) {
		C staged;
		try {
			staged = newInstance();
			for (var option : schema.options()) {
				var value = state.hasPending(option.key()) ? state.pending(option.key()) : option.read(config);
				option.write(staged, FieldAccess.deepCopy(value));
			}
			if (resolvedPath != null) {
				if (loadFailed && Files.exists(resolvedPath)) {
					var backup = backupUnreadableFile(resolvedPath);
					if (backup == null) {
						syncPending();
						return false;
					}
					LOGGER.warn("Backed up unreadable configuration file '{}' to '{}' before saving", resolvedPath, backup);
				}
				serializer.serialize(staged, supportsTriggerKeybinds() ? triggers : Map.of());
				loadFailed = false;
				lastLoadFailure = null;
			}
		} catch (SerializationException | RuntimeException e) {
			LOGGER.error("Failed to save configuration", e);
			syncPending();
			return false;
		}
		ConfigChangeDispatcher.begin();
		try {
			copy(staged, savedConfig);
			for (var option : schema.options()) {
				if (state.hasPending(option.key())) continue;
				var oldValue = option.read(activeConfig);
				var newValue = option.read(staged);
				option.write(activeConfig, FieldAccess.deepCopy(newValue));
				var callback = option.changeCallback();
				if (callback != null && !FieldAccess.deepEquals(oldValue, newValue)) callback.onChange(oldValue, newValue);
			}
		} catch (RuntimeException e) {
			LOGGER.error("Configuration '{}' was saved but updating in-memory state failed; aligning to saved content", modId, e);
			alignMemoryTo(staged);
		} finally {
			ConfigChangeDispatcher.end();
		}
		if (resolvedPath == null) return true;
		try {
			ConfigWatchService.markCurrent(new FileKey(modId, fileName), resolvedPath);
		} catch (RuntimeException e) {
			LOGGER.error("Failed to mark configuration '{}' as current after saving", modId, e);
		}
		return true;
	}
	private void alignMemoryTo(C staged) {
		try {
			copy(staged, savedConfig);
		} catch (RuntimeException e) {
			LOGGER.error("Failed to align saved configuration for '{}'", modId, e);
		}
		for (var option : schema.options()) {
			if (state.hasPending(option.key())) continue;
			try {
				writeActive(option, option.read(staged));
			} catch (RuntimeException e) {
				LOGGER.error("Failed to align active option '{}' for '{}'", option.path(), modId, e);
			}
		}
		try {
			syncPending();
		} catch (RuntimeException e) {
			LOGGER.error("Failed to resync pending state for '{}'", modId, e);
		}
	}
	private @Nullable Path backupUnreadableFile(Path path) {
		var fileName = path.getFileName().toString();
		for (var index = 0; ; index++) {
			var backup = path.resolveSibling(index == 0 ? fileName + ".bak" : fileName + ".bak." + index);
			if (Files.exists(backup)) continue;
			try {
				Files.move(path, backup);
				return backup;
			} catch (FileAlreadyExistsException e) {
				LOGGER.debug("Backup destination '{}' was created concurrently, retrying", backup);
			} catch (IOException | SecurityException e) {
				LOGGER.error("Failed to back up unreadable configuration file '{}' to '{}'; refusing to overwrite it", path, backup, e);
				return null;
			}
		}
	}
	private static String describeFailure(SerializationException e) {
		var cause = e.getCause();
		if (cause == null) return e.getClass().getName();
		return cause.getClass().getName() + ": " + cause.getMessage();
	}
	public void applyWorldRestart() {
		applyRestart(savedConfig, activeConfig);
	}
	private void copy(Object from, Object to) {
		for (var option : schema.options()) option.write(to, FieldAccess.deepCopy(option.read(from)));
	}
	/** 按 savedConfig 与 activeConfig 的差异重新同步待重启（pending）状态。 */
	public void resyncPending() {
		syncPending();
	}
	private void syncPending() {
		for (var option : schema.options()) {
			if (option.restartType() == null) {
				state.pending(option.key(), null);
				continue;
			}
			var savedValue = option.read(savedConfig);
			var activeValue = option.read(activeConfig);
			state.pending(option.key(), FieldAccess.deepEquals(activeValue, savedValue) ? null : savedValue);
		}
	}
	private void applyRestart(Object saved, Object active) {
		ConfigChangeDispatcher.begin();
		try {
			for (var option : schema.options()) {
				if (option.restartType() != RestartType.WORLD || !state.hasPending(option.key())) continue;
				var savedValue = FieldAccess.deepCopy(option.read(saved));
				var oldValue = option.read(active);
				state.pending(option.key(), null);
				if (FieldAccess.deepEquals(oldValue, savedValue)) continue;
				option.write(active, FieldAccess.deepCopy(savedValue));
				var callback = option.changeCallback();
				if (callback != null) callback.onChange(oldValue, savedValue);
			}
		} finally {
			ConfigChangeDispatcher.end();
		}
	}
	public TriggerKeybinds triggerKeybinds() {
		return triggerKeybinds;
	}
	@SuppressWarnings("unused")
	public static class Builder<C> {
		private final Class<C> configClass;
		private final ConfigType type;
		private Factory<C> serializerFactory = TomlConfigSerializer::new;
		private String fileName;
		private boolean lockable;
		private Accent accent = Accent.DEFAULT;
		private @Nullable ResourceLocation menuLogo;
		private Builder(Class<C> configClass) {
			this.configClass = configClass;
			type = ConfigStore.requireAnnotation(configClass).type();
		}
		public Builder<C> serializer(Factory<C> factory) {
			serializerFactory = factory;
			return this;
		}
		public Builder<C> fileName(String fileName) {
			this.fileName = fileName;
			return this;
		}
		public Builder<C> lockable(boolean lockable) {
			this.lockable = lockable;
			return this;
		}
		public Builder<C> theme(int accent) {
			this.accent = Accent.of(accent);
			return this;
		}
		public Builder<C> menuLogo(@Nullable ResourceLocation logo) {
			menuLogo = logo;
			return this;
		}
		public @NonNull ConfigHandler<C> build() {
			if (lockable && type != ConfigType.CLIENT)
				throw new IllegalArgumentException("Config %s of type %s declares lockable, which cannot be used for that config type".formatted(
					configClass.getName(),
					type
				));
			if (fileName == null || fileName.isBlank()) fileName = ConfigNaming.fileName(ConfigStore.getModId(configClass), type, "");
			var handler = new ConfigHandler<>(this);
			ConfigStore.register(handler);
			return handler;
		}
	}
}
