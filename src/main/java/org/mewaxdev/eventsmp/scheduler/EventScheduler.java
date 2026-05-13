package org.mewaxdev.eventsmp.scheduler;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.manager.EventManager;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EventScheduler {
    private final EventSMPPlugin plugin;
    private final EventManager manager;
    private final Map<String, ScheduledTask> intervalTasks = new HashMap<>();
    private ScheduledTask timeTask;
    private final List<TimeSchedule> timeSchedules = new ArrayList<>();

    private record TimeSchedule(LocalTime time, String eventId) {}

    public EventScheduler(EventSMPPlugin plugin, EventManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    public void loadTimeSchedules() {
        timeSchedules.clear();
        if (timeTask != null) { timeTask.cancel(); timeTask = null; }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("H:mm");
        List<Map<?, ?>> entries = plugin.getConfig().getMapList("schedule");
        for (Map<?, ?> entry : entries) {
            String timeStr = String.valueOf(entry.get("time"));
            String eventId = String.valueOf(entry.get("event"));
            try {
                LocalTime t = LocalTime.parse(timeStr, fmt);
                timeSchedules.add(new TimeSchedule(t, eventId));
            } catch (DateTimeParseException e) {
                plugin.getLogger().warning("Heure invalide dans le schedule : " + timeStr);
            }
        }

        if (!timeSchedules.isEmpty()) {
            timeTask = plugin.getServer().getGlobalRegionScheduler()
                    .runAtFixedRate(plugin, t -> checkTimeSchedules(), 20L * 60, 20L * 60);
        }
    }

    private void checkTimeSchedules() {
        LocalTime now = LocalTime.now().withSecond(0).withNano(0);
        for (TimeSchedule ts : timeSchedules) {
            if (now.equals(ts.time().withSecond(0).withNano(0))) {
                if (manager.getEvent(ts.eventId()) != null) {
                    boolean started = manager.startEvent(ts.eventId());
                    if (started) {
                        Bukkit.broadcastMessage(
                                plugin.getLangManager().get("scheduler.auto_start", ts.eventId()));
                    }
                }
            }
        }
    }

    public void schedule(String eventId, long intervalSeconds) {
        cancel(eventId);
        long ticks = intervalSeconds * 20L;
        ScheduledTask task = plugin.getServer().getGlobalRegionScheduler()
                .runAtFixedRate(plugin, t -> {
                    if (manager.getEvent(eventId) == null) {
                        t.cancel();
                        intervalTasks.remove(eventId);
                        return;
                    }
                    boolean started = manager.startEvent(eventId);
                    if (started) {
                        Bukkit.broadcastMessage(
                                plugin.getLangManager().get("scheduler.auto_start", eventId));
                    }
                }, ticks, ticks);

        intervalTasks.put(eventId, task);
        Bukkit.broadcastMessage(plugin.getLangManager().get("scheduler.scheduled", eventId, intervalSeconds));
    }

    public boolean cancel(String eventId) {
        ScheduledTask task = intervalTasks.remove(eventId);
        if (task != null) { task.cancel(); return true; }
        return false;
    }

    public void cancelAll() {
        intervalTasks.values().forEach(ScheduledTask::cancel);
        intervalTasks.clear();
        if (timeTask != null) { timeTask.cancel(); timeTask = null; }
    }

    public boolean isScheduled(String eventId) {
        return intervalTasks.containsKey(eventId);
    }
}
