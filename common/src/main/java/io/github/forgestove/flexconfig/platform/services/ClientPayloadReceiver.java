package io.github.forgestove.flexconfig.platform.services;
import io.github.forgestove.flexconfig.platform.NetworkPayload;
/** 客户端 S2C 处理器注册入口，只在客户端初始化时调用。 */
public interface ClientPayloadReceiver {
	<P extends NetworkPayload> void serverToClient(String channel, Class<P> type, PayloadHandler<P> handler);
}
