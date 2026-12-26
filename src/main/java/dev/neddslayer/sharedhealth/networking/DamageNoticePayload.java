package dev.neddslayer.sharedhealth.networking;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.Identifier;

public record DamageNoticePayload(String playerName, String heartsLost, Text cause) implements CustomPayload {
    public static final Id<DamageNoticePayload> ID = new Id<>(Identifier.of("sharedhealth", "damage_notice"));
    public static final PacketCodec<RegistryByteBuf, DamageNoticePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, DamageNoticePayload::playerName,
            PacketCodecs.STRING, DamageNoticePayload::heartsLost,
            TextCodecs.REGISTRY_PACKET_CODEC, DamageNoticePayload::cause,
            DamageNoticePayload::new
    );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
