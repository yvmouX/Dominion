package cn.lunadeer.dominion.uis;

import cn.lunadeer.dominion.api.dtos.DominionDTO;
import cn.lunadeer.dominion.uis.chest.MenuId;
import cn.lunadeer.dominion.uis.dialog.pages.DialogMenuId;
import cn.lunadeer.dominion.utils.chestui.MenuRoute;
import cn.lunadeer.dominion.utils.dialogui.DialogRoute;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Target UI pages supported by {@code /dom open_ui <player> [page] [dominion]}.
 */
public enum UiPageTarget {
    MAIN("main", false, List.of("home", "root")),
    SMART("smart", false, List.of("auto")),
    DOMINION_LIST("list", false, List.of("dominion_list", "my", "mine")),
    ALL_DOMINIONS("all", false, List.of("all_dominions")),
    TEMPLATE_LIST("templates", false, List.of("template_list")),
    TITLE_LIST("titles", false, List.of("title_list")),

    DASHBOARD("dashboard", true, List.of("manage", "current")),
    AREA("area", true, List.of()),
    RESIZE("resize", true, List.of()),
    CHILD_LIST("children", true, List.of("child_list", "subs")),
    PERMISSIONS("permissions", true, List.of("perms")),
    ENV_FLAGS("env_flags", true, List.of("env")),
    GUEST_FLAGS("guest_flags", true, List.of("guest")),
    PEOPLE("people", true, List.of()),
    MEMBER_LIST("members", true, List.of("member_list")),
    GROUP_LIST("groups", true, List.of("group_list")),
    APPEARANCE("appearance", true, List.of()),
    OWNERSHIP("ownership", true, List.of()),
    OTHER("other", true, List.of());

    private static final Map<String, UiPageTarget> LOOKUP;
    private static final List<String> CANONICAL_NAMES;

    static {
        Map<String, UiPageTarget> map = new LinkedHashMap<>();
        List<String> canonical = new ArrayList<>();
        for (UiPageTarget target : values()) {
            canonical.add(target.key);
            map.put(target.key, target);
            map.put(target.name().toLowerCase(Locale.ROOT), target);
            for (String alias : target.aliases) {
                map.put(alias.toLowerCase(Locale.ROOT), target);
            }
        }
        LOOKUP = Collections.unmodifiableMap(map);
        CANONICAL_NAMES = Collections.unmodifiableList(canonical);
    }

    private final String key;
    private final boolean requiresDominion;
    private final List<String> aliases;

    UiPageTarget(String key, boolean requiresDominion, List<String> aliases) {
        this.key = key;
        this.requiresDominion = requiresDominion;
        this.aliases = aliases;
    }

    public @NotNull String key() {
        return key;
    }

    public boolean requiresDominion() {
        return requiresDominion;
    }

    public static @NotNull List<String> canonicalNames() {
        return CANONICAL_NAMES;
    }

