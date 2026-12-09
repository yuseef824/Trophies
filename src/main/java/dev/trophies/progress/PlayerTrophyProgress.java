package dev.trophies.progress;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class PlayerTrophyProgress {
    public Map<String, Integer> counters = new HashMap<>();
    public Set<String> unlocked = new HashSet<>();
    public Set<String> claimed = new HashSet<>();
}
