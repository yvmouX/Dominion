package cn.lunadeer.dominion.commands;

import cn.lunadeer.dominion.Dominion;
import cn.lunadeer.dominion.api.DominionAPI;
import cn.lunadeer.dominion.api.dtos.DominionDTO;
import cn.lunadeer.dominion.configuration.ExtraConfiguration;
import cn.lunadeer.dominion.handler.UiOpenHandler;
import cn.lunadeer.dominion.uis.DominionUi;
import cn.lunadeer.dominion.uis.UiPageTarget;
import cn.lunadeer.dominion.uis.chest.MenuId;
import cn.lunadeer.dominion.uis.dialog.pages.DialogMenuId;
import cn.lunadeer.dominion.utils.chestui.MenuRoute;
import cn.lunadeer.dominion.utils.dialogui.DialogRoute;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenUiAndCommandBlockTest {

    @AfterEach
    void tearDown() {
        ExtraConfiguration.resetDefaults();
        ExtraConfiguration.rebuildEffectiveHiddenCommands();
    }

    @Test
    void disableAllPlayerCommandsBlocksPlayersWhileAllowingConsoleAndAdminBypass() {
        ExtraConfiguration.commands.disableAllPlayerCommands = true;
        ExtraConfiguration.commands.adminBypass = false;

        Player normalPlayer = mock(Player.class);
        Player adminPlayer = mock(Player.class);
        when(adminPlayer.hasPermission(Dominion.adminPermission)).thenReturn(true);
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);

        assertTrue(ExtraConfiguration.areAllPlayerCommandsDisabled(normalPlayer));
        assertTrue(ExtraConfiguration.isCommandHidden("tp", normalPlayer));
        assertTrue(ExtraConfiguration.areAllPlayerCommandsDisabled(adminPlayer));
        assertFalse(ExtraConfiguration.areAllPlayerCommandsDisabled(console));
        assertFalse(ExtraConfiguration.isCommandHidden("open_ui", console));

        ExtraConfiguration.commands.adminBypass = true;
        assertTrue(ExtraConfiguration.areAllPlayerCommandsDisabled(normalPlayer));
        assertFalse(ExtraConfiguration.areAllPlayerCommandsDisabled(adminPlayer));
        assertFalse(ExtraConfiguration.isCommandHidden("tp", adminPlayer));
    }

    @Test
    void uiPageTargetResolvesAliasesAndBuildsNavigationStacks() {
        assertEquals(UiPageTarget.MAIN, UiPageTarget.parse(null));
        assertEquals(UiPageTarget.MAIN, UiPageTarget.parse("home"));
        assertEquals(UiPageTarget.SMART, UiPageTarget.parse("auto"));
        assertEquals(UiPageTarget.DOMINION_LIST, UiPageTarget.parse("list"));
        assertEquals(UiPageTarget.DOMINION_LIST, UiPageTarget.parse("my"));
        assertEquals(UiPageTarget.DASHBOARD, UiPageTarget.parse("manage"));
        assertEquals(UiPageTarget.DASHBOARD, UiPageTarget.parse("current"));
        assertEquals(UiPageTarget.ENV_FLAGS, UiPageTarget.parse("env"));
        assertEquals(UiPageTarget.GUEST_FLAGS, UiPageTarget.parse("guest"));
        assertEquals(UiPageTarget.MEMBER_LIST, UiPageTarget.parse("members"));
        assertNull(UiPageTarget.parse("nonexistent_page"));

        DominionDTO dom = mock(DominionDTO.class);
        when(dom.getId()).thenReturn(42);

        List<MenuRoute> chestStack = UiPageTarget.MEMBER_LIST.chestStack(dom);
        assertEquals(
                List.of(MenuId.DOMINION_LIST.name(), MenuId.DASHBOARD.name(), MenuId.PEOPLE.name(), MenuId.MEMBER_LIST.name()),
                chestStack.stream().map(MenuRoute::id).toList());
        assertEquals(42, chestStack.get(3).integer("dom"));

        List<DialogRoute> dialogStack = UiPageTarget.APPEARANCE.dialogStack(dom);
        assertEquals(
                List.of(DialogMenuId.DOMINION_LIST.name(), DialogMenuId.DASHBOARD.name(), DialogMenuId.OTHER.name(), DialogMenuId.APPEARANCE.name()),
                dialogStack.stream().map(DialogRoute::id).toList());
        assertEquals(42, dialogStack.get(3).integer("dom"));
    }

    @Test
    void resolveAndOpenOnEntityThreadHandlesSmartFallbackAndPermissionChecks() {
        UUID ownerId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();

        Player owner = mock(Player.class);
        when(owner.isOnline()).thenReturn(true);
        when(owner.getUniqueId()).thenReturn(ownerId);
        when(owner.getName()).thenReturn("OwnerPlayer");
        Location loc = mock(Location.class);
        when(owner.getLocation()).thenReturn(loc);

        Player stranger = mock(Player.class);
        when(stranger.isOnline()).thenReturn(true);
        when(stranger.getUniqueId()).thenReturn(strangerId);
        when(stranger.getName()).thenReturn("StrangerPlayer");
        when(stranger.getLocation()).thenReturn(loc);

        DominionDTO dom = mock(DominionDTO.class);
        when(dom.getId()).thenReturn(7);
        when(dom.getName()).thenReturn("HomeClaim");
        when(dom.getOwner()).thenReturn(ownerId);

        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        DominionAPI api = mock(DominionAPI.class);
        when(api.getPlayerAdminDominionDTOs(any())).thenReturn(List.of());

        try (MockedStatic<DominionAPI> mockedApi = mockStatic(DominionAPI.class);
             MockedStatic<DominionUi> mockedUi = mockStatic(DominionUi.class)) {
            mockedApi.when(DominionAPI::getInstance).thenReturn(api);
            mockedUi.when(() -> DominionUi.canManageDominion(any(), any())).thenCallRealMethod();

            // 1. SMART when standing in own dominion -> opens DASHBOARD
            when(api.getDominion(loc)).thenReturn(dom);
            UiOpenHandler.resolveAndOpenOnEntityThread(console, owner, UiPageTarget.SMART, "--current");
            mockedUi.verify(() -> DominionUi.openPage(owner, UiPageTarget.DASHBOARD, dom), times(1));

            // 2. SMART when standing in stranger's dominion -> falls back to DOMINION_LIST
            UiOpenHandler.resolveAndOpenOnEntityThread(console, stranger, UiPageTarget.SMART, "--current");
            mockedUi.verify(() -> DominionUi.openPage(stranger, UiPageTarget.DOMINION_LIST, null), times(1));

            // 3. DASHBOARD --current when not in any dominion -> notifies configured message if non-empty
            when(api.getDominion(loc)).thenReturn(null);
            ExtraConfiguration.openUiMessages.notInDominion = "&eNot in any dominion";
            UiOpenHandler.resolveAndOpenOnEntityThread(console, owner, UiPageTarget.DASHBOARD, "--current");
            verify(owner, times(1)).sendMessage(any(Component.class));

            // 4. PERMISSIONS by explicit dominion name without manage permission -> blocked
            when(api.getDominion("HomeClaim")).thenReturn(dom);
            ExtraConfiguration.openUiMessages.noManagePermission = "&cNo permission for {0}";
            UiOpenHandler.resolveAndOpenOnEntityThread(console, stranger, UiPageTarget.PERMISSIONS, "HomeClaim");
            verify(stranger, times(1)).sendMessage(any(Component.class));
            mockedUi.verify(() -> DominionUi.openPage(eq(stranger), eq(UiPageTarget.PERMISSIONS), any()), never());

            // 5. PERMISSIONS by explicit dominion name with owner permission -> opens PERMISSIONS
            UiOpenHandler.resolveAndOpenOnEntityThread(console, owner, UiPageTarget.PERMISSIONS, "HomeClaim");
            mockedUi.verify(() -> DominionUi.openPage(owner, UiPageTarget.PERMISSIONS, dom), times(1));
        }
    }
}
