package me.sbpro.cybersurvival.settings;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cybereconomy.CyberEconomy;
import me.sbpro.cybereconomy.trade.TradeManager;
import me.sbpro.cybersurvival.CyberSurvival;
import me.sbpro.cyberteleport.CyberTeleport;
import me.sbpro.cyberteleport.settings.TeleportPreferencesManager;
import me.sbpro.cyberteleport.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

public class SettingsMenu {

    private static final int BUTTON_WIDTH = 180;
    private static final int MAIN_BUTTON_WIDTH = 250;

    // Players who opened an inventory (ender chest, crafting table) from /settings
    // and should be sent back to the main menu when they close it.
    private static final Set<UUID> RETURN_TO_SETTINGS = ConcurrentHashMap.newKeySet();

    // Same key as CyberChat's ChatColorMenu.FROM_SETTINGS_METADATA (copied: CyberChat is optional)
    private static final String CHAT_COLOR_FROM_SETTINGS = "cyber_chatcolor_from_settings";

    /*
     * ============================================================
     * MAIN SETTINGS MENU
     * ============================================================
     */

    public static void open(
            CyberSurvival plugin,
            Player player
    ) {
        /*
         * Opening the dialog one tick later helps avoid occasional
         * client/server timing hitches when the command is executed.
         */
        plugin.getServer().getScheduler().runTask(
                plugin,
                () -> player.showDialog(createMainDialog(plugin))
        );
    }

    /** True (once) if this player opened their current inventory from /settings. */
    static boolean consumeReturnToSettings(UUID uuid) {
        return RETURN_TO_SETTINGS.remove(uuid);
    }

    static void clearReturnToSettings(UUID uuid) {
        RETURN_TO_SETTINGS.remove(uuid);
    }

    private static Dialog createMainDialog(
            CyberSurvival plugin
    ) {

        DialogBase base = DialogBase.builder(
                        SettingsMessages.SETTINGS_SETTINGS
                )
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(
                        DialogBody.plainMessage(
                                Component.text(
                                        "Choose a category to manage your settings."
                                ),
                                300
                        )
                ))
                .build();

        ActionButton generalButton = ActionButton.create(
                SettingsMessages.SETTINGS_GENERAL,
                SettingsMessages.SETTINGS_GENERAL_SETTINGS,
                MAIN_BUTTON_WIDTH,
                openDialogAction(
                        player -> player.showDialog(
                                createGeneralDialog(plugin, player)
                        )
                )
        );

        ActionButton visualsButton = ActionButton.create(
                SettingsMessages.SETTINGS_VISUALS,
                SettingsMessages.SETTINGS_VISUAL_AND_DISPLAY_SETTINGS,
                MAIN_BUTTON_WIDTH,
                openDialogAction(
                        player -> player.showDialog(
                                createVisualsDialog(plugin, player)
                        )
                )
        );

        ActionButton teleportButton = ActionButton.create(
                SettingsMessages.SETTINGS_TELEPORT,
                SettingsMessages.SETTINGS_TELEPORT_REQUEST_SETTINGS,
                MAIN_BUTTON_WIDTH,
                openDialogAction(
                        player -> player.showDialog(
                                createTeleportDialog(plugin, player)
                        )
                )
        );

        ActionButton miscButton = ActionButton.create(
                SettingsMessages.SETTINGS_MISC,
                SettingsMessages.SETTINGS_MISCELLANEOUS_OPTIONS,
                MAIN_BUTTON_WIDTH,
                openDialogAction(
                        player -> player.showDialog(
                                createMiscDialog(plugin, player)
                        )
                )
        );

        ActionButton closeButton = createCloseButton();

        List<ActionButton> buttons = new ArrayList<>(List.of(
                generalButton,
                visualsButton,
                teleportButton,
                miscButton
        ));

