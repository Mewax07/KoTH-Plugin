package org.mewaxdev.eventsmp.menu;

import org.bukkit.Material;
import org.mewaxdev.eventsmp.api.items.Items;
import org.mewaxdev.eventsmp.api.menu.SimpleMenu;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.manager.EventManager;

import java.util.List;

public class EventDeleteMenu extends SimpleMenu {
    private final EventManager manager;

    public EventDeleteMenu(EventManager manager) {
        super(Rows.SIX, "§4Supprimer un event");
        this.manager = manager;
    }

    @Override
    public void onSetItems() {
        var filler = new Items(Material.RED_STAINED_GLASS_PANE).name("§r").build();
        for (int i = 0; i < 54; i++) setItem(i, filler);

        int slot = 10;
        for (AbstractEvent event : manager.getAllEvents()) {
            if (slot > 43) break;

            var item = new Items(Material.BARRIER)
                    .name("§c§l" + event.getId())
                    .lore(List.of(
                            "§7Type : §e" + event.getType().name(),
                            "§7Etat : " + (event.isRunning() ? "§aEn cours" : "§cArrete"),
                            "",
                            "§cCliquer pour supprimer definitivement.",
                            "§7(L'event sera arrete et retire de la config)"))
                    .build();

            setItem(slot, item, player -> {
                boolean ok = manager.deleteEvent(event.getId());
                if (ok) {
                    player.sendMessage("§c[Admin] Event supprime : §e" + event.getId());
                    refresh();
                    new EventAdminMenu(manager).open(player);
                } else {
                    player.sendMessage("§cEvent introuvable.");
                }
            });

            slot++;
            if (slot == 17 || slot == 26 || slot == 35) slot += 2;
        }

        setItem(49, new Items(Material.ARROW).name("§7Retour").build(),
                player -> new EventAdminMenu(manager).open(player));
    }
}
