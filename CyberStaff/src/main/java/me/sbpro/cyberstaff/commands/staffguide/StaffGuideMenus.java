package me.sbpro.cyberstaff.commands.staffguide;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import me.sbpro.cyberstaff.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Builds every dialog used by /staffguide.
 *
 *   Staff Guide ── Protocol
 *               ├─ Commands ── Essentials / Punishments / SUS & Reports / Moderation / Chat / Vanish / SProtect / Lag & Other
 *               └─ Rules (runs /rules)
 *
 * Colour scheme: CUSTOM = accent colour (commands, step numbers, headers), white = main text.
 * Inline tokens inside text: "<c>" switches to the accent colour, "<r>" switches back to white.
 */
public final class StaffGuideMenus {

    private static final int BODY_WIDTH = 400;
    private static final int BUTTON_WIDTH = 150;
    private static final int COLUMNS = 2;

    private StaffGuideMenus() {
    }

    // ------------------------------------------------------------------ MAIN

    public static void openMain(Player player) {
        player.showDialog(main());
    }

    private static Dialog main() {
        List<ActionButton> buttons = List.of(
                button("Protocol", "What to do when a player may be breaking the rules.",
                        open(StaffGuideMenus::protocol)),
                button("Commands", "Every staff command and what it does.",
                        open(StaffGuideMenus::commands)),
                button("Rules", "Opens the server rules.",
                        click(player -> {
                            player.closeDialog();
                            player.performCommand("rules");
                        }))
        );

        return dialog(
                Messages.STAFF_GUIDE_TITLE,
                List.of(text("Everything you need as a member of the Cyber staff team. Pick a section below.")),
                buttons,
                closeButton()
        );
    }

    // -------------------------------------------------------------- PROTOCOL

    private static Dialog protocol() {
        List<DialogBody> body = new ArrayList<>();

        body.add(section("If you strongly believe a player is breaking the rules:", List.of(
                "Start recording as soon as possible.",
                "Add them to the sus list. (<c>/sus add [PLAYER] [REASON]<r>)",
                "Gather as much evidence as you can, screenshots of the area, inventory etc.",
                "Punish them with the correct offence. (<c>/offend [PLAYER] [REASON]<r>) "
                        + "If there is not an appropriate offence, give a custom reason with the closest tier "
                        + "(<c>/offend [PLAYER] #[TIER] [REASON]<r>) and notify a higher member of staff.",
                "Go to <c>#create-a-punishment-log<r> in the Discord, fill in the requirements "
                        + "and post your evidence there with the duration of the punishment given. "
                        + "If only a warning was given, select \"none\" for the duration option."
        )));

        body.add(section("If you are unsure whether a player is breaking the rules:", List.of(
                "Add a suspicion note. (<c>/sus add [PLAYER] [REASON]<r>)",
                "Talk to another member of staff in <c>/staffchat<r> or in <c>#staff-chat<r> on Discord.",
                "If still unsure, talk to a higher ranking/more experienced member of staff."
        )));

        body.add(section("If a player appeals a punishment:", List.of(
                "Try to reason with them, share the evidence, maybe get another staff member "
                        + "involved to see from their perspective.",
                "If you/another staff member agree with the player, there is not enough evidence "
                        + "or the punishment is not valid for any other reason, you can remove the current "
                        + "punishment using <c>/offence remove [PLAYER]<r>.",
                "If you still cannot come to an agreement, ping a higher ranking/more experienced "
                        + "member of staff, they will sort from there."
        )));

        return dialog(Messages.STAFF_PROTOCOL_TITLE, body, List.of(), backButton(StaffGuideMenus::main));
    }

    // -------------------------------------------------------------- COMMANDS

