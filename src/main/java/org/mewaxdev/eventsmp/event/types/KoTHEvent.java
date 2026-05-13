package org.mewaxdev.eventsmp.event.types;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.EventType;
import org.mewaxdev.eventsmp.event.EventZone;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class KoTHEvent extends AbstractEvent {

	private Location arenaCenter;
	private TextDisplay hologram;
	private boolean arenaBuilt = false;
	private UUID capturingPlayer = null;

	public KoTHEvent(String id, EventZone zone, EventSMPPlugin plugin) {
		super(id, EventType.KOTH, zone, plugin);
	}

	@Override
	protected void onStart() {
		capturingPlayer = null;
		arenaCenter = zone.getCenter();
		buildArena();
	}

	@Override
	protected void onStop() {
		removeArena();
		removeHologram();
	}

	@Override
	protected void onFinish() {
		removeArena();
		removeHologram();

		List<Map.Entry<UUID, Integer>> top = session.getScoreTracker().getTopScores(10);

		broadcast(plugin.getLangManager().get("event.koth.result.title"));
		UUID winner = getWinner();
		if (winner != null) {
			Player p = Bukkit.getPlayer(winner);
			String name = p != null ? p.getName() : Bukkit.getOfflinePlayer(winner).getName();
			broadcast(plugin.getLangManager()
					.get("event.koth.result.winner", name, session.getScoreTracker().getScore(winner)));
		}

		broadcastTopList(top, plugin.getLangManager().get("event.koth.unit"));
	}

	@Override
	protected void tick() {
		Player inZone = null;
		int count = 0;

		for (UUID uid : session.getPlayers()) {
			Player p = Bukkit.getPlayer(uid);
			if (p != null && isInCaptureZone(p.getLocation())) {
				inZone = p;
				count++;
				if (count > 1) {
					inZone = null;
					break;
				}
			}
		}

		int remaining = durationSeconds - elapsed;
		String timer = formatTimer(remaining);

		for (UUID uid : session.getPlayers()) {
			Player p = Bukkit.getPlayer(uid);
			if (p == null) continue;
			int myScore = session.getScoreTracker().getScore(uid);
			p.sendActionBar(plugin.getLangManager()
					.get("event.koth.actionbar", timer, session.getPlayerCount(), myScore));
		}

		if (inZone != null) {
			capturingPlayer = inZone.getUniqueId();
			session.getScoreTracker().addScore(capturingPlayer, 1);
		} else if (count == 0) {
			capturingPlayer = null;
		} else {
			capturingPlayer = null;
		}

		updateHologram();
	}

	@Override
	protected void onPlayerJoin(Player player) {
		player.teleportAsync(arenaCenter != null ? arenaCenter.clone().add(0, 1, 0) : zone.getCenter());
		player.sendMessage(plugin.getLangManager().get("event.koth.join_msg"));
	}

	@Override
	protected void onPlayerLeave(Player player) {
	}

	@Override
	public String getDisplayName() {
		return "KoTH " + id;
	}

	public void onPlayerDeath(Player player) {
		if (!session.isParticipant(player)) return;
		session.getScoreTracker().addDeath(player.getUniqueId());
		session.getScoreTracker().removeScore(player.getUniqueId(), 10);
		player.sendMessage(plugin.getLangManager().get("event.koth.death_penalty"));
	}

	private boolean isInCaptureZone(Location loc) {
		if (arenaCenter == null || loc.getWorld() == null) return false;
		if (!loc.getWorld().equals(arenaCenter.getWorld())) return false;
		return Math.abs(loc.getBlockX() - arenaCenter.getBlockX()) <= 2 &&
				Math.abs(loc.getBlockZ() - arenaCenter.getBlockZ()) <= 2;
	}

	private void buildArena() {
		Location center = zone.getCenter();
		World w = center.getWorld();
		if (w == null) return;

		int cx = center.getBlockX();
		int cy = center.getBlockY();
		int cz = center.getBlockZ();

		plugin.getServer().getRegionScheduler().run(plugin, center, t -> {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.RED_CONCRETE);
				}
			}

			int[][] corners = {{-2, -2}, {-2, 2}, {2, -2}, {2, 2}};
			for (int[] c : corners) {
				w.getBlockAt(cx + c[0], cy, cz + c[1]).setType(Material.OAK_LOG);
				w.getBlockAt(cx + c[0], cy + 1, cz + c[1]).setType(Material.OAK_LOG);
			}

			arenaBuilt = true;
			spawnHologram(w, cx, cy, cz);
		});
	}

	private void spawnHologram(World w, int cx, int cy, int cz) {
		Location holoLoc = new Location(w, cx + 0.5, cy + 3.5, cz + 0.5);
		hologram = (TextDisplay) w.spawnEntity(holoLoc, EntityType.TEXT_DISPLAY);
		hologram.setBillboard(Display.Billboard.CENTER);
		hologram.setDefaultBackground(false);
		hologram.setGravity(false);
		hologram.setPersistent(false);
		updateHologram();
	}

	private void updateHologram() {
		if (hologram == null || hologram.isDead()) return;
		List<Map.Entry<UUID, Integer>> top = session.getScoreTracker().getTopScores(3);
		String[] names = new String[3];
		int[] pts = new int[3];
		for (int i = 0; i < 3; i++) {
			if (i < top.size()) {
				Player p = Bukkit.getPlayer(top.get(i).getKey());
				names[i] = p != null ? p.getName() : Bukkit.getOfflinePlayer(top.get(i).getKey()).getName();
				pts[i] = top.get(i).getValue();
			} else {
				names[i] = "---";
				pts[i] = 0;
			}
		}
		String text = plugin.getLangManager()
				.get("event.koth.hologram", names[0], pts[0], names[1], pts[1], names[2], pts[2]);
		Location holoLoc = hologram.getLocation();
		plugin.getServer().getRegionScheduler().run(plugin, holoLoc, t -> {
			if (hologram != null && !hologram.isDead()) {
				hologram.text(LegacyComponentSerializer.legacySection().deserialize(text));
			}
		});
	}

	private void removeArena() {
		if (!arenaBuilt || arenaCenter == null) return;
		World w = arenaCenter.getWorld();
		if (w == null) return;
		int cx = arenaCenter.getBlockX();
		int cy = arenaCenter.getBlockY();
		int cz = arenaCenter.getBlockZ();

		plugin.getServer().getRegionScheduler().run(plugin, arenaCenter, t -> {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.AIR);
					w.getBlockAt(cx + dx, cy, cz + dz).setType(Material.AIR);
					w.getBlockAt(cx + dx, cy + 1, cz + dz).setType(Material.AIR);
				}
			}
			arenaBuilt = false;
		});
	}

	private void removeHologram() {
		if (hologram == null) return;

		Location loc = hologram.getLocation();

		plugin.getServer().getRegionScheduler().run(plugin, loc, t -> {
			if (hologram != null && !hologram.isDead()) {
				hologram.remove();
			}
			hologram = null;
		});
	}
}
