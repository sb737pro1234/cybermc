package me.sbpro.cyberevents;

/** Permission nodes (declared in plugin.yml). */
public final class Permissions {

    private Permissions() {}

    /** /event admin ... and using the warzone wand. */
    public static final String ADMIN = "cyber.events.admin";
    /** Enter the warzone safe zone while combat-tagged. Not given to ops by default, so admins can test it. */
    public static final String WARZONE_BYPASS = "cyber.events.warzone.bypass";
}
