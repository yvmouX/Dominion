package cn.lunadeer.dominion.utils.chestui;

import cn.lunadeer.dominion.utils.chestui.config.ItemAppearance;
import cn.lunadeer.dominion.utils.LegacyToMiniMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerProfile;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

final class ItemFactory {
    private static final Method SET_HIDE_TOOLTIP = findHideTooltipSetter();
    private static volatile Function<UUID, PlayerProfile> headProfileProvider;

    private ItemFactory() {}

    static void setHeadProfileProvider(Function<UUID, PlayerProfile> provider) {
        headProfileProvider = provider;
    }

    static ItemStack create(Player viewer, ItemAppearance appearance, String name, List<String> lore,
                            Map<String, ?> placeholders, UUID headOwner) {
        if (appearance.ceItem() == null && appearance.material() == Material.AIR) {
            return new ItemStack(Material.AIR);
        }
        ItemStack item = appearance.ceItem() != null
                ? CraftEngineBridge.buildCustomItem(appearance.ceItem(), appearance.amount())
                : null;
        boolean fromCraftEngine = item != null;
        if (item == null) {
            item = new ItemStack(appearance.material(), appearance.amount());
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        Component displayName = LegacyToMiniMessage.parse(TextRenderer.render(viewer, name, placeholders))
                .decoration(TextDecoration.ITALIC, false);
        meta.displayName(displayName);
        List<Component> renderedLore = new ArrayList<>();
        for (String line : lore) {
            renderedLore.add(LegacyToMiniMessage.parse(TextRenderer.render(viewer, line, placeholders))
                    .decoration(TextDecoration.ITALIC, false));
        }
        meta.lore(renderedLore);
        if (!fromCraftEngine) {
            if (appearance.customModelData() != null) meta.setCustomModelData(appearance.customModelData());
            ItemModelSupport.apply(meta, appearance.itemModel());
        }
        if (appearance.hideTooltip() && SET_HIDE_TOOLTIP != null) {
            try {
                SET_HIDE_TOOLTIP.invoke(meta, true);
            } catch (Throwable ignored) {
            }
        }
        if (appearance.glow()) {
            meta.addEnchant(Enchantment.DURABILITY, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
        if (!appearance.itemFlags().isEmpty()) {
            meta.addItemFlags(appearance.itemFlags().toArray(ItemFlag[]::new));
        }
        UUID resolvedHead = resolveHead(viewer, appearance.headSource(), headOwner);
        if (meta instanceof SkullMeta skull && resolvedHead != null) {
            Function<UUID, PlayerProfile> provider = headProfileProvider;
            PlayerProfile profile = null;
            try {
                profile = provider == null ? null : provider.apply(resolvedHead);
            } catch (IllegalArgumentException | IllegalStateException | NoSuchMethodError ignored) {
            }
            if (profile != null) {
                try {
                    skull.setOwnerProfile(profile);
                } catch (IllegalArgumentException | NoSuchMethodError ignored) {
                }
            }
        }
        item.setItemMeta(meta);
        return item;
    }

    private static Method findHideTooltipSetter() {
        try {
            return ItemMeta.class.getMethod("setHideTooltip", boolean.class);
        } catch (NoSuchMethodException | SecurityException ignored) {
            return null;
        }
    }

    private static UUID resolveHead(Player viewer, String source, UUID dynamic) {
        if (source == null || source.equalsIgnoreCase("dynamic")) return dynamic;
        if (source.equalsIgnoreCase("viewer")) return viewer.getUniqueId();
        if (source.equalsIgnoreCase("none")) return null;
        try {
            return UUID.fromString(source);
        } catch (IllegalArgumentException ignored) {
            return dynamic;
        }
    }
}
