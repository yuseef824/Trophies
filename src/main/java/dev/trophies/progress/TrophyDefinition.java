package dev.trophies.progress;

import java.util.List;

public final class TrophyDefinition {
    public String id;
    public String title;
    public String description;
    public String rarity;
    public int reward;
    public String event;
    public String target;
    public int goal = 1;
    public String conditionMode = "AND";
    public List<TrophyCondition> conditions;
}
