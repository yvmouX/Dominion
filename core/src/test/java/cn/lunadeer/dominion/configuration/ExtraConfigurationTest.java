package cn.lunadeer.dominion.configuration;

import cn.lunadeer.dominion.Dominion;
import cn.lunadeer.dominion.api.DominionAPI;
import cn.lunadeer.dominion.uis.dialog.DialogUiText;
import cn.lunadeer.dominion.uis.dialog.pages.root.MainPage;
import cn.lunadeer.dominion.utils.dialogui.DialogMenuSession;
import cn.lunadeer.dominion.utils.dialogui.DialogMenuUi;
import cn.lunadeer.dominion.utils.dialogui.DialogNavigator;
import cn.lunadeer.dominion.utils.dialogui.DialogSpec;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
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
        String savedDefault = Files.readString(file.toPath());
        assertTrue(savedDefault.contains("hide-my-dominions-button: false"));
        assertTrue(savedDefault.contains("hide-create-dominion-button: false"));
        assertTrue(savedDefault.contains("hide-create-child-dominion-button: false"));
        assertTrue(savedDefault.contains("hide-templates-button: false"));
        assertTrue(savedDefault.contains("hide-group-titles-button: false"));
        assertTrue(savedDefault.contains("hide-all-dominions-button: false"));
        assertTrue(savedDefault.contains("hide-player-dominions-button: false"));
        assertTrue(savedDefault.contains("hide-help-button: false"));
        assertTrue(savedDefault.contains("hide-switch-ui-button: false"));
        assertTrue(savedDefault.contains("disable-all-player-commands: false"));
        assertTrue(savedDefault.contains("open-ui-messages:"));

        assertFalse(ExtraConfiguration.ui.hideMyDominionsButton);
        assertFalse(ExtraConfiguration.ui.hideCreateDominionButton);
        assertFalse(ExtraConfiguration.ui.hideCreateChildDominionButton);
        assertFalse(ExtraConfiguration.ui.hideTemplatesButton);
        assertFalse(ExtraConfiguration.ui.hideGroupTitlesButton);
        assertFalse(ExtraConfiguration.ui.hideAllDominionsButton);
        assertFalse(ExtraConfiguration.ui.hidePlayerDominionsButton);
        assertFalse(ExtraConfiguration.ui.hideHelpButton);
        assertFalse(ExtraConfiguration.ui.hideSwitchUiButton);
        assertFalse(ExtraConfiguration.ui.forceDefaultUi);
        assertFalse(ExtraConfiguration.commands.disableAllPlayerCommands);
        assertEquals("", ExtraConfiguration.commands.disabledCommandMessage);
        assertFalse(ExtraConfiguration.commands.hideCreateCommands);
        assertFalse(ExtraConfiguration.commands.hideHelpCommand);
        assertFalse(ExtraConfiguration.commands.hideUiCommand);
        assertEquals("", ExtraConfiguration.openUiMessages.notInDominion);
        assertEquals("", ExtraConfiguration.openUiMessages.noManagePermission);
        assertEquals("", ExtraConfiguration.openUiMessages.dominionNotFound);

        Files.writeString(file.toPath(), """
                ui:
                  hide-my-dominions-button: true
                  hide-create-dominion-button: true
                  hide-create-child-dominion-button: true
                  hide-templates-button: true
                  hide-group-titles-button: true
                  hide-all-dominions-button: true
                  hide-player-dominions-button: true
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

        assertTrue(ExtraConfiguration.ui.hideMyDominionsButton);
        assertTrue(ExtraConfiguration.ui.hideCreateDominionButton);
        assertTrue(ExtraConfiguration.ui.hideCreateChildDominionButton);
        assertTrue(ExtraConfiguration.ui.hideTemplatesButton);
        assertTrue(ExtraConfiguration.ui.hideGroupTitlesButton);
        assertTrue(ExtraConfiguration.ui.hideAllDominionsButton);
        assertTrue(ExtraConfiguration.ui.hidePlayerDominionsButton);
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
        assertFalse(ExtraConfiguration.ui.hideMyDominionsButton);
        assertFalse(ExtraConfiguration.ui.hideTemplatesButton);
        assertFalse(ExtraConfiguration.ui.hideGroupTitlesButton);
        assertFalse(ExtraConfiguration.ui.hideAllDominionsButton);
        assertFalse(ExtraConfiguration.ui.hidePlayerDominionsButton);
        assertFalse(ExtraConfiguration.ui.hideHelpButton);
        assertFalse(ExtraConfiguration.isCommandHidden("help", normalPlayer));
    }

    @Test
    void dialogMainPageRespectsMainMenuButtonSwitches() {
        try (MockedStatic<DominionAPI> mockedApi = mockStatic(DominionAPI.class)) {
            mockedApi.when(DominionAPI::getInstance).thenReturn(mock(DominionAPI.class));
            MainPage mainPage = new MainPage(
                    mock(DialogMenuUi.class),
                    new DialogUiText(null),
                    mock(DialogNavigator.class));
            Player admin = mock(Player.class);
            when(admin.hasPermission(Dominion.adminPermission)).thenReturn(true);
            DialogMenuSession session = mock(DialogMenuSession.class);

            DialogSpec fullSpec = mainPage.render(admin, session);
            DialogSpec.MultiAction fullMulti = assertInstanceOf(DialogSpec.MultiAction.class, fullSpec.type());
            assertEquals(
                    List.of(
                            "buttons.dominions.name",
                            "buttons.templates.name",
                            "buttons.titles.name",
                            "buttons.all.name",
                            "buttons.player-dominions.name",
                            "buttons.help.name",
                            "buttons.ui.name"),
                    actionLabels(fullMulti));

            ExtraConfiguration.ui.hideTemplatesButton = true;
            ExtraConfiguration.ui.hideGroupTitlesButton = true;
            ExtraConfiguration.ui.hideAllDominionsButton = true;
            ExtraConfiguration.ui.hidePlayerDominionsButton = true;
            ExtraConfiguration.ui.hideHelpButton = true;
            ExtraConfiguration.ui.hideSwitchUiButton = true;

            DialogSpec onlyMyDominions = mainPage.render(admin, session);
            DialogSpec.MultiAction singleMulti = assertInstanceOf(DialogSpec.MultiAction.class, onlyMyDominions.type());
            assertEquals(List.of("buttons.dominions.name"), actionLabels(singleMulti));

            ExtraConfiguration.ui.hideMyDominionsButton = true;
            DialogSpec emptySpec = mainPage.render(admin, session);
            assertInstanceOf(DialogSpec.Notice.class, emptySpec.type());
        }
    }

    private static List<String> actionLabels(DialogSpec.MultiAction multiAction) {
        return multiAction.actions().stream()
                .map(button -> PlainTextComponentSerializer.plainText().serialize(button.label()))
                .toList();
    }
}
