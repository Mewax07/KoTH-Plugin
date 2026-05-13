package org.mewaxdev.eventsmp.event;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.entity.Player;

import java.util.*;

public class EventSession {
    public static final int MAX_PLAYERS = 50;

    public enum State { WAITING, RUNNING, FINISHED }

    @Setter
    @Getter
    private State state = State.WAITING;
    private final Set<UUID> players = new LinkedHashSet<>();
    private final Set<UUID> spectators = new LinkedHashSet<>();
    @Getter
    private final ScoreTracker scoreTracker = new ScoreTracker();

    public boolean join(Player player) {
        if (players.size() >= MAX_PLAYERS) return false;
        if (state != State.WAITING && state != State.RUNNING) return false;
        return players.add(player.getUniqueId());
    }

    public void leave(Player player) {
        players.remove(player.getUniqueId());
        scoreTracker.getPlayers().remove(player.getUniqueId());
    }

    public void addSpectator(Player player) { spectators.add(player.getUniqueId()); }
    public void removeSpectator(Player player) { spectators.remove(player.getUniqueId()); }

    public boolean isParticipant(Player player) { return players.contains(player.getUniqueId()); }
    public boolean isSpectator(Player player) { return spectators.contains(player.getUniqueId()); }
    public boolean isFull() { return players.size() >= MAX_PLAYERS; }

	public Set<UUID> getPlayers() { return Collections.unmodifiableSet(players); }

	public int getPlayerCount() { return players.size(); }
}