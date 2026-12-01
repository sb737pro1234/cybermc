package me.sbpro.cyberstaff.staff;

import java.util.List;

/**
 * One "/staff <name>" entry.
 *
 * @param name        what you type after /staff (shown in tab complete and /staff help)
 * @param aliases     other words that work too (not tab-completed)
 * @param command     the CyberStaff command it runs, e.g. "inspect"
 * @param fixedArgs   arguments put before yours, e.g. "reload" for /staff reload -> /cyberstaff reload
 * @param usage       arguments shown in /staff help, e.g. "<player>"
 * @param description shown in /staff help
 */
public record StaffSubCommand(
        String name,
        List<String> aliases,
        String command,
        List<String> fixedArgs,
        String usage,
        String description
) {

    public boolean matches(String input) {
        return name.equalsIgnoreCase(input) || aliases.stream().anyMatch(alias -> alias.equalsIgnoreCase(input));
    }
}
