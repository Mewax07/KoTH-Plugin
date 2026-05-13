package org.mewaxdev.eventsmp.listener;

import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.types.CrystalFFAEvent;
import org.mewaxdev.eventsmp.event.types.HitTheBlockEvent;
import org.mewaxdev.eventsmp.event.types.KoTHEvent;
import org.mewaxdev.eventsmp.event.types.SwordFFAEvent;
import org.mewaxdev.eventsmp.manager.EventManager;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class EventListener implements Listener {
	private final EventSMPPlugin plugin;
	private final EventManager manager;
	private final Map<UUID, PendingRespawn> pendingRespawns = new ConcurrentHashMap<>();

	private record PendingRespawn(AbstractEvent event, boolean giveKit) {
	}

	public EventListener(EventSMPPlugin plugin, EventManager manager) {
		this.plugin = plugin;
		this.manager = manager;
	}

	@EventHandler
	public void onArmorStandHit(EntityDamageByEntityEvent event) {
		if (!(event.getDamager() instanceof Player player)) return;
		if (!(event.getEntity() instanceof ArmorStand)) return;

		for (AbstractEvent active : manager.getActiveEvents()) {
			if (active instanceof HitTheBlockEvent htb) {
				if (event.getEntity().equals(htb.getTarget())) {
					event.setCancelled(true);
					htb.onHit(player);
					return;
				}
			}
		}
	}

	@EventHandler(priority = EventPriority.HIGH)
	public void onPlayerVsPlayer(EntityDamageByEntityEvent event) {
		if (!(event.getEntity() instanceof Player victim)) return;
		if (!(event.getDamager() instanceof Player killer)) return;

		for (AbstractEvent active : manager.getActiveEvents()) {
			if (!active.getSession().isParticipant(victim) && !active.getSession().isParticipant(killer))
				continue;

			if (active instanceof HitTheBlockEvent) {
				event.setCancelled(true);
				return;
			}
			if ((active instanceof KoTHEvent || active instanceof SwordFFAEvent ||
					active instanceof CrystalFFAEvent) && active.getSession().isParticipant(victim) &&
					active.getSession().isParticipant(killer)) {
				return;
			}
		}
	}

	@EventHandler(priority = EventPriority.HIGH)
	public void onDeath(PlayerDeathEvent event) {
		Player victim = event.getEntity();
		Player killer = victim.getKiller();

		for (AbstractEvent active : manager.getActiveEvents()) {
			if (!active.getSession().isParticipant(victim)) continue;

			event.setDroppedExp(0);
			event.getDrops().clear();

			active.getSession().getScoreTracker().addDeath(victim.getUniqueId());

			if (active instanceof KoTHEvent koth) {
				koth.onPlayerDeath(victim);
				pendingRespawns.put(victim.getUniqueId(), new PendingRespawn(active, false));
				return;
			}

			if (active instanceof SwordFFAEvent ffa) {
				if (killer != null) ffa.onKill(killer, victim);
				pendingRespawns.put(victim.getUniqueId(), new PendingRespawn(active, true));
				return;
			}

			if (active instanceof CrystalFFAEvent cffa) {
				if (killer != null) cffa.onKill(killer, victim);
				pendingRespawns.put(victim.getUniqueId(), new PendingRespawn(active, true));
				return;
			}
		}
	}

	@EventHandler
	public void onRespawn(PlayerRespawnEvent event) {
		Player player = event.getPlayer();

		PendingRespawn pending = pendingRespawns.remove(player.getUniqueId());
		if (pending == null) return;

		AbstractEvent active = pending.event();
		if (!active.isRunning()) return;

		Location respawnLoc = active.getZone().getCenter().clone().add(0, 1, 0);

		event.setRespawnLocation(respawnLoc);

		player.getScheduler().runDelayed(plugin, t -> {
			if (!player.isOnline()) return;

			player.teleportAsync(respawnLoc);

			if (pending.giveKit()) {
				player.getScheduler().runDelayed(plugin, t2 -> {
					if (!player.isOnline()) return;

					if (active instanceof SwordFFAEvent ffa) {
						ffa.giveRespawnKit(player);
					} else if (active instanceof CrystalFFAEvent cffa) {
						cffa.giveRespawnKit(player);
					}
				}, null, 1L);
			}

		}, null, 1L);
	}

	@EventHandler
	public void onQuit(PlayerQuitEvent event) {
		pendingRespawns.remove(event.getPlayer().getUniqueId());
		AbstractEvent playerEvent = manager.findEventForPlayer(event.getPlayer());
		if (playerEvent != null) {
			playerEvent.leave(event.getPlayer());
		}
	}
}
