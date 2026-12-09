package dev.trophies.client;
public record Trophy(String id, String title, String description, Rarity rarity, int reward, boolean unlocked) {
 public enum Rarity { BRONZE, SILVER, GOLD, PLATINUM }
}
