package org.mewaxdev.eventsmp.event;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.mewaxdev.eventsmp.EventSMPPlugin;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public abstract class AbstractEvent {
	@Getter
	protected final String id;
	@Getter
	protected final EventType type;
	@Getter
	protected final EventZone zone;
	@Getter
	protected final EventSession session;
	protected final EventSMPPlugin plugin;

	public int durationSeconds;
	public int elapsed = 0;
	protected ScheduledTask tickTask;

	@Setter
	public List<String> rewardCommands;

	public AbstractEvent(String id, EventType type, EventZone zone, EventSMPPlugin plugin) {
		this.id = id;
		this.type = type;
		this.zone = zone;
		this.session = new EventSession();
		this.plugin = plugin;
		this.durationSeconds = 600;
	}

	public void start() {
		if (session.getState() == EventSession.State.RUNNING) return;
		session.setState(EventSession.State.RUNNING);
		elapsed = 0;
		session.getScoreTracker().reset();

		onStart();
		broadcastAnnouncement();

		tickTask = plugin.getServer().getGlobalRegionScheduler().runAtFixedRate(plugin, t -> {
			elapsed++;
			if (elapsed >= durationSeconds) {
				finish();
				return;
			}
			tick();
		}, 20L, 20L);
	}

	public void stop() {
		internalStop();
		broadcast(plugin.getLangManager().get("event.stopped", getDisplayName()));
	}

	public void finish() {
		internalStop();
		onFinish();
		giveRewards();
	}

	private void internalStop() {
		if (tickTask != null) {
			tickTask.cancel();
			tickTask = null;
		}
		session.setState(EventSession.State.FINISHED);
		onStop();
	}

	public boolean join(Player player) {
		if (session.getState() != EventSession.State.RUNNING) {
			player.sendMessage(plugin.getLangManager().get("event.join.not_running"));
			return false;
		}
		if (session.isFull()) {
			player.sendMessage(plugin.getLangManager()
					.get("event.join.full", session.getPlayerCount(), EventSession.MAX_PLAYERS));
			return false;
		}
		if (session.isParticipant(player)) {
			player.sendMessage(plugin.getLangManager().get("event.join.already"));
			return false;
		}
		session.join(player);
		onPlayerJoin(player);
		broadcast(plugin.getLangManager()
				.get("event.player_join", player.getName(), getDisplayName(), session.getPlayerCount(),
						EventSession.MAX_PLAYERS));
		return true;
	}

	public void leave(Player player) {
		session.leave(player);
		onPlayerLeave(player);
		player.sendMessage(plugin.getLangManager().get("event.leave"));
	}

	public void cancel() {
		if (!isRunning()) return;

		for (UUID uuid : session.getPlayers()) {
			Player p = Bukkit.getPlayer(uuid);
			if (p != null) leave(p);
		}

		internalStop();
		broadcast(plugin.getLangManager().get("event.cancelled", getDisplayName()));
	}

	public void forceEnd(int seconds) {
		if (!isRunning()) return;

		this.elapsed = Math.max(0, durationSeconds - seconds);
	}

	private void broadcastAnnouncement() {
		String header = plugin.getLangManager()
				.get("event.announcement", getDisplayName(), session.getPlayerCount(),
						EventSession.MAX_PLAYERS);
		String buttonLabel = plugin.getLangManager().get("event.join.button");
		Component msg = Component.text().append(Component.text(header)).append(Component.newline())
				.append(Component.text("  "))
				.append(Component.text(buttonLabel).color(NamedTextColor.GREEN).decorate(TextDecoration.BOLD)
						.clickEvent(ClickEvent.runCommand("/event join " + id))).build();
		Bukkit.getServer().broadcast(msg);
	}

	protected void broadcastTopList(List<Map.Entry<UUID, Integer>> top, String unit) {
		broadcast(plugin.getLangManager().get("event.result.top"));
		for (int i = 0; i < top.size(); i++) {
			UUID uid = top.get(i).getKey();
			Player p = Bukkit.getPlayer(uid);
			String name = p != null ? p.getName() : Bukkit.getOfflinePlayer(uid).getName();
			broadcast(plugin.getLangManager()
					.get("event.result.line", i + 1, name, top.get(i).getValue(), unit));
		}
	}

	protected abstract void onStart();

	protected abstract void onStop();

	protected abstract void onFinish();

	protected abstract void tick();

	protected abstract void onPlayerJoin(Player player);

	protected abstract void onPlayerLeave(Player player);

	public abstract String getDisplayName();

	protected void giveRewards() {
		if (rewardCommands == null || rewardCommands.isEmpty()) return;
		UUID winner = getWinner();
		if (winner == null) return;
		Player winnerPlayer = Bukkit.getPlayer(winner);
		if (winnerPlayer == null) return;

		plugin.getServer().getGlobalRegionScheduler().run(plugin, t -> {
			for (String cmd : rewardCommands) {
				String parsed = cmd.replace("%player%", winnerPlayer.getName()).replace("%event%", id);
				Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsed);
			}
		});
	}

	protected UUID getWinner() {
		return session.getScoreTracker().getTopScores(1).stream().findFirst().map(e -> e.getKey())
				.orElse(null);
	}

	protected void broadcast(String msg) {
		Bukkit.broadcastMessage(msg);
	}

	public boolean isRunning() {
		return session.getState() == EventSession.State.RUNNING;
	}

	public void setDuration(int seconds) {
		this.durationSeconds = seconds;
	}

	protected String formatTimer(int seconds) {
		int m = seconds / 60;
		int s = seconds % 60;
		return String.format("%dm %02ds", m, s);
	}
}
