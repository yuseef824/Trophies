package dev.trophies.network;

import dev.trophies.TrophiesMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TrophyClaimPayload(String trophyId) implements CustomPayload {
    public static final Id<TrophyClaimPayload> ID = new Id<>(Identifier.of(TrophiesMod.MOD_ID, "claim"));
    public static final PacketCodec<RegistryByteBuf, TrophyClaimPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, TrophyClaimPayload::trophyId, TrophyClaimPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
