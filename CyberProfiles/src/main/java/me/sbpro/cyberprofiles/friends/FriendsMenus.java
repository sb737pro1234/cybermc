package me.sbpro.cyberprofiles.friends;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberprofiles.CyberProfiles;
import me.sbpro.cyberprofiles.Messages;
import me.sbpro.cyberprofiles.profile.ProfileMenu;
import me.sbpro.cyberprofiles.stats.StatisticsMenu;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Dialogs for choices, inventories of heads for lists (same mix as /sus):
 *
 *   /friends -> friends dialog
 *     [Friends List]  -> heads -> friend dialog   [View Stats] [View Profile] [View Friends]
 *                                                 [Remove Friend -> confirm dialog]
 *     [Add Friend]    -> heads of online players (click = send request)
 *     [Requests (N)]  -> heads -> request dialog  [Accept] [Deny]
 *     [Settings]      -> toggles dialog (requests, notifications, friendly fire)
 *     [Close]
 */
public final class FriendsMenus {

    private static final int BUTTON_WIDTH = 150;
    private static final int BODY_WIDTH = 300;

    private final CyberProfiles plugin;
    private final FriendActions actions;
    private final FriendManager friendManager;
    private ProfileMenu profileMenu;

    public FriendsMenus(CyberProfiles plugin, FriendActions actions) {
        this.plugin = plugin;
        this.actions = actions;
        this.friendManager = actions.manager();
    }

    /** Set once at startup (the profile menu also opens friend lists). */
    public void setProfileMenu(ProfileMenu profileMenu) {
        this.profileMenu = profileMenu;
    }

    public ProfileMenu profileMenu() {
        return profileMenu;
    }

    // ================================================================
    //                          MAIN DIALOG
    // ================================================================

    public void openMainDialog(Player viewer) {
        showDialog(viewer, mainDialog(viewer));
    }

