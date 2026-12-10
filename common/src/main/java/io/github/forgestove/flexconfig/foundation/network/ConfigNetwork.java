package io.github.forgestove.flexconfig.foundation.network;
import com.mojang.logging.LogUtils;
import io.github.forgestove.flexconfig.api.ConfigType;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.foundation.ConfigStore;
import io.github.forgestove.flexconfig.foundation.LockValueCodec;
import io.github.forgestove.flexconfig.foundation.SerializationException;
import io.github.forgestove.flexconfig.foundation.client.ClientLockManager;
import io.github.forgestove.flexconfig.foundation.client.ClientServerConfigCache;
import io.github.forgestove.flexconfig.foundation.client.ClientUtil;
import io.github.forgestove.flexconfig.foundation.client.screen.ConfigScreen;
import io.github.forgestove.flexconfig.foundation.server.ServerConfigLockStore;
import io.github.forgestove.flexconfig.foundation.server.ServerLockApplier;
import io.github.forgestove.flexconfig.platform.FlexConfigServices;
import io.github.forgestove.flexconfig.platform.services.ClientPayloadReceiver;
import io.github.forgestove.flexconfig.platform.services.PayloadContext;
import io.github.forgestove.flexconfig.platform.services.PayloadRegistrarService;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
public class ConfigNetwork {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final Map<FileKey, ServerConfigLockStore> lockStores = new HashMap<>();
	public static void register(PayloadRegistrarService payloads) {
		payloads.clientToServer(
			ConfigLockPayload.CHANNEL,
			ConfigLockPayload.class,
			ConfigLockPayload::decode,
			ConfigNetwork::handleConfigLockServer
		);
		payloads.serverToClient(
			ConfigSyncPayload.CHANNEL,
			ConfigSyncPayload.class,
			ConfigSyncPayload::decode,
			ConfigNetwork::handleConfigSyncClient
		);
		payloads.serverToClient(
			ServerConfigPayload.CHANNEL,
			ServerConfigPayload.class,
			ServerConfigPayload::decode,
			ConfigNetwork::handleServerConfigClient
		);
	}
	public static void registerClientReceivers(ClientPayloadReceiver receiver) {
		receiver.serverToClient(ConfigSyncPayload.CHANNEL, ConfigSyncPayload.class, ConfigNetwork::handleConfigSyncClient);
		receiver.serverToClient(ServerConfigPayload.CHANNEL, ServerConfigPayload.class, ConfigNetwork::handleServerConfigClient);
	}
	private static void handleConfigLockServer(ConfigLockPayload payload, PayloadContext context) {
		var player = context.player();
		if (player == null) return;
		if (!player.hasPermissions(2)) return;
		var key = new FileKey(payload.modId(), payload.fileName());
		var lockStore = lockStores.get(key);
		if (lockStore == null) return;
		if (payload.value().isEmpty()) lockStore.unlockEntry(payload.configId());
		else {
			var option = ConfigStore.getSchema(key).byPath(payload.configId());
			var typed = option == null ? null : LockValueCodec.toToml(option, payload.value());
			if (typed == null) return;
			lockStore.lockEntry(payload.configId(), typed);
		}
		ServerLockApplier.applyAll(key, lockStore);
		broadcastLocks(player.server, key, lockStore);
	}
	private static void handleConfigSyncClient(ConfigSyncPayload payload, PayloadContext context) {
		ClientLockManager.setLocks(payload.modId(), payload.fileName(), payload.tomlContent());
		context.enqueue(() -> {if (ClientUtil.mc.screen instanceof ConfigScreen<?, ?> configScreen) configScreen.reload();});
	}
	private static void handleServerConfigClient(ServerConfigPayload payload, PayloadContext context) {
		ClientServerConfigCache.accept(payload.modId(), payload.fileName(), payload.tomlContent());
		context.enqueue(() -> {
			var key = new FileKey(payload.modId(), payload.fileName());
			if (ClientUtil.mc.screen instanceof ConfigScreen<?, ?> configScreen && configScreen.editedFiles().contains(key)) configScreen.reload();
		});
	}
	private static void broadcastLocks(MinecraftServer server, FileKey key, ServerConfigLockStore store) {
		var payload = new ConfigSyncPayload(key.modId(), key.fileName(), store.toTomlString());
		FlexConfigServices.NETWORK.sendToAllPlayers(server, payload);
	}
	public static void setLockStore(FileKey key, ServerConfigLockStore store) {
		lockStores.put(key, store);
	}
	/** 取某份配置的锁定存储，未注册时返回 {@code null}。 */
	public static @Nullable ServerConfigLockStore getLockStore(FileKey key) {
		return lockStores.get(key);
	}
	public static void saveAll() {
		lockStores.values().forEach(ServerConfigLockStore::save);
	}
	public static void clearAll() {
		lockStores.clear();
	}
	public static void sendLocksToPlayer(ServerPlayer player) {
		lockStores.forEach((key, value) -> {
			if (value.lockedPaths().isEmpty()) return;
			FlexConfigServices.NETWORK.sendToPlayer(player, new ConfigSyncPayload(key.modId(), key.fileName(), value.toTomlString()));
		});
	}
	public static void sendServerConfigsToPlayer(ServerPlayer player) {
		ConfigStore.getRegisteredFileKeys().forEach(key -> {
			var handler = ConfigStore.getHandler(key);
			if (handler.getType() != ConfigType.SERVER) return;
			String tomlContent;
			try {
				var typed = handler.cast();
				tomlContent = typed.getSerializer().serializeToString(typed.getSavedConfig());
			} catch (SerializationException e) {
				LOGGER.error("Failed to serialize server config '{}'", key, e);
				return;
			}
			FlexConfigServices.NETWORK.sendToPlayer(player, new ServerConfigPayload(key.modId(), key.fileName(), tomlContent));
		});
	}
}
