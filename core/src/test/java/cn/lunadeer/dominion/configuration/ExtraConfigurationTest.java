package cn.lunadeer.dominion.configuration;

import cn.lunadeer.dominion.Dominion;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExtraConfigurationTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void tearDown() {
        ExtraConfiguration.resetDefaults();
        ExtraConfiguration.rebuildEffectiveHiddenCommands();
    }

    @Test
    void savesDefaultExtraConfigAndLoadsCustomSettings() throws Exception {
        File file = tempDir.resolve("extra_config.yml").toFile();
        ExtraConfiguration.load(file);

        assertTrue(file.exists());
        assertFalse(ExtraConfiguration.ui.hideCreateDominionButton);
        assertFalse(ExtraConfiguration.ui.hideCreateChildDominionButton);
        assertFalse(ExtraConfiguration.ui.hideHelpButton);
        assertFalse(ExtraConfiguration.ui.hideSwitchUiButton);
        assertFalse(ExtraConfiguration.ui.forceDefaultUi);
        assertFalse(ExtraConfiguration.commands.hideCreateCommands);
        assertFalse(ExtraConfiguration.commands.hideHelpCommand);
        assertFalse(ExtraConfiguration.commands.hideUiCommand);

        Files.writeString(file.toPath(), """
                ui:
                  hide-create-dominion-button: true
                  hide-create-child-dominion-button: true
                  hide-help-button: true
                  hide-switch-ui-button: true
                  force-default-ui: true
                commands:
                  hide-create-commands: true
                  hide-help-command: true
                  hide-ui-command: true
                  hidden-commands:
                    - expand
                    - "/Contract"
                  admin-bypass: false
                """);

        ExtraConfiguration.load(file);

        assertTrue(ExtraConfiguration.ui.hideCreateDominionButton);
        assertTrue(ExtraConfiguration.ui.hideCreateChildDominionButton);
        assertTrue(ExtraConfiguration.ui.hideHelpButton);
        assertTrue(ExtraConfiguration.ui.hideSwitchUiButton);
        assertTrue(ExtraConfiguration.ui.forceDefaultUi);

        Player normalPlayer = mock(Player.class);
        Player adminPlayer = mock(Player.class);
        when(adminPlayer.hasPermission(Dominion.adminPermission)).thenReturn(true);
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);

        assertTrue(ExtraConfiguration.isCommandHidden("create", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("create_sub", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("auto_create", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("auto_create_sub", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("help", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("ui", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("expand", normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("contract", normalPlayer));
        assertFalse(ExtraConfiguration.isCommandHidden("tp", normalPlayer));

        // admin-bypass is false -> admins also see hidden commands as hidden
        assertTrue(ExtraConfiguration.isCommandHidden("ui", adminPlayer));
        // console is never blocked
        assertFalse(ExtraConfiguration.isCommandHidden("ui", console));

        // enable admin-bypass
        Files.writeString(file.toPath(), """
                commands:
                  hide-ui-command: true
                  admin-bypass: true
                """);
        ExtraConfiguration.load(file);

        assertTrue(ExtraConfiguration.isCommandHidden("ui", normalPlayer));
        assertFalse(ExtraConfiguration.isCommandHidden("ui", adminPlayer));
        // deleted keys reset cleanly to default false
        assertFalse(ExtraConfiguration.ui.hideHelpButton);
        assertFalse(ExtraConfiguration.isCommandHidden("help", normalPlayer));
    }
}
