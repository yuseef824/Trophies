package dev.trophies.progress;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.trophies.TrophiesMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

public final class TrophySettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("trophies/settings.json");
    private static Data data = new Data();

    private TrophySettings() {}

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader reader = Files.newBufferedReader(FILE)) {
                    Data loaded = GSON.fromJson(reader, Data.class);
                    if (loaded != null) data = loaded;
                }
            }
            if (data.disabledTrophies == null) data.disabledTrophies = new HashSet<>();
        } catch (Exception exception) {
            TrophiesMod.LOGGER.error("Could not load trophy settings.", exception);
            data = new Data();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(data, writer);
            }
        } catch (Exception exception) {
            TrophiesMod.LOGGER.error("Could not save trophy settings.", exception);
        }
    }

    public static boolean isEnabled(String id) {
        return !data.disabledAll && !data.disabledTrophies.contains(id);
    }

    public static boolean isDisabledAll() {
        return data.disabledAll;
    }

    public static void toggleAll() {
        data.disabledAll = !data.disabledAll;
        save();
    }

    public static boolean isDisabled(String id) {
        return data.disabledTrophies.contains(id);
    }

    public static void toggle(String id) {
        if (!data.disabledTrophies.add(id)) data.disabledTrophies.remove(id);
        save();
    }

    private static final class Data {
        boolean disabledAll = false;
        Set<String> disabledTrophies = new HashSet<>();
    }
}
