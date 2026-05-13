package org.mewaxdev.eventsmp.command;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.mewaxdev.eventsmp.EventSMPPlugin;
import org.mewaxdev.eventsmp.api.command.AbstractCommand;
import org.mewaxdev.eventsmp.event.AbstractEvent;
import org.mewaxdev.eventsmp.lang.LangManager;
import org.mewaxdev.eventsmp.manager.EventManager;
import org.mewaxdev.eventsmp.menu.EventListMenu;

import java.util.ArrayList;
import java.util.List;

public class EventCommand extends AbstractCommand {
	private final EventManager manager;

	private static final List<String> EVENT_TYPES = List.of("HitTheBlock", "KoTH", "SwordFFA", "CrystalFFA");

	public EventCommand(EventManager manager) {
		super("event", "eventsmp.admin", List.of("ev"));
		this.manager = manager;
	}

	private LangManager lang() {
		return EventSMPPlugin.getInstance().getLangManager();
	}

	@Override
	public boolean execute(@NotNull CommandSender sender, @NotNull String label, @NotNull String[] args) {
		if (!(sender instanceof Player player)) {
			sender.sendMessage("Joueurs uniquement.");
			return true;
		}

		if (args.length == 0) {
			sendHelp(player);
			return true;
		}

		String sub = args[0].toLowerCase();

		switch (sub) {
			case "list" -> {
				new EventListMenu(manager).open(player);
				return true;
			}

			case "join" -> {
				if (args.length < 2) return true;
				AbstractEvent event = manager.getEvent(args[1]);
				if (event != null) event.join(player);
				return true;
			}

			case "leave" -> {
				AbstractEvent event = manager.findEventForPlayer(player);
				if (event != null) event.leave(player);
				return true;
			}
		}

		if (!canExecute(sender)) {
			player.sendMessage(lang().get("cmd.no_permission"));
			return true;
		}

		switch (sub) {
			case "start" -> {
				if (args.length < 2) return true;

				boolean ok = manager.startEvent(args[1]);

				player.sendMessage(ok ? "Event démarré." : "Impossible de démarrer l'event.");
				return true;
			}

			case "stop" -> {
				if (args.length < 2) return true;

				boolean ok = manager.stopEvent(args[1]);

				player.sendMessage(ok ? "Event arrêté." : "Impossible d'arrêter l'event.");
				return true;
			}

			case "create" -> {
				if (args.length < 9) {
					player.sendMessage("/event create <type> <id> <x1> <y1> <z1> <x2> <y2> <z2>");
					return true;
				}

				String type = args[1];
				String id = args[2];

				if (!EVENT_TYPES.contains(type)) {
					player.sendMessage("Type invalide.");
					return true;
				}

				if (manager.getEvent(id) != null) {
					player.sendMessage("ID déjà utilisé.");
					return true;
				}

				try {
					int x1 = Integer.parseInt(args[3]);
					int y1 = Integer.parseInt(args[4]);
					int z1 = Integer.parseInt(args[5]);

					int x2 = Integer.parseInt(args[6]);
					int y2 = Integer.parseInt(args[7]);
					int z2 = Integer.parseInt(args[8]);

					boolean created = manager.createEvent(type, id, player.getWorld(), x1, y1, z1, x2, y2,
							z2);

					player.sendMessage(created ? "Event créé." : "Erreur création.");

				} catch (NumberFormatException e) {
					player.sendMessage("Coordonnées invalides.");
				}

				return true;
			}

			case "delete" -> {
				if (args.length < 2) return true;
				manager.deleteEvent(args[1]);
				player.sendMessage("Event supprimé.");
				return true;
			}

			case "cancel" -> {
				if (args.length < 2) return true;
				AbstractEvent event = manager.getEvent(args[1]);
				if (event != null) {
					event.cancel();
					player.sendMessage("Event annulé.");
				}
				return true;
			}

			case "end" -> {
				if (args.length < 2) return true;
				AbstractEvent event = manager.getEvent(args[1]);
				if (event != null) {
					event.forceEnd(5);
					player.sendMessage("Event terminé (force).");
				}
				return true;
			}

			case "schedule" -> {
				if (args.length < 3) {
					player.sendMessage("/event schedule <id> <secondes>");
					return true;
				}

				String id = args[1];
				AbstractEvent event = manager.getEvent(id);

				if (event == null) {
					player.sendMessage("Event introuvable.");
					return true;
				}

				long interval;
				try {
					interval = Long.parseLong(args[2]);
				} catch (NumberFormatException e) {
					player.sendMessage("Valeur invalide.");
					return true;
				}

				if (interval < 10) {
					player.sendMessage("Minimum 10 secondes.");
					return true;
				}

				manager.getScheduler().schedule(id, interval);
				player.sendMessage("Event planifié.");
				return true;
			}

			case "unschedule" -> {
				if (args.length < 2) return true;

				boolean ok = manager.getScheduler().cancel(args[1]);
				player.sendMessage(ok ? "Planification annulée." : "Non planifié.");
				return true;
			}

			case "reload" -> {
				manager.stopAll();
				manager.loadAll();
				lang().reload();
				player.sendMessage("Reload OK.");
				return true;
			}
		}

		return true;
	}

	private void sendHelp(Player p) {
		p.sendMessage("§6/event list");
		p.sendMessage("§6/event join <id>");
		p.sendMessage("§6/event leave");
	}

	@Override
	public @NotNull List<String> tabComplete(@NotNull CommandSender sender, @NotNull String alias, @NotNull String[] args) {
		List<String> result = new ArrayList<>();

		if (args.length == 1) {
			result.addAll(List.of("list", "join", "leave"));

			if (canExecute(sender)) {
				result.addAll(List.of("create", "delete", "cancel", "end", "start", "stop", "schedule",
						"unschedule", "reload"));
			}
		}

		if (args.length == 2) {
			if (List.of("join", "delete", "cancel", "end", "start", "stop", "schedule", "unschedule")
					.contains(args[0].toLowerCase())) {

				return manager.getAllEvents().stream().map(AbstractEvent::getId).toList();
			}

			if (args[0].equalsIgnoreCase("create")) {
				return EVENT_TYPES;
			}
		}

		if (args.length == 3) {
			if (args[0].equalsIgnoreCase("schedule")) {
				return List.of("60", "120", "300", "600");
			}
		}

		return result.stream().filter(s -> s.toLowerCase().startsWith(args[args.length - 1].toLowerCase()))
				.toList();
	}
}
