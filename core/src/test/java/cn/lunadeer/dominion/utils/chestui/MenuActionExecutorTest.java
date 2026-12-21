package cn.lunadeer.dominion.utils.chestui;

import cn.lunadeer.dominion.utils.chestui.config.ItemActionSpec;
import cn.lunadeer.dominion.utils.chestui.config.MenuDefinition;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MenuActionExecutorTest {

    @Test
    void parsesActionSpecAndFiltersRoutesAndClickTypes() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                item:
                  material: ARROW
                  only-routes:
                    - DOMINION_LIST
                  commands:
                    - '[close]'
                    - '[console] trmenu open 领地与家园 {player}'
                  right-commands:
                    - '[player] yrc shop'
                """);
        ItemActionSpec spec = ItemActionSpec.read(yaml.getConfigurationSection("item"));
        assertTrue(spec.hasAnyActions());
        assertTrue(spec.matchesRoute("DOMINION_LIST"));
        assertTrue(spec.matchesRoute("dominion_list"));
        assertFalse(spec.matchesRoute("CHILD_LIST"));
        assertFalse(spec.matchesRoute("COPY_SOURCE"));

        assertEquals(
                List.of("[close]", "[console] trmenu open 领地与家园 {player}"),
                spec.resolveActions(ClickType.LEFT));
        assertEquals(
                List.of("[player] yrc shop"),
                spec.resolveActions(ClickType.RIGHT));
    }

    @Test
    void menuDefinitionReadsConfiguredItemActions() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                dominion-list:
                  required-elements: [content]
                  layout:
                    - '#########'
                    - '#*******#'
                    - 'B##PSN##X'
                  symbols:
                    '#': filler
                    '*': content
                    B: back
                    P: previous
                    S: status
                    N: next
                    X: close
                  items:
                    back:
                      material: ARROW
                      only-routes: [DOMINION_LIST]
                      commands:
                        - '[close]'
                        - '[console] trmenu open 领地与家园 {player}'
                """);
        MenuDefinition def = MenuDefinition.read(yaml.getConfigurationSection("dominion-list"));
        assertTrue(def.slots("primary").isEmpty());
        assertTrue(def.slots("search").isEmpty());
        assertEquals(18, def.firstSlot("back"));
        assertEquals(22, def.firstSlot("status"));
        assertTrue(def.actions("back").matchesRoute("DOMINION_LIST"));
        assertFalse(def.actions("back").matchesRoute("CHILD_LIST"));
    }

    @Test
    void executesCloseBeforeConsoleDispatchAndRendersPlaceholders() {
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        when(player.getName()).thenReturn("TestPlayer");
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getWorld()).thenReturn(world);

        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        MenuSession session = new MenuSession(uuid, MenuRoute.of("DOMINION_LIST"));

        ItemActionSpec spec = new ItemActionSpec(
                List.of("[close]", "[console] /trmenu open 领地与家园 {player}", "[player] /yrc preview"),
                List.of(),
                List.of(),
                Set.of("DOMINION_LIST"),
                Set.of());

        AtomicBoolean defaultCalled = new AtomicBoolean(false);
        ClickHandler handler = MenuActionExecutor.bind(
                player, session, spec, Map.of("dominion", "MyHome"), click -> defaultCalled.set(true));

        try (MockedStatic<Bukkit> mockedBukkit = mockStatic(Bukkit.class)) {
            mockedBukkit.when(Bukkit::getConsoleSender).thenReturn(console);
            handler.handle(ClickType.LEFT);

            assertFalse(defaultCalled.get());
            InOrder order = inOrder(player);
            order.verify(player).closeInventory();
            order.verify(player).performCommand("yrc preview");
            mockedBukkit.verify(() -> Bukkit.dispatchCommand(console, "trmenu open 领地与家园 TestPlayer"), times(1));
        }
    }

    @Test
    void fallsBackToDefaultHandlerWhenClickSideHasNoConfiguredActions() {
        Player player = mock(Player.class);
        MenuSession session = new MenuSession(UUID.randomUUID(), MenuRoute.of("DOMINION_LIST"));
        ItemActionSpec rightOnly = new ItemActionSpec(
                List.of(),
                List.of(),
                List.of("[close]"),
                Set.of(),
                Set.of());
        AtomicBoolean defaultCalled = new AtomicBoolean(false);
        ClickHandler handler = MenuActionExecutor.bind(
                player, session, rightOnly, Map.of(), click -> defaultCalled.set(true));

        handler.handle(ClickType.LEFT);
        assertTrue(defaultCalled.get());
        verify(player, never()).closeInventory();

        handler.handle(ClickType.RIGHT);
        verify(player, times(1)).closeInventory();
    }
}
