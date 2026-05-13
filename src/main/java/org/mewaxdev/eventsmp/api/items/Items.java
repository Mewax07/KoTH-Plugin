package org.mewaxdev.eventsmp.api.items;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.datacomponent.DataComponentType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Items {
	private static final Map<UUID, PlayerProfile> PROFILE_CACHE = new ConcurrentHashMap<>();

	private final ItemStack item;
	private final ItemMeta meta;

	private final Map<DataComponentType.Valued<?>, Object> dataComponents = new HashMap<>();

	public Items(Material item) {
		this.item = new ItemStack(item);
		this.meta = this.item.getItemMeta();
	}

	public Items amount(int amount) {
		item.setAmount(Math.max(1, amount));
		return this;
	}

	public Items name(String name) {
		meta.setDisplayName(name);
		return this;
	}

	public Items name(Component component) {
		meta.displayName(component.decoration(TextDecoration.ITALIC, false));
		return this;
	}

	public Items lore(String... lines) {
		meta.setLore(Arrays.stream(lines).map(line -> "§r" + line).toList());
		return this;
	}

	public Items lore(List<String> lines) {
		meta.lore(lines.stream().map(Component::text).map(c -> c.decoration(TextDecoration.ITALIC, false))
				.toList());
		return this;
	}

	public Items loreComponent(Component component) {
		meta.lore(List.of(component.decoration(TextDecoration.ITALIC, false)));
		return this;
	}

	public Items loreComponents(List<Component> components) {
		List<Component> fixed = components.stream().map(c -> c.decoration(TextDecoration.ITALIC, false))
				.toList();
		meta.lore(fixed);
		return this;
	}

	public Items enchant(Enchantment enchantment, int level) {
		meta.addEnchant(enchantment, level, true);
		return this;
	}

	public Items removeEnchant(Enchantment enchantment) {
		meta.removeEnchant(enchantment);
		return this;
	}

	public Items glow() {
		meta.addEnchant(Enchantment.UNBREAKING, 1, true);
		meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
		return this;
	}

	public Items flag(ItemFlag... flags) {
		meta.addItemFlags(flags);
		return this;
	}

	public Items unbreakable(boolean value) {
		meta.setUnbreakable(value);
		return this;
	}

	public Items customModelData(int data) {
		meta.setCustomModelData(data);
		return this;
	}

	public Items attribute(Attribute attribute, double amount, AttributeModifier.Operation operation) {
		AttributeModifier modifier = new AttributeModifier(
				Objects.requireNonNull(NamespacedKey.fromString(String.valueOf(UUID.randomUUID()))), amount,
				operation);

		meta.addAttributeModifier(attribute, modifier);
		return this;
	}

	public <T, Z> Items data(Plugin plugin, String key, PersistentDataType<T, Z> type, Z value) {
		NamespacedKey namespacedKey = new NamespacedKey(plugin, key);
		meta.getPersistentDataContainer().set(namespacedKey, type, value);
		return this;
	}

	public <T> Items setData(DataComponentType.Valued<T> type, T value) {
		dataComponents.put(type, value);
		return this;
	}

	public Items skull(OfflinePlayer player) {
		if (!(meta instanceof SkullMeta skullMeta)) return this;

		PlayerProfile profile = PROFILE_CACHE.computeIfAbsent(player.getUniqueId(), uuid -> {
			PlayerProfile p = Bukkit.createProfile(uuid);
			p.complete(true);
			return p;
		});

		skullMeta.setPlayerProfile(profile);
		item.setItemMeta(skullMeta);

		return this;
	}

	public Items skull(String playerName) {
		OfflinePlayer player = Bukkit.getOfflinePlayer(playerName);
		return skull(player);
	}

	public ItemStack build() {
		item.setItemMeta(meta);

		for (Map.Entry<DataComponentType.Valued<?>, Object> entry : dataComponents.entrySet()) {
			DataComponentType.Valued<Object> type = (DataComponentType.Valued<Object>) entry.getKey();
			item.setData(type, entry.getValue());
		}

		return item;
	}
}
