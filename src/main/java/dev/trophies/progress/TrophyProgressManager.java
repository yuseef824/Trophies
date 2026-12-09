package dev.trophies.progress;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.trophies.TrophiesMod;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class TrophyProgressManager {
    public static final TrophyProgressManager INSTANCE = new TrophyProgressManager();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type PROGRESS_TYPE = new TypeToken<Map<String, PlayerTrophyProgress>>() {}.getType();

    private final List<TrophyDefinition> definitions = new ArrayList<>();
    private final Map<String, PlayerTrophyProgress> players = new HashMap<>();
    private Path progressFile;

    private TrophyProgressManager() {
        loadDefinitions();
    }

    private void loadDefinitions() {
        try (Reader reader = new java.io.InputStreamReader(
                TrophiesMod.class.getResourceAsStream("/data/trophies/trophies.json"),
                java.nio.charset.StandardCharsets.UTF_8)) {
            TrophyDefinition[] loaded = GSON.fromJson(reader, TrophyDefinition[].class);
            if (loaded != null) {
                definitions.clear();
                definitions.addAll(List.of(loaded));
            }
            TrophiesMod.LOGGER.info("Loaded {} trophy definitions.", definitions.size());
        } catch (Exception exception) {
            TrophiesMod.LOGGER.error("Could not load built-in trophy definitions.", exception);
        }
    }

    public void load(MinecraftServer server) {
        progressFile = server.getSavePath(WorldSavePath.ROOT).resolve("trophies").resolve("progress.json");
        players.clear();
        try {
            Files.createDirectories(progressFile.getParent());
            if (Files.exists(progressFile)) {
                try (Reader reader = Files.newBufferedReader(progressFile)) {
                    Map<String, PlayerTrophyProgress> loaded = GSON.fromJson(reader, PROGRESS_TYPE);
                    if (loaded != null) players.putAll(loaded);
                }
            }
            TrophiesMod.LOGGER.info("Loaded trophy progress for {} players.", players.size());
        } catch (Exception exception) {
            TrophiesMod.LOGGER.error("Could not load this world's trophy progress.", exception);
        }
    }

    public void save(MinecraftServer server) {
        if (progressFile == null) return;
        try {
            Files.createDirectories(progressFile.getParent());
            try (Writer writer = Files.newBufferedWriter(progressFile)) {
                GSON.toJson(players, PROGRESS_TYPE, writer);
            }
        } catch (IOException exception) {
            TrophiesMod.LOGGER.error("Could not save trophy progress.", exception);
        }
    }

    public void recordEvent(ServerPlayerEntity player, String event, String target) {
        PlayerTrophyProgress data = players.computeIfAbsent(player.getUuidAsString(), ignored -> new PlayerTrophyProgress());
        boolean changed = false;

        for (TrophyDefinition trophy : definitions) {
            if (trophy.id == null || trophy.event == null || trophy.target == null) continue;
            if (!trophy.event.equals(event) || !targetMatches(trophy.target, target)) continue;
            if (data.unlocked.contains(trophy.id)) continue;

            String counterKey = trophy.id;
            int count = data.counters.getOrDefault(counterKey, 0) + 1;
            data.counters.put(counterKey, count);
            changed = true;

            int goal = Math.max(1, trophy.goal);
            if (count >= goal) {
                data.unlocked.add(trophy.id);
                player.sendMessage(Text.literal("§6🏆 Trophy unlocked: §f" + trophy.title), false);
                player.sendMessage(Text.literal("§7" + trophy.description), false);
                TrophiesMod.LOGGER.info("Player {} unlocked trophy {}.", player.getName().getString(), trophy.id);
            }
        }

        if (changed && player.getServer() != null) save(player.getServer());
    }

    private boolean targetMatches(String required, String actual) {
        if ("any".equals(required)) return true;
        if ("any_log".equals(required)) {
            return actual.endsWith("_log") || actual.endsWith("_wood") || actual.endsWith("_stem") || actual.endsWith("_hyphae");
        }
        if ("any_ore".equals(required)) return actual.endsWith("_ore");
        return required.equals(actual);
    }
}