    private Dialog mainDialog(Player viewer) {

        List<UUID> friends = new ArrayList<>(friendManager.getFriends(viewer.getUniqueId()));
        int online = (int) friends.stream().filter(uuid -> Bukkit.getPlayer(uuid) != null).count();
        int requests = friendManager.getIncomingRequests(viewer.getUniqueId()).size();

        List<ActionButton> buttons = List.of(
                button(Messages.friendsDialogButton("Friends List"),
                        "See your friends.",
                        player -> openList(player, FriendsListHolder.Mode.FRIENDS, 0)),
                button(Messages.friendsDialogButton("Add Friend"),
                        "Send a friend request to an online player.",
                        player -> openList(player, FriendsListHolder.Mode.ADD, 0)),
                button(Messages.friendsRequestsButton(requests),
                        "Accept or deny friend requests.",
                        player -> openList(player, FriendsListHolder.Mode.REQUESTS, 0)),
                button(Messages.friendsDialogButton("Settings"),
                        "Friend requests, notifications and friendly fire.",
                        player -> player.showDialog(settingsDialog(player)))
        );

        ActionButton close = ActionButton.create(
                Messages.FRIENDS_DIALOG_CLOSE, null, BUTTON_WIDTH, click(Player::closeDialog));

        DialogBase base = base(Messages.FRIENDS_DIALOG_TITLE,
                Messages.friendsDialogBody(friends.size(), online, requests));

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, close, 2)));
    }

    // ================================================================
    //                        SETTINGS DIALOG
    // ================================================================

    /** /friends settings (the same toggles are in CyberSurvival's /settings). */
    public void openSettingsDialog(Player viewer) {
        showDialog(viewer, settingsDialog(viewer));
    }

    private Dialog settingsDialog(Player viewer) {

        FriendSettingsManager settings = actions.settings();
        List<ActionButton> buttons = new ArrayList<>();

        for (FriendSettingsManager.FriendSetting setting : FriendSettingsManager.FriendSetting.values()) {
            boolean enabled = settings.isEnabled(viewer.getUniqueId(), setting);
            buttons.add(button(Messages.friendSettingButton(setting.label(), enabled), setting.description(),
                    player -> {
                        boolean now = settings.toggle(player.getUniqueId(), setting);
                        player.sendMessage(Messages.friendSettingToggled(setting.label(), now));
                        player.showDialog(settingsDialog(player));
                    }));
        }

        ActionButton back = ActionButton.create(Messages.FRIENDS_DIALOG_BACK, null, BUTTON_WIDTH,
                click(player -> player.showDialog(mainDialog(player))));

        DialogBase base = base(Messages.FRIENDS_SETTINGS_TITLE, Messages.FRIENDS_SETTINGS_BODY);

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, back, 2)));
    }

    // ================================================================
    //                         FRIEND DIALOG
    // ================================================================

    /**
     * @param returnProfile if set, the friends list (and its Back button) leads back to this
     *                      player's /profile instead of the friends dialog
     */
    public void openFriendDialog(Player viewer, OfflinePlayer friend, UUID returnProfile) {

        if (!friendManager.areFriends(viewer.getUniqueId(), friend.getUniqueId())) {
            viewer.sendMessage(Messages.friendsNotFriends(FriendActions.nameOf(friend)));
            openList(viewer, FriendsListHolder.Mode.FRIENDS, 0, returnProfile);
            return;
        }

        showDialog(viewer, friendDialog(friend, returnProfile));
    }

    private Dialog friendDialog(OfflinePlayer friend, UUID returnProfile) {

        String name = FriendActions.nameOf(friend);
        boolean online = friend.isOnline();

        List<ActionButton> buttons = new ArrayList<>();

        if (online) {
            buttons.add(button(Messages.friendsDialogButton("View Stats"), "Open " + name + "'s statistics.",
                    viewer -> {
                        Player target = friend.getPlayer();
                        if (target == null) {
                            viewer.sendMessage(Messages.FRIENDS_PLAYER_NOT_ONLINE);
                            viewer.showDialog(friendDialog(friend, returnProfile));
                            return;
                        }
                        viewer.closeDialog();
                        StatisticsMenu.open(viewer, target);
                    }));
        } else {
            buttons.add(ActionButton.create(Messages.friendsDialogButtonOffline("View Stats"),
                    Messages.friendsDialogTooltip("This player is offline."), BUTTON_WIDTH, null));
        }

        buttons.add(button(Messages.friendsDialogButton("View Profile"), "Open " + name + "'s profile.",
                viewer -> {
                    viewer.closeDialog();
                    profileMenu.open(viewer, friend);
                }));

        buttons.add(button(Messages.friendsDialogButton("View Friends"), "See " + name + "'s friends.",
                viewer -> {
                    viewer.closeDialog();
                    openView(viewer, friend, 0);
                }));

        buttons.add(button(Messages.friendsDialogButtonDanger("Remove Friend"), "Stop being friends with " + name + ".",
                viewer -> viewer.showDialog(removeConfirm(friend, returnProfile))));

        ActionButton back = ActionButton.create(Messages.FRIENDS_DIALOG_BACK, null, BUTTON_WIDTH,
                click(viewer -> openList(viewer, FriendsListHolder.Mode.FRIENDS, 0, returnProfile)));

        DialogBase base = base(Messages.friendsPlayerTitle(name), Messages.friendDialogBody(online));

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.multiAction(buttons, back, 2)));
    }

    /** Yes / No before removing a friend. */
    private Dialog removeConfirm(OfflinePlayer friend, UUID returnProfile) {

        String name = FriendActions.nameOf(friend);

        ActionButton yes = ActionButton.create(Messages.FRIENDS_CONFIRM_REMOVE, null, BUTTON_WIDTH,
                click(viewer -> {
                    actions.remove(viewer, friend);
                    if (returnProfile != null && friendManager.getFriends(viewer.getUniqueId()).isEmpty()) {
                        // No friends left to list: straight back to the profile.
                        profileMenu.open(viewer, Bukkit.getOfflinePlayer(returnProfile));
                        return;
                    }
                    openList(viewer, FriendsListHolder.Mode.FRIENDS, 0, returnProfile);
                }));

        ActionButton no = ActionButton.create(Messages.FRIENDS_CANCEL, null, BUTTON_WIDTH,
                click(viewer -> viewer.showDialog(friendDialog(friend, returnProfile))));

        DialogBase base = base(Messages.FRIENDS_REMOVE_TITLE, Messages.friendsRemoveBody(name));

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.confirmation(yes, no)));
    }

    // ================================================================
    //                         REQUEST DIALOG
    // ================================================================

    public void openRequestDialog(Player viewer, OfflinePlayer requester) {

        if (!friendManager.hasRequest(requester.getUniqueId(), viewer.getUniqueId())) {
            viewer.sendMessage(Messages.friendsNoRequest(FriendActions.nameOf(requester)));
            openList(viewer, FriendsListHolder.Mode.REQUESTS, 0);
            return;
        }

        String name = FriendActions.nameOf(requester);

        ActionButton accept = ActionButton.create(Messages.FRIENDS_ACCEPT, null, BUTTON_WIDTH,
                click(player -> {
                    actions.accept(player, requester);
                    afterRequestHandled(player);
                }));

        ActionButton deny = ActionButton.create(Messages.FRIENDS_DENY, null, BUTTON_WIDTH,
                click(player -> {
                    actions.deny(player, requester);
                    afterRequestHandled(player);
                }));

        DialogBase base = base(Messages.friendsPlayerTitle(name), Messages.friendsRequestBody(name));

        showDialog(viewer, Dialog.create(factory -> factory.empty()
                .base(base)
                .type(DialogType.confirmation(accept, deny))));
    }

    /** More requests left -> back to the list, otherwise back to the friends dialog. */
    private void afterRequestHandled(Player viewer) {
        if (friendManager.getIncomingRequests(viewer.getUniqueId()).isEmpty()) {
            viewer.showDialog(mainDialog(viewer));
        } else {
            openList(viewer, FriendsListHolder.Mode.REQUESTS, 0);
        }
    }

    // ================================================================
    //                        HEAD INVENTORIES
    // ================================================================

    public void openList(Player viewer, FriendsListHolder.Mode mode, int requestedPage) {
        openList(viewer, mode, requestedPage, null);
    }

    /** @param returnProfile if set, Back leads to this player's /profile instead of the friends dialog */
    public void openList(Player viewer, FriendsListHolder.Mode mode, int requestedPage, UUID returnProfile) {

        List<UUID> players = playersFor(viewer, mode);

        if (players.isEmpty()) {
            viewer.sendMessage(switch (mode) {
                case FRIENDS -> Messages.FRIENDS_LIST_EMPTY;
                case ADD -> Messages.FRIENDS_NOBODY_TO_ADD;
                case REQUESTS -> Messages.FRIENDS_NO_REQUESTS;
                case VIEW -> Messages.FRIENDS_LIST_EMPTY;
            });
            // Opened from a profile: stay there; otherwise back to the friends dialog.
            if (returnProfile == null) {
                showDialog(viewer, mainDialog(viewer));
            }
            return;
        }

        openHeads(viewer, mode, requestedPage, players, returnProfile,
                page -> Messages.friendsListTitle(mode.name(), page));
    }

    /** Someone's friends from /friends view or /profile; Back leads to their profile. Your own opens your normal list. */
    public void openView(Player viewer, OfflinePlayer owner, int requestedPage) {

        if (owner.getUniqueId().equals(viewer.getUniqueId())) {
            openList(viewer, FriendsListHolder.Mode.FRIENDS, requestedPage, owner.getUniqueId());
            return;
        }

        String ownerName = FriendActions.nameOf(owner);

        List<UUID> players = friendManager.getFriends(owner.getUniqueId()).stream()
                .sorted(Comparator.<UUID, Boolean>comparing(uuid -> Bukkit.getPlayer(uuid) == null)
                        .thenComparing(uuid -> FriendActions.nameOf(Bukkit.getOfflinePlayer(uuid)),
                                String.CASE_INSENSITIVE_ORDER))
                .toList();

        if (players.isEmpty()) {
            viewer.sendMessage(Messages.friendsViewEmpty(ownerName));
            return;
        }

        openHeads(viewer, FriendsListHolder.Mode.VIEW, requestedPage, players, owner.getUniqueId(),
                page -> Messages.friendsViewTitle(ownerName, page));
    }

    private void openHeads(Player viewer, FriendsListHolder.Mode mode, int requestedPage, List<UUID> players,
                           UUID owner, java.util.function.IntFunction<Component> title) {

        int lastPage = Math.max(0, (players.size() - 1) / FriendsListHolder.PER_PAGE);
        int page = Math.max(0, Math.min(requestedPage, lastPage));

        FriendsListHolder holder = new FriendsListHolder(mode, page, players, owner);
        Inventory inventory = Bukkit.createInventory(holder, 54, title.apply(page + 1));
        holder.setInventory(inventory);

        for (int slot = 0; slot < FriendsListHolder.PER_PAGE; slot++) {
            UUID uuid = holder.playerAt(slot);
            if (uuid == null) {
                break;
            }
            inventory.setItem(slot, headItem(viewer, mode, Bukkit.getOfflinePlayer(uuid)));
        }

        if (page > 0) {
            inventory.setItem(FriendsListHolder.SLOT_PREVIOUS, item(Material.ARROW, Messages.FRIENDS_PREVIOUS_PAGE, List.of()));
        }
        inventory.setItem(FriendsListHolder.SLOT_BACK, item(Material.BARRIER, Messages.FRIENDS_BACK, List.of()));
        if (page < lastPage) {
            inventory.setItem(FriendsListHolder.SLOT_NEXT, item(Material.ARROW, Messages.FRIENDS_NEXT_PAGE, List.of()));
        }

        viewer.closeDialog();
        viewer.openInventory(inventory);
    }

    /** A head in the "Add Friend" picker was clicked. */
    public void addFromPicker(Player viewer, UUID targetId, int page) {

        Player target = Bukkit.getPlayer(targetId);

        if (target == null) {
            viewer.sendMessage(Messages.FRIENDS_PLAYER_NOT_ONLINE);
        } else {
            actions.sendRequest(viewer, target);
        }

        // Refresh so the head shows "Request sent" (or is gone if you're now friends).
        openList(viewer, FriendsListHolder.Mode.ADD, page);
    }

    private List<UUID> playersFor(Player viewer, FriendsListHolder.Mode mode) {

        Comparator<UUID> byName = Comparator.comparing(
                uuid -> FriendActions.nameOf(Bukkit.getOfflinePlayer(uuid)), String.CASE_INSENSITIVE_ORDER);

        return switch (mode) {
            // Online first, then A-Z.
            case FRIENDS -> friendManager.getFriends(viewer.getUniqueId()).stream()
                    .sorted(Comparator.<UUID, Boolean>comparing(uuid -> Bukkit.getPlayer(uuid) == null).thenComparing(byName))
                    .toList();
            case ADD -> Bukkit.getOnlinePlayers().stream()
                    .filter(online -> !online.equals(viewer) && viewer.canSee(online))
                    .map(Player::getUniqueId)
                    .filter(uuid -> !friendManager.areFriends(viewer.getUniqueId(), uuid))
                    .sorted(byName)
                    .toList();
            case REQUESTS -> friendManager.getIncomingRequests(viewer.getUniqueId()).stream()
                    .sorted(byName)
                    .toList();
            case VIEW -> List.of(); // Built in openView.
        };
    }

    private ItemStack headItem(Player viewer, FriendsListHolder.Mode mode, OfflinePlayer player) {

        String name = FriendActions.nameOf(player);
        List<Component> lore = new ArrayList<>();

        switch (mode) {
            case FRIENDS -> {
                lore.add(Messages.friendsStatusLine(player.isOnline()));
                lore.add(Component.empty());
                lore.add(Messages.FRIENDS_CLICK_FOR_OPTIONS);
            }
            case ADD -> {
                boolean sent = friendManager.hasRequest(viewer.getUniqueId(), player.getUniqueId());
                boolean incoming = friendManager.hasRequest(player.getUniqueId(), viewer.getUniqueId());
                if (incoming) {
                    lore.add(Messages.FRIENDS_LORE_WANTS_YOU);
                    lore.add(Component.empty());
                    lore.add(Messages.FRIENDS_CLICK_TO_ACCEPT);
                } else if (sent) {
                    lore.add(Messages.FRIENDS_LORE_REQUEST_SENT);
                } else if (player.getPlayer() != null && !actions.acceptsRequestsFrom(viewer, player.getPlayer())) {
                    lore.add(Messages.FRIENDS_LORE_NOT_ACCEPTING);
                } else {
                    lore.add(Messages.FRIENDS_CLICK_TO_SEND);
                }
            }
            case REQUESTS -> {
                lore.add(Messages.FRIENDS_LORE_WANTS_YOU);
                lore.add(Component.empty());
                lore.add(Messages.FRIENDS_CLICK_TO_ANSWER);
            }
            case VIEW -> {
                lore.add(Messages.friendsStatusLine(player.isOnline()));
                if (player.getUniqueId().equals(viewer.getUniqueId())) {
                    lore.add(Messages.FRIENDS_LORE_THIS_IS_YOU);
                } else if (friendManager.areFriends(viewer.getUniqueId(), player.getUniqueId())) {
                    lore.add(Messages.FRIENDS_LORE_YOUR_FRIEND);
                }
                lore.add(Component.empty());
                lore.add(Messages.FRIENDS_CLICK_FOR_PROFILE);
            }
        }

        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(player);
            head.setItemMeta(meta);
        }
        return applyDisplay(head, Messages.friendsHeadName(name), lore);
    }

    // ================================================================
    //                            HELPERS
    // ================================================================

    /** Next tick: opening a dialog in the same tick as closing an inventory can be dropped. */
    private void showDialog(Player viewer, Dialog dialog) {
        viewer.closeInventory();
        Bukkit.getScheduler().runTask(plugin, () -> viewer.showDialog(dialog));
    }

    private static DialogBase base(Component title, Component body) {
        return DialogBase.builder(title)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(List.of(DialogBody.plainMessage(body, BODY_WIDTH)))
                .build();
    }

    private static ActionButton button(Component label, String tooltip, Consumer<Player> action) {
        return ActionButton.create(label, Messages.friendsDialogTooltip(tooltip), BUTTON_WIDTH, click(action));
    }

    private static DialogAction click(Consumer<Player> action) {
        return DialogAction.customClick(
                (response, audience) -> {
                    if (audience instanceof Player player) {
                        action.accept(player);
                    }
                },
                ClickCallback.Options.builder()
                        .uses(ClickCallback.UNLIMITED_USES)
                        .build()
        );
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        return applyDisplay(new ItemStack(material), name, lore);
    }

    private static ItemStack applyDisplay(ItemStack item, Component name, List<Component> lore) {
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        List<Component> lines = new ArrayList<>();
        for (Component line : lore) {
            lines.add(line.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE));
        }
        meta.lore(lines);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }
}
