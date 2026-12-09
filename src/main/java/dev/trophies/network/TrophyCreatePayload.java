package dev.trophies.network;
import dev.trophies.TrophiesMod;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
public record TrophyCreatePayload(String title, String description, String rarity, int reward, String conditionMode,
 String event1, String target1, int goal1, String event2, String target2, int goal2) implements CustomPayload {
 public static final Id<TrophyCreatePayload> ID = new Id<>(Identifier.of(TrophiesMod.MOD_ID, "create_trophy"));
 public static final PacketCodec<RegistryByteBuf,TrophyCreatePayload> CODEC = PacketCodec.tuple(
 PacketCodecs.STRING,TrophyCreatePayload::title,PacketCodecs.STRING,TrophyCreatePayload::description,
 PacketCodecs.STRING,TrophyCreatePayload::rarity,PacketCodecs.VAR_INT,TrophyCreatePayload::reward,
 PacketCodecs.STRING,TrophyCreatePayload::conditionMode,PacketCodecs.STRING,TrophyCreatePayload::event1,
 PacketCodecs.STRING,TrophyCreatePayload::target1,PacketCodecs.VAR_INT,TrophyCreatePayload::goal1,
 PacketCodecs.STRING,TrophyCreatePayload::event2,PacketCodecs.STRING,TrophyCreatePayload::target2,
 PacketCodecs.VAR_INT,TrophyCreatePayload::goal2,TrophyCreatePayload::new);
 @Override public Id<? extends CustomPayload> getId(){return ID;}
}