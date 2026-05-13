package org.mewaxdev.eventsmp.api.command;

import lombok.Getter;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public abstract class AbstractCommand extends Command {
	@Getter
	private final String permission;
	@Getter
	private final String visibilityPermission;
	private final boolean visibleWithoutPermission;

	public AbstractCommand(String name, String permission, List<String> aliases) {
		this(name, permission, permission, false, aliases);
	}

	public AbstractCommand(String name, String executePermission, String visibilityPermission, boolean visibleWithoutPermission, List<String> aliases) {
		super(name);
		this.permission = executePermission;
		this.visibilityPermission = visibilityPermission;
		this.visibleWithoutPermission = visibleWithoutPermission;
		if (aliases != null) {
			this.setAliases(aliases);
		}
	}

	public static AbstractCommand visibleToAll(String name, String executePermission, List<String> aliases) {
		return new AbstractCommand(name, executePermission, null, true, aliases) {
			@Override
			public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NonNull @NotNull String[] args) {
				return false;
			}

			@Override
			public @NonNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
				return new ArrayList<>();
			}
		};
	}

	@Override
	public abstract boolean execute(@NotNull CommandSender sender, @NotNull String label, @NonNull @NotNull String[] args);

	@Override
	public abstract @NonNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args);

	public boolean canExecute(CommandSender sender) {
		if (!(sender instanceof Player player)) return true;
		return permission == null || player.hasPermission(permission);
	}
}
