package cn.lunadeer.dominion.utils.chestui.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

public final class MenuDefinition {
    public record BackgroundSpec(String image, int shift) {}

    private final int rows;
    private final BackgroundSpec background;
    private final Map<String, List<Integer>> slots;
    private final Map<String, ItemAppearance> appearances;
    private final Map<String, ItemActionSpec> actions;

    private MenuDefinition(int rows, BackgroundSpec background, Map<String, List<Integer>> slots,
                           Map<String, ItemAppearance> appearances,
                           Map<String, ItemActionSpec> actions) {
        this.rows = rows;
        this.background = background;
        this.slots = slots;
        this.appearances = appearances;
        this.actions = actions;
    }

    public int rows() {
        return rows;
    }

    public BackgroundSpec background() {
        return background;
    }

    public List<Integer> slots(String element) {
        return slots.getOrDefault(element, List.of());
    }

    public int firstSlot(String element) {
        List<Integer> values = slots(element);
        return values.isEmpty() ? -1 : values.get(0);
    }

    public Set<String> elements() {
        return slots.keySet();
    }

    public boolean hasAppearance(String element) {
        return appearances.containsKey(element);
    }

    public ItemAppearance appearance(String element) {
        return appearances.getOrDefault(element,
                appearances.getOrDefault("default", new ItemAppearance(org.bukkit.Material.STONE, 1, null, false, false)));
    }

    public ItemActionSpec actions(String element) {
        return actions.getOrDefault(element, ItemActionSpec.EMPTY);
    }

    boolean hasItemModel() {
        return appearances.values().stream().anyMatch(appearance -> appearance.itemModel() != null);
    }

    public static MenuDefinition read(ConfigurationSection section) {
        if (section == null) throw new IllegalArgumentException("missing menu section");
        List<String> layout = section.getStringList("layout");
        if (layout.isEmpty() || layout.size() > 6) throw new IllegalArgumentException("layout must contain 1-6 rows");
        BackgroundSpec background = null;
        ConfigurationSection bgSection = section.getConfigurationSection("background");
        if (bgSection != null) {
            String bgImage = bgSection.getString("image");
            if (bgImage != null && !bgImage.isBlank()) {
                background = new BackgroundSpec(bgImage.trim(), bgSection.getInt("shift", -11));
            }
        }
        Map<Character, String> symbols = new HashMap<>();
        ConfigurationSection symbolSection = section.getConfigurationSection("symbols");
        if (symbolSection == null) throw new IllegalArgumentException("missing symbols section");
        for (String key : symbolSection.getKeys(false)) {
            if (key.length() != 1) throw new IllegalArgumentException("symbol must be one character: " + key);
            symbols.put(key.charAt(0), symbolSection.getString(key, ""));
        }
        Map<String, List<Integer>> slots = new LinkedHashMap<>();
        for (int row = 0; row < layout.size(); row++) {
            String line = layout.get(row);
            if (line.length() != 9) throw new IllegalArgumentException("layout row " + (row + 1) + " must contain 9 characters");
            for (int column = 0; column < 9; column++) {
                char symbol = line.charAt(column);
                if (symbol == ' ') continue;
                String element = symbols.get(symbol);
                if (element == null || element.isBlank()) {
                    throw new IllegalArgumentException("unmapped symbol: " + symbol);
                }
                slots.computeIfAbsent(element, ignored -> new ArrayList<>()).add(row * 9 + column);
            }
        }
        for (String required : section.getStringList("required-elements")) {
            if (slots.getOrDefault(required, List.of()).isEmpty()) {
                throw new IllegalArgumentException("missing required element: " + required);
            }
        }
        Map<String, ItemAppearance> appearances = new HashMap<>();
        Map<String, ItemActionSpec> actions = new HashMap<>();
        ConfigurationSection items = section.getConfigurationSection("items");
        if (items != null) {
            for (String key : items.getKeys(false)) {
                ConfigurationSection itemSection = items.getConfigurationSection(key);
                appearances.put(key, ItemAppearance.read(itemSection));
                ItemActionSpec actionSpec = ItemActionSpec.read(itemSection);
                if (actionSpec.hasAnyActions()) {
                    actions.put(key, actionSpec);
                }
            }
        }
        return new MenuDefinition(layout.size(), background, Map.copyOf(slots), Map.copyOf(appearances), Map.copyOf(actions));
    }
}
