package cn.lunadeer.dominion.commands;

import cn.lunadeer.dominion.Dominion;
import cn.lunadeer.dominion.cache.CacheManager;
import cn.lunadeer.dominion.handler.UiOpenHandler;
import cn.lunadeer.dominion.handler.UiPreferenceHandler;
import cn.lunadeer.dominion.utils.Notification;
import cn.lunadeer.dominion.utils.command.Argument;
import cn.lunadeer.dominion.utils.command.Option;
import cn.lunadeer.dominion.utils.command.SecondaryCommand;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

public final class UiCommand {
    public UiCommand() {
        new SecondaryCommand("ui", List.of(new Option(List.of("chest", "dialog", "default"))),
                "Select the graphical user interface.") {
            @Override
            public void executeHandler(CommandSender sender) {
                if (!(sender instanceof Player player)) {
                    Notification.error(sender, "This command can only be used by a player.");
                    return;
                }
                UiPreferenceHandler.select(player, getArgumentValue(0));
            }
        }.register();

        Argument playerArg = new Argument("online_player", true,
                (sender, preArgs) -> Bukkit.getOnlinePlayers().stream().map(Player::getName).toList());
        Argument pageArg = new Argument("page", "main");
        pageArg.setSuggestion((sender, preArgs) -> UiOpenHandler.canonicalPageNames());
        Argument dominionArg = new Argument("dominion", UiOpenHandler.CURRENT_DOMINION_TOKEN);
        dominionArg.setSuggestion((sender, preArgs) -> {
            List<String> suggestions = new ArrayList<>();
            suggestions.add(UiOpenHandler.CURRENT_DOMINION_TOKEN);
            if (CacheManager.instance != null) {
                suggestions.addAll(CacheManager.instance.getAllDominionNames());
            }
            return suggestions;
        });

        new SecondaryCommand("open_ui", List.of(playerArg, pageArg, dominionArg),
                "Open a Dominion UI menu page for an online player.") {
            @Override
            public void executeHandler(CommandSender sender) {
                UiOpenHandler.open(sender, getArgumentValue(0), getArgumentValue(1), getArgumentValue(2));
            }
        }.needPermission(Dominion.adminPermission).register();
    }
}
