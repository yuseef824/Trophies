package dev.trophies.network;

import dev.trophies.TrophiesMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TrophyCreatePayload(String title, String description, String rarity, int reward,
                                  String event, String target, int goal) implements CustomPayload {
    public static final Id<TrophyCreatePayload> ID = new Id<>(Identifier.of(TrophiesMod.MOD_ID, "create_trophy"));
    public static final PacketCodec<RegistryByteBuf, TrophyCreatePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, TrophyCreatePayload::title,
            PacketCodecs.STRING, TrophyCreatePayload::description,
            PacketCodecs.STRING, TrophyCreatePayload::rarity,
            PacketCodecs.VAR_INT, TrophyCreatePayload::reward,
            PacketCodecs.STRING, TrophyCreatePayload::event,
            PacketCodecs.STRING, TrophyCreatePayload::target,
            PacketCodecs.VAR_INT, TrophyCreatePayload::goal,
            TrophyCreatePayload::new);

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
