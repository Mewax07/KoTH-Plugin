package org.mewaxdev.eventsmp.event.types;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.api.items.Items;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.event.EventType;
import org.mewaxdev.eventsmp.event.EventZone;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CrystalFFAEvent extends AbstractEvent {

	public CrystalFFAEvent(String id, EventZone zone, EventSMPPlugin plugin) {
		super(id, EventType.CRYSTAL_FFA, zone, plugin);
	}

	@Override
	protected void onStart() {
	}

	@Override
	protected void onStop() {
		clearAllInventories();
	}

	@Override
	protected void onFinish() {
		List<Map.Entry<UUID, Integer>> top = session.getScoreTracker().getTopKills(10);

		broadcast(plugin.getLangManager().get("event.ffa.result.title"));
		UUID winner = getWinner();
		if (winner != null) {
			Player p = Bukkit.getPlayer(winner);
			String name = p != null ? p.getName() : Bukkit.getOfflinePlayer(winner).getName();
			broadcast(plugin.getLangManager()
					.get("event.ffa.crystal.winner", name, session.getScoreTracker().getKills(winner)));
		}

		broadcastTopList(top, plugin.getLangManager().get("event.ffa.unit"));
		clearAllInventories();
	}

	@Override
	protected void tick() {
		int remaining = durationSeconds - elapsed;
		String timer = formatTimer(remaining);

		for (UUID uid : session.getPlayers()) {
			Player p = Bukkit.getPlayer(uid);
			if (p == null) continue;
			int kills = session.getScoreTracker().getKills(uid);
			int deaths = session.getScoreTracker().getDeaths(uid);
			p.sendActionBar(plugin.getLangManager()
					.get("event.ffa.actionbar", timer, session.getPlayerCount(), kills, deaths));
		}
	}

	@Override
	protected void onPlayerJoin(Player player) {
		Location loc = zone.getCenter();

		player.getScheduler().run(plugin, t -> {
			player.teleportAsync(loc);
			giveRespawnKit(player);
		}, null);
	}

	@Override
	protected void onPlayerLeave(Player player) {
		player.getInventory().clear();
	}

	public void onKill(Player killer, Player victim) {
		if (!session.isParticipant(killer)) return;
		session.getScoreTracker().addKill(killer.getUniqueId());
		session.getScoreTracker().addScore(killer.getUniqueId(), 1);
		killer.sendMessage(plugin.getLangManager()
				.get("event.ffa.kill_msg", session.getScoreTracker().getKills(killer.getUniqueId())));
	}

	@Override
	public String getDisplayName() {
		return "Crystal FFA " + id;
	}

	@Override
	protected UUID getWinner() {
		return session.getScoreTracker().getTopKills(1).stream().findFirst().map(e -> e.getKey())
				.orElse(null);
	}

	public void giveRespawnKit(Player player) {
		player.getInventory().clear();

		ItemStack helmet = new Items(Material.NETHERITE_HELMET).enchant(Enchantment.PROTECTION, 4)
				.enchant(Enchantment.UNBREAKING, 3).unbreakable(true)
				.flag(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS).build();
		ItemStack chestplate = new Items(Material.NETHERITE_CHESTPLATE).enchant(Enchantment.PROTECTION, 4)
				.enchant(Enchantment.UNBREAKING, 3).unbreakable(true)
				.flag(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS).build();
		ItemStack leggings = new Items(Material.NETHERITE_LEGGINGS).enchant(Enchantment.PROTECTION, 4)
				.enchant(Enchantment.UNBREAKING, 3).unbreakable(true)
				.flag(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS).build();
		ItemStack boots = new Items(Material.NETHERITE_BOOTS).enchant(Enchantment.PROTECTION, 4)
				.enchant(Enchantment.UNBREAKING, 3).unbreakable(true)
				.flag(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS).build();
		ItemStack pickaxe = new Items(Material.NETHERITE_PICKAXE).enchant(Enchantment.EFFICIENCY, 5)
				.enchant(Enchantment.UNBREAKING, 3).unbreakable(true)
				.flag(ItemFlag.HIDE_UNBREAKABLE, ItemFlag.HIDE_ENCHANTS).build();

		ItemStack obsidian = new ItemStack(Material.OBSIDIAN, 64);
		ItemStack crystals = new ItemStack(Material.END_CRYSTAL, 64);
		ItemStack totem = new ItemStack(Material.TOTEM_OF_UNDYING);

		player.getInventory().setHelmet(helmet);
		player.getInventory().setChestplate(chestplate);
		player.getInventory().setLeggings(leggings);
		player.getInventory().setBoots(boots);
		player.getInventory().setItem(0, pickaxe);
		player.getInventory().setItem(1, totem.clone());
		player.getInventory().setItem(2, totem.clone());
		player.getInventory().setItem(3, totem.clone());
		player.getInventory().setItem(4, obsidian.clone());
		player.getInventory().setItem(5, obsidian.clone());
		player.getInventory().setItem(6, obsidian.clone());
		player.getInventory().setItem(7, crystals.clone());
		player.getInventory().setItem(8, crystals.clone());
		player.getInventory().setItem(9, crystals.clone());

		player.setHealth(20.0);
		player.setFoodLevel(20);
	}

	private void clearAllInventories() {
		for (UUID uid : session.getPlayers()) {
			Player p = Bukkit.getPlayer(uid);
			if (p != null) p.getInventory().clear();
		}
	}
}
