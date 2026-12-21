package cn.lunadeer.dominion.handler;

import cn.lunadeer.dominion.api.DominionAPI;
import cn.lunadeer.dominion.api.dtos.DominionDTO;
import cn.lunadeer.dominion.configuration.ExtraConfiguration;
import cn.lunadeer.dominion.uis.DominionUi;
import cn.lunadeer.dominion.uis.UiPageTarget;
import cn.lunadeer.dominion.utils.LegacyToMiniMessage;
import cn.lunadeer.dominion.utils.Misc;
import cn.lunadeer.dominion.utils.Notification;
import cn.lunadeer.dominion.utils.scheduler.Scheduler;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Bridges {@code /dom open_ui} command requests to {@link DominionUi} while keeping
 * {@code commands} decoupled from the {@code uis} package.
 */
public final class UiOpenHandler {
    public static final String CURRENT_DOMINION_TOKEN = "--current";

    private UiOpenHandler() {
    }

    public static List<String> canonicalPageNames() {
        return UiPageTarget.canonicalNames();
    }

    public static void open(CommandSender sender, String targetName, String pageRaw, String domToken) {
        Player target = Bukkit.getPlayerExact(targetName);
        if (target == null) {
            sendSenderError(sender, "Player is not online: " + targetName);
            return;
        }
        UiPageTarget page = UiPageTarget.parse(pageRaw);
        if (page == null) {
            sendSenderError(sender, "Unknown UI page '" + pageRaw + "'. Available: "
                    + String.join(", ", UiPageTarget.canonicalNames()));
            return;
        }
        openForTarget(sender, target, page, domToken);
    }

    public static void openForTarget(CommandSender sender, Player target, UiPageTarget page, String domToken) {
        if (!page.requiresDominion() && page != UiPageTarget.SMART) {
            DominionUi.openPage(target, page, null);
            return;
        }
        Scheduler.runEntityTask(() -> resolveAndOpenOnEntityThread(sender, target, page, domToken), target);
    }

    public static void resolveAndOpenOnEntityThread(CommandSender sender, Player target, UiPageTarget page, String domToken) {
        if (!target.isOnline()) {
            return;
        }
        DominionAPI api = DominionAPI.getInstance();
        if (api == null) {
            sendSenderError(sender, "DominionAPI is not initialized.");
            return;
        }
        boolean useCurrent = domToken == null
                || domToken.trim().isEmpty()
                || CURRENT_DOMINION_TOKEN.equalsIgnoreCase(domToken.trim())
                || "current".equalsIgnoreCase(domToken.trim());

        if (page == UiPageTarget.SMART) {
            DominionDTO candidate = useCurrent
                    ? api.getDominion(target.getLocation())
                    : api.getDominion(domToken.trim());
            if (candidate != null && DominionUi.canManageDominion(target, candidate)) {
                DominionUi.openPage(target, UiPageTarget.DASHBOARD, candidate);
            } else {
                DominionUi.openPage(target, UiPageTarget.DOMINION_LIST, null);
            }
            return;
        }

        DominionDTO dominion;
        if (useCurrent) {
            dominion = api.getDominion(target.getLocation());
            if (dominion == null) {
                if (!isSamePlayer(sender, target)) {
                    sendSenderWarn(sender, target.getName() + " is not standing in any dominion.");
                }
                notifyPlayerIfConfigured(target, ExtraConfiguration.openUiMessages.notInDominion);
                return;
            }
        } else {
            String trimmedName = domToken.trim();
            dominion = api.getDominion(trimmedName);
            if (dominion == null) {
                if (!isSamePlayer(sender, target)) {
                    sendSenderError(sender, "Dominion not found: " + trimmedName);
                }
                notifyPlayerIfConfigured(target, ExtraConfiguration.openUiMessages.dominionNotFound, trimmedName);
                return;
            }
        }

        if (!DominionUi.canManageDominion(target, dominion)) {
            if (!isSamePlayer(sender, target)) {
                sendSenderWarn(sender, target.getName() + " does not have permission to manage dominion " + dominion.getName() + ".");
            }
            notifyPlayerIfConfigured(target, ExtraConfiguration.openUiMessages.noManagePermission, dominion.getName());
            return;
        }
        DominionUi.openPage(target, page, dominion);
    }

    private static boolean isSamePlayer(CommandSender sender, Player target) {
        return sender instanceof Player player && player.getUniqueId().equals(target.getUniqueId());
    }

    private static void notifyPlayerIfConfigured(Player target, String template, Object... args) {
        if (template == null || template.trim().isEmpty()) {
            return;
        }
        String formatted = args.length == 0 ? template : Misc.formatString(template, args);
        if (Notification.instance != null) {
            Notification.warn(target, formatted);
        } else {
            target.sendMessage(LegacyToMiniMessage.parse(formatted));
        }
    }

    private static void sendSenderWarn(CommandSender sender, String message) {
        if (Notification.instance != null) {
            Notification.warn(sender, message);
        } else {
            sender.sendMessage(message);
        }
    }

    private static void sendSenderError(CommandSender sender, String message) {
        if (Notification.instance != null) {
            Notification.error(sender, message);
        } else {
            sender.sendMessage(message);
        }
    }
}
