package dev.trophies.client;

import dev.trophies.TrophiesMod;
import dev.trophies.network.TrophySyncPayload;
import dev.trophies.network.TrophyUnlockPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public final class TrophiesClient implements ClientModInitializer {
    private static KeyBinding openTrophies;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(TrophySyncPayload.ID,
                (payload, context) -> TrophyClientData.accept(payload.json()));
        ClientPlayNetworking.registerGlobalReceiver(TrophyUnlockPayload.ID,
                (payload, context) -> TrophyToast.show(payload.title(), payload.description(), payload.rarity()));

        TrophyToast.register();

        openTrophies = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.trophies.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_P,
                "key.categories.misc"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openTrophies.wasPressed()) {
                if (client.player != null) client.setScreen(new TrophiesScreen());
            }
        });
        TrophiesMod.LOGGER.info("Trophies client controls, sync, and unlock toast registered.");
    }
}
