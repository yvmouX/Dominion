package cn.lunadeer.dominion.utils.chestui.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.inventory.ClickType;

import java.util.*;

/**
 * Configuration-driven click action specification for a chest UI element in {@code layout.yml}.
 */
public record ItemActionSpec(
        List<String> commands,
        List<String> leftCommands,
        List<String> rightCommands,
        Set<String> onlyRoutes,
        Set<String> excludeRoutes
) {
    public static final ItemActionSpec EMPTY = new ItemActionSpec(
            List.of(), List.of(), List.of(), Set.of(), Set.of());

    public ItemActionSpec {
        commands = normalizeList(commands);
        leftCommands = normalizeList(leftCommands);
        rightCommands = normalizeList(rightCommands);
        onlyRoutes = normalizeRouteSet(onlyRoutes);
        excludeRoutes = normalizeRouteSet(excludeRoutes);
    }

    public boolean hasAnyActions() {
        return !commands.isEmpty() || !leftCommands.isEmpty() || !rightCommands.isEmpty();
    }

    public boolean matchesRoute(String routeId) {
        if (!hasAnyActions()) {
            return false;
        }
        String normalized = routeId == null ? "" : routeId.trim().toUpperCase(Locale.ROOT);
        if (!onlyRoutes.isEmpty() && !onlyRoutes.contains(normalized)) {
            return false;
        }
        return excludeRoutes.isEmpty() || !excludeRoutes.contains(normalized);
    }

    public List<String> resolveActions(ClickType click) {
        if (click != null && click.isLeftClick() && !leftCommands.isEmpty()) {
            return leftCommands;
        }
        if (click != null && click.isRightClick() && !rightCommands.isEmpty()) {
            return rightCommands;
        }
        return commands;
    }

    public static ItemActionSpec read(ConfigurationSection section) {
        if (section == null) {
            return EMPTY;
        }
        List<String> commands = readStringOrList(section, "commands");
        List<String> left = readStringOrList(section, "left-commands");
        List<String> right = readStringOrList(section, "right-commands");
        if (commands.isEmpty() && left.isEmpty() && right.isEmpty()) {
            return EMPTY;
        }
        Set<String> onlyRoutes = new LinkedHashSet<>(readStringOrList(section, "only-routes"));
        Set<String> excludeRoutes = new LinkedHashSet<>(readStringOrList(section, "exclude-routes"));
        return new ItemActionSpec(commands, left, right, onlyRoutes, excludeRoutes);
    }

    private static List<String> readStringOrList(ConfigurationSection section, String key) {
        if (!section.contains(key)) {
            return List.of();
        }
        Object raw = section.get(key);
        if (raw instanceof List<?>) {
            return section.getStringList(key);
        }
        String single = section.getString(key);
        return single == null || single.isBlank() ? List.of() : List.of(single);
    }

    private static List<String> normalizeList(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        List<String> cleaned = new ArrayList<>(values.size());
        for (String entry : values) {
            if (entry != null && !entry.trim().isEmpty()) {
                cleaned.add(entry.trim());
            }
        }
        return cleaned.isEmpty() ? List.of() : List.copyOf(cleaned);
    }

    private static Set<String> normalizeRouteSet(Set<String> routes) {
        if (routes == null || routes.isEmpty()) {
            return Set.of();
        }
        Set<String> cleaned = new LinkedHashSet<>();
        for (String route : routes) {
            if (route != null && !route.trim().isEmpty()) {
                cleaned.add(route.trim().toUpperCase(Locale.ROOT));
            }
        }
        return cleaned.isEmpty() ? Set.of() : Set.copyOf(cleaned);
    }
}