    public static @Nullable UiPageTarget parse(@Nullable String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return MAIN;
        }
        return LOOKUP.get(raw.trim().toLowerCase(Locale.ROOT));
    }

    public @NotNull List<MenuRoute> chestStack(@Nullable DominionDTO dominion) {
        if (!requiresDominion) {
            return switch (this) {
                case MAIN -> List.of(MenuRoute.of(MenuId.MAIN));
                case DOMINION_LIST, SMART -> List.of(MenuRoute.of(MenuId.DOMINION_LIST));
                case ALL_DOMINIONS -> List.of(MenuRoute.of(MenuId.ALL_DOMINIONS));
                case TEMPLATE_LIST -> List.of(MenuRoute.of(MenuId.TEMPLATE_LIST));
                case TITLE_LIST -> List.of(MenuRoute.of(MenuId.TITLE_LIST));
                default -> List.of(MenuRoute.of(MenuId.MAIN));
            };
        }
        Objects.requireNonNull(dominion, "dominion is required for page " + key);
        int domId = dominion.getId();
        MenuRoute list = MenuRoute.of(MenuId.DOMINION_LIST);
        MenuRoute dashboard = MenuRoute.of(MenuId.DASHBOARD).with("dom", domId);
        return switch (this) {
            case DASHBOARD, OTHER -> List.of(list, dashboard);
            case AREA -> List.of(list, dashboard, MenuRoute.of(MenuId.AREA).with("dom", domId));
            case RESIZE -> List.of(list, dashboard,
                    MenuRoute.of(MenuId.AREA).with("dom", domId),
                    MenuRoute.of(MenuId.RESIZE).with("dom", domId));
            case CHILD_LIST -> List.of(list, dashboard, MenuRoute.of(MenuId.CHILD_LIST).with("dom", domId));
            case PERMISSIONS -> List.of(list, dashboard, MenuRoute.of(MenuId.PERMISSIONS).with("dom", domId));
            case ENV_FLAGS -> List.of(list, dashboard,
                    MenuRoute.of(MenuId.PERMISSIONS).with("dom", domId),
                    MenuRoute.of(MenuId.ENV_FLAGS).with("dom", domId));
            case GUEST_FLAGS -> List.of(list, dashboard,
                    MenuRoute.of(MenuId.PERMISSIONS).with("dom", domId),
                    MenuRoute.of(MenuId.GUEST_FLAGS).with("dom", domId));
            case PEOPLE -> List.of(list, dashboard, MenuRoute.of(MenuId.PEOPLE).with("dom", domId));
            case MEMBER_LIST -> List.of(list, dashboard,
                    MenuRoute.of(MenuId.PEOPLE).with("dom", domId),
                    MenuRoute.of(MenuId.MEMBER_LIST).with("dom", domId));
            case GROUP_LIST -> List.of(list, dashboard,
                    MenuRoute.of(MenuId.PEOPLE).with("dom", domId),
                    MenuRoute.of(MenuId.GROUP_LIST).with("dom", domId));
            case APPEARANCE -> List.of(list, dashboard, MenuRoute.of(MenuId.APPEARANCE).with("dom", domId));
            case OWNERSHIP -> List.of(list, dashboard, MenuRoute.of(MenuId.OWNERSHIP).with("dom", domId));
            default -> List.of(list, dashboard);
        };
    }

    public @NotNull List<DialogRoute> dialogStack(@Nullable DominionDTO dominion) {
        if (!requiresDominion) {
            return switch (this) {
                case MAIN -> List.of(DialogRoute.of(DialogMenuId.MAIN));
                case DOMINION_LIST, SMART -> List.of(DialogRoute.of(DialogMenuId.DOMINION_LIST));
                case ALL_DOMINIONS -> List.of(DialogRoute.of(DialogMenuId.ALL_DOMINIONS));
                case TEMPLATE_LIST -> List.of(DialogRoute.of(DialogMenuId.TEMPLATE_LIST));
                case TITLE_LIST -> List.of(DialogRoute.of(DialogMenuId.TITLE_LIST));
                default -> List.of(DialogRoute.of(DialogMenuId.MAIN));
            };
        }
        Objects.requireNonNull(dominion, "dominion is required for page " + key);
        int domId = dominion.getId();
        DialogRoute list = DialogRoute.of(DialogMenuId.DOMINION_LIST);
        DialogRoute dashboard = DialogRoute.of(DialogMenuId.DASHBOARD).with("dom", domId);
        return switch (this) {
            case DASHBOARD -> List.of(list, dashboard);
            case OTHER -> List.of(list, dashboard, DialogRoute.of(DialogMenuId.OTHER).with("dom", domId));
            case AREA -> List.of(list, dashboard, DialogRoute.of(DialogMenuId.AREA).with("dom", domId));
            case RESIZE -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.OTHER).with("dom", domId),
                    DialogRoute.of(DialogMenuId.RESIZE).with("dom", domId));
            case CHILD_LIST -> List.of(list, dashboard, DialogRoute.of(DialogMenuId.CHILD_LIST).with("dom", domId));
            case PERMISSIONS -> List.of(list, dashboard, DialogRoute.of(DialogMenuId.PERMISSIONS).with("dom", domId));
            case ENV_FLAGS -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.PERMISSIONS).with("dom", domId),
                    DialogRoute.of(DialogMenuId.ENV_FLAGS).with("dom", domId));
            case GUEST_FLAGS -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.PERMISSIONS).with("dom", domId),
                    DialogRoute.of(DialogMenuId.GUEST_FLAGS).with("dom", domId));
            case PEOPLE -> List.of(list, dashboard, DialogRoute.of(DialogMenuId.PEOPLE).with("dom", domId));
            case MEMBER_LIST -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.PEOPLE).with("dom", domId),
                    DialogRoute.of(DialogMenuId.MEMBER_LIST).with("dom", domId));
            case GROUP_LIST -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.PEOPLE).with("dom", domId),
                    DialogRoute.of(DialogMenuId.GROUP_LIST).with("dom", domId));
            case APPEARANCE -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.OTHER).with("dom", domId),
                    DialogRoute.of(DialogMenuId.APPEARANCE).with("dom", domId));
            case OWNERSHIP -> List.of(list, dashboard,
                    DialogRoute.of(DialogMenuId.OTHER).with("dom", domId),
                    DialogRoute.of(DialogMenuId.OWNERSHIP).with("dom", domId));
            default -> List.of(list, dashboard);
        };
    }
}
