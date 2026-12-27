package io.github.forgestove.flexconfig.foundation.client;
import io.github.forgestove.flexconfig.api.FileKey;
import io.github.forgestove.flexconfig.foundation.client.screen.ConfigScreen;
import io.github.forgestove.flexconfig.foundation.network.ConfigSyncPayload;
import io.github.forgestove.flexconfig.foundation.network.ServerConfigPayload;
import io.github.forgestove.flexconfig.platform.services.ClientPayloadReceiver;
import io.github.forgestove.flexconfig.platform.services.PayloadContext;
public class ClientConfigSyncHandler {
	public static void register(ClientPayloadReceiver receiver) {
		receiver.serverToClient(
			ConfigSyncPayload.CHANNEL,
			ConfigSyncPayload.class,
			ConfigSyncPayload::decode,
			ClientConfigSyncHandler::handleConfigSync
		);
		receiver.serverToClient(
			ServerConfigPayload.CHANNEL,
			ServerConfigPayload.class,
			ServerConfigPayload::decode,
			ClientConfigSyncHandler::handleServerConfig
		);
	}
	private static void handleConfigSync(ConfigSyncPayload payload, PayloadContext context) {
		context.enqueue(() -> {
			ClientLockManager.setLocks(payload.modId(), payload.fileName(), payload.tomlContent());
			if (ClientUtil.mc.screen instanceof ConfigScreen<?> configScreen) configScreen.reload();
		});
	}
	private static void handleServerConfig(ServerConfigPayload payload, PayloadContext context) {
		context.enqueue(() -> {
			ClientServerConfigCache.accept(payload.modId(), payload.fileName(), payload.tomlContent());
			var key = new FileKey(payload.modId(), payload.fileName());
			if (ClientUtil.mc.screen instanceof ConfigScreen<?> configScreen && configScreen.editedFiles().contains(key))
				configScreen.reload();
		});
	}
}
