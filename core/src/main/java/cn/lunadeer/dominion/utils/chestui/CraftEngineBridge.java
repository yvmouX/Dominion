package cn.lunadeer.dominion.utils.chestui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;

/**
 * Zero-compile-dependency reflective bridge to CraftEngine (2x HD GUI plates + custom item icons)
 * and Floodgate (Bedrock fallback). Degrades cleanly to no-op in tests or servers without CraftEngine.
 */
public final class CraftEngineBridge {
    private static volatile boolean ceResolved;
    private static Method ceInstanceMethod;
    private static Method ceFontManagerMethod;
    private static Method ceCreateMmOffsetsMethod;
    private static Method ceKeyOfMethod;
    private static Method ceImageByIdMethod;
    private static Method ceImageMiniMessageAtMethod;
    private static Method ceItemByIdMethod;
    private static Method ceBuildBukkitItemMethod;

    private static volatile boolean floodgateResolved;
    private static Method floodgateInstanceMethod;
    private static Method floodgateIsPlayerMethod;

    private CraftEngineBridge() {
    }

    public static boolean isAvailable() {
        if (Bukkit.getServer() == null) return false;
        if (!Bukkit.getPluginManager().isPluginEnabled("CraftEngine")) return false;
        ensureCeResolved();
        return ceInstanceMethod != null && ceItemByIdMethod != null;
    }

