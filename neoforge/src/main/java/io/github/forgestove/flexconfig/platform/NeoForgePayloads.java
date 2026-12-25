package io.github.forgestove.flexconfig.platform;
import io.github.forgestove.flexconfig.FlexConfig;
import io.github.forgestove.flexconfig.foundation.common.CommonUtil;
import io.github.forgestove.flexconfig.platform.services.PayloadContext;
import io.github.forgestove.flexconfig.platform.services.PayloadHandler;
import io.github.forgestove.flexconfig.platform.services.PayloadRegistrarService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
public record NeoForgePayloads(PayloadRegistrar registrar) implements PayloadRegistrarService {
	private static final Map<String, PayloadHandler<?>> CLIENT_HANDLERS = new ConcurrentHashMap<>();
	public static NeoForgePayloads create(RegisterPayloadHandlersEvent event) {
		return new NeoForgePayloads(event.registrar(FlexConfig.NETWORK_VERSION).optional());
	}
	/** 由 NeoForge 的 {@code ClientPayloadReceiver} 在客户端初始化时调用；处理器按频道登记，收到 S2C 包时再转发。 */
	public static <P extends NetworkPayload> void registerClientHandler(String channel, PayloadHandler<P> handler) {
		CLIENT_HANDLERS.put(channel, handler);
	}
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
		registrar.playToServer(registered, codec(decoder), (payload, context) -> handler.handle(payload, new NeoForgeContext(context)));
	}
	@Override
	public <P extends NetworkPayload> void serverToClient(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder
	) {
		var registered = new Type<P>(CommonUtil.getFlexRes(channel));
		registrar.playToClient(registered, codec(decoder), (payload, context) -> handleClient(channel, payload, context));
	}
	/** NeoForge 要求在注册事件里一并给出处理器，所以通道注册时只放转发器，真正的客户端处理器延后查找。 */
	@SuppressWarnings("unchecked")
	private static <P extends NetworkPayload> void handleClient(String channel, P payload, IPayloadContext context) {
		var handler = (PayloadHandler<P>) CLIENT_HANDLERS.get(channel);
		if (handler == null) return;
		handler.handle(payload, new NeoForgeContext(context));
	}
	private record NeoForgeContext(IPayloadContext context) implements PayloadContext {
		@Override
		public @Nullable ServerPlayer player() {
			return context.player() instanceof ServerPlayer player ? player : null;
		}
		@Override
		public void enqueue(Runnable task) {
			context.enqueueWork(task);
		}
	}
}
