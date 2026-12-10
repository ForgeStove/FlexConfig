package io.github.forgestove.flexconfig.api.registration;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.api.RestartType;
import io.github.forgestove.flexconfig.api.menu.Accent;
import io.github.forgestove.flexconfig.api.menu.MenuOptions;
import io.github.forgestove.flexconfig.foundation.ClientEnvironment;
import io.github.forgestove.flexconfig.foundation.ConfigNaming;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer.Factory;
import io.github.forgestove.flexconfig.foundation.ConfigSerializer.Loaded;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.ConfigWatchService;
import io.github.forgestove.flexconfig.foundation.SerializationException;
import io.github.forgestove.flexconfig.foundation.TomlConfigSerializer;
import io.github.forgestove.flexconfig.foundation.TriggerKeybinds;
import io.github.forgestove.flexconfig.foundation.descriptor.ConfigRuntime;
import io.github.forgestove.flexconfig.foundation.descriptor.DescriptorRegistryBuilder;
import io.github.forgestove.flexconfig.foundation.descriptor.ValueRegistry;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.ApiStatus.Internal;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.util.Map;
public class ConfigHandler<C, V> {
	private static final Logger LOGGER = LogUtils.getLogger();
	private final Class<C> configClass;
	private final ValueRegistry registry;
	private final ConfigRuntime runtime;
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
	private ConfigHandler(Builder<C, V> builder) {
		configClass = builder.configClass;
		modId = ConfigStore.getModId(configClass);
		type = builder.type;
		fileName = builder.fileName;
		lockable = builder.lockable;
		menuOptions = buildMenuOptions(builder);
		accent = builder.accent;
		serializer = builder.serializerFactory.create(configClass, modId);
		var built = DescriptorRegistryBuilder.build(newInstance(), modId, fileName, type);
		registry = built.registry();
		runtime = new ConfigRuntime(built);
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
		reloadAndCopy(false);
	}
	public void reloadAndCopy() {
		reloadAndCopy(true);
	}
	private void reloadAndCopy(boolean live) {
		if (resolvedPath == null) return;
		Loaded<C> loaded;
		try {
			loaded = serializer.load();
		} catch (SerializationException e) {
			LOGGER.error("Failed to read configuration, keeping current values", e);
			return;
		}
		var fresh = loaded == null ? newInstance() : loaded.config();
		runtime.copy(fresh, savedConfig);
		if (live) runtime.syncPending(savedConfig, activeConfig);
		runtime.copyForRuntime(fresh, activeConfig);
		triggerKeybinds.load(loaded == null ? Map.of() : loaded.keybinds());
		runtime.assignTriggerKeybinds(triggerKeybinds.all());
		ConfigWatchService.markCurrent(new FileKey(modId, fileName));
	}
	public boolean applySynced(String toml) {
		C fresh;
		try {
			fresh = serializer.deserializeFrom(toml);
		} catch (SerializationException e) {
			LOGGER.error("Failed to load synced configuration", e);
			return false;
		}
		runtime.copy(fresh, savedConfig);
		runtime.copy(fresh, activeConfig);
		runtime.syncPending(savedConfig, activeConfig);
		return true;
	}
	public void unload() {
		resolvedPath = null;
		var defaults = newInstance();
		runtime.copy(defaults, savedConfig);
		runtime.copy(defaults, activeConfig);
		runtime.syncPending(savedConfig, activeConfig);
		triggerKeybinds.clearAll();
		runtime.assignTriggerKeybinds(Map.of());
	}
	@Internal
	public ValueRegistry getRegistry() {
		return registry;
	}
	@Internal
	public ConfigRuntime getRuntime() {
		return runtime;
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
	public boolean isEditable() {
		return type != ConfigType.SERVER || ClientEnvironment.singleplayerServer();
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
		runtime.copy(config, savedConfig);
		runtime.flushPending(savedConfig);
		runtime.copyForRuntime(config, activeConfig);
		if (resolvedPath == null) return true;
		try {
			serializer.serialize(savedConfig, triggerKeybinds.all());
		} catch (SerializationException e) {
			LOGGER.error("Failed to save configuration", e);
		}
		ConfigWatchService.markCurrent(new FileKey(modId, fileName));
		return true;
	}
	public void applyWorldRestart() {
		runtime.applyRestart(savedConfig, activeConfig, RestartType.WORLD);
	}
	public TriggerKeybinds triggerKeybinds() {
		return triggerKeybinds;
	}
	@SuppressWarnings("unused")
	public static class Builder<C, V> {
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
		public Builder<C, V> serializer(Factory<C> factory) {
			serializerFactory = factory;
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
