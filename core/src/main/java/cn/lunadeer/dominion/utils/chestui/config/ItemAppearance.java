package cn.lunadeer.dominion.utils.chestui.config;

import cn.lunadeer.dominion.utils.chestui.ItemModelSupport;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemFlag;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

public record ItemAppearance(Material material, int amount, Integer customModelData, boolean glow,
                             Set<ItemFlag> itemFlags, String headSource, String itemModel,
                             String ceItem, boolean hideTooltip) {
    public ItemAppearance {
        itemFlags = Set.copyOf(itemFlags);
        headSource = headSource == null ? "dynamic" : headSource;
        itemModel = ItemModelSupport.normalizeConfiguredModel(itemModel);
        ceItem = (ceItem == null || ceItem.isBlank()) ? null : ceItem.trim();
    }

    /** Backwards-compatible constructor without ceItem / hideTooltip. */
    public ItemAppearance(Material material, int amount, Integer customModelData, boolean glow,
                          Set<ItemFlag> itemFlags, String headSource, String itemModel) {
        this(material, amount, customModelData, glow, itemFlags, headSource, itemModel, null, false);
    }

    /** Backwards-compatible constructor without an item model. */
    public ItemAppearance(Material material, int amount, Integer customModelData, boolean glow,
                          Set<ItemFlag> itemFlags, String headSource) {
        this(material, amount, customModelData, glow, itemFlags, headSource, null, null, false);
    }

    /** Convenience constructor used for dynamic flag icons. */
    public ItemAppearance(Material material, int amount, Integer customModelData, boolean glow,
                          boolean playerHead) {
        this(material, amount, customModelData, glow, Set.of(), playerHead ? "dynamic" : "none", null, null, false);
    }

    static ItemAppearance read(ConfigurationSection section) {
        String materialName = section == null ? "STONE" : section.getString("material", "STONE");
        String ceItem = section == null ? null : section.getString("ce-item");
        Material material;
        if (materialName != null && (materialName.toLowerCase(Locale.ROOT).startsWith("ce:")
                || materialName.toLowerCase(Locale.ROOT).startsWith("craftengine:"))) {
            int colon = materialName.indexOf(':');
            if (ceItem == null || ceItem.isBlank()) {
                ceItem = materialName.substring(colon + 1).trim();
            }
            material = Material.PAPER;
        } else {
            material = Material.matchMaterial(materialName == null ? "STONE" : materialName);
            if (material == null) material = Material.BARRIER;
        }
        int amount = section == null ? 1 : Math.max(1, Math.min(64, section.getInt("amount", 1)));
        Integer model = section != null && section.contains("custom-model-data")
                ? section.getInt("custom-model-data") : null;
        String itemModel = section == null ? null : section.getString("item-model");
        boolean glow = section != null && section.getBoolean("glow", false);
        boolean hideTooltip = section != null && section.getBoolean("hide-tooltip", false);
        Set<ItemFlag> flags = EnumSet.noneOf(ItemFlag.class);
        if (section != null) {
            for (String value : section.getStringList("item-flags")) {
                if ("ALL".equalsIgnoreCase(value)) {
                    flags.addAll(EnumSet.allOf(ItemFlag.class));
                    continue;
                }
                try {
                    flags.add(ItemFlag.valueOf(value.toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        String headSource = section == null ? "dynamic" : section.getString("head-source", "dynamic");
        return new ItemAppearance(material, amount, model, glow, flags, headSource, itemModel, ceItem, hideTooltip);
    }
}