    private static Dialog commands() {
        List<ActionButton> buttons = List.of(
                button("Essentials", "/staff, /staffmode and /inspect.", open(StaffGuideMenus::essentials)),
                button("Punishments", "/offend and /offence.", open(StaffGuideMenus::punishments)),
                button("SUS & Reports", "/sus, /reports and /report.", open(StaffGuideMenus::susAndReports)),
                button("Moderation", "Freezing, invsee, inventory rollback and homes.", open(StaffGuideMenus::moderation)),
                button("Chat", "Staff chat, clearing and locking chat.", open(StaffGuideMenus::chat)),
                button("Vanish", "/vanish.", open(StaffGuideMenus::vanish)),
                button("SProtect", "Block logs, lookups and restores.", open(StaffGuideMenus::sprotect)),
                button("Lag & Other", "Laggy chunks, lost items and signing.", open(StaffGuideMenus::lagAndOther))
        );

        return dialog(
                Messages.STAFF_COMMANDS_TITLE,
                List.of(text("Pick a category to see its commands. Commands marked <c>(Staff Mode)<r> only work while you are in <c>/staffmode<r>.")),
                buttons,
                backButton(StaffGuideMenus::main)
        );
    }

    private static Dialog essentials() {
        return commandPage("Essentials", List.of(
                command("/staff [COMMAND]",
                        "Every staff command in one place, with the same tab completion, e.g. "
                                + "<c>/staff inspect [PLAYER]<r>, <c>/staff mode<r>, <c>/staff freeze [PLAYER]<r>. "
                                + "<c>/staff<r> on its own lists them all, <c>/staff online<r> shows online staff. "
                                + "Also <c>/mod<r> and <c>/moderate<r>."),
                command("/staffmode",
                        "Toggles staff mode, which you need for commands marked <c>(Staff Mode)<r>. "
                                + "Your inventory, location and game mode are saved and your inventory is cleared. "
                                + "You can fly and can't be hurt, but can't build, drop or pick up items. "
                                + "Leaving staff mode (or the server) throws away your staff mode inventory and "
                                + "gives everything back. Also <c>/sfmode<r>."),
                command("/inspect [PLAYER]",
                        "Opens a menu for that player: view their inventory or ender chest, spectate, "
                                + "freeze/unfreeze, and see their SUS reasons and reports. Works on offline players "
                                + "too (online-only buttons are greyed out). Also <c>/lookup<r> and <c>/view<r>.")
        ));
    }

    private static Dialog punishments() {
        return commandPage("Punishments", List.of(
                command("/offend [PLAYER] [REASON]",
                        "Automatically gives the specified player the correct offence/time for the reason given. <c>(Staff Mode)<r>"),
                command("/offend [PLAYER] #[TIER] [REASON]",
                        "Gives the specified player the next offence in that tier, with your own reason. "
                                + "Use this when no listed reason fits. <c>(Staff Mode)<r>"),
                command("/offence change [PLAYER] [NEW-REASON]",
                        "Changes the offence that the specified player currently has active. <c>(Staff Mode)<r>"),
                command("/offence check [PLAYER]",
                        "Lists the specified player's current offences, if any."),
                command("/offence list",
                        "Lists every reason and its tier."),
                command("/offence remove [PLAYER]",
                        "Removes active punishment from specified player. <c>(Staff Mode)<r>"),
                command("/offence reset [PLAYER]",
                        "Resets the specified player's offence history. <c>(Staff Mode)<r>")
        ));
    }

    private static Dialog susAndReports() {
        return commandPage("SUS & Reports", List.of(
                command("/sus",
                        "Opens a list of people with sus notes (people that staff think may be breaking the rules). "
                                + "Players reported with <c>/report<r> show here too, with a Reports section. "
                                + "Click a head to view their inventory/ender chest, spectate, add a reason, "
                                + "change your confidence, remove a reason or clear their reports."),
                command("/sus add [PLAYER] [REASON] [1-5]",
                        "Adds a sus note with how sure you are (1-5). Leave the number out to pick it in a menu. "
                                + "You can add each reason once per player."),
                command("/sus remove [PLAYER] [REASON]",
                        "Removes the specified sus note from a player."),
                command("/reports",
                        "Lists every reported player, newest first, with each report's reason and who sent it. "
                                + "Click a head to manage that player."),
                command("/report [PLAYER]",
                        "The command players use to report someone: Hacking, XRay, Autoclicking, Macros, "
                                + "or any other reason. The same reason can be reported once every 10 minutes.")
        ));
    }

