package dev.trophies.progress;

import java.util.List;

public final class TrophySnapshot {
    public List<TrophyDefinition> trophies;
    public PlayerTrophyProgress progress;

    public TrophySnapshot(List<TrophyDefinition> trophies, PlayerTrophyProgress progress) {
        this.trophies = trophies;
        this.progress = progress;
    }
}
