package dev.trophies.network;

import dev.trophies.TrophiesMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TrophySyncPayload(String json) implements CustomPayload {
    public static final Id<TrophySyncPayload> ID = new Id<>(Identifier.of(TrophiesMod.MOD_ID, "sync"));
    public static final PacketCodec<RegistryByteBuf, TrophySyncPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.STRING, TrophySyncPayload::json, TrophySyncPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