    private static Dialog moderation() {
        return commandPage("Moderation", List.of(
                command("/freeze [PLAYER]",
                        "Freezes the specified player, or unfreezes them if they are already frozen. "
                                + "Frozen players can't move, build, attack, use items or their inventory, "
                                + "teleport or use commands, and can't be hurt. They can still chat. "
                                + "Leaving does not unfreeze them. <c>(Staff Mode)<r>"),
                command("/freezeall",
                        "Freezes everyone online, including you (<c>/freeze @a<r> does the same). "
                                + "Staff can still use commands while frozen. Run it again to unfreeze everyone. <c>(Staff Mode)<r>"),
                command("/invsee [PLAYER]",
                        "Opens an online player's armour, off hand, hotbar and inventory. "
                                + "Also <c>/inventorysee<r>. <c>(Staff Mode)<r>"),
                command("/inventoryrollback restore [PLAYER]",
                        "Opens a menu where you can rollback and view logs of specified player's inventories. "
                                + "Logs are taken on player join, player leave, death and world changes."),
                command("/homes view [PLAYER]",
                        "Opens a menu where you can teleport to specified player's homes.")
        ));
    }

    private static Dialog chat() {
        return commandPage("Chat", List.of(
                command("/staffchat",
                        "Toggles the chat which can only be viewed by staff members."),
                command("/clearchat",
                        "Clears the global chat."),
                command("/chatlock",
                        "Locks or unlocks the public chat.")
        ));
    }

    private static Dialog vanish() {
        return commandPage("Vanish", List.of(
                command("/vanish",
                        "Opens the vanish menu. Toggle vanish at the top, and your vanish settings below: "
                                + "<c>Item Pickup<r>, <c>Take Damage<r>, <c>Mob Targeting<r>, <c>Interact<r> "
                                + "(pressure plates etc.) and <c>Silent Chests<r> (view only; sneak to open normally). "
                                + "Players can't see you; staff of the same or a higher level can."),
                command("/vanish list",
                        "Lists the vanished staff you can see."),
                command("/vanish [PLAYER]",
                        "Vanishes/unvanishes another player. (Admins only)")
        ));
    }

    private static Dialog sprotect() {
        List<DialogBody> body = new ArrayList<>(List.of(
                command("/sprotect inspect",
                        "Enables inspect mode where any block you click/place will display the history of "
                                + "players that have interacted with that block."),
                command("/sprotect lookup [ARGS]",
                        "Looks up logs within the specified arguments."),
                command("/sprotect restore [ARGS]",
                        "Restores the area within the specified arguments. The first run is only a preview, "
                                + "use <c>/sprotect restore confirm<r> to apply it.")
        ));

        body.add(DialogBody.plainMessage(Messages.guideHeading("Arguments:")
                .append(Component.newline())
                .append(format(String.join("\n",
                        argument("action:", "a:", "Filter by action type(s).", "a:block_break,block_place"),
                        argument("time:", "t:", "Time range or duration.", "t:1h, t:30m, t:2d"),
                        argument("radius:", "r:", "Distance from your location.", "r:10, r:50"),
                        argument("user:", "u:", "Player name(s) or special entities.", "u:PlayerName, u:=natural"),
                        argument("page:", "p:", "Page number and results per page.", "p:1, p:2-20"),
                        argument("include:", "i:", "Include only specific materials.", "i:diamond,emerald"),
                        argument("exclude:", "e:", "Exclude specific materials.", "e:dirt,stone"),
                        argument("world:", "w:", "Filter by world name.", "w:world_nether")
                ))), BODY_WIDTH));

        body.add(text("<c>Example:<r> /sprotect lookup u:Notch t:24h r:10 a:block_break"));

        return commandPage("SProtect", body);
    }

