package cn.lunadeer.dominion.utils.chestui;

import cn.lunadeer.dominion.utils.LegacyToMiniMessage;
import cn.lunadeer.dominion.utils.chestui.config.ChestUiConfig;
import cn.lunadeer.dominion.utils.chestui.config.ItemActionSpec;
import cn.lunadeer.dominion.utils.chestui.config.ItemAppearance;
import cn.lunadeer.dominion.utils.chestui.config.MenuDefinition;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

import java.util.*;

public final class MenuViewBuilder {
    private final Player player;
    private final MenuSession session;
    private final ChestUiConfig config;
    private final String menuId;
    private final Map<String, ?> titlePlaceholders;
    private final MenuDefinition definition;
    private final Inventory inventory;
    private final Map<Integer, ClickHandler> handlers = new HashMap<>();
    private final Set<Integer> populatedSlots = new HashSet<>();

    public MenuViewBuilder(Player player, MenuSession session, ChestUiConfig config, String menuId,
                    Map<String, ?> titlePlaceholders) {
        this.player = player;
        this.session = session;
        this.config = config;
        this.menuId = menuId;
        this.titlePlaceholders = titlePlaceholders == null ? Map.of() : titlePlaceholders;
        definition = config.menu(menuId);
        String title = TextRenderer.render(player, config.text("menus." + menuId + ".title"), this.titlePlaceholders);
        Component titleComponent = resolveTitleComponent(player, definition, title);
        MenuHolder holder = new MenuHolder(player.getUniqueId(), session.revision());
        inventory = Bukkit.createInventory(holder, definition.rows() * 9, titleComponent);
        holder.inventory(inventory);
        fillDecoration();
    }

    private static Component resolveTitleComponent(Player player, MenuDefinition definition, String fallbackTitle) {
        MenuDefinition.BackgroundSpec bg = definition.background();
        if (bg != null && !CraftEngineBridge.isBedrock(player)) {
            Component ceTitle = CraftEngineBridge.buildGuiImageTitle(bg.shift(), bg.image());
            if (ceTitle != null) return ceTitle;
        }
        return LegacyToMiniMessage.parse(fallbackTitle);
    }

    public boolean hasAppearance(String element) { return definition.hasAppearance(element); }

    public List<Integer> slots(String element) { return definition.slots(element); }

    public ItemAppearance appearance(String element) { return definition.appearance(element); }

    public void item(String element, Map<String, ?> placeholders, UUID headOwner, ClickHandler handler) {
        List<Integer> slots = definition.slots(element);
        if (slots.isEmpty()) return;
        String path = "menus." + menuId + ".items." + element;
        Map<String, ?> mergedPlaceholders = mergePlaceholders(titlePlaceholders, placeholders);
        ClickHandler effectiveHandler = resolveHandler(definition.actions(element), mergedPlaceholders, handler);
        for (int slot : slots) {
            inventory.setItem(slot, ItemFactory.create(player, definition.appearance(element),
                    config.text(path + ".name"), config.textList(path + ".lore"), placeholders, headOwner));
            populatedSlots.add(slot);
            if (effectiveHandler != null) handlers.put(slot, effectiveHandler);
        }
    }

    public void itemAt(int slot, String element, String textElement, Map<String, ?> placeholders,
                UUID headOwner, ClickHandler handler) {
        itemAt(slot, element, textElement, placeholders, headOwner, null, handler);
    }

    public void itemAt(int slot, String element, String textElement, Map<String, ?> placeholders,
                UUID headOwner, ItemAppearance appearance,
                ClickHandler handler) {
        if (slot < 0 || slot >= inventory.getSize()) return;
        String path = "menus." + menuId + ".items." + textElement;
        ItemActionSpec textSpec = definition.actions(textElement);
        ItemActionSpec actionSpec = textSpec.hasAnyActions() ? textSpec : definition.actions(element);
        Map<String, ?> mergedPlaceholders = mergePlaceholders(titlePlaceholders, placeholders);
        ClickHandler effectiveHandler = resolveHandler(actionSpec, mergedPlaceholders, handler);
        inventory.setItem(slot, ItemFactory.create(player, appearance == null ? definition.appearance(element) : appearance,
                config.text(path + ".name"), config.textList(path + ".lore"), placeholders, headOwner));
        populatedSlots.add(slot);
        if (effectiveHandler != null) handlers.put(slot, effectiveHandler);
    }

    public MenuView build() {
        fillCustomActionElements();
        return new MenuView(inventory, Map.copyOf(handlers));
    }

    private void fillDecoration() {
        ItemAppearance filler = definition.appearance("filler");
        if (filler.ceItem() == null && filler.material() == Material.AIR) {
            return;
        }
        String path = "menus." + menuId + ".items.filler";
        for (int slot : definition.slots("filler")) {
            inventory.setItem(slot, ItemFactory.create(player, filler,
                    config.text(path + ".name"), config.textList(path + ".lore"), Map.of(), null));
        }
    }

    private void fillCustomActionElements() {
        String routeId = session == null || session.current() == null ? "" : session.current().id();
        for (String element : definition.elements()) {
            if ("filler".equals(element) || "content".equals(element)) {
                continue;
            }
            ItemActionSpec spec = definition.actions(element);
            if (!spec.matchesRoute(routeId)) {
                continue;
            }
            List<Integer> slots = definition.slots(element);
            if (slots.isEmpty()) {
                continue;
            }
            String namePath = "menus." + menuId + ".items." + element + ".name";
            String configuredName = config.text(namePath);
            String displayName = namePath.equals(configuredName) ? " " : configuredName;
            List<String> lore = config.textList("menus." + menuId + ".items." + element + ".lore");
            ClickHandler customHandler = MenuActionExecutor.bind(player, session, spec, titlePlaceholders, null);
            for (int slot : slots) {
                if (slot < 0 || slot >= inventory.getSize() || populatedSlots.contains(slot)) {
                    continue;
                }
                inventory.setItem(slot, ItemFactory.create(
                        player, definition.appearance(element), displayName, lore, titlePlaceholders, null));
                populatedSlots.add(slot);
                handlers.put(slot, customHandler);
            }
        }
    }

    private ClickHandler resolveHandler(ItemActionSpec spec, Map<String, ?> placeholders, ClickHandler defaultHandler) {
        String routeId = session == null || session.current() == null ? "" : session.current().id();
        if (spec != null && spec.matchesRoute(routeId)) {
            return MenuActionExecutor.bind(player, session, spec, placeholders, defaultHandler);
        }
        return defaultHandler;
    }

    private static Map<String, ?> mergePlaceholders(Map<String, ?> base, Map<String, ?> extra) {
        if (base == null || base.isEmpty()) {
            return extra == null ? Map.of() : extra;
        }
        if (extra == null || extra.isEmpty()) {
            return base;
        }
        Map<String, Object> merged = new HashMap<>(base);
        merged.putAll(extra);
        return merged;
    }
}
