package org.mewaxdev.eventsmp;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;
import org.mewaxdev.eventsmp.command.EventCommand;
import org.mewaxdev.eventsmp.lang.LangManager;
import org.mewaxdev.eventsmp.listener.EventListener;
import org.mewaxdev.eventsmp.listener.InventoryListener;
import org.mewaxdev.eventsmp.manager.EventManager;

public final class EventSMPPlugin extends JavaPlugin {
    @Getter
    private static EventSMPPlugin instance;
    @Getter
    private LangManager langManager;
    @Getter
    private EventManager eventManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.langManager = new LangManager(this);
        this.eventManager = new EventManager(this);
        this.eventManager.loadAll();

        getServer().getPluginManager().registerEvents(new EventListener(this, eventManager), this);
        getServer().getPluginManager().registerEvents(new InventoryListener(), this);

        EventCommand cmd = new EventCommand(eventManager);
        getServer().getCommandMap().register("eventsmp", cmd);

        getLogger().info("EventSMP active.");
    }

    @Override
    public void onDisable() {
        eventManager.stopAll();
    }
}