    public static ItemStack buildCustomItem(String rawId, int amount) {
        if (rawId == null || rawId.isBlank() || !isAvailable()) return null;
        String normalized = stripPrefix(rawId);
        if (normalized.isEmpty()) return null;
        try {
            Object def = ceItemByIdMethod.invoke(null, normalized);
            if (def == null) {
                String lower = normalized.toLowerCase(Locale.ROOT);
                if (!lower.equals(normalized)) {
                    def = ceItemByIdMethod.invoke(null, lower);
                }
            }
            if (def == null) return null;
            Object built = ceBuildBukkitItemMethod.invoke(def);
            if (!(built instanceof ItemStack stack) || stack.getType().isAir()) return null;
            ItemStack copy = stack.clone();
            copy.setAmount(Math.max(1, Math.min(64, amount)));
            return copy;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Builds a CraftEngine GUI background title component:
     * supports 2x HD 4-tile (_tl/_tr/_bl/_br), 2-tile (_tl/_tr), and single 1x images.
     * Returns null when CraftEngine or the target image is unavailable so callers fall back to text title.
     */
    public static Component buildGuiImageTitle(int shift, String rawImageId) {
        if (rawImageId == null || rawImageId.isBlank() || !isAvailable()) return null;
        if (ceFontManagerMethod == null || ceCreateMmOffsetsMethod == null
                || ceKeyOfMethod == null || ceImageByIdMethod == null || ceImageMiniMessageAtMethod == null) {
            return null;
        }
        String imageId = rawImageId.trim();
        try {
            Object ce = ceInstanceMethod.invoke(null);
            if (ce == null) return null;
            Object fontManager = ceFontManagerMethod.invoke(ce);
            if (fontManager == null) return null;

            Object tl = imageById(imageId + "_tl");
            Object tr = imageById(imageId + "_tr");
            if (tl != null && tr != null) {
                StringBuilder mm = new StringBuilder("<white>");
                mm.append(createOffsetMm(fontManager, -48));
                mm.append(miniMessageAt00(tl));
                mm.append(createOffsetMm(fontManager, -1));
                mm.append(miniMessageAt00(tr));
                Object bl = imageById(imageId + "_bl");
                Object br = imageById(imageId + "_br");
                if (bl != null && br != null) {
                    mm.append(createOffsetMm(fontManager, -257));
                    mm.append(miniMessageAt00(bl));
                    mm.append(createOffsetMm(fontManager, -1));
                    mm.append(miniMessageAt00(br));
                }
                return MiniMessage.miniMessage().deserialize(mm.toString());
            }

            Object single = imageById(imageId);
            if (single == null) return null;
            String offset = createOffsetMm(fontManager, shift);
            return MiniMessage.miniMessage().deserialize("<white>" + offset + miniMessageAt00(single));
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isBedrock(Player player) {
        if (player == null) return false;
        UUID uuid = player.getUniqueId();
        if (uuid == null) return false;
        ensureFloodgateResolved();
        if (floodgateInstanceMethod != null && floodgateIsPlayerMethod != null) {
            try {
                Object api = floodgateInstanceMethod.invoke(null);
                if (api != null) {
                    Object res = floodgateIsPlayerMethod.invoke(api, uuid);
                    if (res instanceof Boolean b) return b;
                }
            } catch (Throwable ignored) {
            }
        }
        return uuid.getMostSignificantBits() == 0L;
    }

    private static Object imageById(String id) throws Exception {
        Object key = ceKeyOfMethod.invoke(null, id);
        return ceImageByIdMethod.invoke(null, key);
    }

    private static String createOffsetMm(Object fontManager, int offset) throws Exception {
        Object res = ceCreateMmOffsetsMethod.invoke(fontManager, offset);
        return res == null ? "" : String.valueOf(res);
    }

    private static String miniMessageAt00(Object image) throws Exception {
        Object res = ceImageMiniMessageAtMethod.invoke(image, 0, 0);
        return res == null ? "" : String.valueOf(res);
    }

    private static String stripPrefix(String rawId) {
        String s = rawId.trim();
        String lower = s.toLowerCase(Locale.ROOT);
        if (lower.startsWith("craftengine:")) return s.substring("craftengine:".length()).trim();
        if (lower.startsWith("ce:")) return s.substring("ce:".length()).trim();
        return s;
    }

    private static void ensureCeResolved() {
        if (ceResolved) return;
        synchronized (CraftEngineBridge.class) {
            if (ceResolved) return;
            try {
                Class<?> ceClass = Class.forName("net.momirealms.craftengine.core.plugin.CraftEngine");
                Class<?> fontMgrClass = Class.forName("net.momirealms.craftengine.core.font.FontManager");
                Class<?> keyClass = Class.forName("net.momirealms.craftengine.core.util.Key");
                Class<?> imagesClass = Class.forName("net.momirealms.craftengine.bukkit.api.CraftEngineImages");
                Class<?> imageClass = Class.forName("net.momirealms.craftengine.core.font.Image");
                Class<?> itemsClass = Class.forName("net.momirealms.craftengine.bukkit.api.CraftEngineItems");
                Class<?> itemDefClass = Class.forName("net.momirealms.craftengine.bukkit.item.BukkitItemDefinition");

                ceInstanceMethod = ceClass.getMethod("instance");
                ceFontManagerMethod = ceClass.getMethod("fontManager");
                ceCreateMmOffsetsMethod = fontMgrClass.getMethod("createMiniMessageOffsets", int.class);
                ceKeyOfMethod = keyClass.getMethod("of", String.class);
                ceImageByIdMethod = imagesClass.getMethod("byId", keyClass);
                ceImageMiniMessageAtMethod = imageClass.getMethod("miniMessageAt", int.class, int.class);
                ceItemByIdMethod = itemsClass.getMethod("byId", String.class);
                ceBuildBukkitItemMethod = itemDefClass.getMethod("buildBukkitItem");
            } catch (Throwable ignored) {
                ceInstanceMethod = null;
                ceItemByIdMethod = null;
            } finally {
                ceResolved = true;
            }
        }
    }

    private static void ensureFloodgateResolved() {
        if (floodgateResolved) return;
        synchronized (CraftEngineBridge.class) {
            if (floodgateResolved) return;
            try {
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                floodgateInstanceMethod = apiClass.getMethod("getInstance");
                floodgateIsPlayerMethod = apiClass.getMethod("isFloodgatePlayer", UUID.class);
            } catch (Throwable ignored) {
                floodgateInstanceMethod = null;
                floodgateIsPlayerMethod = null;
            } finally {
                floodgateResolved = true;
            }
        }
    }
}
