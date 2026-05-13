package org.mewaxdev.eventsmp.menu;

import org.bukkit.Material;
import org.mewaxdev.eventsmp.api.items.Items;
import org.mewaxdev.eventsmp.api.menu.SimpleMenu;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.EventSession;
import org.mewaxdev.eventsmp.event.EventType;
import org.mewaxdev.eventsmp.manager.EventManager;

import java.util.ArrayList;
import java.util.List;

public class EventListMenu extends SimpleMenu {
    private final EventManager manager;

    public EventListMenu(EventManager manager) {
        super(Rows.THREE, "§6Events");
        this.manager = manager;
    }

    @Override
    public void onSetItems() {
        var filler = new Items(Material.BLACK_STAINED_GLASS_PANE).name("§r").build();
        for (int i = 0; i < 27; i++) setItem(i, filler);

        setTypeSlot(10, EventType.KOTH, Material.GOLD_BLOCK, Material.GOLD_NUGGET, "§6§lKoTH");
        setTypeSlot(12, EventType.HIT_THE_BLOCK, Material.DIAMOND_BLOCK, Material.PAPER, "§b§lHit the Block");
        setTypeSlot(14, EventType.SWORD_FFA, Material.NETHERITE_SWORD, Material.STONE_SWORD, "§c§lSword FFA");
        setTypeSlot(16, EventType.CRYSTAL_FFA, Material.END_CRYSTAL, Material.AMETHYST_SHARD, "§5§lCrystal FFA");

        setItem(22, new Items(Material.BARRIER).name("§7Fermer").build(),
                player -> player.closeInventory());
    }

    private void setTypeSlot(int slot, EventType type, Material activeMat, Material inactiveMat, String label) {
        AbstractEvent running = findRunningByType(type);
        boolean active = running != null;

        Material mat = active ? activeMat : inactiveMat;
        List<String> lore = new ArrayList<>();

        if (active) {
            int remaining = running.durationSeconds - running.elapsed;
            lore.add("§7Etat : §aEn cours");
            lore.add("§7Joueurs : §e" + running.getSession().getPlayerCount() + "§7/§e" + EventSession.MAX_PLAYERS);
            lore.add("§7Temps restant : §b" + String.format("%dm %02ds", remaining / 60, remaining % 60));
            lore.add("");
            lore.add("§aClic pour rejoindre");

            var item = new Items(mat).name(label).lore(lore).glow().build();
            AbstractEvent finalRunning = running;
            setItem(slot, item, player -> {
                player.closeInventory();
                finalRunning.join(player);
            });
        } else {
            lore.add("§7Etat : §8Non demarre");
            lore.add("");
            lore.add("§8Aucun event de ce type actif.");

            setItem(slot, new Items(mat).name("§8§l" + stripColor(label)).lore(lore).build());
        }
    }

    private AbstractEvent findRunningByType(EventType type) {
        for (AbstractEvent event : manager.getAllEvents()) {
            if (event.getType() == type && event.isRunning()) return event;
        }
        return null;
    }

    private String stripColor(String s) {
        return s.replaceAll("§[0-9a-fk-or]", "");
    }
}
