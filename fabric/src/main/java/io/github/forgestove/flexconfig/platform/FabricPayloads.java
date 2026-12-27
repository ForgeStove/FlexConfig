package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.foundation.common.CommonUtil;
import io.github.forgestove.flexconfig.platform.services.PayloadContext;
import io.github.forgestove.flexconfig.platform.services.PayloadHandler;
import io.github.forgestove.flexconfig.platform.services.PayloadRegistrarService;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Function;
public class FabricPayloads implements PayloadRegistrarService {
	@Override
	public <P extends NetworkPayload> void clientToServer(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder,
		PayloadHandler<P> handler
	) {
		ServerPlayNetworking.registerGlobalReceiver(
			CommonUtil.getFlexRes(channel),
			(server, player, networkHandler, buf, sender) -> {
				var payload = decoder.apply(buf);
				var context = new FabricServerContext(server, player);
				handler.handle(payload, context);
			}
		);
	}
	@Override
	public <P extends NetworkPayload> void serverToClient(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder
	) {}
	private record FabricServerContext(MinecraftServer server, ServerPlayer player) implements PayloadContext {
		@Override
		public void enqueue(Runnable task) {
			server.execute(task);
		}
	}
}
