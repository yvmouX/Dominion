package cn.lunadeer.dominion.utils.chestui;

import cn.lunadeer.dominion.utils.LegacyToMiniMessage;
import cn.lunadeer.dominion.utils.chestui.config.ItemActionSpec;
import cn.lunadeer.dominion.utils.scheduler.Scheduler;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Executes configuration-defined button actions from {@code layout.yml} safely across
 * Bukkit, Paper, and Folia region threads.
 */
public final class MenuActionExecutor {
    private MenuActionExecutor() {
    }

    public static ClickHandler bind(
            Player player,
            MenuSession session,
            ItemActionSpec spec,
            Map<String, ?> placeholders,
            ClickHandler defaultHandler
    ) {
        return click -> {
            List<String> actions = spec.resolveActions(click);
            if (actions.isEmpty()) {
                if (defaultHandler != null) {
                    defaultHandler.handle(click);
                }
                return;
            }
            runOnEntityThread(player, () -> executeActions(player, session, actions, placeholders, click, defaultHandler));
        };
    }

    static void executeActions(
            Player player,
            MenuSession session,
            List<String> actions,
            Map<String, ?> placeholders,
            ClickType click,
            ClickHandler defaultHandler
    ) {
        for (String rawAction : actions) {
            if (rawAction == null || rawAction.isBlank()) {
                continue;
            }
            String trimmed = rawAction.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);

            if (lower.equals("[close]") || lower.equals("close")) {
                ChestUiManager manager = session == null ? null : session.manager();
                if (manager != null) {
                    manager.close(player);
                } else {
                    player.closeInventory();
                }
                continue;
            }
            if (lower.equals("[back]") || lower.equals("back")) {
                ChestUiManager manager = session == null ? null : session.manager();
                if (manager != null) {
                    manager.navigator().back(player);
                } else if (session != null && !session.back()) {
                    session.home();
                }
                continue;
            }
            if (lower.equals("[home]") || lower.equals("home")) {
                ChestUiManager manager = session == null ? null : session.manager();
                if (manager != null) {
                    manager.navigator().home(player);
                } else if (session != null) {
                    session.home();
                }
                continue;
            }
            if (lower.equals("[default]") || lower.equals("default")) {
                if (defaultHandler != null) {
                    defaultHandler.handle(click);
                }
                continue;
            }

            String consoleBody = extractTaggedBody(trimmed, "[console]", "console:");
            if (consoleBody != null) {
                String command = stripLeadingSlash(renderCommandPlaceholders(player, consoleBody, placeholders));
                if (!command.isEmpty()) {
                    runOnGlobalThread(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command));
                }
                continue;
            }

            String tellBody = extractTaggedBody(trimmed, "[tell]", "tell:");
            if (tellBody != null) {
                String message = renderCommandPlaceholders(player, tellBody, placeholders);
                if (!message.isEmpty()) {
                    player.sendMessage(LegacyToMiniMessage.parse(message));
                }
                continue;
            }

            String playerBody = extractTaggedBody(trimmed, "[player]", "player:");
            String rawPlayerCommand = playerBody != null ? playerBody : trimmed;
            String command = stripLeadingSlash(renderCommandPlaceholders(player, rawPlayerCommand, placeholders));
            if (!command.isEmpty()) {
                player.performCommand(command);
            }
        }
    }

    static String renderCommandPlaceholders(Player player, String template, Map<String, ?> values) {
        String result = template;
        if (player != null) {
            String name = player.getName() == null ? "" : player.getName();
            String uuid = player.getUniqueId() == null ? "" : player.getUniqueId().toString();
            String world = player.getWorld() == null || player.getWorld().getName() == null ? "" : player.getWorld().getName();
            result = result
                    .replace("{player}", name)
                    .replace("{player_name}", name)
                    .replace("%player_name%", name)
                    .replace("{uuid}", uuid)
                    .replace("{player_uuid}", uuid)
                    .replace("%player_uuid%", uuid)
                    .replace("{world}", world)
                    .replace("%player_world%", world);
        }
        if (values != null && !values.isEmpty()) {
            for (Map.Entry<String, ?> entry : values.entrySet()) {
                Object value = entry.getValue();
                String replacement = value instanceof TextRenderer.Formatted formatted
                        ? formatted.value()
                        : String.valueOf(value);
                result = result.replace("{" + entry.getKey() + "}", replacement);
            }
        }
        if (player != null && Bukkit.getServer() != null && Bukkit.getPluginManager() != null
                && Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            try {
                result = PlaceholderAPI.setPlaceholders(player, result);
            } catch (Throwable ignored) {
            }
        }
        return result;
    }

    private static String extractTaggedBody(String raw, String bracketTag, String colonTag) {
        String lower = raw.toLowerCase(Locale.ROOT);
        if (lower.startsWith(bracketTag)) {
            return raw.substring(bracketTag.length()).trim();
        }
        if (lower.startsWith(colonTag)) {
            return raw.substring(colonTag.length()).trim();
        }
        return null;
    }

    private static String stripLeadingSlash(String command) {
        String result = command == null ? "" : command.trim();
        while (result.startsWith("/")) {
            result = result.substring(1).trim();
        }
        return result;
    }

    private static void runOnEntityThread(Player player, Runnable task) {
        if (Scheduler.instance != null && player != null) {
            Scheduler.runEntityTask(task, player);
        } else {
            task.run();
        }
    }

    private static void runOnGlobalThread(Runnable task) {
        if (Scheduler.instance != null) {
            Scheduler.runTask(task);
        } else {
            task.run();
        }
    }
}
