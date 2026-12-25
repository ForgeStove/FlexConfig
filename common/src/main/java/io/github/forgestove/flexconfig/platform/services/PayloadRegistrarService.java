package io.github.forgestove.flexconfig.platform.services;
import io.github.forgestove.flexconfig.platform.NetworkPayload;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Function;
/**
 * 两端共用的通道注册入口：注册 C2S 通道及服务端处理器，或只注册 S2C 通道。
 * <p>
 * S2C 的客户端处理器依赖客户端专属 API，统一由 {@link ClientPayloadReceiver} 在客户端初始化时注册。
 */
public interface PayloadRegistrarService {
	<P extends NetworkPayload> void clientToServer(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder,
		PayloadHandler<P> handler
	);
	/** 只注册 S2C 通道与编解码；处理器不在这里注册。 */
	<P extends NetworkPayload> void serverToClient(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder
	);
}
