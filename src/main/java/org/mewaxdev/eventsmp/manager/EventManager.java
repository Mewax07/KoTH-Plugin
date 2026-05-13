package org.mewaxdev.eventsmp.manager;

import lombok.Getter;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.config.EventConfig;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.EventZone;
import org.mewaxdev.eventsmp.event.types.CrystalFFAEvent;
import org.mewaxdev.eventsmp.event.types.HitTheBlockEvent;
import org.mewaxdev.eventsmp.event.types.KoTHEvent;
import org.mewaxdev.eventsmp.event.types.SwordFFAEvent;
import org.mewaxdev.eventsmp.scheduler.EventScheduler;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class EventManager {
	private final EventSMPPlugin plugin;
	@Getter
	private final EventConfig config;
	private final Map<String, AbstractEvent> events = new LinkedHashMap<>();
	@Getter
	private final EventScheduler scheduler;

	public EventManager(EventSMPPlugin plugin) {
		this.plugin = plugin;
		this.config = new EventConfig(plugin);
		this.scheduler = new EventScheduler(plugin, this);
	}

	public void loadAll() {
		events.clear();
		config.loadEvents().forEach(e -> events.put(e.getId(), e));
		scheduler.loadTimeSchedules();
		plugin.getLogger().info(events.size() + " event(s) charge(s).");
	}

	public boolean createEvent(String type, String id, World world, int x1, int y1, int z1, int x2, int y2, int z2) {
		if (events.containsKey(id)) return false;

		EventZone zone = new EventZone(id, world.getBlockAt(x1, y1, z1).getLocation(),
				world.getBlockAt(x2, y2, z2).getLocation());

		AbstractEvent event;

		switch (type.toLowerCase()) {
			case "koth" -> event = new KoTHEvent(id, zone, plugin);
			case "hittheblock" -> event = new HitTheBlockEvent(id, zone, plugin);
			case "swordffa" -> event = new SwordFFAEvent(id, zone, plugin);
			case "crystalffa" -> event = new CrystalFFAEvent(id, zone, plugin);
			default -> {
				return false;
			}
		}

		register(event);
		return true;
	}

	public boolean startEvent(String id) {
		AbstractEvent event = events.get(id);
		if (event == null || event.isRunning()) return false;
		event.start();
		return true;
	}

	public boolean stopEvent(String id) {
		AbstractEvent event = events.get(id);
		if (event == null || !event.isRunning()) return false;
		event.stop();
		return true;
	}

	public void stopAll() {
		scheduler.cancelAll();
		events.values().stream().filter(AbstractEvent::isRunning).forEach(AbstractEvent::stop);
	}

	public boolean deleteEvent(String id) {
		AbstractEvent event = events.get(id);
		if (event == null) return false;

		if (event.isRunning()) event.stop();

		events.remove(id);
		config.deleteEvent(id);
		return true;
	}

	public void register(AbstractEvent event) {
		events.put(event.getId(), event);
		config.saveEvent(event);
	}

	public AbstractEvent findEventForPlayer(Player player) {
		for (AbstractEvent event : events.values()) {
			if (event.getSession().isParticipant(player)) return event;
		}
		return null;
	}

	public Collection<AbstractEvent> getActiveEvents() {
		return events.values().stream().filter(AbstractEvent::isRunning).collect(Collectors.toList());
	}

	public AbstractEvent getEvent(String id) {
		return events.get(id);
	}

	public Collection<AbstractEvent> getAllEvents() {
		return events.values();
	}
}
