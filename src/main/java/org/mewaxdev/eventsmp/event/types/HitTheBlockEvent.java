package org.mewaxdev.eventsmp.event.types;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.EventType;
import org.mewaxdev.eventsmp.event.EventZone;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class HitTheBlockEvent extends AbstractEvent {

	private static final long HIT_COOLDOWN_MS = 500L;

	private ArmorStand target;
	private TextDisplay hologram;
	private boolean zoneBuilt = false;
	private Location zoneCenter;
	private final Map<UUID, Long> lastHit = new HashMap<>();

	public HitTheBlockEvent(String id, EventZone zone, EventSMPPlugin plugin) {
		super(id, EventType.HIT_THE_BLOCK, zone, plugin);
	}

	@Override
	protected void onStart() {
		zoneCenter = zone.getCenter();
		buildZone();
	}

	@Override
	protected void onStop() {
		removeTarget();
		removeHologram();
		removeZone();
	}

	@Override
	protected void onFinish() {
		removeTarget();
		removeHologram();
		removeZone();

		List<Map.Entry<UUID, Integer>> top = session.getScoreTracker().getTopScores(10);

		broadcast(plugin.getLangManager().get("event.hitblock.result.title"));
		UUID winner = getWinner();
		if (winner != null) {
			Player p = Bukkit.getPlayer(winner);
			String name = p != null ? p.getName() : Bukkit.getOfflinePlayer(winner).getName();
			broadcast(plugin.getLangManager()
					.get("event.hitblock.result.winner", name, session.getScoreTracker().getScore(winner)));
		}

		broadcastTopList(top, plugin.getLangManager().get("event.hitblock.unit"));
	}

	@Override
	protected void tick() {
		int remaining = durationSeconds - elapsed;
		String timer = formatTimer(remaining);

		for (UUID uid : session.getPlayers()) {
			Player p = Bukkit.getPlayer(uid);
			if (p == null) continue;
			int myScore = session.getScoreTracker().getScore(uid);
			p.sendActionBar(plugin.getLangManager()
					.get("event.hitblock.actionbar", timer, session.getPlayerCount(), myScore));
		}

		updateHologram();
	}

	public void onHit(Player player) {
		if (!session.isParticipant(player)) return;

		long now = System.currentTimeMillis();
		long last = lastHit.getOrDefault(player.getUniqueId(), 0L);

		if (now - last < HIT_COOLDOWN_MS) return;
		lastHit.put(player.getUniqueId(), now);

		session.getScoreTracker().addScore(player.getUniqueId(), 1);

		if (target != null && !target.isDead()) {
			target.getWorld()
					.spawnParticle(org.bukkit.Particle.CRIT, target.getLocation().add(0, 1.5, 0), 5, 0.2, 0.2,
							0.2, 0);
		}

		updateHologram();
	}

	@Override
	protected void onPlayerJoin(Player player) {
		player.teleportAsync(zoneCenter != null ? zoneCenter.clone().add(0, 1, 0) : zone.getCenter());
		player.sendMessage(plugin.getLangManager().get("event.hitblock.join_msg"));
	}

	@Override
	protected void onPlayerLeave(Player player) {
		lastHit.remove(player.getUniqueId());
	}

	@Override
	public String getDisplayName() {
		return "Hit The Block " + id;
	}

	public Entity getTarget() {
		return target;
	}

	private void buildZone() {
		Location center = zone.getCenter();
		World w = center.getWorld();
		if (w == null) return;

		int cx = center.getBlockX();
		int cy = center.getBlockY();
		int cz = center.getBlockZ();

		plugin.getServer().getRegionScheduler().run(plugin, center, t -> {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
						w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.BLUE_CONCRETE);
					}
				}
			}

			Location standLoc = new Location(w, cx + 0.5, cy, cz + 0.5);
			target = (ArmorStand) w.spawnEntity(standLoc, EntityType.ARMOR_STAND);
			target.setGravity(false);
			target.setInvulnerable(false);
			target.setVisible(false);
			target.setArms(false);
			target.setBasePlate(false);
			target.getEquipment().setHelmet(new ItemStack(Material.DIAMOND_BLOCK));
			target.setCustomNameVisible(false);

			Location holoLoc = new Location(w, cx + 0.5, cy + 3.5, cz + 0.5);
			hologram = (TextDisplay) w.spawnEntity(holoLoc, EntityType.TEXT_DISPLAY);
			hologram.setBillboard(Display.Billboard.CENTER);
			hologram.setDefaultBackground(false);
			hologram.setGravity(false);
			hologram.setPersistent(false);

			zoneBuilt = true;
			updateHologram();
		});
	}

	private void updateHologram() {
		if (hologram == null || hologram.isDead()) return;
		List<Map.Entry<UUID, Integer>> top = session.getScoreTracker().getTopScores(3);
		String[] names = new String[3];
		int[] hits = new int[3];
		for (int i = 0; i < 3; i++) {
			if (i < top.size()) {
				Player p = Bukkit.getPlayer(top.get(i).getKey());
				names[i] = p != null ? p.getName() : Bukkit.getOfflinePlayer(top.get(i).getKey()).getName();
				hits[i] = top.get(i).getValue();
			} else {
				names[i] = "---";
				hits[i] = 0;
			}
		}
		String text = plugin.getLangManager()
				.get("event.hitblock.hologram", names[0], hits[0], names[1], hits[1], names[2], hits[2]);
		Location holoLoc = hologram.getLocation();
		plugin.getServer().getRegionScheduler().run(plugin, holoLoc, t -> {
			if (hologram != null && !hologram.isDead()) {
				hologram.text(LegacyComponentSerializer.legacySection().deserialize(text));
			}
		});
	}

	private void removeTarget() {
		if (target == null) return;

		Location loc = target.getLocation();

		plugin.getServer().getRegionScheduler().run(plugin, loc, t -> {
			if (target != null && !target.isDead()) {
				target.remove();
			}
			target = null;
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

	private void removeZone() {
		if (!zoneBuilt || zoneCenter == null) return;
		World w = zoneCenter.getWorld();
		if (w == null) return;
		int cx = zoneCenter.getBlockX();
		int cy = zoneCenter.getBlockY();
		int cz = zoneCenter.getBlockZ();

		plugin.getServer().getRegionScheduler().run(plugin, zoneCenter, t -> {
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					if (Math.abs(dx) == 2 || Math.abs(dz) == 2) {
						w.getBlockAt(cx + dx, cy - 1, cz + dz).setType(Material.AIR);
					}
				}
			}
			zoneBuilt = false;
		});
	}
}
