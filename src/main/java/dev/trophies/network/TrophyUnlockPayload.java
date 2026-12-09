package dev.trophies.network;

import dev.trophies.TrophiesMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TrophyUnlockPayload(String title, String description, String rarity) implements CustomPayload {
    public static final Id<TrophyUnlockPayload> ID =
            new Id<>(Identifier.of(TrophiesMod.MOD_ID, "unlock"));
    public static final PacketCodec<RegistryByteBuf, TrophyUnlockPayload> CODEC =
            PacketCodec.tuple(
                    PacketCodecs.STRING, TrophyUnlockPayload::title,
                    PacketCodecs.STRING, TrophyUnlockPayload::description,
                    PacketCodecs.STRING, TrophyUnlockPayload::rarity,
                    TrophyUnlockPayload::new
            );

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
