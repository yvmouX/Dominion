package cn.lunadeer.dominion.utils.chestui.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class MenuDefinitionTest {
    @Test
    void parsesGridSymbolsAndRepeatedSlots() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("""
                menu:
                  required-elements: [content]
                  layout: [\"A**      \", \"         \"]
                  symbols: { A: back, '*': content }
                  items:
                    content: { material: PLAYER_HEAD, amount: 2, custom-model-data: 10001, item-model: dominion:content, glow: true, item-flags: [HIDE_ATTRIBUTES], head-source: viewer }
                """);
        MenuDefinition menu = MenuDefinition.read(yaml.getConfigurationSection("menu"));
        assertEquals(2, menu.rows());
        assertEquals(0, menu.firstSlot("back"));
        assertEquals(java.util.List.of(1, 2), menu.slots("content"));
        assertEquals(2, menu.appearance("content").amount());
        assertEquals(10001, menu.appearance("content").customModelData());
        assertEquals("dominion:content", menu.appearance("content").itemModel());
        assertEquals("viewer", menu.appearance("content").headSource());
    }

    @Test
    void ignoresBlankAndInvalidItemModels() throws Exception {
        MenuDefinition blank = read("""
                layout: [\"A        \"]
                symbols: { A: content }
                items:
                  content: { item-model: '   ' }
                """);
        assertNull(blank.appearance("content").itemModel());

        MenuDefinition invalid = read("""
                layout: [\"A        \"]
                symbols: { A: content }
                items:
                  content: { item-model: 'not a namespace key' }
                """);
        assertNull(invalid.appearance("content").itemModel());
    }

    @Test
    void rejectsWrongWidthUnmappedAndMissingRequiredElements() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> read("layout: [\"short\"]\nsymbols: { s: content }"));
        assertThrows(IllegalArgumentException.class, () -> read("layout: [\"?        \"]\nsymbols: { A: content }"));
        assertThrows(IllegalArgumentException.class, () -> read("required-elements: [content]\nlayout: [\"A        \"]\nsymbols: { A: back }"));
    }

    private static MenuDefinition read(String source) throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString("menu:\n" + source.indent(2));
        return MenuDefinition.read(yaml.getConfigurationSection("menu"));
    }

    @Test
    void bundledMenusAreValidAndDefaultListFooterMatchesContract() {
        YamlConfiguration layout = YamlConfiguration.loadConfiguration(
                new File("../languages/chest-ui/layout.yml"));
        YamlConfiguration text = YamlConfiguration.loadConfiguration(
                new File("../languages/chest-ui/texts/en_us.yml"));
        var menus = layout.getConfigurationSection("menus");
        assertNotNull(menus);
        for (String id : menus.getKeys(false)) {
            MenuDefinition menu = MenuDefinition.read(menus.getConfigurationSection(id));
            assertFalse(menu.elements().isEmpty(), id);
            for (String element : menu.elements()) {
                assertTrue(text.contains("menus." + id + ".items." + element + ".name"), id + ":" + element);
            }
        }
        for (String id : java.util.List.of("dominion-list", "flag-group-list", "flag-list", "member-list", "group-list",
                "template-list", "picker-list", "title-list")) {
            MenuDefinition menu = MenuDefinition.read(menus.getConfigurationSection(id));
            assertEquals(45, menu.firstSlot("back"), id);
            assertEquals(48, menu.firstSlot("previous"), id);
            assertEquals(49, menu.firstSlot("status"), id);
            assertEquals(50, menu.firstSlot("next"), id);
            assertEquals(53, menu.firstSlot("close"), id);
        }
    }

    @Test
    void parsesBackgroundCraftEngineMaterialHideTooltipAndPairedToggles() throws Exception {
        MenuDefinition menu = read("""
                background:
                  image: pt_menu:dominion/bg_flag_list
                  shift: -48
                required-elements: [content]
                layout:
                  - "*********"
                  - "ttttttttt"
                  - "B##PSN##X"
                symbols: { '#': filler, '*': content, t: toggle, B: back, P: previous, S: status, N: next, X: close }
                items:
                  filler: { material: AIR }
                  content: { material: LEVER, item-flags: [ALL] }
                  toggle-on: { material: "ce:pt_menu:dominion/dom_toggle_on", hide-tooltip: true, item-flags: [ALL] }
                  toggle-off: { ce-item: "pt_menu:dominion/dom_toggle_off" }
                """);
        assertNotNull(menu.background());
        assertEquals("pt_menu:dominion/bg_flag_list", menu.background().image());
        assertEquals(-48, menu.background().shift());
        assertEquals(org.bukkit.Material.AIR, menu.appearance("filler").material());
        assertNull(menu.appearance("filler").ceItem());
        assertEquals("pt_menu:dominion/dom_toggle_on", menu.appearance("toggle-on").ceItem());
        assertTrue(menu.appearance("toggle-on").hideTooltip());
        assertEquals("pt_menu:dominion/dom_toggle_off", menu.appearance("toggle-off").ceItem());
        assertTrue(menu.hasAppearance("toggle-on"));
        assertFalse(menu.hasAppearance("toggle-mixed"));
        assertEquals(9, menu.slots("content").size());
        assertEquals(9, menu.slots("toggle").size());
    }

    @Test
    void liveServerWarmOakLayoutParsesCleanlyAcrossAllThemedMenus() {
        File liveLayout = new File("../../../生存一区/plugins/Dominion/languages/chest-ui/layout.yml");
        if (!liveLayout.isFile()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(liveLayout);
        var menus = yaml.getConfigurationSection("menus");
        assertNotNull(menus);
        assertEquals(22, menus.getKeys(false).size());
        for (String id : menus.getKeys(false)) {
            MenuDefinition def = MenuDefinition.read(menus.getConfigurationSection(id));
            if ("main".equals(id)) {
                continue;
            }
            assertNotNull(def.background(), "Missing Warm Oak background on " + id);
            assertTrue(def.background().image().startsWith("pt_menu:dominion/bg_"), id);
        }
        MenuDefinition area = MenuDefinition.read(menus.getConfigurationSection("area"));
        assertEquals(1, area.slots("children").size());
        MenuDefinition areaSub = MenuDefinition.read(menus.getConfigurationSection("area-sub"));
        assertEquals("pt_menu:dominion/bg_area_sub", areaSub.background().image());
        assertEquals(3, areaSub.rows());
        assertEquals(11, areaSub.firstSlot("set-teleport"));
        assertEquals(15, areaSub.firstSlot("resize"));
        assertTrue(areaSub.slots("children").isEmpty());
        MenuDefinition flagList = MenuDefinition.read(menus.getConfigurationSection("flag-list"));
        assertEquals(18, flagList.slots("content").size());
        assertEquals(18, flagList.slots("toggle").size());
        assertTrue(flagList.hasAppearance("toggle-on"));
        assertTrue(flagList.hasAppearance("toggle-off"));
    }
}
