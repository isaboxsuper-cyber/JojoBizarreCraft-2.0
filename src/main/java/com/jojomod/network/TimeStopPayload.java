package com.jojomod.network;

import com.jojomod.JojoMod;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** frozen: tempo parado; owner: quem parou o tempo; self: este jogador esta congelado. */
public record TimeStopPayload(boolean frozen, UUID owner, boolean self) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<TimeStopPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(JojoMod.MOD_ID, "time_stop"));

    public static final StreamCodec<ByteBuf, TimeStopPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TimeStopPayload::frozen,
            UUIDUtil.STREAM_CODEC, TimeStopPayload::owner,
            ByteBufCodecs.BOOL, TimeStopPayload::self,
            TimeStopPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TimeStopPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ClientState.timeStopped = p.frozen();
            ClientState.timeStopOwner = p.frozen() ? p.owner() : null;
            ClientState.selfFrozen = p.frozen() && p.self();
            ClientState.timeStopTicks = 0;
            ClientState.lockSet = false;
        });
    }
}