    private static Dialog lagAndOther() {
        return commandPage("Lag & Other", List.of(
                command("/laggychunks",
                        "Opens a menu of the chunks with the most entities inside any online player's view distance, "
                                + "across every world, with who is rendering them. Hover for a breakdown of the "
                                + "entity types, click a chunk to teleport to it, click the clock to scan again. "
                                + "Staff also get automatic alerts in chat when a chunk gets very laggy."),
                command("/lostitems [PLAYER]",
                        "Opens the items removed by entity clears from the last 10 minutes, with who dropped them, "
                                + "whether it was a death drop, where and when. Add a player to only see their items. "
                                + "<c>Left click<r> takes the item, <c>right click<r> gives it back to the player "
                                + "that dropped it. Lost items are gone after a restart."),
                command("/sign",
                        "Signs the item in your hand. (Adds lore)")
        ));
    }

    /** A commands category page, with Back returning to the Commands page. */
    private static Dialog commandPage(String name, List<DialogBody> body) {
        return dialog(Messages.guideTitle(name), body, List.of(), backButton(StaffGuideMenus::commands));
    }

    // --------------------------------------------------------------- BODIES

    /** Heading in the accent colour, then numbered steps. */
    private static DialogBody section(String heading, List<String> steps) {
        TextComponent.Builder builder = Component.text().append(Messages.guideHeading(heading));
        int number = 1;
        for (String step : steps) {
            builder.append(Component.newline())
                    .append(Messages.guideStepNumber(number++))
                    .append(format(step));
        }
        return DialogBody.plainMessage(builder.build(), BODY_WIDTH);
    }

    /** Command in the accent colour, description in white underneath. */
    private static DialogBody command(String command, String description) {
        return DialogBody.plainMessage(
                Messages.guideCommand(command).append(Component.newline()).append(format(description)),
                BODY_WIDTH
        );
    }

    private static DialogBody text(String text) {
        return DialogBody.plainMessage(format(text), BODY_WIDTH);
    }

    private static String argument(String name, String alias, String description, String example) {
        return "<c>" + name + "<r> (<c>" + alias + "<r>) - " + description + " e.g. <c>" + example + "<r>";
    }

    /** Turns text with "<c>" / "<r>" tokens into accent / white components. Dialogs wrap lines themselves. */
    private static Component format(String text) {
        TextComponent.Builder builder = Component.text();
        boolean highlighted = false;
        int position = 0;

        while (position < text.length()) {
            int nextC = text.indexOf("<c>", position);
            int nextR = text.indexOf("<r>", position);
            int next = nextC < 0 ? nextR : (nextR < 0 ? nextC : Math.min(nextC, nextR));

            int end = next < 0 ? text.length() : next;
            if (end > position) {
                builder.append(Component.text(text.substring(position, end),
                        highlighted ? Messages.CUSTOM : NamedTextColor.WHITE));
            }
            if (next < 0) {
                break;
            }
            highlighted = next == nextC;
            position = next + 3;
        }
        return builder.build();
    }

    // ------------------------------------------------------------- DIALOGS

    private static Dialog dialog(Component title, List<DialogBody> body, List<ActionButton> buttons, ActionButton exit) {
        DialogBase base = DialogBase.builder(title)
                .canCloseWithEscape(true)
                .pause(false)
                .afterAction(DialogBase.DialogAfterAction.NONE)
                .body(body)
                .build();

        // multi_action needs at least one button; text-only pages are a notice with just Back.
        DialogType type = buttons.isEmpty()
                ? DialogType.notice(exit)
                : DialogType.multiAction(buttons, exit, COLUMNS);

        return Dialog.create(factory -> factory.empty()
                .base(base)
                .type(type));
    }

    private static ActionButton button(String label, String tooltip, DialogAction action) {
        return ActionButton.create(
                Messages.guideButton(label),
                Component.text(tooltip, NamedTextColor.WHITE),
                BUTTON_WIDTH,
                action
        );
    }

    private static ActionButton backButton(Supplier<Dialog> previous) {
        return ActionButton.create(Messages.GUIDE_BACK, null, BUTTON_WIDTH, open(previous));
    }

    private static ActionButton closeButton() {
        return ActionButton.create(Messages.GUIDE_CLOSE, null, BUTTON_WIDTH, click(Player::closeDialog));
    }

    private static DialogAction open(Supplier<Dialog> dialog) {
        return click(player -> player.showDialog(dialog.get()));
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
}
