package dev.trophies.network;

import dev.trophies.progress.TrophyProgressManager;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

public final class TrophyNetwork {
    private TrophyNetwork() {}

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(TrophySyncPayload.ID, TrophySyncPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(TrophyUnlockPayload.ID, TrophyUnlockPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(TrophyClaimPayload.ID, TrophyClaimPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(TrophyClaimPayload.ID, (payload, context) ->
                TrophyProgressManager.INSTANCE.claim(context.player(), payload.trophyId()));
    }
}
