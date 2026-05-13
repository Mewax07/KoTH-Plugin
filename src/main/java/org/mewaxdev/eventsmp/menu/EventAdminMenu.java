package org.mewaxdev.eventsmp.menu;

import org.bukkit.Material;
import org.mewaxdev.eventsmp.api.items.Items;
import org.mewaxdev.eventsmp.api.menu.SimpleMenu;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.manager.EventManager;

import java.util.ArrayList;
import java.util.List;

public class EventAdminMenu extends SimpleMenu {

	private final EventManager manager;

	public EventAdminMenu(EventManager manager) {
		super(Rows.SIX, "§0Admin - Events");
		this.manager = manager;
	}

	@Override
	public void onSetItems() {
		var filler = new Items(Material.GRAY_STAINED_GLASS_PANE).name("§r").build();
		for (int i = 0; i < 54; i++) setItem(i, filler);

		var sep = new Items(Material.YELLOW_STAINED_GLASS_PANE).name("§r").build();
		for (int i = 45; i < 54; i++) setItem(i, sep);

		int[] slots = buildSlots();
		int idx = 0;
		for (AbstractEvent event : manager.getAllEvents()) {
			if (idx >= slots.length) break;
			int slot = slots[idx++];

			boolean running = event.isRunning();
			boolean scheduled = manager.getScheduler().isScheduled(event.getId());
			Material mat = running ? Material.LIME_WOOL : Material.RED_WOOL;

			List<String> lore = new ArrayList<>();
			lore.add("§7Type : §e" + event.getType().name());
			lore.add("§7Etat : " + (running ? "§aEn cours" : "§cArrete"));
			lore.add("§7Joueurs : §e" + event.getSession().getPlayerCount() + "§7/§e50");
			if (scheduled) lore.add("§bPlanifie automatiquement");
			lore.add("");
			lore.add(running ? "§cClic - Arreter" : "§aClic - Demarrer");

			var item = new Items(mat).name(
							(running ? "§a" : "§c") + "§l" + event.getId() + " §r§7[" + event.getType().name() + "]")
					.lore(lore).build();

			setItem(slot, item, player -> {
				if (event.isRunning()) {
					manager.stopEvent(event.getId());
				} else {
					manager.startEvent(event.getId());
				}
				refresh();
			});
		}

		setItem(48, new Items(Material.COMPARATOR).name("§eRecharger la config")
				.lore(List.of("§7Recharge events.yml")).build(), player -> {
			manager.stopAll();
			manager.loadAll();
			player.sendMessage("§aEvents recharges !");
			refresh();
		});

		setItem(50, new Items(Material.TNT).name("§cSupprimer un event")
						.lore(List.of("§7Selectionne un event a supprimer", "§cAction irreversible")).build(),
				player -> {
					new EventDeleteMenu(manager).open(player);
				});

		setItem(52, new Items(Material.BARRIER).name("§7Fermer").build(), player -> player.closeInventory());
	}

	private int[] buildSlots() {
		List<Integer> list = new ArrayList<>();
		for (int row = 0; row < 4; row++) {
			for (int col = 1; col <= 7; col++) {
				list.add(row * 9 + col);
			}
		}
		return list.stream().mapToInt(Integer::intValue).toArray();
	}
}