        // Friend settings live in CyberProfiles; only shown when it's running
        if (FriendSettingsBridge.isAvailable()) {
            buttons.add(ActionButton.create(
                    SettingsMessages.SETTINGS_FRIENDS,
                    SettingsMessages.SETTINGS_FRIENDS_DESCRIPTION,
                    MAIN_BUTTON_WIDTH,
                    openDialogAction(
                            player -> player.showDialog(
                                    createFriendsDialog(plugin, player)
                            )
                    )
            ));
        }

        return createDialog(
                base,
                buttons,
                closeButton,
                1
        );
    }

    /*
     * ============================================================
     * FRIENDS
     * ============================================================
     */

    private static Dialog createFriendsDialog(
            CyberSurvival plugin,
            Player player
    ) {

        DialogBase base = createBase(
                "Friends",
                "Manage your friend settings."
        );

        List<ActionButton> buttons = new ArrayList<>();

        for (FriendSettingsBridge.FriendToggle toggle : FriendSettingsBridge.toggles(player)) {
            buttons.add(ActionButton.create(
                    toggle.label(),
                    toggle.description(),
                    BUTTON_WIDTH,
                    categoryToggleAction(
                            plugin,
                            toggle.toggle(),
                            clickedPlayer ->
                                    createFriendsDialog(
                                            plugin,
                                            clickedPlayer
                                    )
                    )
            ));
        }

        return createDialog(
                base,
                buttons,
                createBackButton(plugin, player)
        );
    }

    /*
     * ============================================================
     * GENERAL
     * ============================================================
     */

    private static Dialog createGeneralDialog(
            CyberSurvival plugin,
            Player player
    ) {

        DialogBase base = createBase(
                "General",
                "Manage your general settings."
        );

        ActionButton chatVisibilityButton = ActionButton.create(
                SettingsMessages.SETTINGS_CHAT_VISIBILITY
                        .append(
                                plugin.getChatToggleManager()
                                        .isChatDisabled(
                                                player.getUniqueId()
                                        )
                                        ? Component.text(
                                        "Disabled",
                                        NamedTextColor.RED
                                )
                                        : Component.text(
                                        "Enabled",
                                        NamedTextColor.GREEN
                                )
                        ),
                SettingsMessages.SETTINGS_TOGGLE_YOUR_CHAT_VISIBILITY,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer ->
                                plugin.getChatToggleManager()
                                        .toggleChat(
                                                clickedPlayer.getUniqueId()
                                        ),
                        clickedPlayer ->
                                createGeneralDialog(
                                        plugin,
                                        clickedPlayer
                                )
                )
        );

        List<ActionButton> buttons = new ArrayList<>();
        buttons.add(chatVisibilityButton);

        // Trade requests live in CyberEconomy; only shown when it's running
        CyberEconomy economyPlugin = getEconomyPlugin();
        if (economyPlugin != null) {
            TradeManager trades = economyPlugin.trades();

            buttons.add(ActionButton.create(
                    SettingsMessages.SETTINGS_TRADE_REQUESTS.append(stateOf(!trades.isTradeDisabled(player))),
                    SettingsMessages.SETTINGS_TRADE_REQUESTS_DESCRIPTION,
                    BUTTON_WIDTH,
                    categoryToggleAction(
                            plugin,
                            clickedPlayer -> clickedPlayer.sendMessage(
                                    trades.toggle(clickedPlayer)
                                            ? me.sbpro.cybereconomy.Messages.TRADE_TOGGLED_ON
                                            : me.sbpro.cybereconomy.Messages.TRADE_TOGGLED_OFF
                            ),
                            clickedPlayer ->
                                    createGeneralDialog(
                                            plugin,
                                            clickedPlayer
                                    )
                    )
            ));
        }

        // Entity clear + reboot notifications live in CyberServerUtils; only shown when it's running
        if (ClearLagSettingsBridge.isAvailable()) {
            buttons.add(clearLagToggle(plugin, player, ClearLagSettingsBridge.CHAT_OFF,
                    SettingsMessages.SETTINGS_CLEAR_MESSAGES, SettingsMessages.SETTINGS_CLEAR_MESSAGES_DESCRIPTION));
            buttons.add(clearLagToggle(plugin, player, ClearLagSettingsBridge.ACTION_BAR_OFF,
                    SettingsMessages.SETTINGS_CLEAR_ACTION_BAR, SettingsMessages.SETTINGS_CLEAR_ACTION_BAR_DESCRIPTION));
            buttons.add(clearLagToggle(plugin, player, ClearLagSettingsBridge.REBOOT_CHAT_OFF,
                    SettingsMessages.SETTINGS_REBOOT_MESSAGES, SettingsMessages.SETTINGS_REBOOT_MESSAGES_DESCRIPTION));
        }

        return createDialog(
                base,
                buttons,
                createBackButton(plugin, player)
        );
    }

    private static ActionButton clearLagToggle(
            CyberSurvival plugin,
            Player player,
            org.bukkit.NamespacedKey offKey,
            Component label,
            Component description
    ) {
        return ActionButton.create(
                label.append(stateOf(ClearLagSettingsBridge.isEnabled(player, offKey))),
                description,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer -> ClearLagSettingsBridge.toggle(clickedPlayer, offKey),
                        clickedPlayer -> createGeneralDialog(plugin, clickedPlayer)
                )
        );
    }

    private static CyberEconomy getEconomyPlugin() {

        Plugin plugin = Bukkit.getPluginManager()
                .getPlugin("CyberEconomy");

        if (plugin instanceof CyberEconomy economyPlugin
                && economyPlugin.isEnabled()
                && economyPlugin.trades() != null) {
            return economyPlugin;
        }

        return null;
    }

    /*
     * ============================================================
     * VISUALS
     * ============================================================
     */

    private static Dialog createVisualsDialog(
            CyberSurvival plugin,
            Player player
    ) {

        DialogBase base = createBase(
                "Visuals",
                "Manage your visual and display settings."
        );

        ActionButton nightVisionButton = ActionButton.create(
                SettingsMessages.SETTINGS_NIGHT_VISION
                        .append(
                                plugin.getNightVisionManager()
                                        .isNightVisionEnabled(
                                                player.getUniqueId()
                                        )
                                        ? Component.text(
                                        "Enabled",
                                        NamedTextColor.GREEN
                                )
                                        : Component.text(
                                        "Disabled",
                                        NamedTextColor.RED
                                )
                        ),
                SettingsMessages.SETTINGS_TOGGLE_YOUR_NIGHT_VISION,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer ->
                                plugin.getNightVisionManager()
                                        .toggleNightVision(
                                                clickedPlayer
                                        ),
                        clickedPlayer ->
                                createVisualsDialog(
                                        plugin,
                                        clickedPlayer
                                )
                )
        );

        ActionButton scoreboardButton = ActionButton.create(
                SettingsMessages.SETTINGS_SCOREBOARD
                        .append(
                                plugin.getScoreboardManager()
                                        .isScoreboardEnabled(
                                                player.getUniqueId()
                                        )
                                        ? Component.text(
                                        "Enabled",
                                        NamedTextColor.GREEN
                                )
                                        : Component.text(
                                        "Disabled",
                                        NamedTextColor.RED
                                )
                        ),
                SettingsMessages.SETTINGS_TOGGLE_YOUR_SCOREBOARD,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer ->
                                plugin.getScoreboardManager()
                                        .toggleScoreboard(
                                                clickedPlayer
                                        ),
                        clickedPlayer ->
                                createVisualsDialog(
                                        plugin,
                                        clickedPlayer
                                )
                )
        );

        ActionButton glowButton = ActionButton.create(
                SettingsMessages.SETTINGS_GLOW
                        .append(
                                plugin.getGlowManager()
                                        .isGlowEnabled(
                                                player.getUniqueId()
                                        )
                                        ? Component.text(
                                        "Enabled",
                                        NamedTextColor.GREEN
                                )
                                        : Component.text(
                                        "Disabled",
                                        NamedTextColor.RED
                                )
                        ),
                SettingsMessages.SETTINGS_TOGGLE_YOUR_PLAYER_GLOW,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer ->
                                plugin.getGlowManager()
                                        .toggleGlow(
                                                clickedPlayer
                                        ),
                        clickedPlayer ->
                                createVisualsDialog(
                                        plugin,
                                        clickedPlayer
                                )
                )
        );

        ActionButton bossBarButton = ActionButton.create(
                SettingsMessages.SETTINGS_BOSSBAR
                        .append(
                                plugin.getBossBarManager()
                                        .isBossBarEnabled(
                                                player.getUniqueId()
                                        )
                                        ? Component.text(
                                        "Enabled",
                                        NamedTextColor.GREEN
                                )
                                        : Component.text(
                                        "Disabled",
                                        NamedTextColor.RED
                                )
                        ),
                SettingsMessages.SETTINGS_TOGGLE_YOUR_BOSSBAR,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer ->
                                plugin.getBossBarManager()
                                        .toggleBossBar(
                                                clickedPlayer
                                        ),
                        clickedPlayer ->
                                createVisualsDialog(
                                        plugin,
                                        clickedPlayer
                                )
                )
        );

        ActionButton joinTitleButton = ActionButton.create(
                SettingsMessages.SETTINGS_JOIN_TITLE.append(
                        stateOf(plugin.getJoinTitleManager().isJoinTitleEnabled(player.getUniqueId()))
                ),
                SettingsMessages.SETTINGS_TOGGLE_YOUR_JOIN_TITLE,
                BUTTON_WIDTH,
                categoryToggleAction(
                        plugin,
                        clickedPlayer ->
                                plugin.getJoinTitleManager()
                                        .toggleJoinTitle(
                                                clickedPlayer.getUniqueId()
                                        ),
                        clickedPlayer ->
                                createVisualsDialog(
                                        plugin,
                                        clickedPlayer
                                )
                )
        );

        List<ActionButton> buttons = new ArrayList<>(List.of(
                nightVisionButton,
                scoreboardButton,
                glowButton,
                bossBarButton,
                joinTitleButton
        ));

        // Chat colour lives in CyberChat; only shown when it's running
        Plugin chatPlugin = Bukkit.getPluginManager().getPlugin("CyberChat");
        if (chatPlugin != null && chatPlugin.isEnabled()) {
            buttons.add(ActionButton.create(
                    SettingsMessages.SETTINGS_CHAT_COLOR,
                    SettingsMessages.SETTINGS_CHAT_COLOR_DESCRIPTION,
                    BUTTON_WIDTH,
                    openDialogAction(clickedPlayer -> {
                        // CyberChat sees this and gives its menu a Back button to /settings
                        clickedPlayer.setMetadata(CHAT_COLOR_FROM_SETTINGS, new FixedMetadataValue(plugin, true));
                        clickedPlayer.performCommand("chatcolor");
                        clickedPlayer.removeMetadata(CHAT_COLOR_FROM_SETTINGS, plugin);
                    })
            ));
        }

        return createDialog(
                base,
                buttons,
                createBackButton(plugin, player)
        );
    }

    /*
     * ============================================================
     * TELEPORT
     * ============================================================
     */

    /** Green "Enabled" / red "Disabled" state label. */
    private static Component stateOf(boolean enabled) {
        return enabled
                ? Component.text("Enabled", NamedTextColor.GREEN)
                : Component.text("Disabled", NamedTextColor.RED);
    }

    private static Dialog createTeleportDialog(
            CyberSurvival plugin,
            Player player
    ) {

        DialogBase base = createBase(
                "Teleport",
                "Manage your teleport request settings."
        );

        CyberTeleport teleportPlugin = getTeleportPlugin();

        if (teleportPlugin == null) {
            return createDialog(
                    base,
                    List.of(
                            ActionButton.create(
                                    Component.text(
                                            "Teleport Settings Unavailable"
                                    ),
                                    Component.text(
                                            "CyberTeleport is not currently available."
                                    ),
                                    BUTTON_WIDTH,
                                    null
                            )
                    ),
                    createBackButton(plugin, player)
            );
        }

        TeleportPreferencesManager preferences = teleportPlugin.getTeleportPreferencesManager();

        ActionButton tpaButton = ActionButton.create(
                SettingsMessages.SETTINGS_TPA.append(stateOf(!preferences.isTpaDisabled(player))),
                SettingsMessages.SETTINGS_TPA_DESCRIPTION,
                BUTTON_WIDTH,
                teleportToggleAction(
                        plugin,
                        clickedPlayer -> clickedPlayer.sendMessage(
                                Messages.tpaToggled(
                                        preferences.toggleTpa(clickedPlayer)
                                )
                        )
                )
        );

        ActionButton tpaHereButton = ActionButton.create(
                SettingsMessages.SETTINGS_TPAHERE.append(stateOf(!preferences.isTpaHereDisabled(player))),
                SettingsMessages.SETTINGS_TPAHERE_DESCRIPTION,
                BUTTON_WIDTH,
                teleportToggleAction(
                        plugin,
                        clickedPlayer -> clickedPlayer.sendMessage(
                                Messages.tpaHereToggled(
                                        preferences.toggleTpaHere(clickedPlayer)
                                )
                        )
                )
        );

        ActionButton autoAcceptButton = ActionButton.create(
                SettingsMessages.SETTINGS_TPAUTO.append(stateOf(preferences.isAutoAcceptTpa(player))),
                SettingsMessages.SETTINGS_TPAUTO_DESCRIPTION,
                BUTTON_WIDTH,
                teleportToggleAction(
                        plugin,
                        clickedPlayer -> clickedPlayer.sendMessage(
                                preferences.toggleAutoAcceptTpa(clickedPlayer)
                                        ? Messages.tpautoEnabled()
                                        : Messages.tpautoDisabled()
                        )
                )
        );

        return createDialog(
                base,
                List.of(
                        tpaButton,
                        tpaHereButton,
                        autoAcceptButton
                ),
                createBackButton(plugin, player)
        );
    }

    private static CyberTeleport getTeleportPlugin() {

        Plugin plugin = Bukkit.getPluginManager()
                .getPlugin("CyberTeleport");

        if (plugin instanceof CyberTeleport teleportPlugin) {
            return teleportPlugin;
        }

        return null;
    }

    /*
     * ============================================================
     * MISC
     * ============================================================
     */

    private static Dialog createMiscDialog(
            CyberSurvival plugin,
            Player player
    ) {

        DialogBase base = createBase(
                "Misc",
                "Miscellaneous server options."
        );

        ActionButton enderChestButton = ActionButton.create(
                SettingsMessages.SETTINGS_ENDER_CHEST,
                SettingsMessages.SETTINGS_OPEN_YOUR_ENDER_CHEST,
                BUTTON_WIDTH,
                returnToSettingsAction(plugin, "enderchest")
        );

        ActionButton craftingButton = ActionButton.create(
                SettingsMessages.SETTINGS_CRAFTING_TABLE,
                SettingsMessages.SETTINGS_OPEN_THE_CRAFTING_TABLE,
                BUTTON_WIDTH,
                returnToSettingsAction(plugin, "craft")
        );

        return createDialog(
                base,
                List.of(
                        enderChestButton,
                        craftingButton
                ),
                createBackButton(plugin, player)
        );
    }

    /*
     * ============================================================
     * DIALOG HELPERS
     * ============================================================
     */

    private static DialogBase createBase(
            String title,
            String description
    ) {

        return DialogBase.builder(
                        Component.text(title)
                )
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(
                        DialogBody.plainMessage(
                                Component.text(description),
                                300
                        )
                ))
                .build();
    }

    private static Dialog createDialog(
            DialogBase base,
            List<ActionButton> buttons,
            ActionButton exitButton
    ) {
        return createDialog(base, buttons, exitButton, 2);
    }

    private static Dialog createDialog(
            DialogBase base,
            List<ActionButton> buttons,
            ActionButton exitButton,
            int columns
    ) {

        return Dialog.create(factory -> {

            var builder = factory.empty();

            builder.base(base);

            builder.type(
                    DialogType.multiAction(
                            buttons,
                            exitButton,
                            columns
                    )
            );
        });
    }

    /*
     * ============================================================
     * ACTIONS
     * ============================================================
     */

    private static DialogAction categoryToggleAction(
            CyberSurvival plugin,
            Consumer<Player> action,
            Function<Player, Dialog> dialogSupplier
    ) {

        return DialogAction.customClick(
                (response, audience) -> {

                    if (!(audience instanceof Player player)) {
                        return;
                    }

                    action.accept(player);

                    plugin.getServer().getScheduler().runTask(
                            plugin,
                            () -> player.showDialog(
                                    dialogSupplier.apply(player)
                            )
                    );
                },
                ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
        );
    }

    private static DialogAction teleportToggleAction(
            CyberSurvival plugin,
            Consumer<Player> action
    ) {

        return DialogAction.customClick(
                (response, audience) -> {

                    if (!(audience instanceof Player player)) {
                        return;
                    }

                    action.accept(player);

                    plugin.getServer().getScheduler().runTask(
                            plugin,
                            () -> player.showDialog(
                                    createTeleportDialog(
                                            plugin,
                                            player
                                    )
                            )
                    );
                },
                ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
        );
    }

    private static DialogAction openDialogAction(
            Consumer<Player> action
    ) {

        return DialogAction.customClick(
                (response, audience) -> {

                    if (!(audience instanceof Player player)) {
                        return;
                    }

                    action.accept(player);
                },
                ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
        );
    }

    /*
     * Runs a command that opens an inventory, and sends the player back to
     * the main settings menu once they close that inventory.
     */
    private static DialogAction returnToSettingsAction(
            CyberSurvival plugin,
            String command
    ) {

        return DialogAction.customClick(
                (response, audience) -> {

                    if (!(audience instanceof Player player)) {
                        return;
                    }

                    RETURN_TO_SETTINGS.add(player.getUniqueId());
                    player.performCommand(command);

                    // Nothing opened (no permission, command missing, ...): don't
                    // leave the flag behind for some later inventory
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        if (player.getOpenInventory().getType() == InventoryType.CRAFTING) {
                            RETURN_TO_SETTINGS.remove(player.getUniqueId());
                        }
                    });
                },
                ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
        );
    }

    /*
     * ============================================================
     * NAVIGATION BUTTONS
     * ============================================================
     */

    private static ActionButton createBackButton(
            CyberSurvival plugin,
            Player player
    ) {

        return ActionButton.create(
                SettingsMessages.SETTINGS_BACK,
                SettingsMessages.SETTINGS_RETURN_TO_SETTINGS,
                BUTTON_WIDTH,
                openDialogAction(
                        clickedPlayer ->
                                clickedPlayer.showDialog(
                                        createMainDialog(plugin)
                                )
                )
        );
    }

    private static ActionButton createCloseButton() {
        // Only used by the single-column main menu

        return ActionButton.create(
                SettingsMessages.SETTINGS_CLOSE,
                SettingsMessages.SETTINGS_CLOSE_THE_SETTINGS_MENU,
                MAIN_BUTTON_WIDTH,
                DialogAction.customClick(
                        (response, audience) -> {

                            if (!(audience instanceof Player player)) {
                                return;
                            }

                            player.closeDialog();
                        },
                        ClickCallback.Options.builder()
                                .uses(ClickCallback.UNLIMITED_USES)
                                .build()
                )
        );
    }
}