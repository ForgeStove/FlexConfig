package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.foundation.common.CommonUtil;
import io.github.forgestove.flexconfig.platform.services.PayloadContext;
import io.github.forgestove.flexconfig.platform.services.PayloadHandler;
import io.github.forgestove.flexconfig.platform.services.PayloadRegistrarService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.Context;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Function;
public class FabricPayloads implements PayloadRegistrarService {
	private static <P extends NetworkPayload> StreamCodec<FriendlyByteBuf, P> codec(Function<FriendlyByteBuf, P> decoder) {
		return StreamCodec.of((buf, payload) -> payload.encode(buf), decoder::apply);
	}
	@Override
	public <P extends NetworkPayload> void clientToServer(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder,
		PayloadHandler<P> handler
	) {
		var registered = new Type<P>(CommonUtil.getFlexRes(channel));
		PayloadTypeRegistry.playC2S().register(registered, codec(decoder));
		ServerPlayNetworking.registerGlobalReceiver(
			registered,
			(payload, context) -> handler.handle(payload, new FabricServerContext(context))
		);
	}
	@Override
	public <P extends NetworkPayload> void serverToClient(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder,
		PayloadHandler<P> handler
	) {
		var registered = new Type<P>(CommonUtil.getFlexRes(channel));
		PayloadTypeRegistry.playS2C().register(registered, codec(decoder));
	}
	private record FabricServerContext(Context context) implements PayloadContext {
		@Override
		public ServerPlayer player() {
			return context.player();
		}
		@SuppressWarnings("resource")
		@Override
		public void enqueue(Runnable task) {
			context.server().execute(task);
		}
	}
}
