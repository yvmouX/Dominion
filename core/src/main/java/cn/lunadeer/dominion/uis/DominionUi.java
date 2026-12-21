package cn.lunadeer.dominion.uis;

import cn.lunadeer.dominion.Dominion;
import cn.lunadeer.dominion.api.DominionAPI;
import cn.lunadeer.dominion.api.dtos.DominionDTO;
import cn.lunadeer.dominion.configuration.Configuration;
import cn.lunadeer.dominion.configuration.ExtraConfiguration;
import cn.lunadeer.dominion.storage.repository.PlayerRepository;
import cn.lunadeer.dominion.uis.chest.DominionChestUi;
import cn.lunadeer.dominion.uis.dialog.DominionDialogUi;
import cn.lunadeer.dominion.utils.Notification;
import cn.lunadeer.dominion.utils.UiMode;
import cn.lunadeer.dominion.utils.XLogger;
import cn.lunadeer.dominion.utils.scheduler.Scheduler;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

/**
 * Selects a UI backend without exposing version-specific details to commands or
 * business menus.
 */
public final class DominionUi {
    private static DominionDialogUi dialog;

    private DominionUi() {
    }

    public static void initialize(JavaPlugin plugin) throws Exception {
        DominionChestUi.initialize(plugin);
        dialog = new DominionDialogUi(plugin);
    }

    public static void openMain(Player player) {
        Scheduler.runTaskAsync(() -> {
            UiMode preference;
            try {
                preference = PlayerRepository.selectUiPreference(player.getUniqueId());
            } catch (Exception exception) {
                XLogger.debug("Unable to load UI preference for {0}: {1}", player.getName(), exception.getMessage());
                preference = UiMode.DEFAULT;
            }
            UiMode selected = resolve(preference);
            Scheduler.runEntityTask(() -> open(player, selected), player);
        });
    }

    public static void openPage(Player player, UiPageTarget target, @Nullable DominionDTO dominion) {
        if (target == null || target == UiPageTarget.MAIN) {
            openMain(player);
            return;
        }
        Scheduler.runTaskAsync(() -> {
            UiMode preference;
            try {
                preference = PlayerRepository.selectUiPreference(player.getUniqueId());
            } catch (Exception exception) {
                XLogger.debug("Unable to load UI preference for {0}: {1}", player.getName(), exception.getMessage());
                preference = UiMode.DEFAULT;
            }
            UiMode selected = resolve(preference);
            Scheduler.runEntityTask(() -> openTarget(player, selected, target, dominion), player);
        });
    }

    public static boolean canManageDominion(Player player, @Nullable DominionDTO dominion) {
        if (player == null || dominion == null) {
            return false;
        }
        if (player.hasPermission(Dominion.adminPermission)) {
            return true;
        }
        if (player.getUniqueId().equals(dominion.getOwner())) {
            return true;
        }
        DominionAPI api = DominionAPI.getInstance();
        return api != null && api.getPlayerAdminDominionDTOs(player.getUniqueId()).stream()
                .anyMatch(dto -> dto.getId().equals(dominion.getId()));
    }

    public static void setPreferenceAndOpen(Player player, UiMode preference) {
        if (preference == UiMode.DIALOG && !isDialogAvailable(player)) {
            Notification.warn(player, "Dialog UI is not available on this server; your preference was not changed.");
            openChest(player);
            return;
        }
        Scheduler.runTaskAsync(() -> {
            try {
                PlayerRepository.updateUiPreference(player.getUniqueId(), preference);
                Scheduler.runEntityTask(() -> {
                    Notification.info(player, "UI preference set to " + preference.name().toLowerCase() + ".");
                    open(player, resolve(preference));
                }, player);
            } catch (Exception exception) {
                Scheduler.runEntityTask(() -> Notification.error(player, exception), player);
            }
        });
    }

    public static boolean isDialogAvailable(Player player) {
        return dialog != null && dialog.available(player);
    }

    public static void openChest(Player player) {
        DominionChestUi.openMain(player);
    }

    public static void reload() {
        DominionChestUi.reload();
        if (dialog != null) dialog.reload();
    }

    private static UiMode resolve(UiMode preference) {
        if (ExtraConfiguration.ui.forceDefaultUi || preference == UiMode.DEFAULT) {
            return UiMode.parse(Configuration.ui.defaultUi, UiMode.CHEST);
        }
        return preference;
    }

    private static void open(Player player, UiMode selected) {
        if (!player.isOnline()) return;
        if (selected == UiMode.DIALOG && isDialogAvailable(player)) {
            dialog.openMain(player);
        } else {
            if (dialog != null && dialog.hasSession(player)) dialog.close(player);
            openChest(player);
        }
    }

    private static void openTarget(Player player, UiMode selected, UiPageTarget target, @Nullable DominionDTO dominion) {
        if (!player.isOnline()) return;
        Runnable openChestTarget = () -> {
            if (dialog != null && dialog.hasSession(player)) dialog.close(player);
            DominionChestUi.openRoutes(player, target.chestStack(dominion));
        };
        if (selected == UiMode.DIALOG && isDialogAvailable(player)) {
            dialog.openRoutes(player, target.dialogStack(dominion), openChestTarget);
        } else {
            openChestTarget.run();
        }
    }
}
