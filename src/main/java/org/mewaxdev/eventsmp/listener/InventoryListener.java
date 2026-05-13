package org.mewaxdev.eventsmp.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.mewaxdev.eventsmp.api.menu.Menu;

public class InventoryListener implements Listener {
	@EventHandler
	public void onClick(InventoryClickEvent event) {
		Inventory top = event.getView().getTopInventory();

		if (!(event.getWhoClicked() instanceof Player player)) return;
		if (!(top.getHolder() instanceof Menu menu)) return;

		if (event.getClickedInventory() == top) {
			event.setCancelled(true);
			menu.click(player, event.getSlot());
		}

		if (event.getClickedInventory() != top && event.isShiftClick()) {
			event.setCancelled(true);
		}
	}

	@EventHandler
	public void onDrag(InventoryDragEvent event) {
		Inventory top = event.getView().getTopInventory();

		if (!(event.getWhoClicked() instanceof Player)) return;
		if (!(top.getHolder() instanceof Menu)) return;

		for (int slot : event.getRawSlots()) {
			if (slot < top.getSize()) {
				event.setCancelled(true);
				return;
			}
		}
	}
}
