package org.mewaxdev.eventsmp.event;

import java.util.*;

public class ScoreTracker {
    private final Map<UUID, Integer> scores = new LinkedHashMap<>();
    private final Map<UUID, Integer> kills  = new LinkedHashMap<>();
    private final Map<UUID, Integer> deaths = new LinkedHashMap<>();

    public void addScore(UUID uuid, int amount) {
        scores.merge(uuid, amount, Integer::sum);
    }

    public void removeScore(UUID uuid, int amount) {
        int current = scores.getOrDefault(uuid, 0);
        scores.put(uuid, Math.max(0, current - amount));
    }

    public void addKill(UUID uuid) {
        kills.merge(uuid, 1, Integer::sum);
    }

    public void addDeath(UUID uuid) {
        deaths.merge(uuid, 1, Integer::sum);
    }

    public int getScore(UUID uuid) { return scores.getOrDefault(uuid, 0); }
    public int getKills(UUID uuid) { return kills.getOrDefault(uuid, 0); }
    public int getDeaths(UUID uuid) { return deaths.getOrDefault(uuid, 0); }

    public List<Map.Entry<UUID, Integer>> getTopScores(int limit) {
        return scores.entrySet().stream()
            .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
            .limit(limit)
            .toList();
    }

    public List<Map.Entry<UUID, Integer>> getTopKills(int limit) {
        return kills.entrySet().stream()
            .sorted(Map.Entry.<UUID, Integer>comparingByValue().reversed())
            .limit(limit)
            .toList();
    }

    public void reset() { scores.clear(); kills.clear(); deaths.clear(); }
    public Set<UUID> getPlayers() { return scores.keySet(); }
}
