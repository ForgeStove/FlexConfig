package io.github.forgestove.flexconfig.platform.services;
import io.github.forgestove.flexconfig.platform.NetworkPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
/** 发送配置同步包，{@link #sendToServer} 仅可在客户端调用。 */
public interface NetworkService {
	void sendToPlayer(ServerPlayer player, NetworkPayload payload);
	void sendToAllPlayers(MinecraftServer server, NetworkPayload payload);
	void sendToServer(NetworkPayload payload);
	/** 对端客户端未安装本模组时无法发送，否则加载器会抛出异常。 */
	boolean canSendToPlayer(ServerPlayer player, String channel);
}
