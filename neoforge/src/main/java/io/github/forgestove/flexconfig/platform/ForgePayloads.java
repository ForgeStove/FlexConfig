package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.FlexConfig;
import io.github.forgestove.flexconfig.foundation.common.CommonUtil;
import io.github.forgestove.flexconfig.platform.services.PayloadContext;
import io.github.forgestove.flexconfig.platform.services.PayloadHandler;
import io.github.forgestove.flexconfig.platform.services.PayloadRegistrarService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
public class ForgePayloads implements PayloadRegistrarService {
	private static final Map<String, SimpleChannel> CHANNELS = new HashMap<>();
	private static final Map<String, PayloadHandler<?>> CLIENT_HANDLERS = new ConcurrentHashMap<>();
	static SimpleChannel channel(String name) {
		var version = NetworkRegistry.acceptMissingOr(FlexConfig.NETWORK_VERSION::equals);
		return CHANNELS.computeIfAbsent(
			name, key -> NetworkRegistry.newSimpleChannel(
				CommonUtil.getFlexRes(key),
				() -> FlexConfig.NETWORK_VERSION,
				version,
				version
			)
		);
	}
	static @Nullable SimpleChannel find(String name) {
		return CHANNELS.get(name);
	}
	public static void registerClientHandler(String channel, PayloadHandler<?> handler) {
		CLIENT_HANDLERS.put(channel, handler);
	}
	@Override
	public <P extends NetworkPayload> void clientToServer(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder,
		PayloadHandler<P> handler
	) {
		channel(channel).registerMessage(
			0, type, NetworkPayload::encode, decoder, (payload, supplier) -> {
				var context = supplier.get();
				handler.handle(payload, new ForgeContext(context));
				context.setPacketHandled(true);
			}, Optional.of(NetworkDirection.PLAY_TO_SERVER)
		);
	}
	@Override
	public <P extends NetworkPayload> void serverToClient(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder
	) {
		channel(channel).registerMessage(
			0, type, NetworkPayload::encode, decoder, (payload, supplier) -> {
				var context = supplier.get();
				handleClient(channel, payload, context);
				context.setPacketHandled(true);
			}, Optional.of(NetworkDirection.PLAY_TO_CLIENT)
		);
	}
	@SuppressWarnings("unchecked")
	private static <P extends NetworkPayload> void handleClient(String channel, P payload, NetworkEvent.Context context) {
		var handler = (PayloadHandler<P>) CLIENT_HANDLERS.get(channel);
		if (handler == null) return;
		handler.handle(payload, new ForgeContext(context));
	}
	private record ForgeContext(NetworkEvent.Context context) implements PayloadContext {
		@Override
		public @Nullable ServerPlayer player() {
			return context.getSender();
		}
		@Override
		public void enqueue(Runnable task) {
			context.enqueueWork(task);
		}
	}
}
