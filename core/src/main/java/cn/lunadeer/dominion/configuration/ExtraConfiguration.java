package cn.lunadeer.dominion.configuration;

import cn.lunadeer.dominion.Dominion;
import cn.lunadeer.dominion.utils.configuration.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.*;

@Headers({
        "Extra configuration for customized Dominion behavior.",
        "Kept separate from config.yml to minimize merge conflicts with upstream updates.",
        "Reload with: /dom reload config"
})
public class ExtraConfiguration extends ConfigurationFile {

    @Comments("UI button and mode overrides (applies to both Dialog UI and Chest UI).")
    public static Ui ui = new Ui();

    public static class Ui extends ConfigurationPart {
        @Comments("Hide the 'My Dominions' button in the main menu.")
        public boolean hideMyDominionsButton = false;

        @Comments("Hide the create dominion button in 'My Dominions' (and Chest UI main menu).")
        public boolean hideCreateDominionButton = false;

        @Comments("Hide the create child dominion button in child list and area menus.")
        public boolean hideCreateChildDominionButton = false;

        @Comments("Hide the 'Privilege Templates' button in the main menu.")
        public boolean hideTemplatesButton = false;

        @Comments("Hide the 'Group Titles' button in the main menu.")
        public boolean hideGroupTitlesButton = false;

        @Comments("Hide the 'All Dominions' button in the main menu.")
        public boolean hideAllDominionsButton = false;

        @Comments("Hide the 'Player Dominion Lookup' button in the main menu.")
        public boolean hidePlayerDominionsButton = false;

        @Comments("Hide the 'Help' button in the main menu.")
        public boolean hideHelpButton = false;

        @Comments("Hide the 'Switch UI' (Chest / Dialog) button in the main menu.")
        public boolean hideSwitchUiButton = false;

        @Comments("Force all players to use ui.default from config.yml, ignoring per-player saved UI preferences.")
        public boolean forceDefaultUi = false;
    }

    @Comments("Subcommand visibility controls (hides from execution, Tab completion, and /dom help).")
    public static Commands commands = new Commands();

    public static class Commands extends ConfigurationPart {
        @Comments({
                "Block players from executing /dom (/dominion) and all subcommands directly,",
                "and hide /dom and /dominion from client command completion."
        })
        public boolean disableAllPlayerCommands = false;

        @Comments({
                "Message sent to a player when blocked by disable-all-player-commands.",
                "Supports legacy '&' color codes and MiniMessage. Leave empty (\"\") to block silently."
        })
        public String disabledCommandMessage = "";

        @Comments("Hide dominion creation commands: create, create_sub, auto_create, auto_create_sub.")
        public boolean hideCreateCommands = false;

        @Comments("Hide the /dom help command.")
        public boolean hideHelpCommand = false;

        @Comments("Hide the /dom ui command.")
        public boolean hideUiCommand = false;

        @Comments({
                "Additional /dom subcommands to hide (lowercase names without leading slash).",
                "Example: [expand, contract, info]"
        })
        public List<String> hiddenCommands = new ArrayList<>();

        @Comments("Allow players with dominion.admin permission to bypass hidden commands.")
        public boolean adminBypass = false;
    }

    @Comments("Player-facing messages when opening menus via /dom open_ui. Leave empty (\"\") to skip sending.")
    public static OpenUiMessages openUiMessages = new OpenUiMessages();

    public static class OpenUiMessages extends ConfigurationPart {
        @Comments("Sent to target player when --current is used while not standing in any dominion.")
        public String notInDominion = "";

        @Comments("Sent to target player when opening a dominion page for {0} without management permission.")
        public String noManagePermission = "";

        @Comments("Sent to target player when the requested dominion {0} does not exist.")
        public String dominionNotFound = "";
    }

    @HandleManually
    private static volatile Set<String> effectiveHiddenCommands = Collections.emptySet();

    @PreProcess
    public static void resetDefaults() {
        ui = new Ui();
        commands = new Commands();
        openUiMessages = new OpenUiMessages();
    }

    @PostProcess
    public static void rebuildEffectiveHiddenCommands() {
        Set<String> hidden = new HashSet<>();
        if (commands.hideCreateCommands) {
            hidden.add("create");
            hidden.add("create_sub");
            hidden.add("auto_create");
            hidden.add("auto_create_sub");
        }
        if (commands.hideHelpCommand) {
            hidden.add("help");
        }
        if (commands.hideUiCommand) {
            hidden.add("ui");
        }
        if (commands.hiddenCommands == null) {
            commands.hiddenCommands = new ArrayList<>();
        }
        for (Object entry : commands.hiddenCommands) {
            if (entry == null) {
                continue;
            }
            String normalized = String.valueOf(entry).trim().toLowerCase(Locale.ROOT);
            while (normalized.startsWith("/")) {
                normalized = normalized.substring(1).trim();
            }
            if (!normalized.isEmpty()) {
                hidden.add(normalized);
            }
        }
        effectiveHiddenCommands = Collections.unmodifiableSet(hidden);
    }

    public static void load() throws Exception {
        load(new File(Dominion.instance.getDataFolder(), "extra_config.yml"));
    }

    public static void load(File file) throws Exception {
        ConfigurationManager.load(ExtraConfiguration.class, file);
    }

    public static boolean areAllPlayerCommandsDisabled(CommandSender sender) {
        if (!(sender instanceof Player)) {
            return false;
        }
        if (commands.adminBypass && sender.hasPermission(Dominion.adminPermission)) {
            return false;
        }
        return commands.disableAllPlayerCommands;
    }

    public static boolean isCommandHidden(String commandName, CommandSender sender) {
        if (commandName == null || !(sender instanceof Player)) {
            return false;
        }
        if (areAllPlayerCommandsDisabled(sender)) {
            return true;
        }
        if (commands.adminBypass && sender.hasPermission(Dominion.adminPermission)) {
            return false;
        }
        return effectiveHiddenCommands.contains(commandName.trim().toLowerCase(Locale.ROOT));
    }
}
