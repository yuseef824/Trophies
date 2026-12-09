package dev.trophies;

import dev.trophies.network.TrophyNetwork;
import dev.trophies.progress.TrophyProgressManager;
import dev.trophies.progress.TrophySettings;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.registry.Registries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TrophiesMod implements ModInitializer {
    public static final String MOD_ID = "trophies";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        TrophySettings.load();
        TrophyNetwork.registerCommon();
        TrophyProgressManager progress = TrophyProgressManager.INSTANCE;
        ServerLifecycleEvents.SERVER_STARTED.register(progress::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(progress::save);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            progress.recordEvent(handler.player, "world_join", "any");
            progress.sync(handler.player);
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayerEntity serverPlayer) {
                Identifier blockId = Registries.BLOCK.getId(state.getBlock());
                progress.recordEvent(serverPlayer, "block_break", blockId.toString());
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (damageSource.getAttacker() instanceof ServerPlayerEntity player) {
                Identifier entityId = Registries.ENTITY_TYPE.getId(entity.getType());
                progress.recordEvent(player, "entity_kill", entityId.toString());
            }
        });
        LOGGER.info("Trophies initialized. Server-authoritative progress and networking registered.");
    }
}
