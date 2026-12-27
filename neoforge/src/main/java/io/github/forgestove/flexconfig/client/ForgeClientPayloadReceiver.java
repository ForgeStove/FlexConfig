package io.github.forgestove.flexconfig.client;
import io.github.forgestove.flexconfig.platform.ForgePayloads;
import io.github.forgestove.flexconfig.platform.NetworkPayload;
import io.github.forgestove.flexconfig.platform.services.ClientPayloadReceiver;
import io.github.forgestove.flexconfig.platform.services.PayloadHandler;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Function;
public class ForgeClientPayloadReceiver implements ClientPayloadReceiver {
	@Override
	public <P extends NetworkPayload> void serverToClient(
		String channel,
		Class<P> type,
		Function<FriendlyByteBuf, P> decoder,
		PayloadHandler<P> handler
	) {
		ForgePayloads.registerClientHandler(channel, handler);
	}
}
