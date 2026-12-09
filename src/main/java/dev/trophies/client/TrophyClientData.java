package dev.trophies.client;

import com.google.gson.Gson;
import dev.trophies.progress.TrophySnapshot;

public final class TrophyClientData {
    private static final Gson GSON = new Gson();
    private static TrophySnapshot snapshot;

    private TrophyClientData() {}

    public static void accept(String json) {
        try {
            snapshot = GSON.fromJson(json, TrophySnapshot.class);
        } catch (Exception ignored) {
            snapshot = null;
        }
    }

    public static TrophySnapshot get() {
        return snapshot;
    }
}
