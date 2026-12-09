package dev.trophies.progress;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.trophies.TrophiesMod;
import dev.trophies.network.TrophySyncPayload;
import dev.trophies.network.TrophyUnlockPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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
        try (var stream = TrophiesMod.class.getResourceAsStream("/data/trophies/trophies.json")) {
            if (stream == null) throw new IOException("Missing /data/trophies/trophies.json");
            try (Reader reader = new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)) {
                TrophyDefinition[] loaded = GSON.fromJson(reader, TrophyDefinition[].class);
                if (loaded != null) {
                    definitions.clear();
                    definitions.addAll(List.of(loaded));
                }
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
            if (trophy.id == null || !TrophySettings.isEnabled(trophy.id) || data.unlocked.contains(trophy.id)) continue;

            if (trophy.conditions != null && !trophy.conditions.isEmpty()) {
                for (int i = 0; i < trophy.conditions.size(); i++) {
                    TrophyCondition condition = trophy.conditions.get(i);
                    if (condition != null && condition.event != null && condition.target != null
                            && condition.event.equals(event) && targetMatches(condition.target, target)) {
                        String key = trophy.id + ":" + i;
                        data.counters.put(key, data.counters.getOrDefault(key, 0) + 1);
                        changed = true;
                    }
                }
                boolean unlocked = "OR".equalsIgnoreCase(trophy.conditionMode)
                        ? anyConditionComplete(trophy, data)
                        : allConditionsComplete(trophy, data);
                if (unlocked) unlock(player, trophy, data);
            } else if (trophy.event != null && trophy.target != null
                    && trophy.event.equals(event) && targetMatches(trophy.target, target)) {
                int count = data.counters.getOrDefault(trophy.id, 0) + 1;
                data.counters.put(trophy.id, count);
                changed = true;
                if (count >= Math.max(1, trophy.goal)) unlock(player, trophy, data);
            }
        }

        if (changed && player.getServer() != null) {
            save(player.getServer());
            sync(player);
        }
    }

    public void sync(ServerPlayerEntity player) {
        PlayerTrophyProgress progress = players.computeIfAbsent(player.getUuidAsString(), ignored -> new PlayerTrophyProgress());
        String json = GSON.toJson(new TrophySnapshot(definitions, progress));
        ServerPlayNetworking.send(player, new TrophySyncPayload(json));
    }

    public void claim(ServerPlayerEntity player, String trophyId) {
        PlayerTrophyProgress data = players.computeIfAbsent(player.getUuidAsString(), ignored -> new PlayerTrophyProgress());
        TrophyDefinition definition = definitions.stream()
                .filter(t -> trophyId.equals(t.id)).findFirst().orElse(null);
        if (definition == null || !TrophySettings.isEnabled(trophyId)
                || !data.unlocked.contains(trophyId) || !data.claimed.add(trophyId)) {
            sync(player);
            return;
        }
        player.addExperience(Math.max(0, definition.reward));
        save(player.getServer());
        player.sendMessage(Text.literal("§aReward claimed: +" + definition.reward + " XP"), false);
        sync(player);
    }

    private boolean allConditionsComplete(TrophyDefinition trophy, PlayerTrophyProgress data) {
        for (int i = 0; i < trophy.conditions.size(); i++) {
            TrophyCondition condition = trophy.conditions.get(i);
            if (condition == null || data.counters.getOrDefault(trophy.id + ":" + i, 0) < Math.max(1, condition.goal)) return false;
        }
        return true;
    }

    private boolean anyConditionComplete(TrophyDefinition trophy, PlayerTrophyProgress data) {
        for (int i = 0; i < trophy.conditions.size(); i++) {
            TrophyCondition condition = trophy.conditions.get(i);
            if (condition != null && data.counters.getOrDefault(trophy.id + ":" + i, 0) >= Math.max(1, condition.goal)) return true;
        }
        return false;
    }

    private void unlock(ServerPlayerEntity player, TrophyDefinition trophy, PlayerTrophyProgress data) {
        if (!data.unlocked.add(trophy.id)) return;
        player.sendMessage(Text.literal("§6🏆 Trophy unlocked: §f" + trophy.title), false);
        player.sendMessage(Text.literal("§7" + trophy.description), false);
        ServerPlayNetworking.send(player, new TrophyUnlockPayload(
                trophy.title == null ? trophy.id : trophy.title,
                trophy.description == null ? "" : trophy.description,
                trophy.rarity == null ? "BRONZE" : trophy.rarity
        ));
        TrophiesMod.LOGGER.info("Player {} unlocked trophy {}.", player.getName().getString(), trophy.id);
    }

    private boolean targetMatches(String required, String actual) {
        if ("any".equals(required)) return true;
        if ("any_log".equals(required)) return actual.endsWith("_log") || actual.endsWith("_wood") || actual.endsWith("_stem") || actual.endsWith("_hyphae");
        if ("any_ore".equals(required)) return actual.endsWith("_ore");
        return required.equals(actual);
    }
}
