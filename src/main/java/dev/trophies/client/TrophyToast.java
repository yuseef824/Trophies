package dev.trophies.client;

import dev.trophies.TrophiesMod;
import net.fabricmc.fabric.api.client.rendering.v1.HudLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.IdentifiedLayer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

import java.util.ArrayDeque;
import java.util.Queue;

public final class TrophyToast {
    private static final long DISPLAY_TIME = 4200L;
    private static final int WIDTH = 260;
    private static final int HEIGHT = 58;
    private static final Queue<Entry> QUEUE = new ArrayDeque<>();
    private static Entry active;
    private static long shownAt;

    private TrophyToast() {}

    public static void register() {
        HudLayerRegistrationCallback.EVENT.register(layeredDrawer ->
                layeredDrawer.attachLayerBefore(
                        IdentifiedLayer.CHAT,
                        Identifier.of(TrophiesMod.MOD_ID, "trophy_unlock_toast"),
                        TrophyToast::render
                ));
    }

    public static void show(String title, String description, String rarity) {
        QUEUE.add(new Entry(
                safe(title, "Trophy"),
                safe(description, ""),
                safe(rarity, "BRONZE")
        ));
    }

    private static String safe(String value, String fallback) {
        return value == null ? fallback : value;
    }

    private static void render(DrawContext context, RenderTickCounter tickCounter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden) return;

        long now = System.currentTimeMillis();
        if (active == null && !QUEUE.isEmpty()) {
            active = QUEUE.poll();
            shownAt = now;
            client.player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.85F, 1.0F);
        }
        if (active == null) return;

        long elapsed = now - shownAt;
        if (elapsed >= DISPLAY_TIME) {
            active = null;
            return;
        }

        float entrance = Math.min(1.0F, elapsed / 320.0F);
        float exit = elapsed > DISPLAY_TIME - 320L
                ? Math.max(0.0F, (DISPLAY_TIME - elapsed) / 320.0F) : 1.0F;
        float progress = Math.min(entrance, exit);
        int x = context.getScaledWindowWidth() - WIDTH - 12 + Math.round((1.0F - progress) * (WIDTH + 12));
        int y = 12;

        int accent = switch (active.rarity.toUpperCase()) {
            case "SILVER" -> 0xFFC9D3DF;
            case "GOLD" -> 0xFFFFD45A;
            case "PLATINUM" -> 0xFF77E1E8;
            default -> 0xFFB77A45;
        };

        context.fill(x, y, x + WIDTH, y + HEIGHT, 0xF0181D28);
        context.fill(x, y, x + 4, y + HEIGHT, accent);
        context.fill(x + 10, y + 9, x + 43, y + 42, 0xFF30394A);
        context.drawCenteredTextWithShadow(client.textRenderer, "★", x + 26, y + 18, accent);
        context.drawTextWithShadow(client.textRenderer, "TROPHY UNLOCKED", x + 51, y + 7, 0xFFFFD76A);

        String title = client.textRenderer.trimToWidth(active.title, WIDTH - 62);
        String description = client.textRenderer.trimToWidth(active.description, WIDTH - 62);
        context.drawTextWithShadow(client.textRenderer, title, x + 51, y + 21, 0xFFFFFFFF);
        if (!description.isEmpty()) {
            context.drawText(client.textRenderer, description, x + 51, y + 37, 0xFFB9C2D0, false);
        }
    }

    private record Entry(String title, String description, String rarity) {}
}
